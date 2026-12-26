
package com.electromart.service.AI;

import com.electromart.entity.SanPham;
import com.electromart.repository.SanPhamRepository;
import com.electromart.service.AI.EmbeddingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RagIndexService {

    private final SanPhamRepository sanPhamRepository;
    private final EmbeddingService embeddingService;
    private final RagStorageService ragStorageService;
    private final ProductSpecsCatalog productSpecsCatalog;

    // do dai cua chunk
    private static final int CHUNK_SIZE = 800;

    // so ky tu lap lai
    private static final int CHUNK_OVERLAP = 100;

    public int indexProducts() {

        List<SanPham> products = sanPhamRepository.findAll();

        List<RagDocument> documents = new ArrayList<>();
        List<RagEmbedding> embeddings = new ArrayList<>();

        for (SanPham product : products) {

            // kiem tra sp co dang active ko
            if (!Boolean.TRUE.equals(product.getIsActive())) {
                continue;
            }

            String content = buildProductContent(product);

            List<String> chunks = splitIntoChunks(content);

            for (int i = 0; i < chunks.size(); i++) {

                String chunk = chunks.get(i);

                String documentId =
                        "product-" + product.getId() + "-chunk-" + i;

                RagDocument document = new RagDocument(
                        documentId,
                        "san_pham",
                        product.getTenSanPham(),
                        chunk
                );

                List<Double> vector =
                        embeddingService.createEmbedding(chunk);

                RagEmbedding embedding = new RagEmbedding(
                        documentId,
                        vector
                );

                documents.add(document);
                embeddings.add(embedding);
            }
        }

        // Luu van ban va vector
        ragStorageService.saveIndex(documents, embeddings);

        return documents.size();
    }

    private String buildProductContent(SanPham product) {

        StringBuilder content = new StringBuilder();

        content.append("Loại dữ liệu: Sản phẩm điện tử");

        content.append(". Tên sản phẩm: ")
                .append(product.getTenSanPham());

        if (product.getThuongHieu() != null
                && !product.getThuongHieu().isBlank()) {

            content.append(". Thương hiệu: ")
                    .append(product.getThuongHieu());
        }

        if (product.getDanhMuc() != null) {

            content.append(". Danh mục: ")
                    .append(product.getDanhMuc().getTenDanhMuc());

            if (product.getDanhMuc().getMoTa() != null
                    && !product.getDanhMuc().getMoTa().isBlank()) {

                content.append(". Mô tả danh mục: ")
                        .append(product.getDanhMuc().getMoTa());
            }
        }

        if (product.getMoTa() != null
                && !product.getMoTa().isBlank()) {

            content.append(". Mô tả sản phẩm: ")
                    .append(product.getMoTa());
        }

        String verifiedSpecs = productSpecsCatalog.factsFor(product);
        if (!verifiedSpecs.isBlank()) {
            content.append(". Thông số cấu hình đã đối chiếu: ").append(verifiedSpecs);
        }

        return content.toString();
    }
    // Chia chunk
    private List<String> splitIntoChunks(String content) {

        List<String> chunks = new ArrayList<>();

        if (content == null || content.isBlank()) {
            return chunks;
        }

        int start = 0;

        while (start < content.length()) {

            int end = Math.min(
                    start + CHUNK_SIZE,
                    content.length()
            );

            // Ket thuc doan neu co dau cach
            if (end < content.length()) {

                int lastSpace = content.lastIndexOf(' ', end);

                if (lastSpace > start) {
                    end = lastSpace;
                }
            }

            String chunk = content.substring(start, end).trim();

            if (!chunk.isBlank()) {
                chunks.add(chunk);
            }

            if (end >= content.length()) {
                break;
            }

            start = end - CHUNK_OVERLAP;

            if (start < 0) {
                start = 0;
            }
        }

        return chunks;
    }
}
