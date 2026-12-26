package com.electromart.dto;

public record ProductReviewView(
        Long id,
        Long productId,
        String productName,
        String productImageUrl,
        Long userId,
        String customerName,
        String customerEmail,
        String customerInitials,
        int rating,
        String comment,
        boolean verifiedPurchase,
        boolean visible,
        String adminReply,
        String createdAt,
        String updatedAt,
        String repliedAt,
        boolean edited
) { }
