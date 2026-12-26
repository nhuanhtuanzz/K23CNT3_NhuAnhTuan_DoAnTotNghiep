package com.electromart.controller;

import com.electromart.dto.CategoryNavItem;
import com.electromart.entity.DanhMuc;
import com.electromart.repository.DanhMucRepository;
import com.electromart.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice(assignableTypes = {
        AuthController.class,
        ProductController.class,
        CartController.class,
        CheckoutController.class,
        ChatbotPageController.class,
        CustomerOrderController.class
})
@RequiredArgsConstructor
public class StorefrontNavigationAdvice {
    private final DanhMucRepository danhMucRepository;
    private final SanPhamRepository sanPhamRepository;

    @ModelAttribute
    public void addCategoryNavigation(Model model) {
        List<CategoryNavItem> categories = danhMucRepository.findAll(Sort.by("tenDanhMuc")).stream()
                .map(this::toNavigationItem)
                .toList();
        model.addAttribute("storeNavigationCategories", categories);
    }

    private CategoryNavItem toNavigationItem(DanhMuc category) {
        return new CategoryNavItem(category.getId(), category.getTenDanhMuc(),
                sanPhamRepository.findDistinctActiveBrandsByCategoryId(category.getId()));
    }
}
