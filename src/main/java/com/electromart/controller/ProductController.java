package com.electromart.controller;

import com.electromart.entity.SanPham;
import com.electromart.repository.DanhMucRepository;
import com.electromart.repository.SanPhamRepository;
import com.electromart.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class ProductController {

    private static final int PAGE_SIZE = 12;

    private final SanPhamRepository sanPhamRepository;
    private final DanhMucRepository danhMucRepository;
    private final ReviewService reviewService;

    @GetMapping("/products")
    public String listProducts(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "false") boolean inStock,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        String keyword = clean(q);
        String selectedBrand = clean(brand);
        if (minPrice != null && minPrice.signum() < 0) minPrice = null;
        if (maxPrice != null && maxPrice.signum() < 0) maxPrice = null;

        String safeSort = switch (sort) {
            case "price-asc", "price-desc", "name" -> sort;
            default -> "newest";
        };
        Sort sorting = switch (safeSort) {
            case "price-asc" -> Sort.by(Sort.Direction.ASC, "gia");
            case "price-desc" -> Sort.by(Sort.Direction.DESC, "gia");
            case "name" -> Sort.by(Sort.Direction.ASC, "tenSanPham");
            default -> Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"));
        };

        int safePage = Math.max(page, 0);
        Pageable pageable = PageRequest.of(safePage, PAGE_SIZE, sorting);
        var products = sanPhamRepository.findCatalog(
                keyword, categoryId, selectedBrand, minPrice, maxPrice, inStock, pageable);

        var productIds = products.getContent().stream().map(SanPham::getId).toList();
        model.addAttribute("products", products);
        model.addAttribute("ratingMap", reviewService.getProductRatingMap(productIds));
        model.addAttribute("categories", danhMucRepository.findAll(Sort.by("tenDanhMuc")));
        model.addAttribute("brands", sanPhamRepository.findDistinctActiveBrands());
        model.addAttribute("q", keyword == null ? "" : keyword);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("brand", selectedBrand == null ? "" : selectedBrand);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("inStock", inStock);
        model.addAttribute("sort", safeSort);
        model.addAttribute("invalidPriceRange", minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0);
        return "storefront/products";
    }

    @GetMapping("/products/{id}")
    public String productDetails(@PathVariable Long id, Authentication authentication, Model model) {
        SanPham product = sanPhamRepository.findByIdAndIsActiveTrue(id)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));

        Long categoryId = product.getDanhMuc() == null ? null : product.getDanhMuc().getId();
        List<SanPham> relatedProducts = sanPhamRepository.findRelatedProducts(
                product.getId(), categoryId, PageRequest.of(0, 4));
        model.addAttribute("product", product);
        model.addAttribute("categories", danhMucRepository.findAll(Sort.by("tenDanhMuc")));
        model.addAttribute("relatedProducts", relatedProducts);
        model.addAttribute("relatedRatingMap", reviewService.getProductRatingMap(
                relatedProducts.stream().map(SanPham::getId).toList()));
        model.addAttribute("ratingSummary", reviewService.getProductRatingSummary(product.getId()));
        model.addAttribute("reviews", reviewService.getVisibleProductReviews(product.getId()));

        boolean isCustomer = authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_CUSTOMER".equals(authority.getAuthority()));
        if (isCustomer) {
            model.addAttribute("customerReview",
                    reviewService.getCustomerReviewForProduct(authentication.getName(), product.getId()).orElse(null));
            model.addAttribute("hasVerifiedPurchase",
                    reviewService.hasVerifiedPurchase(authentication.getName(), product.getId()));
        } else {
            model.addAttribute("customerReview", null);
            model.addAttribute("hasVerifiedPurchase", false);
        }
        return "storefront/product-detail";
    }

    private String clean(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }
}
