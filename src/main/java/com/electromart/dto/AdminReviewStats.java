package com.electromart.dto;

public record AdminReviewStats(
        long totalReviews,
        double averageRating,
        long fiveStarCount,
        long lowRatingCount,
        long hiddenCount,
        long pendingReplyCount
) {
    public String formattedAverage() {
        return String.format(java.util.Locale.US, "%.1f", averageRating);
    }
}
