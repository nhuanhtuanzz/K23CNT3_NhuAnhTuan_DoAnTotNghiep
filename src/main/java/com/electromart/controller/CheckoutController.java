package com.electromart.controller;

import com.electromart.dto.CartSummary;
import com.electromart.dto.CheckoutForm;
import com.electromart.entity.User;
import com.electromart.repository.DanhMucRepository;
import com.electromart.repository.UserRepository;
import com.electromart.service.CartService;
import com.electromart.service.CheckoutService;
import com.electromart.service.VnpayService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class CheckoutController {
    private final DanhMucRepository danhMucRepository;
    private final UserRepository userRepository;
    private final CartService cartService;
    private final CheckoutService checkoutService;
    private final VnpayService vnpayService;

    @GetMapping("/checkout")
    public String checkout(Authentication authentication, Model model, RedirectAttributes redirectAttributes) {
        CartSummary cart = cartService.getSummary(authentication.getName());
        if (cart.lines().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Giỏ hàng đang trống.");
            return "redirect:/customer/cart";
        }
        if (cart.lines().stream().anyMatch(line -> !line.available())) {
            redirectAttributes.addFlashAttribute("error", "Có sản phẩm không đủ hàng hoặc đã ngừng kinh doanh. Vui lòng cập nhật giỏ hàng.");
            return "redirect:/customer/cart";
        }
        model.addAttribute("categories", danhMucRepository.findAll(Sort.by("tenDanhMuc")));
        model.addAttribute("cart", cart);
        if (!model.containsAttribute("checkoutForm")) {
            User user = userRepository.findByEmail(authentication.getName()).orElseThrow();
            CheckoutForm form = new CheckoutForm();
            form.setRecipientName(user.getFullName());
            form.setRecipientPhone(user.getPhone());
            form.setShippingAddress(user.getAddress());
            model.addAttribute("checkoutForm", form);
        }
        return "storefront/checkout";
    }

    @PostMapping("/checkout")
    public String placeOrder(@Valid @ModelAttribute("checkoutForm") CheckoutForm form,
                             BindingResult bindingResult,
                             Authentication authentication,
                             jakarta.servlet.http.HttpServletRequest request,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        CartSummary cart = cartService.getSummary(authentication.getName());
        if (cart.lines().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Giỏ hàng đang trống.");
            return "redirect:/customer/cart";
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", danhMucRepository.findAll(Sort.by("tenDanhMuc")));
            model.addAttribute("cart", cart);
            return "storefront/checkout";
        }
        if ("VNPAY".equals(form.getPaymentMethod()) && !vnpayService.isConfigured()) {
            model.addAttribute("categories", danhMucRepository.findAll(Sort.by("tenDanhMuc")));
            model.addAttribute("cart", cart);
            model.addAttribute("checkoutError", "VNPay chưa được cấu hình. Hãy thiết lập mã Merchant, HashSecret và URL callback trước.");
            return "storefront/checkout";
        }
        try {
            Long orderId = checkoutService.placeOrder(authentication.getName(), form);
            if ("VNPAY".equals(form.getPaymentMethod())) {
                try {
                    String paymentUrl = vnpayService.createPaymentUrlForOrder(orderId, authentication.getName(), clientIp(request));
                    return "redirect:" + paymentUrl;
                } catch (IllegalArgumentException | IllegalStateException e) {
                    redirectAttributes.addFlashAttribute("error", "Đơn hàng đã được tạo nhưng chưa mở được cổng VNPay. Bạn có thể mở đơn hàng để thử lại.");
                    return "redirect:/customer/orders/" + orderId;
                }
            }
            redirectAttributes.addFlashAttribute("success", "Đặt hàng thành công. Mã đơn hàng: #" + orderId);
            return "redirect:/customer/orders/" + orderId;
        } catch (IllegalArgumentException | IllegalStateException e) {
            CartSummary latestCart = cartService.getSummary(authentication.getName());
            if (latestCart.lines().isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Giỏ hàng đã được xử lý hoặc hiện không còn sản phẩm.");
                return "redirect:/customer/cart";
            }
            model.addAttribute("categories", danhMucRepository.findAll(Sort.by("tenDanhMuc")));
            model.addAttribute("cart", latestCart);
            model.addAttribute("checkoutError", e.getMessage());
            return "storefront/checkout";
        }
    }

    private String clientIp(jakarta.servlet.http.HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) return forwarded.split(",")[0].trim();
        return request.getRemoteAddr();
    }
}
