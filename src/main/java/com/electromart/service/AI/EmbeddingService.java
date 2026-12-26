package com.electromart.service.AI;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class EmbeddingService {

    private final RestClient restClient;
    private final String model;

    public EmbeddingService(
            @Value("${ollama.base-url}") String baseUrl,
            @Value("${ollama.embedding-model}") String model) {

        this.restClient = RestClient.create(baseUrl);
        this.model = model;
    }

    public List<Double> createEmbedding(String text) {

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "input", text
        );

        JsonNode response = restClient.post()
                .uri("/api/embed")
                .body(requestBody)
                .retrieve()
                .body(JsonNode.class);

        if (response == null || !response.has("embeddings")) {
            throw new RuntimeException("Không thể tạo Embedding.");
        }

        JsonNode vector = response
                .path("embeddings")
                .get(0);

        List<Double> result = new ArrayList<>();

        for (JsonNode value : vector) {
            result.add(value.asDouble());
        }

        return result;
    }
}
