package com.tola.rupp.kh.store.SkinCareStore.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tola.rupp.kh.store.SkinCareStore.data.MultipleResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.auth.*;
import com.tola.rupp.kh.store.SkinCareStore.dto.auth.EmailOtpRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.auth.EmailOtpVerifyRequest;
import com.tola.rupp.kh.store.SkinCareStore.security.ratelimit.RateLimit;
import com.tola.rupp.kh.store.SkinCareStore.data.SingleResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.request.GoogleLoginRequest;
import com.tola.rupp.kh.store.SkinCareStore.service.AuthService;
import com.tola.rupp.kh.store.SkinCareStore.service.PayloadDecryptionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final PayloadDecryptionService payloadDecryptionService;
    private final ObjectMapper objectMapper;

    @PostMapping("register")
    @RateLimit(capacity = 5, refillTokens = 5, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest registerRequest) {
        return ResponseEntity.ok(SingleResponse.success("Registered successfully. Verify OTP before login.", authService.register(registerRequest)));
    }

    /**
     * Authenticates a user using an encrypted login request.
     *
     * <p>The encrypted payload is decrypted, converted into an
     * {@link AuthResponse}, and passed to the authentication service.
     * The client's IP address is also extracted for authentication
     * or security-related purposes.</p>
     *
     * @param loginRequest encrypted login request containing the payload
     * @param request HTTP servlet request used to obtain the client's IP address
     * @return a {@link ResponseEntity} containing the authentication response
     * @throws Exception if the encrypted payload cannot be decrypted
     *         or the decrypted JSON cannot be deserialized
     */
    @PostMapping("/login")
    public ResponseEntity<SingleResponse<AuthResponse>> login(@RequestBody @Valid EncryptedRequestDto loginRequest, HttpServletRequest request) throws Exception {
        // 1. Decrypt and CAPTURE the plaintext (decrypt() now returns
        //    String instead of void -- that was the whole bug).
        String plaintextJson = payloadDecryptionService.decrypt(loginRequest.getPayload());

        // 2. Deserialize the real, decrypted JSON into SupplierDto.
        LoginRequest authResponse = objectMapper.readValue(plaintextJson, LoginRequest.class);
        String ip = extractClientIp(request);
        return ResponseEntity.ok(SingleResponse.success("Login Successfully",authService.login(authResponse, ip)));
    }

    private String extractClientIp(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader == null || xfHeader.isEmpty()) {
            return request.getRemoteAddr();
        }
        return xfHeader.split(",")[0].trim();
    }

    @PostMapping("otp/send")
    @RateLimit(capacity = 3, refillTokens = 3, refillSeconds = 300)
    public ResponseEntity<SingleResponse<String>> sendOtp(@Valid @RequestBody OtpRequest otpRequest) {
        String mockOtp = authService.sendOtp(otpRequest);
        return ResponseEntity.ok(SingleResponse.success("OTP sent successfully.", mockOtp));
    }

    @PostMapping("otp/verify")
    @RateLimit(capacity = 5, refillTokens = 5, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<Void>> verifyOtp(@Valid @RequestBody OtpVerifyRequest otpVerifyRequest) {
        authService.verifyOtp(otpVerifyRequest);
        return ResponseEntity.ok(SingleResponse.success("OTP verified successfully.", null));
    }

    // ─── Email OTP ────────────────────────────────────────────────────────────

    @PostMapping("otp/email/send")
    @RateLimit(capacity = 3, refillTokens = 3, refillSeconds = 300)
    public ResponseEntity<SingleResponse<Void>> sendEmailOtp(@Valid @RequestBody EmailOtpRequest request) {
        authService.sendEmailOtp(request);
        return ResponseEntity.ok(SingleResponse.success("OTP sent to " + request.getEmail() + ". Valid for 5 minutes.", null));
    }

    @PostMapping("otp/email/verify")
    @RateLimit(capacity = 5, refillTokens = 5, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<Void>> verifyEmailOtp(@Valid @RequestBody EmailOtpVerifyRequest request) {
        authService.verifyEmailOtp(request);
        return ResponseEntity.ok(SingleResponse.success("Email OTP verified. Account is now active.", null));
    }

    @PostMapping("/google")
    @RateLimit(capacity = 5, refillTokens = 5, refillSeconds = 60, keyType = RateLimit.KeyType.IP)
    public ResponseEntity<SingleResponse<AuthResponse>> googleLogin(@RequestBody GoogleLoginRequest request){
        return ResponseEntity.ok(SingleResponse.success("signIn with google successfully",authService.loginGoogle(request)));
    }

    @GetMapping("/viewAll")
    public ResponseEntity<MultipleResponse<AuthResponse>> getAllUser(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size){
        PageRequest pageRequest = PageRequest.of(page, size);
        Page<AuthResponse> allUser = authService.handleGetAllUser(pageRequest);
        return ResponseEntity.ok(MultipleResponse.success("Get User Successfully",allUser));
    }

    @PostMapping("/find-user")
    public ResponseEntity<SingleResponse<AuthResponse>> getUserByemail(@RequestBody @Validated EmailOtpRequest email){

        return ResponseEntity
                .ok(SingleResponse
                .success("Find User successfully", authService.findByEmail(email)));
    }

}
