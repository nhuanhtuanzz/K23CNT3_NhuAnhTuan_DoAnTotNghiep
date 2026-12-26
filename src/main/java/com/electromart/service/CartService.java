package com.electromart.service;

import com.electromart.dto.CartLine;
import com.electromart.dto.CartSummary;
import com.electromart.entity.CartItem;
import com.electromart.entity.SanPham;
import com.electromart.entity.User;
import com.electromart.repository.CartItemRepository;
import com.electromart.repository.SanPhamRepository;
import com.electromart.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final SanPhamRepository sanPhamRepository;

    @Transactional(readOnly = true)
    public CartSummary getSummary(String email) {
        User user = findUser(email);
        List<CartLine> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        int itemCount = 0;

        for (CartItem item : cartItemRepository.findByUser_IdOrderByCreatedAtDesc(user.getId())) {
            SanPham product = item.getProduct();
            int quantity = item.getQuantity() == null ? 0 : item.getQuantity();
            int stock = product.getSoLuongKho() == null ? 0 : product.getSoLuongKho();
            boolean available = Boolean.TRUE.equals(product.getIsActive()) && stock >= quantity && quantity > 0;
            BigDecimal unitPrice = product.getGia() == null ? BigDecimal.ZERO : product.getGia();
            BigDecimal subtotal = available ? unitPrice.multiply(BigDecimal.valueOf(quantity)) : BigDecimal.ZERO;
            if (available) total = total.add(subtotal);
            itemCount += Math.max(quantity, 0);
            lines.add(new CartLine(item.getId(), product.getId(), product.getTenSanPham(), product.getThuongHieu(),
                    product.getImageUrl(), unitPrice, quantity, stock, subtotal, available));
        }

        return new CartSummary(lines, total, itemCount);
    }

    @Transactional
    public void add(String email, Long productId, int quantity) {
        User user = findUserForUpdate(email);
        SanPham product = sanPhamRepository.findByIdAndIsActiveTrue(productId)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không còn được kinh doanh."));
        int stock = product.getSoLuongKho() == null ? 0 : product.getSoLuongKho();
        if (stock < 1) throw new IllegalArgumentException("Sản phẩm hiện đã hết hàng.");
        if (quantity < 1) throw new IllegalArgumentException("Số lượng thêm vào phải lớn hơn 0.");

        CartItem item = cartItemRepository.findByUser_IdAndProduct_Id(user.getId(), productId)
                .orElseGet(() -> {
                    CartItem newItem = new CartItem();
                    newItem.setUser(user);
                    newItem.setProduct(product);
                    newItem.setQuantity(0);
                    return newItem;
                });
        int newQuantity = item.getQuantity() + quantity;
        if (newQuantity > stock) {
            throw new IllegalArgumentException("Kho hiện chỉ còn " + stock + " sản phẩm.");
        }
        item.setQuantity(newQuantity);
        cartItemRepository.save(item);
    }

    @Transactional
    public void update(String email, Long cartItemId, int quantity) {
        User user = findUserForUpdate(email);
        CartItem item = cartItemRepository.findByIdAndUser_Id(cartItemId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm trong giỏ hàng."));
        if (quantity < 1) throw new IllegalArgumentException("Số lượng phải ít nhất là 1.");

        SanPham product = sanPhamRepository.findByIdAndIsActiveTrue(item.getProduct().getId())
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm đã ngừng kinh doanh. Hãy xóa khỏi giỏ."));
        int stock = product.getSoLuongKho() == null ? 0 : product.getSoLuongKho();
        if (quantity > stock) throw new IllegalArgumentException("Kho hiện chỉ còn " + stock + " sản phẩm.");

        item.setQuantity(quantity);
        cartItemRepository.save(item);
    }

    @Transactional
    public void remove(String email, Long cartItemId) {
        User user = findUserForUpdate(email);
        CartItem item = cartItemRepository.findByIdAndUser_Id(cartItemId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm trong giỏ hàng."));
        cartItemRepository.delete(item);
    }

    @Transactional
    public void clear(String email) {
        User user = findUserForUpdate(email);
        cartItemRepository.deleteByUser_Id(user.getId());
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản khách hàng."));
    }

    private User findUserForUpdate(String email) {
        return userRepository.findByEmailForUpdate(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản khách hàng."));
    }
}
