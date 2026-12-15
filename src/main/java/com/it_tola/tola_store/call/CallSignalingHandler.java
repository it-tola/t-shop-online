package com.it_tola.tola_store.call;

import lombok.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.security.Principal;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CallSignalingHandler extends TextWebSocketHandler {
    private static final int MAX_MESSAGE_BYTES = 64 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "offer", "answer", "ice-candidate", "hangup", "decline"
    );

    // One active call socket per account on this application instance.
    private final Map<String, WebSocketSession> online = new ConcurrentHashMap<>();
    private final Map<String, CallPair> activeCalls = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;
    private final CallAuthorizationService authorizationService;

    public CallSignalingHandler(ObjectMapper objectMapper, CallAuthorizationService authorizationService) {
        this.objectMapper = objectMapper;
        this.authorizationService = authorizationService;
    }

    @Override
    public void afterConnectionEstablished(@NonNull WebSocketSession session) throws IOException {
        Principal principal = session.getPrincipal();
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }

        session.setTextMessageSizeLimit(MAX_MESSAGE_BYTES);
        WebSocketSession decorated = new ConcurrentWebSocketSessionDecorator(session, 5_000, 128 * 1024);
        WebSocketSession previous = online.put(principal.getName(), decorated);
        if (previous != null && previous.isOpen() && !previous.getId().equals(session.getId())) {
            previous.close(CloseStatus.POLICY_VIOLATION.withReason("Another call connection opened"));
        }
    }

    @Override
    protected void handleTextMessage(@NonNull WebSocketSession session, @NonNull TextMessage message) throws IOException {
        Principal principal = session.getPrincipal();
        if (principal == null || !isCurrentSession(principal.getName(), session)) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        if (message.getPayloadLength() > MAX_MESSAGE_BYTES) {
            session.close(CloseStatus.TOO_BIG_TO_PROCESS);
            return;
        }

        JsonNode parsed;
        try {
            parsed = objectMapper.readTree(message.getPayload());
        } catch (RuntimeException ex) {
            sendError(session, "invalid-message", null);
            return;
        }
        if (!(parsed instanceof ObjectNode msg)) {
            sendError(session, "invalid-message", null);
            return;
        }

        String type = textValue(msg, "type");
        String to = textValue(msg, "to");
        String callId = textValue(msg, "callId");
        if (!ALLOWED_TYPES.contains(type) || to == null || callId == null || to.equals(principal.getName())) {
            sendError(session, "invalid-message", callId);
            return;
        }

        String from = principal.getName();
        if ("offer".equals(type)) {
            if (!authorizationService.canStartCall(from, to)) {
                sendError(session, "not-authorized-to-call", callId);
                return;
            }
            CallPair proposed = new CallPair(from, to);
            CallPair current = activeCalls.putIfAbsent(callId, proposed);
            if (current != null && !current.equals(proposed)) {
                sendError(session, "invalid-call-id", callId);
                return;
            }
        } else {
            CallPair pair = activeCalls.get(callId);
            if (pair == null || !pair.contains(from, to)) {
                sendError(session, "invalid-call", callId);
                return;
            }
        }

        // Do not accept a sender identity from the browser.
        msg.put("from", from);

        WebSocketSession target = online.get(to);
        if (target == null || !target.isOpen()) {
            if ("offer".equals(type)) activeCalls.remove(callId);
            if (!"hangup".equals(type)) {
                sendUnavailable(session, to, callId);
            }
            return;
        }

        try {
            target.sendMessage(new TextMessage(objectMapper.writeValueAsString(msg)));
        } catch (IOException | RuntimeException ex) {
            online.remove(to, target);
            if ("offer".equals(type)) activeCalls.remove(callId);
            if (!"hangup".equals(type)) {
                sendUnavailable(session, to, callId);
            }
        }
        if ("hangup".equals(type)) activeCalls.remove(callId);
    }

    @Override
    public void afterConnectionClosed(@NonNull WebSocketSession session, @NonNull CloseStatus status) {
        Principal principal = session.getPrincipal();
        if (principal != null) {
            online.computeIfPresent(principal.getName(),
                    (name, current) -> current.getId().equals(session.getId()) ? null : current);
            activeCalls.entrySet().removeIf(entry -> entry.getValue().hasParticipant(principal.getName()));
        }
    }

    private boolean isCurrentSession(String username, WebSocketSession session) {
        WebSocketSession current = online.get(username);
        return current != null && current.getId().equals(session.getId());
    }

    private String textValue(ObjectNode node, String key) {
        JsonNode value = node.get(key);
        if (value == null || !value.isString()) return null;
        String text = value.asString().trim();
        return text.isEmpty() ? null : text;
    }

    private void sendUnavailable(WebSocketSession sender, String to, String callId) throws IOException {
        ObjectNode reply = objectMapper.createObjectNode()
                .put("type", "unavailable")
                .put("from", to)
                .put("callId", callId);
        send(sender, reply);
    }

    private void sendError(WebSocketSession sender, String error, String callId) throws IOException {
        ObjectNode reply = objectMapper.createObjectNode()
                .put("type", "error")
                .put("error", error);
        if (callId != null) reply.put("callId", callId);
        send(sender, reply);
    }

    private void send(WebSocketSession session, ObjectNode message) throws IOException {
        if (session.isOpen()) {
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
        }
    }

    private record CallPair(String caller, String recipient) {
        boolean contains(String from, String to) {
            return (caller.equals(from) && recipient.equals(to))
                    || (recipient.equals(from) && caller.equals(to));
        }

        boolean hasParticipant(String username) {
            return caller.equals(username) || recipient.equals(username);
        }
    }
}
