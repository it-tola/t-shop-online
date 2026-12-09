package com.it_tola.tola_store.Repository;

import com.it_tola.tola_store.common.entity.ChatSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, UUID> {

    Optional<ChatSession> findFirstByUser_IdAndIsActiveTrueOrderByCreatedAtDesc(UUID userId);

    Optional<ChatSession> findByIdAndUser_Id(UUID sessionId, UUID userId);

    Page<ChatSession> findAllByUser_IdOrderByLastMessageAtDesc(UUID userId, Pageable pageable);

}