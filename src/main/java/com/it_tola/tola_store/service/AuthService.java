package com.it_tola.tola_store.service;

import com.it_tola.tola_store.dto.auth.*;
import com.it_tola.tola_store.dto.request.GoogleLoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;

public interface AuthService {
    AuthResponse register(RegisterRequest registerRequest, String ip, String deviceName);

    default AuthResponse register(RegisterRequest registerRequest) {
        return register(registerRequest, null, null);
    }

    AuthResponse login(LoginRequest loginRequest, String ip, HttpServletRequest request, HttpServletResponse response);

    default AuthResponse login(LoginRequest loginRequest, String ip) {
        return login(loginRequest, ip, null, null);
    }

    AuthResponse getCurrentUser(Authentication authentication);

    String sendOtp(OtpRequest otpRequest);

    AuthResponse verifyOtp(OtpVerifyRequest otpVerifyRequest, String ip, String deviceName);

    default void verifyOtp(OtpVerifyRequest otpVerifyRequest) {
        verifyOtp(otpVerifyRequest, null, null);
    }

    AuthResponse loginGoogle(GoogleLoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse);

    default AuthResponse loginGoogle(GoogleLoginRequest request) {
        return loginGoogle(request, null, null);
    }

    Page<AuthResponse> handleGetAllUser(Pageable pageable);

    void sendEmailOtp(EmailOtpRequest request);

    AuthResponse verifyEmailOtp(EmailOtpVerifyRequest request, String ip, String deviceName);

    default void verifyEmailOtp(EmailOtpVerifyRequest request) {
        verifyEmailOtp(request, null, null);
    }

    AuthResponse findByEmail(EmailOtpRequest emailOtpRequest);

    AuthResponse verifyMfa(MfaVerifyRequest request, String ip, HttpServletRequest httpRequest, HttpServletResponse httpResponse);

    default AuthResponse verifyMfa(MfaVerifyRequest request, String ip) {
        return verifyMfa(request, ip, null, null);
    }

    AuthResponse refreshToken(RefreshTokenRequest request);

    void reAuthenticate(ReAuthRequest request, Authentication authentication);

    void changePassword(ChangePasswordRequest request, Authentication authentication);

    void changeEmail(ChangeEmailRequest request, Authentication authentication);
}
