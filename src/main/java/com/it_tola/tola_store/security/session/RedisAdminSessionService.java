package com.it_tola.tola_store.security.session;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.it_tola.tola_store.common.entity.User;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisAdminSessionService {

    private static final String SESSION_PREFIX = "admin:session:";
    private static final String USER_SESSIONS_PREFIX = "admin:user:sessions:";

    // Timeouts per user requirement:
    // Idle timeout: 30 minutes
    // Absolute timeout: 30 days with "remember me", or 30 minutes without
    private static final Duration IDLE_TIMEOUT = Duration.ofMinutes(30);
    private static final Duration REMEMBER_ME_ABSOLUTE_TIMEOUT = Duration.ofDays(30);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${server.servlet.session.cookie.secure:false}")
    private boolean sessionCookieSecure;

    /**
     * Stores admin session in Redis with idle and absolute timeouts.
     */
    public void createSession(String sessionId, User user, boolean rememberMe, String ip, String deviceName) {
        Instant now = Instant.now();
        Instant expiresAt = rememberMe ? now.plus(REMEMBER_ME_ABSOLUTE_TIMEOUT) : now.plus(IDLE_TIMEOUT);

        AdminSessionData sessionData = AdminSessionData.builder()
                .sessionId(sessionId)
                .userId(user.getId())
                .username(user.getUsername())
                .role(user.getRole() != null ? user.getRole().name() : "ROLE_ADMIN")
                .ipAddress(ip)
                .deviceName(deviceName)
                .rememberMe(rememberMe)
                .createdAt(now)
                .lastAccessedAt(now)
                .expiresAt(expiresAt)
                .build();

        saveSessionData(sessionId, sessionData, IDLE_TIMEOUT.toSeconds());

        // Track session in user's active session set
        if (user.getId() != null) {
            String userSetKey = USER_SESSIONS_PREFIX + user.getId();
            redisTemplate.opsForSet().add(userSetKey, sessionId);
            long userSetTtl = rememberMe ? REMEMBER_ME_ABSOLUTE_TIMEOUT.toSeconds() : IDLE_TIMEOUT.toSeconds();
            redisTemplate.expire(userSetKey, userSetTtl, TimeUnit.SECONDS);
        }

        log.info("Admin session created in Redis for user {}: sessionId={}, rememberMe={}", user.getUsername(), sessionId, rememberMe);
    }

    /**
     * Validates session against Redis, enforces idle & absolute timeouts, and touches lastAccessedAt.
     *
     * @throws QueryTimeoutException if Redis command times out (transient infrastructure error)
     * @throws RedisConnectionFailureException if Redis is unreachable
     */
    public AdminSessionData validateAndTouch(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return null;
        }

        String key = SESSION_PREFIX + sessionId;
        String json;
        try {
            json = redisTemplate.opsForValue().get(key);
        } catch (QueryTimeoutException | RedisConnectionFailureException e) {
            // Rethrow infrastructure errors so the filter can handle them gracefully
            // (fail-open instead of force-logout)
            log.warn("Redis unavailable while validating admin session {}: {}", sessionId, e.getMessage());
            throw e;
        }

        if (json == null) {
            return null;
        }

        try {
            AdminSessionData sessionData = objectMapper.readValue(json, AdminSessionData.class);
            Instant now = Instant.now();

            // Check absolute timeout
            if (sessionData.getExpiresAt() != null && now.isAfter(sessionData.getExpiresAt())) {
                log.warn("Admin session {} exceeded absolute timeout. Invalidating.", sessionId);
                invalidate(sessionId);
                return null;
            }

            // Calculate next idle TTL capped by remaining absolute lifetime
            long remainingAbsoluteSeconds = sessionData.getExpiresAt() != null
                    ? Duration.between(now, sessionData.getExpiresAt()).toSeconds()
                    : IDLE_TIMEOUT.toSeconds();

            if (remainingAbsoluteSeconds <= 0) {
                invalidate(sessionId);
                return null;
            }

            long nextTtl = Math.min(IDLE_TIMEOUT.toSeconds(), remainingAbsoluteSeconds);

            // Update last accessed time
            sessionData.setLastAccessedAt(now);
            saveSessionData(sessionId, sessionData, nextTtl);

            return sessionData;
        } catch (QueryTimeoutException | RedisConnectionFailureException e) {
            // Rethrow infrastructure errors (e.g. timeout during saveSessionData)
            log.warn("Redis unavailable while touching admin session {}: {}", sessionId, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Failed to parse admin session data for sessionId {}: {}", sessionId, e.getMessage());
            return null;
        }
    }

    /**
     * Invalidates a single admin session in Redis.
     * Swallows Redis infrastructure errors to avoid cascading failures.
     */
    public void invalidate(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return;
        }
        String key = SESSION_PREFIX + sessionId;
        try {
            String json = redisTemplate.opsForValue().get(key);
            if (json != null) {
                try {
                    AdminSessionData sessionData = objectMapper.readValue(json, AdminSessionData.class);
                    if (sessionData.getUserId() != null) {
                        redisTemplate.opsForSet().remove(USER_SESSIONS_PREFIX + sessionData.getUserId(), sessionId);
                    }
                } catch (Exception ignored) {
                }
            }
            redisTemplate.delete(key);
            log.info("Admin session {} invalidated in Redis", sessionId);
        } catch (QueryTimeoutException | RedisConnectionFailureException e) {
            log.warn("Redis unavailable while invalidating admin session {}: {}", sessionId, e.getMessage());
        }
    }

    /**
     * Invalidates all sessions for an admin across all servers (e.g. on password change).
     */
    public void invalidateAllForUser(UUID userId) {
        if (userId == null) {
            return;
        }
        String userSetKey = USER_SESSIONS_PREFIX + userId;
        Set<String> sessionIds = redisTemplate.opsForSet().members(userSetKey);
        if (sessionIds != null) {
            for (String sessionId : sessionIds) {
                redisTemplate.delete(SESSION_PREFIX + sessionId);
            }
        }
        redisTemplate.delete(userSetKey);
        log.info("All admin sessions invalidated for userId {}", userId);
    }

    /**
     * Sets SameSite=Strict HttpOnly session cookie for Admin.
     */
    public void attachAdminSessionCookie(HttpServletResponse response, String sessionId, boolean rememberMe) {
        if (response == null || sessionId == null) {
            return;
        }
        long maxAgeSeconds = rememberMe ? REMEMBER_ME_ABSOLUTE_TIMEOUT.toSeconds() : IDLE_TIMEOUT.toSeconds();
        ResponseCookie cookie = ResponseCookie.from("JSESSIONID", sessionId)
                .httpOnly(true)
                .secure(sessionCookieSecure)
                .sameSite("Strict") // Strict for admin
                .path("/")
                .maxAge(maxAgeSeconds)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /**
     * Clears the admin session cookie.
     */
    public void attachClearAdminSessionCookie(HttpServletResponse response) {
        if (response == null) {
            return;
        }
        ResponseCookie cookie = ResponseCookie.from("JSESSIONID", "")
                .httpOnly(true)
                .secure(sessionCookieSecure)
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void saveSessionData(String sessionId, AdminSessionData sessionData, long ttlSeconds) {
        try {
            String json = objectMapper.writeValueAsString(sessionData);
            redisTemplate.opsForValue().set(SESSION_PREFIX + sessionId, json, ttlSeconds, TimeUnit.SECONDS);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize admin session data: {}", e.getMessage());
        }
    }
}

