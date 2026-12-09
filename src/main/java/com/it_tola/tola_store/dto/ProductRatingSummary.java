package com.it_tola.tola_store.dto;

import java.util.Map;

public record ProductRatingSummary(
        double averageRating,
        long totalReviews,
        Map<Integer, Long> distribution
) {}