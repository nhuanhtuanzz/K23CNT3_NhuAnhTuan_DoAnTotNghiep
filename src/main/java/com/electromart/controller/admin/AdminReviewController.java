package com.electromart.controller.admin;

import com.electromart.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/reviews")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminReviewController {

    private final ReviewService reviewService;

    @GetMapping
    public String list(@RequestParam(required = false) Integer rating,
                       @RequestParam(defaultValue = "false") boolean lowRating,
                       @RequestParam(required = false) String visibility,
                       @RequestParam(required = false) String q,
                       Model model) {
        Integer safeRating = (!lowRating && rating != null && rating >= 1 && rating <= 5) ? rating : null;
        String safeVisibility = visibility == null ? "" : visibility.trim();
        String safeQuery = q == null ? "" : q.trim();

        model.addAttribute("stats", reviewService.getAdminReviewStats());
        model.addAttribute("reviews", reviewService.getAdminReviews(safeRating, lowRating, safeVisibility, safeQuery));
        model.addAttribute("selectedRating", safeRating);
        model.addAttribute("lowRating", lowRating);
        model.addAttribute("selectedVisibility", safeVisibility);
        model.addAttribute("searchQuery", safeQuery);
        return "admin/reviews";
    }

    @PostMapping("/{id}/toggle-visibility")
    public String toggleVisibility(@PathVariable Long id,
                                   @RequestParam(required = false) Integer rating,
                                   @RequestParam(required = false) String visibility,
                                   @RequestParam(required = false) String q,
                                   RedirectAttributes redirectAttributes) {
        boolean visible = reviewService.toggleVisibility(id);
        redirectAttributes.addFlashAttribute("success",
                visible ? "Đã hiển thị lại đánh giá trên trang sản phẩm." : "Đã ẩn đánh giá khỏi trang sản phẩm.");
        addFilterParams(redirectAttributes, rating, visibility, q);
        return "redirect:/admin/reviews";
    }

    @PostMapping("/{id}/reply")
    public String reply(@PathVariable Long id,
                        @RequestParam(required = false) String reply,
                        @RequestParam(required = false) Integer rating,
                        @RequestParam(required = false) String visibility,
                        @RequestParam(required = false) String q,
                        RedirectAttributes redirectAttributes) {
        try {
            reviewService.replyToReview(id, reply);
            redirectAttributes.addFlashAttribute("success", "Đã cập nhật phản hồi của cửa hàng.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        addFilterParams(redirectAttributes, rating, visibility, q);
        return "redirect:/admin/reviews";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id,
                         @RequestParam(required = false) Integer rating,
                         @RequestParam(required = false) String visibility,
                         @RequestParam(required = false) String q,
                         RedirectAttributes redirectAttributes) {
        reviewService.deleteReviewByAdmin(id);
        redirectAttributes.addFlashAttribute("success", "Đã xóa đánh giá.");
        addFilterParams(redirectAttributes, rating, visibility, q);
        return "redirect:/admin/reviews";
    }

    private void addFilterParams(RedirectAttributes redirectAttributes,
                                 Integer rating,
                                 String visibility,
                                 String q) {
        if (rating != null && rating >= 1 && rating <= 5) {
            redirectAttributes.addAttribute("rating", rating);
        }
        if (visibility != null && !visibility.isBlank()) {
            redirectAttributes.addAttribute("visibility", visibility.trim());
        }
        if (q != null && !q.isBlank()) {
            redirectAttributes.addAttribute("q", q.trim());
        }
    }
}
