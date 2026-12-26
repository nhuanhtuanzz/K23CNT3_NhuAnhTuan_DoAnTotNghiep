package com.electromart.dto;

import java.math.BigDecimal;

public record ProductSuggestion(
        Long id,
        String name,
        String brand,
        BigDecimal price,
        Integer stock,
        String imageUrl
) {
}
