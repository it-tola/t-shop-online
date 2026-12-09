package com.it_tola.tola_store.security.ratelimit;

import io.github.bucket4j.*;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private final ProxyManager<String> bucketProxyManager;

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) return true;

        RateLimit rateLimit = handlerMethod.getMethodAnnotation(RateLimit.class);
        if (rateLimit == null) return true;

        String key = buildKey(request, rateLimit);
        Bucket bucket = resolveBucket(key, rateLimit);

        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            response.addHeader("X-Rate-Limit-Remaining", String.valueOf(probe.getRemainingTokens()));
            return true;
        } else {
            long waitSeconds = probe.getNanosToWaitForRefill() / 1_000_000_000;
            response.setStatus(429);
            response.addHeader("Retry-After", String.valueOf(waitSeconds));
            response.setContentType("application/json");
            response.getWriter().write("""
                {"error": "Too many requests. Try again later."}
            """);
            return false;
        }
    }

    private String buildKey(HttpServletRequest request, RateLimit rateLimit) {
        String ip = extractClientIp(request);
        String userId = resolveUserIdIfAuthenticated();

        return switch (rateLimit.keyType()) {
            case IP -> "rl:ip:" + ip + ":" + request.getRequestURI();
            case USER -> "rl:user:" + (userId != null ? userId : ip) + ":" + request.getRequestURI();
            case IP_AND_USER -> "rl:ipuser:" + ip + ":" + userId + ":" + request.getRequestURI();
        };
    }

    private Bucket resolveBucket(String key, RateLimit rateLimit) {

        BucketConfiguration config = BucketConfiguration.builder()
                .addLimit(Bandwidth
                        .builder()
                                .capacity(rateLimit.capacity())
                                .refillIntervally(
                                        rateLimit.refillTokens(),
                                        Duration.ofSeconds(rateLimit.refillSeconds()))
                                .build()
                )
                .build();
        return bucketProxyManager
                .builder()
                .build(key, () -> config);
    }

    private String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        return (xff != null && !xff.isEmpty()) ? xff.split(",")[0].trim() : request.getRemoteAddr();
    }

    private String resolveUserIdIfAuthenticated() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof UserDetails userDetails) {
            return userDetails.getUsername();
        }
        return auth.getName();
    }
}