package com.it_tola.tola_store.security.reauth;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReAuthService {

    private static final String REAUTH_PREFIX = "reauth:grant:";
    private static final Duration REAUTH_VALIDITY = Duration.ofMinutes(5);

    private final StringRedisTemplate redisTemplate;

    /**
     * Grants a 5-minute window during which sensitive actions can be performed.
     */
    public void grantReAuth(UUID userId) {
        if (userId == null) {
            return;
        }
        String key = REAUTH_PREFIX + userId;
        redisTemplate.opsForValue().set(key, Instant.now().toString(), REAUTH_VALIDITY.toSeconds(), TimeUnit.SECONDS);
        log.info("Re-authentication granted for user {} for 5 minutes", userId);
    }

    /**
     * Checks if the user currently holds an active re-authentication grant.
     */
    public boolean isReAuthenticated(UUID userId) {
        if (userId == null) {
            return false;
        }
        return Boolean.TRUE.equals(redisTemplate.hasKey(REAUTH_PREFIX + userId));
    }

    /**
     * Enforces re-authentication; throws BadCredentialsException if not verified within the last 5 minutes.
     */
    public void requireReAuth(UUID userId) {
        if (!isReAuthenticated(userId)) {
            throw new BadCredentialsException("Re-authentication required for this sensitive operation. Please confirm your password first.");
        }
    }

    /**
     * Consumes the grant after a one-time critical action if needed.
     */
    public void consumeReAuth(UUID userId) {
        if (userId == null) {
            return;
        }
        redisTemplate.delete(REAUTH_PREFIX + userId);
    }
}

