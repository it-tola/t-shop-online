package com.it_tola.tola_store.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.it_tola.tola_store.security.turnstile.TurnstileFilter;
import com.it_tola.tola_store.security.turnstile.TurnstileProperties;
import com.it_tola.tola_store.security.turnstile.TurnstileService;
import com.it_tola.tola_store.security.turnstile.TurnstileVerifyResponse;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TurnstileFilterTest {

    @Mock
    private TurnstileService turnstileService;

    @Mock
    private FilterChain filterChain;

    private TurnstileProperties properties;
    private ObjectMapper objectMapper;
    private TurnstileFilter filter;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        properties = new TurnstileProperties();
        properties.setEnabled(true);
        properties.setProtectedPaths(List.of("/auth/login", "/auth/register", "/auth/otp/**"));
        properties.setExcludedPaths(List.of("/auth/csrf", "/security/public-key"));
        properties.setMethods(List.of("POST", "PUT", "PATCH"));
        properties.setHeaders(List.of("CF-Turnstile-Response", "X-Turnstile-Token"));

        filter = new TurnstileFilter(properties, turnstileService, objectMapper);
    }

    @Test
    @DisplayName("When Turnstile is disabled in yml, request passes without check")
    void doFilter_whenDisabled_passes() throws Exception {
        properties.setEnabled(false);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.setServletPath("/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(turnstileService);
    }

    @Test
    @DisplayName("CORS OPTIONS preflight request passes without check")
    void doFilter_optionsMethod_passes() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/auth/login");
        request.setServletPath("/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(turnstileService);
    }

    @Test
    @DisplayName("GET request to protected path passes without check (methods in yml only enforce POST/PUT)")
    void doFilter_getMethod_passes() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/auth/login");
        request.setServletPath("/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(turnstileService);
    }

    @Test
    @DisplayName("Excluded path configured in yml passes without token")
    void doFilter_excludedPath_passes() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/csrf");
        request.setServletPath("/auth/csrf");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(turnstileService);
    }

    @Test
    @DisplayName("Unprotected path passes without token")
    void doFilter_unprotectedPath_passes() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/cart/add");
        request.setServletPath("/cart/add");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(turnstileService);
    }

    @Test
    @DisplayName("Protected path with missing token returns 400 Bad Request")
    void doFilter_protectedPath_missingToken_returns400() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.setServletPath("/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentAsString()).contains("Turnstile verification token is required");
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    @DisplayName("Protected path with valid token in CF-Turnstile-Response header passes")
    void doFilter_protectedPath_validHeaderToken_passes() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.setServletPath("/auth/login");
        request.addHeader("CF-Turnstile-Response", "valid-turnstile-token-123");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(turnstileService.verifyDetailed(eq("valid-turnstile-token-123"), anyString()))
                .thenReturn(TurnstileVerifyResponse.builder().success(true).build());

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("Protected path with valid token in JSON body passes")
    void doFilter_protectedPath_validBodyToken_passes() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.setServletPath("/auth/login");
        request.setContentType(MediaType.APPLICATION_JSON_VALUE);
        request.setContent("""
                {
                  "phoneNumber": "012345678",
                  "password": "Password123!",
                  "turnstileToken": "valid-body-token-456"
                }
                """.getBytes());
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(turnstileService.verifyDetailed(eq("valid-body-token-456"), anyString()))
                .thenReturn(TurnstileVerifyResponse.builder().success(true).build());

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(any(), eq(response));
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("Protected path with invalid token returns 400 Bad Request")
    void doFilter_protectedPath_invalidToken_returns400() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.setServletPath("/auth/login");
        request.addHeader("CF-Turnstile-Response", "invalid-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(turnstileService.verifyDetailed(eq("invalid-token"), anyString()))
                .thenReturn(TurnstileVerifyResponse.builder()
                        .success(false)
                        .errorCodes(List.of("invalid-input-response"))
                        .build());

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentAsString()).contains("Turnstile verification failed");
        assertThat(response.getContentAsString()).contains("invalid-input-response");
        verify(filterChain, never()).doFilter(any(), any());
    }
}
