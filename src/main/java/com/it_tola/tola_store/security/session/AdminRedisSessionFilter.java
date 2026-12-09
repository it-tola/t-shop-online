package com.it_tola.tola_store.security.session;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.it_tola.tola_store.data.SingleResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdminRedisSessionFilter extends OncePerRequestFilter {

    private final RedisAdminSessionService redisAdminSessionService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session != null) {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated() && isAdmin(authentication)) {
                AdminSessionData sessionData;
                try {
                    sessionData = redisAdminSessionService.validateAndTouch(session.getId());
                } catch (QueryTimeoutException | RedisConnectionFailureException e) {
                    // Redis is temporarily unavailable — fail-open: allow the request
                    // rather than force-logging out the admin on a transient infrastructure hiccup
                    log.warn("Redis unavailable during admin session check for {}. Allowing request (fail-open). Error: {}",
                            session.getId(), e.getMessage());
                    filterChain.doFilter(request, response);
                    return;
                }

                if (sessionData == null) {
                    log.warn("Admin session {} missing or expired in Redis. Rejecting request.", session.getId());

                    // Guard against concurrent invalidation from parallel requests
                    try {
                        session.invalidate();
                    } catch (IllegalStateException e) {
                        log.debug("Session {} already invalidated by a concurrent request.", session.getId());
                    }

                    SecurityContextHolder.clearContext();
                    redisAdminSessionService.attachClearAdminSessionCookie(response);

                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    SingleResponse<Void> body = SingleResponse.error(
                            "Admin session expired or invalidated. Please login again.",
                            HttpServletResponse.SC_UNAUTHORIZED
                    );
                    objectMapper.writeValue(response.getWriter(), body);
                    return;
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean isAdmin(Authentication authentication) {
        if (authentication == null) {
            return false;
        } else {
            authentication.getAuthorities();
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if ("ROLE_ADMIN".equalsIgnoreCase(authority.getAuthority()) || "ADMIN".equalsIgnoreCase(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}

