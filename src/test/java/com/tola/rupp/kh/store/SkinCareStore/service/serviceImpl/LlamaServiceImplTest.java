package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.ChatMessageMapper;
import com.tola.rupp.kh.store.SkinCareStore.Repository.ChatMessageRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.ChatSessionRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.UserRepository;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.ChatSession;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import com.tola.rupp.kh.store.SkinCareStore.config.property.LlamaProperties;
import com.tola.rupp.kh.store.SkinCareStore.dto.ChatDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.ChatSessionSummaryDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LlamaServiceImplTest {

    @Mock
    private WebClient llamaWebClient;
    @Mock
    private LlamaProperties llamaProperties;
    @Mock
    private ChatSessionRepository chatSessionRepository;
    @Mock
    private ChatMessageRepository chatMessageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ChatMessageMapper chatMessageMapper;
    @InjectMocks
    private LlamaServiceImpl llamaService;

    @Test
    void getMessagesBySessionId_returnsNotFoundForSessionOwnedByAnotherUser() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        when(chatSessionRepository.findByIdAndUser_Id(sessionId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> llamaService.getMessagesBySessionId(userId, sessionId))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(error -> ((ResponseStatusException) error).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        verifyNoInteractions(chatMessageRepository, chatMessageMapper);
    }

    @Test
    void getMessagesBySessionId_returnsMessagesOnlyAfterOwnershipCheck() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        ChatSession session = new ChatSession();
        List<ChatDto> expected = List.of(new ChatDto());
        when(chatSessionRepository.findByIdAndUser_Id(sessionId, userId)).thenReturn(Optional.of(session));
        when(chatMessageRepository.findByChatSession_IdOrderByCreatedAtAsc(sessionId)).thenReturn(List.of());
        when(chatMessageMapper.toDtoList(List.of())).thenReturn(expected);

        assertThat(llamaService.getMessagesBySessionId(userId, sessionId)).isEqualTo(expected);

        verify(chatSessionRepository).findByIdAndUser_Id(sessionId, userId);
        verify(chatMessageRepository).findByChatSession_IdOrderByCreatedAtAsc(sessionId);
    }

    @Test
    void getHistoryQueriesSessionsForAuthenticatedUser() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        ChatSession session = new ChatSession();
        session.setId(sessionId);
        session.setTitle("Daily skincare routine");
        when(chatSessionRepository.findAllByUser_IdOrderByLastMessageAtDesc(eq(userId), any()))
                .thenReturn(new PageImpl<>(List.of(session)));

        var history = llamaService.getHistory(userId, PageRequest.of(0, 20));

        assertThat(history.getContent())
                .containsExactly(new ChatSessionSummaryDto(sessionId, "Daily skincare routine", null, null));
        verify(chatSessionRepository).findAllByUser_IdOrderByLastMessageAtDesc(eq(userId), any());
    }

    @Test
    void createSessionSetsAuthenticatedOwnerAndPlaceholderTitle() {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        User user = User.builder().id(userId).build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(chatSessionRepository.save(any(ChatSession.class))).thenAnswer(invocation -> {
            ChatSession session = invocation.getArgument(0);
            session.setId(sessionId);
            return session;
        });

        ChatSessionSummaryDto result = llamaService.createSession(userId);

        assertThat(result.id()).isEqualTo(sessionId);
        assertThat(result.title()).isEqualTo("New chat");
        verify(chatSessionRepository).save(argThat(session ->
                session.getUser() == user && "New chat".equals(session.getTitle())
        ));
    }
}
