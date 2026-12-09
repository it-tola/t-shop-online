package com.it_tola.tola_store.RepositoryTest;


import com.it_tola.tola_store.Repository.SupportMessageRepository;
import com.it_tola.tola_store.common.entity.SupportConversation;
import com.it_tola.tola_store.common.entity.SupportMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * @author tola
 * @Date 2026/09/01
 * NOTE: SupportConversation's exact fields aren't known here, so only
 * "conversationId" is set below — add any other required fields your
 * SupportConversation entity has (they'll fail persistence otherwise).
 */
@DataJpaTest
class SupportMessageRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private SupportMessageRepository supportMessageRepository;

    @Test
    @DisplayName("Returns messages for the given conversation ordered by createdAt ascending")
    void findByConversationConversationIdOrderByCreatedAtAsc_returnsOrderedMessages() {
        SupportConversation conversationA = persistConversation();
        SupportConversation conversationB = persistConversation();

        LocalDateTime now = LocalDateTime.now();

        persistMessage(conversationA, "Third message", now.plusSeconds(20));
        persistMessage(conversationA, "First message", now);
        persistMessage(conversationA, "Second message", now.plusSeconds(10));
        persistMessage(conversationB, "Unrelated message", now);

        entityManager.flush();
        entityManager.clear();

        List<SupportMessage> result = supportMessageRepository
                .findByConversationConversationIdOrderByCreatedAtAsc(conversationA.getConversationId());

        assertThat(result).hasSize(3);
        assertThat(result)
                .extracting(SupportMessage::getMessage)
                .containsExactly("First message", "Second message", "Third message");
    }

    @Test
    @DisplayName("Returns an empty list when the conversation has no messages")
    void findByConversationConversationIdOrderByCreatedAtAsc_returnsEmptyWhenNoMessages() {
        List<SupportMessage> result = supportMessageRepository
                .findByConversationConversationIdOrderByCreatedAtAsc(UUID.randomUUID());

        assertThat(result).isEmpty();
    }

    private SupportConversation persistConversation() {
        SupportConversation conversation = new SupportConversation();
        // Set any other required (non-nullable) fields on SupportConversation here.
        return entityManager.persistAndFlush(conversation);
    }

    private void persistMessage(SupportConversation conversation, String content, LocalDateTime createdAt) {
        SupportMessage message = new SupportMessage();
        message.setConversation(conversation);
        message.setMessage(content);
        message.setCreatedAt(createdAt);
        message.setIsRead(false);
        entityManager.persist(message);
    }
}