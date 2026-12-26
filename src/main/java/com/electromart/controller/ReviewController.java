package com.electromart.controller;

import com.electromart.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping("/products/{productId}/reviews")
    public String submitReview(@PathVariable Long productId,
                               @RequestParam(required = false) Integer rating,
                               @RequestParam(required = false) String comment,
                               Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        if (rating == null) {
            redirectAttributes.addFlashAttribute("reviewError", "Vui lòng chọn số sao đánh giá (từ 1 đến 5 sao).");
            return "redirect:/products/" + productId + "#reviews";
        }
        try {
            reviewService.submitReview(authentication.getName(), productId, rating, comment);
            redirectAttributes.addFlashAttribute("reviewSuccess", "Cảm ơn bạn! Đánh giá của bạn đã được lưu.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("reviewError", e.getMessage());
        }
        return "redirect:/products/" + productId + "#reviews";
    }

    @PostMapping("/products/{productId}/reviews/{reviewId}/delete")
    public String deleteReview(@PathVariable Long productId,
                               @PathVariable Long reviewId,
                               Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        try {
            reviewService.deleteCustomerReview(authentication.getName(), productId, reviewId);
            redirectAttributes.addFlashAttribute("reviewSuccess", "Đã xóa đánh giá của bạn.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("reviewError", e.getMessage());
        }
        return "redirect:/products/" + productId + "#reviews";
    }
}
