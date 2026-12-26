package com.electromart.service;

import com.electromart.dto.CheckoutForm;
import com.electromart.entity.*;
import com.electromart.repository.CartItemRepository;
import com.electromart.repository.ChiTietDonHangRepository;
import com.electromart.repository.DonHangRepository;
import com.electromart.repository.SanPhamRepository;
import com.electromart.repository.PhuongThucThanhToanRepository;
import com.electromart.repository.ThanhToanRepository;
import com.electromart.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CheckoutService {
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final SanPhamRepository sanPhamRepository;
    private final DonHangRepository donHangRepository;
    private final ChiTietDonHangRepository chiTietDonHangRepository;
    private final PhuongThucThanhToanRepository phuongThucThanhToanRepository;
    private final ThanhToanRepository thanhToanRepository;

    @Transactional
    public Long placeOrder(String email, CheckoutForm form) {
        User user = userRepository.findByEmailForUpdate(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản khách hàng."));
        String paymentMethodCode = form.getPaymentMethod() == null ? "COD" : form.getPaymentMethod().trim().toUpperCase(Locale.ROOT);
        PhuongThucThanhToan paymentMethod = phuongThucThanhToanRepository.findByMaPhuongThucAndTrangThaiTrue(paymentMethodCode)
                .orElseThrow(() -> new IllegalStateException("Phương thức thanh toán đã chọn chưa được cấu hình."));
        // Lock this customer's cart rows first. A concurrent/double checkout waits;
        // after the first transaction clears the cart, the next request sees it empty.
        List<CartItem> cartItems = cartItemRepository.lockForCheckout(user.getId());
        if (cartItems.isEmpty()) throw new IllegalArgumentException("Giỏ hàng đang trống.");

        // Lock products in a stable order to avoid two checkouts overselling the same stock.
        cartItems.sort(Comparator.comparing(item -> item.getProduct().getId()));
        Map<Long, SanPham> lockedProducts = new HashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            SanPham product = sanPhamRepository.findActiveByIdForUpdate(item.getProduct().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Một sản phẩm trong giỏ đã ngừng kinh doanh."));
            lockedProducts.put(product.getId(), product);
            int quantity = item.getQuantity() == null ? 0 : item.getQuantity();
            int stock = product.getSoLuongKho() == null ? 0 : product.getSoLuongKho();
            if (quantity < 1 || quantity > stock) {
                throw new IllegalArgumentException("Số lượng " + product.getTenSanPham() + " không còn đủ trong kho.");
            }
            if (product.getGia() == null || product.getGia().signum() < 0) {
                throw new IllegalArgumentException("Giá sản phẩm không hợp lệ, vui lòng thử lại.");
            }
            total = total.add(product.getGia().multiply(BigDecimal.valueOf(quantity)));
        }

        DonHang order = new DonHang();
        order.setUser(user);
        order.setTotalAmount(total);
        order.setShippingAddress(form.getShippingAddress().trim());
        order.setRecipientName(form.getRecipientName().trim());
        order.setRecipientPhone(form.getRecipientPhone().trim());
        order.setNote(form.getNote() == null || form.getNote().isBlank() ? null : form.getNote().trim());
        order.setStatus(OrderStatus.PENDING);
        order = donHangRepository.saveAndFlush(order);

        ThanhToan payment = new ThanhToan();
        payment.setOrder(order);
        payment.setAmount(total);
        payment.setPhuongThuc(paymentMethod);
        payment.setPaymentType(PaymentType.FULL);
        payment.setStatus(PaymentStatus.PENDING);
        thanhToanRepository.save(payment);

        for (CartItem item : cartItems) {
            SanPham product = lockedProducts.get(item.getProduct().getId());
            int quantity = item.getQuantity();
            BigDecimal unitPrice = product.getGia();
            ChiTietDonHang line = new ChiTietDonHang();
            line.setOrder(order);
            line.setProduct(product);
            line.setQuantity(quantity);
            line.setUnitPrice(unitPrice);
            line.setSubtotal(unitPrice.multiply(BigDecimal.valueOf(quantity)));
            chiTietDonHangRepository.save(line);
            product.setSoLuongKho(product.getSoLuongKho() - quantity);
        }
        cartItemRepository.deleteByUser_Id(user.getId());
        return order.getId();
    }

    @Transactional
    public Long retryVnpayPayment(String email, Long orderId) {
        User user = userRepository.findByEmailForUpdate(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản khách hàng."));
        DonHang order = donHangRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng."));
        if (!order.getUser().getId().equals(user.getId()))
            throw new IllegalArgumentException("Không tìm thấy đơn hàng.");
        if (order.getStatus() != OrderStatus.PENDING)
            throw new IllegalStateException("Chỉ có thể thanh toán lại đơn hàng đang chờ xác nhận.");

        if (thanhToanRepository.existsByOrder_IdAndStatus(orderId, PaymentStatus.SUCCESS))
            throw new IllegalStateException("Đơn hàng này đã được thanh toán.");

        ThanhToan previous = thanhToanRepository.findFirstByOrder_IdOrderByCreatedAtDescIdDesc(orderId)
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy giao dịch cần thanh toán lại."));
        if (!"VNPAY".equals(previous.getPhuongThuc().getMaPhuongThuc())
                || (previous.getStatus() != PaymentStatus.PENDING && previous.getStatus() != PaymentStatus.FAILED))
            throw new IllegalStateException("Đơn hàng không có giao dịch VNPay chờ thanh toán.");

        if (previous.getStatus() == PaymentStatus.PENDING) {
            previous.setStatus(PaymentStatus.FAILED);
        }

        ThanhToan retry = new ThanhToan();
        retry.setOrder(order);
        retry.setAmount(order.getTotalAmount());
        retry.setPhuongThuc(previous.getPhuongThuc());
        retry.setPaymentType(PaymentType.FULL);
        retry.setStatus(PaymentStatus.PENDING);
        return thanhToanRepository.saveAndFlush(retry).getId();
    }
}
