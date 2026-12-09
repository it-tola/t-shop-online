package com.it_tola.tola_store.service.serviceImpl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private final RedisTemplate<String, String> redisTemplate;

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration ATTEMPT_WINDOW = Duration.ofMinutes(5);
    private static final Duration BLOCK_DURATION = Duration.ofMinutes(5);

    private String attemptsKey(String ip) {
        return "login:attempts:" + ip;
    }

    private String blockKey(String ip) {
        return "login:block:" + ip;
    }

    /** Call this when a login attempt fails. */
    public void loginFailed(String ip) {
        String key = attemptsKey(ip);
        Long attempts = redisTemplate.opsForValue().increment(key);

        if (attempts != null && attempts == 1L) {
            redisTemplate.expire(key, ATTEMPT_WINDOW);
        }

        if (attempts != null && attempts >= MAX_ATTEMPTS) {
            // block this IP
            redisTemplate.opsForValue().set(blockKey(ip), "1", BLOCK_DURATION);
            redisTemplate.delete(key); // reset counter once blocked
        }
    }

    /** Call this when a login succeeds. */
    public void loginSucceeded(String ip) {
        redisTemplate.delete(attemptsKey(ip));
        redisTemplate.delete(blockKey(ip));
    }

    /** Call this BEFORE attempting authentication. */
    public boolean isBlocked(String ip) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(blockKey(ip)));
    }

    /** Optional: expose remaining block time for a friendlier error message. */
    public long getBlockTimeRemainingSeconds(String ip) {
        Long ttl = redisTemplate.getExpire(blockKey(ip));
        return ttl != null && ttl > 0 ? ttl : 0;
    }

    private String formatDuration(long totalSeconds) {
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;

        if (minutes > 0 && seconds > 0) {
            return minutes + " minute" + (minutes > 1 ? "s" : "") +
                    " " + seconds + " second" + (seconds > 1 ? "s" : "");
        } else if (minutes > 0) {
            return minutes + " minute" + (minutes > 1 ? "s" : "");
        } else {
            return seconds + " second" + (seconds > 1 ? "s" : "");
        }
    }
    public String getBlockMessage(String ip) {
        long remaining = getBlockTimeRemainingSeconds(ip);
        return "Too many failed login attempts. Try again in " + formatDuration(remaining) + ".";
    }
}