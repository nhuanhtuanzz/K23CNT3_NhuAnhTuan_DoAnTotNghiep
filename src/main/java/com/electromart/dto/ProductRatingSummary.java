package com.electromart.dto;

import java.util.Map;

public record ProductRatingSummary(
        double averageRating,
        long totalReviews,
        Map<Integer, Long> starCounts,
        Map<Integer, Integer> starPercentages
) {
    public String formattedAverage() {
        return String.format(java.util.Locale.US, "%.1f", averageRating);
    }
}
