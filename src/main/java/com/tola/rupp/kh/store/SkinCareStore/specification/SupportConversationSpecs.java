package com.tola.rupp.kh.store.SkinCareStore.specification;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.SupportConversation;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.SupportStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

public final class SupportConversationSpecs {

    private SupportConversationSpecs() {}

    public static Specification<SupportConversation> hasStatus(SupportStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<SupportConversation> statusNot(SupportStatus status) {
        return (root, query, cb) -> cb.notEqual(root.get("status"), status);
    }

    public static Specification<SupportConversation> requesterIs(UUID userId) {
        return (root, query, cb) -> cb.equal(root.get("requester").get("id"), userId);
    }

    public static Specification<SupportConversation> assignedAdminIs(UUID adminId) {
        return (root, query, cb) -> cb.equal(root.get("assignedAdmin").get("id"), adminId);
    }
}