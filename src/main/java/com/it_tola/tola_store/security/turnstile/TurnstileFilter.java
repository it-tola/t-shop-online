package com.it_tola.tola_store.security.turnstile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.it_tola.tola_store.data.SingleResponse;
import com.it_tola.tola_store.util.DeviceUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
@Slf4j
public class TurnstileFilter extends OncePerRequestFilter {

    private final TurnstileProperties properties;
    private final TurnstileService turnstileService;
    private final ObjectMapper objectMapper;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        if (!properties.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        // Always allow CORS preflight requests
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        // Check if HTTP method matches configured protected methods (POST, PUT, etc.)
        boolean methodMatches = properties.getMethods().stream()
                .anyMatch(m -> m.equalsIgnoreCase(request.getMethod()));
        if (!methodMatches) {
            filterChain.doFilter(request, response);
            return;
        }

        // Match request path against protected/excluded paths
        String servletPath = request.getServletPath();
        String requestUri = request.getRequestURI();

        if (isExcluded(servletPath, requestUri)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!isProtected(servletPath, requestUri)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Protected endpoint: extract token
        String token = extractTokenFromHeaders(request);
        if (token == null || token.isBlank()) {
            token = extractTokenFromParams(request);
        }

        HttpServletRequest requestToPass = request;

        // If not found in headers or query params, check JSON request body
        if ((token == null || token.isBlank()) && isJsonRequest(request)) {
            byte[] bodyBytes = request.getInputStream().readAllBytes();
            token = extractTokenFromBody(bodyBytes);
            requestToPass = new CachedBodyHttpServletRequest(request, bodyBytes);
        }

        if (token == null || token.isBlank()) {
            log.warn("Turnstile token missing for protected endpoint: {}", servletPath);
            reject(response, "Cloudflare Turnstile verification token is required. Pass it via 'CF-Turnstile-Response' header or 'turnstileToken' in request body.", HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        String remoteIp = DeviceUtil.extractClientIp(request);
        TurnstileVerifyResponse verifyResponse = turnstileService.verifyDetailed(token, remoteIp);

        if (!verifyResponse.isSuccess()) {
            log.warn("Turnstile token verification failed for endpoint: {}, errorCodes={}", servletPath, verifyResponse.getErrorCodes());
            String errorMsg = (verifyResponse.getErrorCodes() != null && !verifyResponse.getErrorCodes().isEmpty())
                    ? "Turnstile verification failed: " + String.join(", ", verifyResponse.getErrorCodes())
                    : "Turnstile verification failed. Please refresh the captcha challenge and try again.";
            reject(response, errorMsg, HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        filterChain.doFilter(requestToPass, response);
    }

    private boolean isProtected(String servletPath, String requestUri) {
        if (properties.getProtectedPaths() == null) {
            return false;
        }
        for (String pattern : properties.getProtectedPaths()) {
            if (pathMatcher.match(pattern, servletPath) || pathMatcher.match(pattern, requestUri)) {
                return true;
            }
        }
        return false;
    }

    private boolean isExcluded(String servletPath, String requestUri) {
        if (properties.getExcludedPaths() == null) {
            return false;
        }
        for (String pattern : properties.getExcludedPaths()) {
            if (pathMatcher.match(pattern, servletPath) || pathMatcher.match(pattern, requestUri)) {
                return true;
            }
        }
        return false;
    }

    private String extractTokenFromHeaders(HttpServletRequest request) {
        if (properties.getHeaders() != null) {
            for (String headerName : properties.getHeaders()) {
                String value = request.getHeader(headerName);
                if (value != null && !value.isBlank()) {
                    return value.trim();
                }
            }
        }
        return null;
    }

    private String extractTokenFromParams(HttpServletRequest request) {
        String[] paramNames = {"cf-turnstile-response", "turnstile-token", "turnstileToken", "token"};
        for (String param : paramNames) {
            String value = request.getParameter(param);
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private boolean isJsonRequest(HttpServletRequest request) {
        String contentType = request.getContentType();
        return contentType != null && contentType.toLowerCase().contains(MediaType.APPLICATION_JSON_VALUE);
    }

    private String extractTokenFromBody(byte[] bodyBytes) {
        if (bodyBytes == null || bodyBytes.length == 0) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(bodyBytes);
            String[] fieldNames = {"turnstileToken", "cfTurnstileResponse", "cf-turnstile-response", "turnstile_token", "turnstile", "captchaToken"};
            for (String field : fieldNames) {
                if (root.hasNonNull(field)) {
                    return root.get(field).asText().trim();
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void reject(HttpServletResponse response, String message, int status) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        SingleResponse<Void> body = SingleResponse.error(message, status);
        objectMapper.writeValue(response.getWriter(), body);
    }
}

