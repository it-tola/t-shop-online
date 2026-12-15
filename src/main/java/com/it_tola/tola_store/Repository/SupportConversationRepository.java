package com.it_tola.tola_store.Repository;

import com.it_tola.tola_store.common.entity.SupportConversation;
import com.it_tola.tola_store.common.entity.User;
import com.it_tola.tola_store.common.enums.SupportStatus;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupportConversationRepository extends
        JpaRepository<SupportConversation, UUID>,
        JpaSpecificationExecutor<SupportConversation>,
        SupportConversationRepositoryCustom {

    // a requester should only ever have one active (not CLOSED) ticket
    Optional<SupportConversation> findFirstByRequesterIdAndStatusNotOrderByCreatedAtDesc(
            UUID requesterId,SupportStatus excludedStatus);

    boolean existsByRequesterIdAndAssignedAdminIdAndStatusNot(
            UUID requesterId, UUID assignedAdminId, SupportStatus excludedStatus);

    boolean existsByRequesterIdAndAssignedAdminIsNullAndStatusNot(
            UUID requesterId, SupportStatus excludedStatus);

    // the shared queue every admin can see
    List<SupportConversation> findByStatusOrderByCreatedAtAsc(SupportStatus status);

    // an individual admin's claimed tickets
    List<SupportConversation> findByAssignedAdminIdAndStatusOrderByLastMessageAtDesc(
            UUID adminId, SupportStatus status);

    @Modifying
    @Transactional
    @Query("""
    UPDATE SupportConversation c
    SET c.assignedAdmin = :admin,
        c.status = :status,
        c.claimedAt = :claimedAt
    WHERE c.conversationId = :conversationId
    AND c.assignedAdmin IS NULL""")
    int tryClaim(
            @Param("conversationId") UUID conversationId,
            @Param("admin") User admin,
            @Param("status") SupportStatus status,
            @Param("claimedAt") LocalDateTime claimedAt
    );
}
