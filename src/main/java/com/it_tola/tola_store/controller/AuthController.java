package com.it_tola.tola_store.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.it_tola.tola_store.data.MultipleResponse;
import com.it_tola.tola_store.data.SingleResponse;
import com.it_tola.tola_store.dto.auth.*;
import com.it_tola.tola_store.dto.request.GoogleLoginRequest;
import com.it_tola.tola_store.security.ratelimit.RateLimit;
import com.it_tola.tola_store.security.session.RedisAdminSessionService;
import com.it_tola.tola_store.service.AuthService;
import com.it_tola.tola_store.service.PayloadDecryptionService;
import com.it_tola.tola_store.util.DeviceUtil;
import com.it_tola.tola_store.util.EncryptedPayloadHelper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final PayloadDecryptionService payloadDecryptionService;
    private final ObjectMapper objectMapper;
    private final RedisAdminSessionService redisAdminSessionService;
    private final EncryptedPayloadHelper encryptedPayloadHelper;

    /**
     * Registers a new account. Accepts both encrypted payload and plain JSON.
     */
    @PostMapping("register")
    @RateLimit(capacity = 5, refillTokens = 5, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<AuthResponse>> register(
            @RequestBody String rawBody,
            HttpServletRequest request) throws Exception {

        RegisterRequest registerRequest = encryptedPayloadHelper.parseRequestBody(rawBody, RegisterRequest.class, request);
        String ip = DeviceUtil.extractClientIp(request);
        String deviceName = (registerRequest.getDeviceName() != null && !registerRequest.getDeviceName().isBlank())
                ? registerRequest.getDeviceName().trim()
                : DeviceUtil.extractDeviceName(request);

        return ResponseEntity.ok(SingleResponse.success(
                "Registered successfully. Verify OTP before login.",
                authService.register(registerRequest, ip, deviceName)));
    }

    /**
     * Authenticates a user using either an encrypted login payload or plain JSON LoginRequest.
     * Establishes an authenticated session for Admin, or returns JWT tokens for User.
     */
    @PostMapping("/login")
    public ResponseEntity<SingleResponse<AuthResponse>> login(
            @RequestBody String rawBody,
            HttpServletRequest request,
            HttpServletResponse response) throws Exception {

        LoginRequest loginRequest = encryptedPayloadHelper.parseRequestBody(rawBody, LoginRequest.class, request);
        if (loginRequest == null || loginRequest.getPhoneNumber() == null || loginRequest.getPassword() == null) {
            throw new BadCredentialsException("Phone number and password are required.");
        }

        String ip = DeviceUtil.extractClientIp(request);
        AuthResponse authResponse = authService.login(loginRequest, ip, request, response);
        return ResponseEntity.ok(SingleResponse.success("Login Successfully", authResponse));
    }

    /**
     * Returns the safe profile and role of the currently authenticated user.
     */
    @GetMapping("/me")
    public ResponseEntity<SingleResponse<AuthResponse>> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(SingleResponse.error("Unauthenticated", HttpStatus.UNAUTHORIZED.value()));
        }
        AuthResponse userResponse = authService.getCurrentUser(authentication);
        return ResponseEntity.ok(SingleResponse.success("Current user profile retrieved successfully", userResponse));
    }

    /**
     * Invalidates the HTTP session and clears the security context.
     * Invalidates in Redis and removes admin cookie.
     */
    @PostMapping("/logout")
    public ResponseEntity<SingleResponse<Void>> logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        if (authentication != null) {
            new SecurityContextLogoutHandler().logout(request, response, authentication);
        }
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            if (redisAdminSessionService != null) {
                redisAdminSessionService.invalidate(session.getId());
            }
            session.invalidate();
        }
        if (redisAdminSessionService != null) {
            redisAdminSessionService.attachClearAdminSessionCookie(response);
        }
        return ResponseEntity.ok(SingleResponse.success("Logged out successfully", null));
    }

    /**
     * Completes Multi-Factor Authentication (MFA) for Admin accounts.
     * Accepts encrypted payload or plain JSON.
     */
    @PostMapping("/mfa/verify")
    @RateLimit(capacity = 5, refillTokens = 5, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<AuthResponse>> verifyMfa(
            @RequestBody String rawBody,
            HttpServletRequest request,
            HttpServletResponse response) throws Exception {

        MfaVerifyRequest mfaVerifyRequest = encryptedPayloadHelper.parseRequestBody(rawBody, MfaVerifyRequest.class, request);
        String ip = DeviceUtil.extractClientIp(request);
        AuthResponse authResponse = authService.verifyMfa(mfaVerifyRequest, ip, request, response);
        return ResponseEntity.ok(SingleResponse.success("MFA verified successfully.", authResponse));
    }

    /**
     * Refreshes JWT tokens for ROLE_USER clients. Accepts encrypted payload or plain JSON.
     */
    @PostMapping("/refresh")
    @RateLimit(capacity = 10, refillTokens = 10, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<AuthResponse>> refreshToken(
            @RequestBody String rawBody,
            HttpServletRequest request) throws Exception {

        RefreshTokenRequest refreshTokenRequest = encryptedPayloadHelper.parseRequestBody(rawBody, RefreshTokenRequest.class, request);
        AuthResponse authResponse = authService.refreshToken(refreshTokenRequest);
        return ResponseEntity.ok(SingleResponse.success("Token refreshed successfully.", authResponse));
    }

    /**
     * Re-authenticates the current user for sensitive operations (grants 5-minute window).
     * Accepts encrypted payload or plain JSON.
     */
    @PostMapping("/re-authenticate")
    @RateLimit(capacity = 5, refillTokens = 5, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<Void>> reAuthenticate(
            @RequestBody String rawBody,
            HttpServletRequest request,
            Authentication authentication) throws Exception {

        ReAuthRequest reAuthRequest = encryptedPayloadHelper.parseRequestBody(rawBody, ReAuthRequest.class, request);
        authService.reAuthenticate(reAuthRequest, authentication);
        return ResponseEntity.ok(SingleResponse.success("Re-authentication successful. Sensitive operations authorized for 5 minutes.", null));
    }

    /**
     * Changes user password. Requires current password verification.
     * Accepts encrypted payload or plain JSON.
     */
    @PostMapping("/change-password")
    @RateLimit(capacity = 5, refillTokens = 5, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<Void>> changePassword(
            @RequestBody String rawBody,
            HttpServletRequest request,
            Authentication authentication) throws Exception {

        ChangePasswordRequest changePasswordRequest = encryptedPayloadHelper.parseRequestBody(rawBody, ChangePasswordRequest.class, request);
        authService.changePassword(changePasswordRequest, authentication);
        return ResponseEntity.ok(SingleResponse.success("Password changed successfully.", null));
    }

    /**
     * Changes user email address. Requires password verification and OTP verification for the new email.
     * Accepts encrypted payload or plain JSON.
     */
    @PostMapping("/change-email")
    @RateLimit(capacity = 5, refillTokens = 5, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<Void>> changeEmail(
            @RequestBody String rawBody,
            HttpServletRequest request,
            Authentication authentication) throws Exception {

        ChangeEmailRequest changeEmailRequest = encryptedPayloadHelper.parseRequestBody(rawBody, ChangeEmailRequest.class, request);
        authService.changeEmail(changeEmailRequest, authentication);
        return ResponseEntity.ok(SingleResponse.success("Email changed successfully.", null));
    }

    /**
     * Provides the CSRF token and header name for Vue / SPA clients.
     */
    @GetMapping("/csrf")
    public ResponseEntity<SingleResponse<Map<String, String>>> getCsrfToken(HttpServletRequest request) {
        CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        if (csrfToken == null) {
            csrfToken = (CsrfToken) request.getAttribute("_csrf");
        }
        if (csrfToken == null) {
            return ResponseEntity.ok(SingleResponse.success("CSRF token not available", Map.of()));
        }
        return ResponseEntity.ok(SingleResponse.success("CSRF token retrieved", Map.of(
                "token", csrfToken.getToken(),
                "headerName", csrfToken.getHeaderName(),
                "parameterName", csrfToken.getParameterName()
        )));
    }

    @PostMapping("otp/send")
    @RateLimit(capacity = 3, refillTokens = 3, refillSeconds = 300)
    public ResponseEntity<SingleResponse<String>> sendOtp(
            @RequestBody String rawBody,
            HttpServletRequest request) throws Exception {

        OtpRequest otpRequest = encryptedPayloadHelper.parseRequestBody(rawBody, OtpRequest.class, request);
        String mockOtp = authService.sendOtp(otpRequest);
        return ResponseEntity.ok(SingleResponse.success("OTP sent successfully.", mockOtp));
    }

    @PostMapping("otp/verify")
    @RateLimit(capacity = 5, refillTokens = 5, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<AuthResponse>> verifyOtp(
            @RequestBody String rawBody,
            HttpServletRequest request) throws Exception {

        OtpVerifyRequest otpVerifyRequest = encryptedPayloadHelper.parseRequestBody(rawBody, OtpVerifyRequest.class, request);
        String ip = DeviceUtil.extractClientIp(request);
        String deviceName = (otpVerifyRequest.getDeviceName() != null && !otpVerifyRequest.getDeviceName().isBlank())
                ? otpVerifyRequest.getDeviceName().trim()
                : DeviceUtil.extractDeviceName(request);
        AuthResponse response = authService.verifyOtp(otpVerifyRequest, ip, deviceName);
        return ResponseEntity.ok(SingleResponse.success("OTP verified successfully.", response));
    }

    // ─── Email OTP ────────────────────────────────────────────────────────────

    @PostMapping("otp/email/send")
    @RateLimit(capacity = 3, refillTokens = 3, refillSeconds = 300)
    public ResponseEntity<SingleResponse<Void>> sendEmailOtp(
            @RequestBody String rawBody,
            HttpServletRequest request) throws Exception {

        EmailOtpRequest emailOtpRequest = encryptedPayloadHelper.parseRequestBody(rawBody, EmailOtpRequest.class, request);
        authService.sendEmailOtp(emailOtpRequest);
        return ResponseEntity.ok(SingleResponse.success("OTP sent to " + emailOtpRequest.getEmail() + ". Valid for 5 minutes.", null));
    }

    @PostMapping("otp/email/verify")
    @RateLimit(capacity = 5, refillTokens = 5, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<AuthResponse>> verifyEmailOtp(
            @RequestBody String rawBody,
            HttpServletRequest httpRequest) throws Exception {

        EmailOtpVerifyRequest request = encryptedPayloadHelper.parseRequestBody(rawBody, EmailOtpVerifyRequest.class, httpRequest);
        String ip = DeviceUtil.extractClientIp(httpRequest);
        String deviceName = (request.getDeviceName() != null && !request.getDeviceName().isBlank())
                ? request.getDeviceName().trim()
                : DeviceUtil.extractDeviceName(httpRequest);
        AuthResponse response = authService.verifyEmailOtp(request, ip, deviceName);
        return ResponseEntity.ok(SingleResponse.success("Email OTP verified. Account is now active.", response));
    }

    @PostMapping("/google")
    @RateLimit(capacity = 5, refillTokens = 5, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<AuthResponse>> googleLogin(
            @RequestBody String rawBody,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) throws Exception {

        GoogleLoginRequest request = encryptedPayloadHelper.parseRequestBody(rawBody, GoogleLoginRequest.class, httpRequest);
        return ResponseEntity.ok(SingleResponse.success("signIn with google successfully", authService.loginGoogle(request, httpRequest, httpResponse)));
    }

    @GetMapping("/viewAll")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MultipleResponse<AuthResponse>> getAllUser(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        PageRequest pageRequest = PageRequest.of(page, size);
        Page<AuthResponse> allUser = authService.handleGetAllUser(pageRequest);
        return ResponseEntity.ok(MultipleResponse.success("Get User Successfully", allUser));
    }

    @PostMapping("/find-user")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SingleResponse<AuthResponse>> getUserByemail(
            @RequestBody String rawBody,
            HttpServletRequest request) throws Exception {

        EmailOtpRequest email = encryptedPayloadHelper.parseRequestBody(rawBody, EmailOtpRequest.class, request);
        return ResponseEntity.ok(SingleResponse.success("Find User successfully", authService.findByEmail(email)));
    }
}
