package com.it_tola.tola_store.specification;

import com.it_tola.tola_store.common.entity.SupportConversation;
import com.it_tola.tola_store.common.enums.SupportStatus;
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