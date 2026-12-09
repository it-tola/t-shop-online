package com.it_tola.tola_store.util;

import com.it_tola.tola_store.Repository.UserRepository;
import com.it_tola.tola_store.common.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@Slf4j
@RequiredArgsConstructor
public class SecurityUtil {
    private final UserRepository userRepository;

    public String getUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return "SYSTEM";
        }
        Object principal = authentication.getPrincipal();
        if (principal == null || "anonymousUser".equals(principal)) {
            return "SYSTEM";
        }
        if (principal instanceof User user) {
            return user.getUsername();
        }
        if (principal instanceof UserDetails userDetails) {
            return userDetails.getUsername();
        }
        if (principal instanceof String str && !str.isBlank()) {
            return str;
        }
        return authentication.getName();
    }

    public UUID getUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal == null || "anonymousUser".equals(principal)) {
            return null;
        }
        if (principal instanceof User user) {
            return user.getId();
        }
        if (principal instanceof UserDetails userDetails) {
            return findUserIdByIdentifier(userDetails.getUsername());
        }
        if (principal instanceof String str) {
            return findUserIdByIdentifier(str);
        }
        if (authentication.getName() != null) {
            return findUserIdByIdentifier(authentication.getName());
        }
        log.warn("Unexpected principal type for authenticated user: {}", principal.getClass().getName());
        return null;
    }

    public Optional<User> getCurrentUser() {
        UUID userId = getUserId();
        if (userId != null) {
            return userRepository.findById(userId);
        }
        String username = getUsername();
        if (username != null && !"SYSTEM".equals(username)) {
            return userRepository.findByPhoneNumber(username)
                    .or(() -> userRepository.findByEmail(username));
        }
        return Optional.empty();
    }

    private UUID findUserIdByIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank() || "SYSTEM".equalsIgnoreCase(identifier)) {
            return null;
        }
        try {
            return UUID.fromString(identifier);
        } catch (IllegalArgumentException ignored) {
        }
        return userRepository.findByPhoneNumber(identifier)
                .or(() -> userRepository.findByEmail(identifier))
                .map(User::getId)
                .orElse(null);
    }
}
