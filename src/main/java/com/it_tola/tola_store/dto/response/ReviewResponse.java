package com.it_tola.tola_store.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record ReviewResponse(
        UUID id,
        UUID productId,
        String userDisplayName,
        Short rating,
        String comment,
        boolean verifiedPurchase,
        long helpfulCount,
        LocalDate createdAt,
        java.util.List<ReviewReplyResponse> replies
) {}
