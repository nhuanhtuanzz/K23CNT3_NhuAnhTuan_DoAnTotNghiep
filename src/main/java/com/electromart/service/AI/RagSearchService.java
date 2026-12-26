
package com.electromart.service.AI;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RagSearchService {

    private static final Logger log =
            LoggerFactory.getLogger(RagSearchService.class);

    private static final double SIMILARITY_THRESHOLD = 0.50;
    private static final double LEXICAL_MATCH_THRESHOLD = 0.55;

    private record SearchResult(
            RagDocument document,
            double semanticScore,
            double lexicalScore,
            double combinedScore
    ) {}

    private static final Set<String> STOP_WORDS = Set.of(
            "va", "la", "cua", "toi", "minh", "ban", "co",
            "cho", "voi", "nhu", "nao", "gi", "the", "nay",
            "do", "mot", "cac", "nhung", "hon", "hay", "thi",
            "khong", "muon", "can", "dang", "duoc", "tren",
            "tu", "ve", "giua", "sao", "giup"
    );

    private final EmbeddingService embeddingService;
    private final RagStorageService ragStorageService;

    public List<RagDocument> search(String question, int topK) {

        if (question == null || question.isBlank() || topK <= 0) {
            log.debug("Câu hỏi rỗng");
            return List.of();
        }


        List<Double> questionVector =
                embeddingService.createEmbedding(question);

        if (questionVector == null || questionVector.isEmpty()) {
            log.warn("Không tạo được vector cho câu hỏi.");
            return List.of();
        }

        List<RagDocument> documents =
                ragStorageService.loadDocuments();

        List<RagEmbedding> embeddings =
                ragStorageService.loadEmbeddings();

        if (documents == null || documents.isEmpty()
                || embeddings == null || embeddings.isEmpty()) {

            log.warn("Dữ liệu RAG chưa có documents hoặc embeddings.");
            return List.of();
        }

        Map<String, RagDocument> documentMap =
                documents.stream()
                        .filter(document -> document != null
                                && document.id() != null)
                        .collect(Collectors.toMap(
                                RagDocument::id,
                                document -> document,
                                (oldValue, newValue) -> newValue
                        ));

        Set<String> queryTokens = tokens(question);

        List<SearchResult> results =
                embeddings.stream()
                        .filter(embedding -> embedding != null
                                && embedding.id() != null
                                && documentMap.containsKey(embedding.id()))
                        .map(embedding -> {

                            RagDocument document =
                                    documentMap.get(embedding.id());

                            double semanticScore = cosineSimilarity(
                                    questionVector,
                                    embedding.vector()
                            );

                            double lexicalScore = lexicalSimilarity(
                                    queryTokens,
                                    document
                            );

                            double combinedScore =
                                    semanticScore * 0.70
                                            + lexicalScore * 0.30;

                            return new SearchResult(
                                    document,
                                    semanticScore,
                                    lexicalScore,
                                    combinedScore
                            );
                        })
                        .sorted((left, right) ->
                                Double.compare(
                                        right.combinedScore(),
                                        left.combinedScore()
                                ))
                        .toList();

        log.debug("========== RAG SEARCH ==========");
        log.debug("Câu hỏi: {}", question);
        log.debug("Từ khóa: {}", queryTokens);
        log.debug("Tổng documents: {}", documents.size());
        log.debug("Tổng embeddings: {}", embeddings.size());

        results.stream()
                .limit(10)
                .forEach(result -> log.debug(
                        "Document: {} | Semantic: {} | Lexical: {} | Combined: {}",
                        result.document().title(),
                        String.format("%.4f", result.semanticScore()),
                        String.format("%.4f", result.lexicalScore()),
                        String.format("%.4f", result.combinedScore())
                ));

        List<RagDocument> relevantDocuments =
                results.stream()
                        .filter(result ->
                                result.combinedScore() >= SIMILARITY_THRESHOLD
                                        || result.lexicalScore() >= LEXICAL_MATCH_THRESHOLD
                        )
                        .limit(topK)
                        .map(SearchResult::document)
                        .toList();

        log.debug("Số documents được chọn: {}",
                relevantDocuments.size());

        log.debug("========== END RAG SEARCH ==========");

        return relevantDocuments;
    }

    private double lexicalSimilarity(
            Set<String> queryTokens,
            RagDocument document
    ) {

        if (queryTokens == null || queryTokens.isEmpty()) {
            return 0.0;
        }

        Set<String> contentTokens = tokens(document.content());
        Set<String> titleTokens = tokens(document.title());

        long contentMatches = queryTokens.stream()
                .filter(contentTokens::contains)
                .count();

        long titleMatches = queryTokens.stream()
                .filter(titleTokens::contains)
                .count();

        double contentCoverage =
                (double) contentMatches / queryTokens.size();

        double titleCoverage =
                (double) titleMatches / queryTokens.size();

        // Nội dung chiếm 60%, tiêu đề chiếm 40%
        double score =
                contentCoverage * 0.60
                        + titleCoverage * 0.40;

        return Math.min(1.0, score);
    }

    private Set<String> tokens(String text) {

        if (text == null || text.isBlank()) {
            return Set.of();
        }

        String normalized = Normalizer.normalize(
                        text.toLowerCase(Locale.ROOT),
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd');

        Set<String> tokens = new HashSet<>();

        for (String token : normalized.split("[^a-z0-9]+")) {

            if (token.length() >= 2
                    && !STOP_WORDS.contains(token)) {

                tokens.add(token);
            }
        }

        return tokens;
    }

    private double cosineSimilarity(
            List<Double> vectorA,
            List<Double> vectorB
    ) {

        if (vectorA == null || vectorB == null
                || vectorA.isEmpty()
                || vectorA.size() != vectorB.size()) {

            return 0.0;
        }

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < vectorA.size(); i++) {

            Double valueA = vectorA.get(i);
            Double valueB = vectorB.get(i);

            if (valueA == null || valueB == null
                    || !Double.isFinite(valueA)
                    || !Double.isFinite(valueB)) {

                return 0.0;
            }

            double a = valueA;
            double b = valueB;

            dotProduct += a * b;
            normA += a * a;
            normB += b * b;
        }

        if (normA == 0 || normB == 0) {
            return 0.0;
        }

        return dotProduct /
                (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
