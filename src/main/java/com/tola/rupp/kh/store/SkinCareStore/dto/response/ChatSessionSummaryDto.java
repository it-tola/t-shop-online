package com.tola.rupp.kh.store.SkinCareStore.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record ChatSessionSummaryDto(
        UUID id,
        String title,
        LocalDate createdAt,
        LocalDateTime lastMessageAt
) {
}
