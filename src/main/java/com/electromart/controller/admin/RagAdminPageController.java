package com.electromart.controller.admin;

import com.electromart.service.AI.RagIndexService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class RagAdminPageController {

    private final RagIndexService ragIndexService;

    @GetMapping("/admin/ai/rag")
    public String ragPage() {
        return "admin/rag";
    }

    @PostMapping("/admin/ai/rag/reindex")
    public String reindex(RedirectAttributes redirectAttributes) {

        try {
            int totalDocuments = ragIndexService.indexProducts();

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Đã cập nhật kho tri thức thành công. Tổng số documents: "
                            + totalDocuments
            );

        } catch (Exception e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Cập nhật kho tri thức thất bại: " + e.getMessage()
            );
        }

        return "redirect:/admin/ai/rag";
    }
}