package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.SupportStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public interface SupportConversationRepositoryCustom {

    /** Atomically claims an unassigned conversation. Returns 1 if won, 0 if already claimed. */
    int tryClaim(UUID conversationId, User admin, SupportStatus status, LocalDateTime now);
}