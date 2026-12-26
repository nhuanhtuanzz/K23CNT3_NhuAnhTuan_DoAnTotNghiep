package com.electromart.service.AI;

import java.util.List;

public record RagEmbedding(
        String id,
        List<Double> vector
) {
}
