package com.electromart.controller;

import com.electromart.repository.DanhMucRepository;
import com.electromart.service.OrderService;
import com.electromart.service.CheckoutService;
import com.electromart.service.VnpayService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerOrderController {
    private final OrderService orderService;
    private final DanhMucRepository danhMucRepository;
    private final CheckoutService checkoutService;
    private final VnpayService vnpayService;

    @GetMapping("/customer/orders")
    public String orders(Authentication authentication, Model model) {
        model.addAttribute("categories", danhMucRepository.findAll(Sort.by("tenDanhMuc")));
        model.addAttribute("orders", orderService.customerOrders(authentication.getName()));
        return "customer/orders";
    }

    @GetMapping("/customer/orders/{id}")
    public String order(@PathVariable Long id, Authentication authentication, Model model) {
        model.addAttribute("categories", danhMucRepository.findAll(Sort.by("tenDanhMuc")));
        model.addAttribute("order", orderService.customerOrder(authentication.getName(), id));
        return "customer/order-detail";
    }

    @PostMapping("/customer/orders/{id}/cancel")
    public String cancel(@PathVariable Long id, Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            orderService.cancelCustomerOrder(authentication.getName(), id);
            redirectAttributes.addFlashAttribute("success", "Đơn hàng đã được hủy và hàng đã được hoàn lại kho.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/customer/orders/" + id;
    }

    @PostMapping("/customer/orders/{id}/retry-payment")
    public String retryPayment(@PathVariable Long id, Authentication authentication,
                               jakarta.servlet.http.HttpServletRequest request,
                               RedirectAttributes redirectAttributes) {
        try {
            if (!vnpayService.isConfigured())
                throw new IllegalStateException("VNPay chưa được cấu hình. Vui lòng thử lại sau.");
            Long paymentId = checkoutService.retryVnpayPayment(authentication.getName(), id);
            String ip = request.getHeader("X-Forwarded-For");
            if (ip != null && !ip.isBlank()) ip = ip.split(",")[0].trim();
            else ip = request.getRemoteAddr();
            return "redirect:" + vnpayService.createPaymentUrlForPayment(paymentId, authentication.getName(), ip);
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/customer/orders/" + id;
        }
    }
}
