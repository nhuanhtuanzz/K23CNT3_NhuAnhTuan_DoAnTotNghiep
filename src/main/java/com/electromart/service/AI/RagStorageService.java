package com.electromart.service.AI;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class RagStorageService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final Path dataDirectory = Path.of("rag-data");

    private final Path documentsFile =
            dataDirectory.resolve("documents.json");

    private final Path embeddingsFile =
            dataDirectory.resolve("embeddings.json");

    private volatile List<RagDocument> documentsCache = List.of();
    private volatile List<RagEmbedding> embeddingsCache = List.of();

    @PostConstruct
    public void initialize() {
        try {
            Files.createDirectories(dataDirectory);

            if (Files.notExists(documentsFile)) {
                Files.writeString(documentsFile, "[]");
            }

            if (Files.notExists(embeddingsFile)) {
                Files.writeString(embeddingsFile, "[]");
            }

            documentsCache = readDocumentsFromDisk();
            embeddingsCache = readEmbeddingsFromDisk();

        } catch (IOException e) {
            throw new RuntimeException(
                    "Không thể khởi tạo thư mục lưu trữ RAG.", e
            );
        }
    }

    public synchronized void saveDocuments(
            List<RagDocument> documents) {

        try {
            objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(documentsFile.toFile(), documents);
            documentsCache = List.copyOf(documents);
        } catch (Exception e) {
            throw new RuntimeException(
                    "Không thể lưu documents.json.", e
            );
        }
    }

    public synchronized void saveEmbeddings(
            List<RagEmbedding> embeddings) {

        try {
            objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(embeddingsFile.toFile(), embeddings);
            embeddingsCache = List.copyOf(embeddings);
        } catch (Exception e) {
            throw new RuntimeException(
                    "Không thể lưu embeddings.json.", e
            );
        }
    }

    public synchronized void saveIndex(
            List<RagDocument> documents,
            List<RagEmbedding> embeddings) {

        saveDocuments(documents);
        saveEmbeddings(embeddings);
    }

    public List<RagDocument> loadDocuments() {
        return documentsCache;
    }

    private List<RagDocument> readDocumentsFromDisk() {
        try {
            List<RagDocument> documents = objectMapper.readValue(
                    documentsFile.toFile(),
                    new TypeReference<List<RagDocument>>() {}
            );
            return documents == null ? List.of() : List.copyOf(documents);
        } catch (Exception e) {
            throw new RuntimeException(
                    "Không thể đọc documents.json.", e
            );
        }
    }

    public List<RagEmbedding> loadEmbeddings() {
        return embeddingsCache;
    }

    private List<RagEmbedding> readEmbeddingsFromDisk() {
        try {
            List<RagEmbedding> embeddings = objectMapper.readValue(
                    embeddingsFile.toFile(),
                    new TypeReference<List<RagEmbedding>>() {}
            );
            return embeddings == null ? List.of() : List.copyOf(embeddings);
        } catch (Exception e) {
            throw new RuntimeException(
                    "Không thể đọc embeddings.json.", e
            );
        }
    }
}
