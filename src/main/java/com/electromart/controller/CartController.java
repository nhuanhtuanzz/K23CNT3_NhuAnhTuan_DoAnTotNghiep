package com.electromart.controller;

import com.electromart.dto.OrderView;
import com.electromart.repository.DanhMucRepository;
import com.electromart.service.CartService;
import com.electromart.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/customer/cart")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class CartController {

    private final CartService cartService;
    private final DanhMucRepository danhMucRepository;
    private final OrderService orderService;

    @GetMapping
    public String cart(Authentication authentication, Model model) {
        model.addAttribute("categories", danhMucRepository.findAll(Sort.by("tenDanhMuc")));
        model.addAttribute("cart", cartService.getSummary(authentication.getName()));
        long unpaidVnpayCount = orderService.customerOrders(authentication.getName()).stream()
                .filter(OrderView::canRetryVnpayPayment)
                .count();
        model.addAttribute("unpaidVnpayCount", unpaidVnpayCount);
        return "storefront/cart";
    }

    @PostMapping("/add/{productId}")
    public String add(@PathVariable Long productId,
                      @RequestParam(defaultValue = "1") int quantity,
                      Authentication authentication,
                      RedirectAttributes redirectAttributes) {
        try {
            cartService.add(authentication.getName(), productId, quantity);
            redirectAttributes.addFlashAttribute("success", "Đã thêm sản phẩm vào giỏ hàng.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/customer/cart";
    }

    @PostMapping("/items/{id}/update")
    public String update(@PathVariable Long id,
                        @RequestParam int quantity,
                        Authentication authentication,
                        RedirectAttributes redirectAttributes) {
        try {
            cartService.update(authentication.getName(), id, quantity);
            redirectAttributes.addFlashAttribute("success", "Đã cập nhật số lượng sản phẩm.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/customer/cart";
    }

    @PostMapping("/items/{id}/remove")
    public String remove(@PathVariable Long id,
                         Authentication authentication,
                         RedirectAttributes redirectAttributes) {
        try {
            cartService.remove(authentication.getName(), id);
            redirectAttributes.addFlashAttribute("success", "Đã xóa sản phẩm khỏi giỏ hàng.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/customer/cart";
    }

    @PostMapping("/clear")
    public String clear(Authentication authentication, RedirectAttributes redirectAttributes) {
        cartService.clear(authentication.getName());
        redirectAttributes.addFlashAttribute("success", "Đã làm trống giỏ hàng.");
        return "redirect:/customer/cart";
    }
}
