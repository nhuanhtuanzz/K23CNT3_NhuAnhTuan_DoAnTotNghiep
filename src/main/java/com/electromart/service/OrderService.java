package com.electromart.service;

import com.electromart.dto.OrderItemView;
import com.electromart.dto.OrderView;
import com.electromart.entity.*;
import com.electromart.repository.ChiTietDonHangRepository;
import com.electromart.repository.DonHangRepository;
import com.electromart.repository.SanPhamRepository;
import com.electromart.repository.ThanhToanRepository;
import com.electromart.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OrderService {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final DonHangRepository donHangRepository;
    private final ChiTietDonHangRepository chiTietDonHangRepository;
    private final UserRepository userRepository;
    private final SanPhamRepository sanPhamRepository;
    private final ThanhToanRepository thanhToanRepository;

    @Transactional(readOnly = true)
    public List<OrderView> customerOrders(String email) {
        User user = findUser(email);
        return donHangRepository.findByUser_IdOrderByOrderDateDesc(user.getId()).stream()
                .map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public OrderView customerOrder(String email, Long orderId) {
        User user = findUser(email);
        DonHang order = donHangRepository.findByIdAndUser_Id(orderId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng."));
        return toView(order);
    }

    @Transactional(readOnly = true)
    public List<OrderView> adminOrders(OrderStatus status, String search) {
        List<DonHang> orders = status == null
                ? donHangRepository.findAllByOrderByOrderDateDesc()
                : donHangRepository.findByStatusOrderByOrderDateDesc(status);
        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) return orders.stream().map(this::toView).toList();

        Long orderId = null;
        try { orderId = Long.parseLong(query.replaceFirst("^#", "")); }
        catch (NumberFormatException ignored) { }
        Long exactId = orderId;
        return orders.stream()
                .filter(order -> matchesAdminSearch(order, query, exactId))
                .map(this::toView)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<OrderStatus, Long> adminOrderCounts() {
        Map<OrderStatus, Long> counts = new EnumMap<>(OrderStatus.class);
        for (OrderStatus status : OrderStatus.values()) counts.put(status, donHangRepository.countByStatus(status));
        return counts;
    }

    private boolean matchesAdminSearch(DonHang order, String query, Long exactId) {
        User customer = order.getUser();
        return (exactId != null && exactId.equals(order.getId()))
                || contains(order.getRecipientName(), query)
                || contains(order.getRecipientPhone(), query)
                || contains(customer.getFullName(), query)
                || contains(customer.getEmail(), query);
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    @Transactional(readOnly = true)
    public OrderView adminOrder(Long orderId) {
        return toView(donHangRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng.")));
    }

    @Transactional
    public void cancelCustomerOrder(String email, Long orderId) {
        User user = findUser(email);
        DonHang order = donHangRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng."));
        if (!order.getUser().getId().equals(user.getId()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng.");
        if (order.getStatus() != OrderStatus.PENDING)
            throw new IllegalArgumentException("Chỉ có thể hủy đơn đang chờ xác nhận.");
        cancelAndRestoreStock(order);
    }

    @Transactional
    public void updateAdminStatus(Long orderId, OrderStatus nextStatus) {
        DonHang order = donHangRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng."));
        OrderStatus current = order.getStatus();
        boolean allowed = switch (current) {
            case PENDING -> nextStatus == OrderStatus.CONFIRMED || nextStatus == OrderStatus.CANCELLED;
            case CONFIRMED -> nextStatus == OrderStatus.SHIPPING || nextStatus == OrderStatus.CANCELLED;
            case SHIPPING -> nextStatus == OrderStatus.COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
        if (!allowed) throw new IllegalArgumentException("Trạng thái mới không phù hợp với tiến trình đơn hàng.");
        if (nextStatus == OrderStatus.CONFIRMED) ensureOnlinePaymentWasSuccessful(order.getId());
        if (nextStatus == OrderStatus.CANCELLED) cancelAndRestoreStock(order);
        else {
            if (nextStatus == OrderStatus.COMPLETED) markPaymentCollected(order.getId());
            order.setStatus(nextStatus);
        }
    }

    private void cancelAndRestoreStock(DonHang order) {
        ThanhToan payment = thanhToanRepository.findFirstByOrder_IdOrderByCreatedAtDescIdDesc(order.getId()).orElse(null);
        boolean alreadyPaid = (payment != null && payment.getStatus() == PaymentStatus.SUCCESS)
                || thanhToanRepository.existsByOrder_IdAndStatus(order.getId(), PaymentStatus.SUCCESS);
        if (alreadyPaid)
            throw new IllegalArgumentException("Đơn đã thu tiền; cần xử lý hoàn tiền trước khi hủy.");
        List<ChiTietDonHang> lines = new ArrayList<>(chiTietDonHangRepository.findByOrder_IdOrderByIdAsc(order.getId()));
        lines.sort(java.util.Comparator.comparing(line -> line.getProduct().getId()));
        for (ChiTietDonHang line : lines) {
            SanPham product = sanPhamRepository.findByIdForUpdate(line.getProduct().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm để hoàn tồn kho."));
            int currentStock = product.getSoLuongKho() == null ? 0 : product.getSoLuongKho();
            product.setSoLuongKho(currentStock + line.getQuantity());
        }
        if (payment != null && payment.getStatus() == PaymentStatus.PENDING)
            payment.setStatus(PaymentStatus.FAILED);
        order.setStatus(OrderStatus.CANCELLED);
    }

    private void markPaymentCollected(Long orderId) {
        ThanhToan payment = thanhToanRepository.findFirstByOrder_IdOrderByCreatedAtDescIdDesc(orderId).orElse(null);
        if (payment == null || payment.getStatus() == PaymentStatus.SUCCESS) return;
        String paymentMethod = payment.getPhuongThuc() == null ? "" : payment.getPhuongThuc().getMaPhuongThuc();
        if (!"COD".equals(paymentMethod))
            throw new IllegalArgumentException("Chỉ ghi nhận thu tiền khi nhận hàng theo quy trình COD.");
        if (payment.getStatus() != PaymentStatus.PENDING)
            throw new IllegalArgumentException("Khoản thanh toán không ở trạng thái chờ thu.");
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPaidAt(LocalDateTime.now());
    }

    private void ensureOnlinePaymentWasSuccessful(Long orderId) {
        ThanhToan payment = thanhToanRepository.findFirstByOrder_IdOrderByCreatedAtDescIdDesc(orderId).orElse(null);
        boolean paid = (payment != null && payment.getStatus() == PaymentStatus.SUCCESS)
                || thanhToanRepository.existsByOrder_IdAndStatus(orderId, PaymentStatus.SUCCESS);
        if (payment != null && payment.getPhuongThuc() != null
                && "VNPAY".equals(payment.getPhuongThuc().getMaPhuongThuc()) && !paid)
            throw new IllegalArgumentException("Đơn thanh toán VNPay chỉ được xác nhận sau khi cổng thanh toán báo thành công.");
    }

    private OrderView toView(DonHang order) {
        List<OrderItemView> items = chiTietDonHangRepository.findByOrder_IdOrderByIdAsc(order.getId()).stream()
                .map(line -> new OrderItemView(line.getProduct().getId(), line.getProduct().getTenSanPham(),
                        line.getProduct().getImageUrl(), line.getQuantity(), line.getUnitPrice(), line.getSubtotal()))
                .toList();
        User user = order.getUser();
        ThanhToan payment = thanhToanRepository.findFirstByOrder_IdOrderByCreatedAtDescIdDesc(order.getId()).orElse(null);
        boolean paymentWasSuccessful = (payment != null && payment.getStatus() == PaymentStatus.SUCCESS)
                || thanhToanRepository.existsByOrder_IdAndStatus(order.getId(), PaymentStatus.SUCCESS);
        boolean isVnpay = payment != null && payment.getPhuongThuc() != null
                && "VNPAY".equals(payment.getPhuongThuc().getMaPhuongThuc());
        boolean canRetryVnpayPayment = order.getStatus() == OrderStatus.PENDING
                && isVnpay
                && !paymentWasSuccessful
                && (payment.getStatus() == PaymentStatus.PENDING || payment.getStatus() == PaymentStatus.FAILED);
        return new OrderView(order.getId(), order.getOrderDate().format(DATE_FORMAT), order.getTotalAmount(),
                order.getStatus().name(), statusLabel(order.getStatus()), order.getRecipientName(),
                order.getRecipientPhone(), order.getShippingAddress(), order.getNote(),
                user.getFullName(), user.getEmail(), items,
                payment == null ? "Chưa ghi nhận" : payment.getPhuongThuc().getTenPhuongThuc(),
                payment == null ? "Chưa ghi nhận" : paymentStatusLabel(payment.getStatus(), isVnpay, paymentWasSuccessful),
                canRetryVnpayPayment,
                paymentWasSuccessful);
    }

    private String statusLabel(OrderStatus status) {
        return switch (status) {
            case PENDING -> "Chờ xác nhận";
            case CONFIRMED -> "Đã xác nhận";
            case SHIPPING -> "Đang giao";
            case COMPLETED -> "Hoàn thành";
            case CANCELLED -> "Đã hủy";
        };
    }

    private String paymentStatusLabel(PaymentStatus status, boolean isVnpay, boolean paymentWasSuccessful) {
        if (paymentWasSuccessful) {
            return isVnpay ? "Đã thanh toán qua VNPay" : "Đã thu tiền";
        }
        return switch (status) {
            case PENDING -> isVnpay ? "Chưa thanh toán (VNPay)" : "Chờ thu khi giao hàng";
            case SUCCESS -> isVnpay ? "Đã thanh toán qua VNPay" : "Đã thu tiền";
            case FAILED -> isVnpay ? "Thanh toán VNPay chưa thành công" : "Chưa thu được tiền";
            case REFUNDED -> "Đã hoàn tiền";
        };
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản khách hàng."));
    }
}
