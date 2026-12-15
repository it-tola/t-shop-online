package com.it_tola.tola_store.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record ReviewReplyResponse(
        UUID id,
        UUID reviewId,
        String userDisplayName,
        String comment,
        LocalDate createdAt
) {}
