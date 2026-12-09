package com.it_tola.tola_store.Repository;

import com.it_tola.tola_store.common.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ChatMessageRepository  extends JpaRepository<ChatMessage, UUID> {

    List<ChatMessage> findByChatSession_IdOrderByCreatedAtAsc(UUID sessionId);
}
