package com.electromart.controller.admin;

import com.electromart.service.AI.RagIndexService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/rag")
@RequiredArgsConstructor
public class RagAdminController {

    private final RagIndexService ragIndexService;

    @PostMapping("/reindex")
    public Map<String, Object> reindex() {
        System.out.println("RAG REINDEX API WAS CALLED");
        int totalDocuments = ragIndexService.indexProducts();

        return Map.of(
                "message", "Đã cập nhật kho tri thức RAG.",
                "totalDocuments", totalDocuments
        );
    }
}
