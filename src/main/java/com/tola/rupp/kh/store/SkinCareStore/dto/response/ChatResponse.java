package com.tola.rupp.kh.store.SkinCareStore.dto.response;

import com.tola.rupp.kh.store.SkinCareStore.common.enums.SupportStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

public record ChatResponse(String reply, UUID sessionId, String title) {
    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    public static class SupportConversationResponse {

        private UUID conversationId;
        private UUID requesterId;
        private String requesterName;
        private UUID assignedAdminId;
        private String assignedAdminName;
        private SupportStatus status;
        private String lastMessage;
        private LocalDateTime lastMessageAt;
    }
}
