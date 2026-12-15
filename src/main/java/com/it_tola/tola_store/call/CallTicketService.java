package com.it_tola.tola_store.call;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CallTicketService {
    private static final long TICKET_TTL_SECONDS = 30;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, Ticket> tickets = new ConcurrentHashMap<>();

    public String issue(String username) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tickets.put(token, new Ticket(username, Instant.now().plusSeconds(TICKET_TTL_SECONDS)));
        return token;
    }

    public String consume(String token) {
        if (token == null || token.isBlank()) return null;
        Ticket ticket = tickets.remove(token);
        if (ticket == null || !ticket.expiresAt().isAfter(Instant.now())) return null;
        return ticket.username();
    }

    public long getTtlSeconds() {
        return TICKET_TTL_SECONDS;
    }

    private record Ticket(String username, Instant expiresAt) {}
}
