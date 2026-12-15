package com.it_tola.tola_store.call;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/call")
@RequiredArgsConstructor
public class CallTicketController {
    private final CallTicketService ticketService;

    @PostMapping("/ticket")
    public CallTicketResponse createTicket(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return new CallTicketResponse(ticketService.issue(authentication.getName()), ticketService.getTtlSeconds());
    }

    public record CallTicketResponse(String ticket, long expiresInSeconds) {}
}
