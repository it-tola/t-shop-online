package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.dto.ChatDto;
import com.it_tola.tola_store.dto.response.ChatSessionSummaryDto;
import com.it_tola.tola_store.dto.SupportMessageResponse;
import com.it_tola.tola_store.dto.request.ChatRequest;
import com.it_tola.tola_store.dto.request.SendSupportMessageRequest;
import com.it_tola.tola_store.dto.response.ChatResponse;
import com.it_tola.tola_store.service.LlamaService;
import com.it_tola.tola_store.service.SupportChatService;
import com.it_tola.tola_store.service.serviceImpl.ProductContextService;
import com.it_tola.tola_store.util.SecurityUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final SupportChatService supportChatService;
    private final LlamaService llamaService;
    private final ProductContextService buildContext;
    private final SecurityUtil securityUtil;

    // ---------------- CUSTOMER ----------------

    // customer sends a message (creates the ticket if none is active)
    @PostMapping("/messages")
    public ResponseEntity<SupportMessageResponse> sendUserMessage(
            @RequestBody SendSupportMessageRequest request) {
        return ResponseEntity.ok(supportChatService.sendUserMessage(request));
    }

    // customer loads their active conversation (204 if none yet)
    @GetMapping("/my-conversation")
    public ResponseEntity<ChatResponse.SupportConversationResponse> getMyConversation() {
        ChatResponse.SupportConversationResponse res = supportChatService.getMyConversation();
        return res == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(res);
    }

    // ---------------- ADMIN ----------------

    // admin replies (first reply claims the ticket); body needs conversationId
    @PostMapping("/admin/reply")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SupportMessageResponse> sendAdminReply(
            @RequestBody SendSupportMessageRequest request) {
        return ResponseEntity.ok(supportChatService.sendAdminReply(request));
    }

    // shared queue of unclaimed tickets
    @GetMapping("/admin/queue")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ChatResponse.SupportConversationResponse>> getOpenQueue() {
        return ResponseEntity.ok(supportChatService.getOpenQueue());
    }

    // this admin's own claimed tickets
    @GetMapping("/admin/my-tickets")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ChatResponse.SupportConversationResponse>> getMyClaimedTickets() {
        return ResponseEntity.ok(supportChatService.getMyClaimedTickets());
    }

    // ---------------- SHARED ----------------

    // message history (the service checks requester or chat-enabled admin)
    @GetMapping("/conversations/{conversationId}/messages")
    public ResponseEntity<List<SupportMessageResponse>> getMessages(
            @PathVariable UUID conversationId) {
        return ResponseEntity.ok(supportChatService.getMessages(conversationId));
    }

    @GetMapping("/conversations/{conversationId}/call-peer")
    public ResponseEntity<CallPeerResponse> getCallPeer(@PathVariable UUID conversationId) {
        return ResponseEntity.ok(new CallPeerResponse(supportChatService.getCallPeerLogin(conversationId)));
    }

    public record CallPeerResponse(String login) {}

    @PostMapping("/ai")
    public Mono<ChatResponse> chat(@Valid @RequestBody ChatRequest req) {
        String context = buildContext.buildContext(req.message());
        return llamaService
                .chat(context, req.message(), requireUserId(), req.sessionId());
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(@Valid @RequestBody ChatRequest req) {
        if (req.sessionId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Create a chat session before starting a streamed conversation.");
        }
        String context = buildContext.buildContext(req.message());
        return llamaService.chatStream(context, req.message(), requireUserId(), req.sessionId());
    }

    @PostMapping("/sessions")
    public ResponseEntity<ChatSessionSummaryDto> createSession() {
        return ResponseEntity.status(HttpStatus.CREATED).body(llamaService.createSession(requireUserId()));
    }

    @GetMapping("/history")
    public Page<ChatSessionSummaryDto> getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be positive.");
        }
        PageRequest pageable = PageRequest.of(page, Math.min(size, 100));
        return llamaService.getHistory(requireUserId(), pageable);
    }

    @GetMapping("/history/{sessionId}")
    public List<ChatDto> getHistory(@PathVariable UUID sessionId) {
        return llamaService.getMessagesBySessionId(requireUserId(), sessionId);
    }

    private UUID requireUserId() {
        UUID userId = securityUtil.getUserId();
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        }
        return userId;
    }
}
