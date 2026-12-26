package com.electromart.controller.admin;

import com.electromart.entity.SanPham;
import com.electromart.entity.DanhMuc;
import com.electromart.repository.DanhMucRepository;
import com.electromart.service.admin.ProductAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.ArrayList;

@Controller
@RequestMapping("/admin/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminProductController {

    private final ProductAdminService productAdminService;
    private final DanhMucRepository danhMucRepository;

    @ModelAttribute("allCategories")
    public List<DanhMuc> populateCategories() {
        return danhMucRepository.findAll();
    }

    @GetMapping
    public String list(Pageable pageable, Model model) {
        var productPage = productAdminService.findAll(pageable);
        List<Integer> visiblePages = new ArrayList<>();
        int firstVisiblePage = Math.max(0, productPage.getNumber() - 2);
        int lastVisiblePage = Math.min(productPage.getTotalPages() - 1, productPage.getNumber() + 2);
        for (int pageNumber = firstVisiblePage; pageNumber <= lastVisiblePage; pageNumber++) {
            visiblePages.add(pageNumber);
        }
        model.addAttribute("page", productPage);
        model.addAttribute("visiblePages", visiblePages);
        return "admin/products";
    }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("product", productAdminService.findById(id));
        return "admin/product-form";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("product", new SanPham());
        return "admin/product-form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("product") SanPham product,
                       BindingResult result) {
        if (result.hasErrors()) {
            return "admin/product-form";
        }
        productAdminService.save(product);
        return "redirect:/admin/products";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        productAdminService.delete(id);
        return "redirect:/admin/products";
    }
}
