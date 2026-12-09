package com.it_tola.tola_store.service;

import com.it_tola.tola_store.dto.ChatDto;
import com.it_tola.tola_store.dto.response.ChatResponse;
import com.it_tola.tola_store.dto.response.ChatSessionSummaryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

public interface LlamaService {

    Mono<ChatResponse> chat(String context, String userMessage, UUID userId, UUID sessionId);

    Flux<String> chatStream(String context, String userMessage, UUID userId, UUID sessionId);

    ChatSessionSummaryDto createSession(UUID userId);

    Page<ChatSessionSummaryDto> getHistory(UUID userId, Pageable pageable);

    List<ChatDto> getMessagesBySessionId(UUID userId, UUID sessionId);
}