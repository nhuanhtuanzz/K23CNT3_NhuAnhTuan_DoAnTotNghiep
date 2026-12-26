package com.electromart.service.AI;

public record RagDocument(
        String id,
        String source,
        String title,
        String content
) {
}
