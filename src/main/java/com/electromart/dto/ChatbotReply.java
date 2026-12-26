package com.electromart.dto;

import java.util.List;

public record ChatbotReply(String answer, List<ProductSuggestion> products) {
    public ChatbotReply {
        products = products == null ? List.of() : List.copyOf(products);
    }
}
