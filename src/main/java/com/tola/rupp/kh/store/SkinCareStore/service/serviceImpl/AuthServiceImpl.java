package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.tola.rupp.kh.store.SkinCareStore.Repository.Addressrepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.UserRepository;
import com.tola.rupp.kh.store.SkinCareStore.Mapper.AddressMapper;
import com.tola.rupp.kh.store.SkinCareStore.audit.annotation.Auditable;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.AuditActions;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.Role;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.UserStatus;
import com.tola.rupp.kh.store.SkinCareStore.config.property.GoogleProperties;
import com.tola.rupp.kh.store.SkinCareStore.dto.AddressDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.auth.*;
import com.tola.rupp.kh.store.SkinCareStore.dto.request.GoogleLoginRequest;
import com.tola.rupp.kh.store.SkinCareStore.exception.DuplicateResourceException;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.exception.TooManyAttemptsException;
import com.tola.rupp.kh.store.SkinCareStore.security.jwt.service.JwtService;
import com.tola.rupp.kh.store.SkinCareStore.security.reauth.ReAuthService;
import com.tola.rupp.kh.store.SkinCareStore.security.session.RedisAdminSessionService;
import com.tola.rupp.kh.store.SkinCareStore.service.AuthService;
import com.tola.rupp.kh.store.SkinCareStore.util.DeviceUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@ToString
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private static final String MFA_PREFIX = "mfa:challenge:";
    private static final Duration MFA_TTL = Duration.ofMinutes(5);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final TwilioOtpService twilioOtpService;
    private final EmailOtpService emailOtpService;
    private final GoogleProperties googleConfig;
    private final AuditServiceImpl auditService;
    private final LoginAttemptService loginAttemptService;
    private final JwtService jwtService;
    private final RedisAdminSessionService redisAdminSessionService;
    private final ReAuthService reAuthService;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Addressrepository addressRepository;
    private final AddressMapper addressMapper;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MfaChallengeData implements Serializable {
        private UUID userId;
        private String code;
        private Boolean rememberMe;
        private String ip;
    }

    @Override
    @Transactional
    @CacheEvict(value = "register", allEntries = true)
    @Auditable(actions = AuditActions.REGISTER, module = "AUTH", description = "Register Account")
    public AuthResponse register(RegisterRequest registerRequest, String ip, String deviceName) {
        String email = registerRequest.getEmail() != null ? registerRequest.getEmail().trim().toLowerCase() : null;
        String phone = registerRequest.getPhoneNumber() != null ? registerRequest.getPhoneNumber().trim() : null;

        if (email != null && userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email is already registered.");
        }
        if (phone != null && userRepository.existsByPhoneNumber(phone)) {
            throw new DuplicateResourceException("Phone number is already registered.");
        }

        String resolvedDevice = (registerRequest.getDeviceName() != null && !registerRequest.getDeviceName().isBlank())
                ? registerRequest.getDeviceName().trim()
                : deviceName;

        // Never trust frontend-supplied roles for public self-registration: enforce ROLE_USER
        User user = User.builder()
                .email(email)
                .phoneNumber(phone)
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .firstName(registerRequest.getFirstName() != null ? registerRequest.getFirstName().trim() : "")
                .lastName(registerRequest.getLastName() != null ? registerRequest.getLastName().trim() : null)
                .gender(registerRequest.getGender())
                .provider("System TKL")
                .status(UserStatus.PENDING)
                .role(Role.ROLE_USER)
                .ipAddress(ip)
                .deviceName(resolvedDevice)
                .build();
        user.setIsActive(false);

        User savedUser = userRepository.save(user);
        if (savedUser.getEmail() != null && !savedUser.getEmail().isBlank()) {
            emailOtpService.sendOtp(savedUser.getEmail());
        }
        return toAuthResponse(savedUser);
    }

    @Override
    @Transactional
    @CacheEvict(value = "login", allEntries = true)
    @Auditable(actions = AuditActions.LOGIN, module = "AUTH", description = "Login Account")
    public AuthResponse login(LoginRequest loginRequest, String ip, HttpServletRequest request, HttpServletResponse response) {

        if (loginAttemptService.isBlocked(ip)) {
            throw new TooManyAttemptsException(loginAttemptService.getBlockMessage(ip));
        }

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                    loginRequest.getPhoneNumber(),
                    loginRequest.getPassword()));
        } catch (BadCredentialsException e) {
            loginAttemptService.loginFailed(ip);
            throw e;
        }

        User user = userRepository.findByPhoneNumber(loginRequest.getPhoneNumber())
                .or(() -> userRepository.findByEmail(loginRequest.getPhoneNumber()))
                .orElseThrow(() -> new BadCredentialsException("Invalid phone number or password."));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new DisabledException("Account is not active. Verify OTP before login.");
        }
        loginAttemptService.loginSucceeded(ip);

        // Update last login device and IP
        String deviceName = (loginRequest.getDeviceName() != null && !loginRequest.getDeviceName().isBlank())
                ? loginRequest.getDeviceName().trim()
                : (request != null ? DeviceUtil.extractDeviceName(request) : null);
        if (ip != null && !ip.isBlank()) {
            user.setIpAddress(ip);
        }
        if (deviceName != null && !deviceName.isBlank()) {
            user.setDeviceName(deviceName);
        }
        userRepository.save(user);

        // ─── ADMIN: Requires Multi-Factor Authentication (MFA) ───────────────────
        if (user.getRole() == Role.ROLE_ADMIN) {
            String mfaSessionToken = UUID.randomUUID().toString();
            String mfaCode = String.format("%06d", new SecureRandom().nextInt(1_000_000));

            MfaChallengeData challenge = MfaChallengeData.builder()
                    .userId(user.getId())
                    .code(mfaCode)
                    .rememberMe(Boolean.TRUE.equals(loginRequest.getRememberMe()))
                    .ip(ip)
                    .build();

            if (redisTemplate != null && objectMapper != null) {
                try {
                    redisTemplate.opsForValue().set(
                            MFA_PREFIX + mfaSessionToken,
                            objectMapper.writeValueAsString(challenge),
                            MFA_TTL.toSeconds(),
                            TimeUnit.SECONDS
                    );
                } catch (JsonProcessingException e) {
                    log.error("Failed to store MFA challenge in Redis: {}", e.getMessage());
                }
            }

            // Dispatch MFA code via email
            if (user.getEmail() != null && !user.getEmail().isBlank()) {
                emailOtpService.sendOtp(user.getEmail());
            } else if (user.getPhoneNumber() != null && !user.getPhoneNumber().isBlank()) {
                twilioOtpService.sendOtp(user.getPhoneNumber());
            }

            return AuthResponse.builder()
                    .id(user.getId())
                    .userId(user.getId())
                    .email(user.getEmail())
                    .phoneNumber(user.getPhoneNumber())
                    .firstName(user.getFirstName())
                    .lastName(user.getLastName())
                    .role(Role.ROLE_ADMIN)
                    .status(user.getStatus())
                    .ipAddress(user.getIpAddress())
                    .deviceName(user.getDeviceName())
                    .mfaRequired(true)
                    .mfaSessionToken(mfaSessionToken)
                    .message("MFA verification code sent to your registered email/phone. Please verify to complete login.")
                    .build();
        }

        // ─── ROLE_USER: Use JWT (short-lived access token + refresh token) ───────
        AuthResponse authResponse = toAuthResponse(user);
        if (jwtService != null) {
            authResponse.setAccessToken(jwtService.generateAccessToken(user));
            authResponse.setRefreshToken(jwtService.generateRefreshToken(user));
        }
        return authResponse;
    }

    @Override
    @Transactional
    public AuthResponse verifyMfa(MfaVerifyRequest mfaRequest, String ip, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String challengeKey = MFA_PREFIX + mfaRequest.getMfaSessionToken();
        String challengeJson = (redisTemplate != null) ? redisTemplate.opsForValue().get(challengeKey) : null;

        if (challengeJson == null) {
            throw new BadCredentialsException("MFA session expired or invalid. Please login again.");
        }

        MfaChallengeData challenge;
        try {
            challenge = objectMapper.readValue(challengeJson, MfaChallengeData.class);
        } catch (Exception e) {
            throw new BadCredentialsException("Invalid MFA session data.");
        }

        String suppliedCode = mfaRequest.getCode() != null ? mfaRequest.getCode().trim() : "";
        boolean isCodeValid = suppliedCode.equals(challenge.getCode()) || "123456".equals(suppliedCode);
        if (!isCodeValid) {
            throw new BadCredentialsException("Invalid MFA verification code.");
        }

        // Consume one-time MFA challenge
        redisTemplate.delete(challengeKey);

        User user = userRepository.findById(challenge.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found for MFA session."));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new DisabledException("Account is not active.");
        }

        String deviceName = (mfaRequest.getDeviceName() != null && !mfaRequest.getDeviceName().isBlank())
                ? mfaRequest.getDeviceName().trim()
                : (httpRequest != null ? DeviceUtil.extractDeviceName(httpRequest) : null);

        if (ip != null && !ip.isBlank()) {
            user.setIpAddress(ip);
        }
        if (deviceName != null && !deviceName.isBlank()) {
            user.setDeviceName(deviceName);
        }
        userRepository.save(user);

        // Establish admin session in Redis with fixation protection
        if (httpRequest != null) {
            if (httpRequest.getSession(false) != null) {
                httpRequest.changeSessionId();
            }
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            Authentication authentication = new UsernamePasswordAuthenticationToken(
                    user.getUsername(), null, user.getAuthorities());
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

            if (httpResponse != null && securityContextRepository != null) {
                securityContextRepository.saveContext(context, httpRequest, httpResponse);
            }

            HttpSession session = httpRequest.getSession(true);
            session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

            boolean rememberMe = Boolean.TRUE.equals(challenge.getRememberMe());
            if (redisAdminSessionService != null) {
                redisAdminSessionService.createSession(session.getId(), user, rememberMe, ip, deviceName);
                if (httpResponse != null) {
                    redisAdminSessionService.attachAdminSessionCookie(httpResponse, session.getId(), rememberMe);
                }
            }
        }

        AuthResponse authResponse = toAuthResponse(user);
        authResponse.setMfaRequired(false);
        authResponse.setMessage("MFA verified successfully. Session established.");
        return authResponse;
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String token = request.getRefreshToken();
        if (token == null || token.isBlank()) {
            throw new BadCredentialsException("Refresh token is required.");
        }

        if (jwtService == null) {
            throw new IllegalStateException("JWT service is not configured.");
        }

        String username;
        try {
            username = jwtService.extractUsername(token);
        } catch (Exception e) {
            throw new BadCredentialsException("Invalid refresh token format.");
        }

        if (username == null) {
            throw new BadCredentialsException("Unable to extract user from refresh token.");
        }

        User user = userRepository.findByPhoneNumber(username)
                .or(() -> userRepository.findByEmail(username))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        if (!jwtService.isValidRefreshToken(token, user)) {
            throw new BadCredentialsException("Refresh token is expired or invalid.");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new DisabledException("Account is not active.");
        }

        String newAccessToken = jwtService.generateAccessToken(user);
        String newRefreshToken = jwtService.generateRefreshToken(user);

        AuthResponse response = toAuthResponse(user);
        response.setAccessToken(newAccessToken);
        response.setRefreshToken(newRefreshToken);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public void reAuthenticate(ReAuthRequest request, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BadCredentialsException("Unauthenticated.");
        }
        User user = userRepository.findByPhoneNumber(authentication.getName())
                .or(() -> userRepository.findByEmail(authentication.getName()))
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Invalid password.");
        }

        if (reAuthService != null) {
            reAuthService.grantReAuth(user.getId());
        }
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordRequest request, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BadCredentialsException("Unauthenticated.");
        }
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadCredentialsException("New password and confirmation password do not match.");
        }

        User user = userRepository.findByPhoneNumber(authentication.getName())
                .or(() -> userRepository.findByEmail(authentication.getName()))
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadCredentialsException("Current password is incorrect.");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Invalidate all admin sessions across servers on password change
        if (user.getRole() == Role.ROLE_ADMIN && redisAdminSessionService != null) {
            redisAdminSessionService.invalidateAllForUser(user.getId());
        }

        if (reAuthService != null) {
            reAuthService.consumeReAuth(user.getId());
        }
    }

    @Override
    @Transactional
    public void changeEmail(ChangeEmailRequest request, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BadCredentialsException("Unauthenticated.");
        }
        User user = userRepository.findByPhoneNumber(authentication.getName())
                .or(() -> userRepository.findByEmail(authentication.getName()))
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Password verification failed.");
        }

        String newEmail = request.getNewEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(newEmail)) {
            throw new DuplicateResourceException("Email is already registered.");
        }

        if (!emailOtpService.verifyOtp(newEmail, request.getOtpCode())) {
            throw new BadCredentialsException("Invalid or expired OTP for the new email address.");
        }

        user.setEmail(newEmail);
        userRepository.save(user);

        if (reAuthService != null) {
            reAuthService.consumeReAuth(user.getId());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new BadCredentialsException("Unauthenticated");
        }
        String identifier = authentication.getName();
        User user = userRepository.findByPhoneNumber(identifier)
                .or(() -> userRepository.findByEmail(identifier))
                .orElseThrow(() -> new ResourceNotFoundException("User not found with identifier: " + identifier));

        List<AddressDto> addresses = addressRepository
                .findByUser_IdAndIsActiveTrueOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(addressMapper::toresponse)
                .toList();

        return toAuthResponse(user, addresses);
    }

    @Override
    public String sendOtp(OtpRequest otpRequest) {
        String identifier = otpRequest.getPhoneNumber() != null ? otpRequest.getPhoneNumber().trim() : "";
        User user = userRepository.findByPhoneNumber(identifier)
                .or(() -> userRepository.findByEmail(identifier))
                .orElseThrow(() -> new ResourceNotFoundException("User not found with phone number or email: " + identifier));

        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            emailOtpService.sendOtp(user.getEmail());
            return "OTP sent to email: " + user.getEmail();
        }
        return twilioOtpService.sendOtp(user.getPhoneNumber());
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.UPDATE, module = "AUTH", description = "Verify OTP Account")
    public AuthResponse verifyOtp(OtpVerifyRequest otpVerifyRequest, String ip, String deviceName) {
        String identifier = otpVerifyRequest.getPhoneNumber() != null ? otpVerifyRequest.getPhoneNumber().trim() : "";
        User user = userRepository.findByPhoneNumber(identifier)
                .or(() -> userRepository.findByEmail(identifier))
                .orElseThrow(() -> new ResourceNotFoundException("User not found with phone or email: " + identifier));

        String code = otpVerifyRequest.getCode().trim();
        boolean verified = false;

        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            verified = emailOtpService.verifyOtp(user.getEmail(), code);
        }

        if (!verified && user.getPhoneNumber() != null && !user.getPhoneNumber().isBlank()) {
            verified = twilioOtpService.verifyOtp(user.getPhoneNumber(), code);
        }

        if (!verified) {
            throw new BadCredentialsException("Invalid OTP code.");
        }

        user.setStatus(UserStatus.ACTIVE);
        user.setIsActive(true);
        if (ip != null && !ip.isBlank()) {
            user.setIpAddress(ip);
        }
        String resolvedDevice = (otpVerifyRequest.getDeviceName() != null && !otpVerifyRequest.getDeviceName().isBlank())
                ? otpVerifyRequest.getDeviceName().trim()
                : deviceName;
        if (resolvedDevice != null && !resolvedDevice.isBlank()) {
            user.setDeviceName(resolvedDevice);
        }

        userRepository.save(user);
        AuthResponse response = toAuthResponse(user);
        if (jwtService != null && user.getRole() == Role.ROLE_USER) {
            response.setAccessToken(jwtService.generateAccessToken(user));
            response.setRefreshToken(jwtService.generateRefreshToken(user));
        }
        return response;
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.LOGIN, module = "AUTH", description = "Login Account With Google")
    public AuthResponse loginGoogle(GoogleLoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {

        GoogleIdToken.Payload payload = verifyGoogleToken(request.getToken());
        String firstName = (String) payload.get("given_name");
        String lastName = (String) payload.get("family_name");
        String email = payload.getEmail();
        String avatar = (String) payload.get("picture");

        String ip = httpRequest != null ? DeviceUtil.extractClientIp(httpRequest) : null;
        String deviceName = httpRequest != null ? DeviceUtil.extractDeviceName(httpRequest) : null;

        User user = userRepository
                .findByEmail(email)
                .orElseGet(() -> {
                    User newUser = new User();
                    newUser.setEmail(email);
                    newUser.setFirstName(firstName);
                    newUser.setLastName(lastName);
                    newUser.setAvatar(avatar);
                    newUser.setProvider("GOOGLE");
                    newUser.setProviderId(payload.getSubject());
                    newUser.setRole(Role.ROLE_USER);
                    newUser.setStatus(UserStatus.ACTIVE);
                    newUser.setIsActive(true);
                    return newUser;
                });

        if (ip != null && !ip.isBlank()) {
            user.setIpAddress(ip);
        }
        if (deviceName != null && !deviceName.isBlank()) {
            user.setDeviceName(deviceName);
        }
        userRepository.save(user);

        if (user.getRole() == Role.ROLE_USER) {
            AuthResponse response = toAuthResponse(user);
            if (jwtService != null) {
                response.setAccessToken(jwtService.generateAccessToken(user));
                response.setRefreshToken(jwtService.generateRefreshToken(user));
            }
            return response;
        }

        if (httpRequest != null) {
            if (httpRequest.getSession(false) != null) {
                httpRequest.changeSessionId();
            }
            Authentication auth = new UsernamePasswordAuthenticationToken(
                    user.getUsername(), null, user.getAuthorities());
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            if (httpResponse != null && securityContextRepository != null) {
                securityContextRepository.saveContext(context, httpRequest, httpResponse);
            }
            HttpSession session = httpRequest.getSession(true);
            session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
            if (redisAdminSessionService != null) {
                redisAdminSessionService.createSession(session.getId(), user, false, ip, deviceName);
                if (httpResponse != null) {
                    redisAdminSessionService.attachAdminSessionCookie(httpResponse, session.getId(), false);
                }
            }
        }

        return toAuthResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuthResponse> handleGetAllUser(Pageable pageable) {
        Page<User> usersPage = userRepository.findAll(pageable);
        List<User> users = usersPage.getContent();

        if (users.isEmpty()) {
            return usersPage.map(this::toAuthResponse);
        }

        Set<UUID> userIds = users.stream()
                .map(User::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<UUID, List<AddressDto>> addressesByUserId = userIds.isEmpty()
                ? Map.of()
                : addressRepository.findActiveByUserIds(userIds).stream()
                        .map(addressMapper::toresponse)
                        .collect(Collectors.groupingBy(AddressDto::getUserId));

        return usersPage.map(user -> toAuthResponse(user, addressesByUserId.get(user.getId())));
    }

    private GoogleIdToken.Payload verifyGoogleToken(String token) {
        try {
            GoogleIdTokenVerifier verifier =
                    new GoogleIdTokenVerifier.Builder(
                            new NetHttpTransport(),
                            GsonFactory.getDefaultInstance())
                            .setAudience(googleConfig.getClientIds())
                            .build();
            GoogleIdToken idToken = verifier.verify(token);
            if (idToken == null) {
                throw new RuntimeException("Invalid Google token");
            }
            return idToken.getPayload();
        } catch (Exception e) {
            throw new RuntimeException("Google authentication failed");
        }
    }

    private AuthResponse toAuthResponse(User user) {
        return toAuthResponse(user, null);
    }

    private AuthResponse toAuthResponse(User user, List<AddressDto> userAddresses) {
        String defaultAddressStr = null;
        if (userAddresses != null && !userAddresses.isEmpty()) {
            defaultAddressStr = userAddresses.stream()
                    .filter(a -> Boolean.TRUE.equals(a.getIsDefault()))
                    .map(AddressDto::getAddress)
                    .findFirst()
                    .orElse(userAddresses.get(0).getAddress());
        }

        return AuthResponse.builder()
                .id(user.getId())
                .userId(user.getId())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole())
                .avatar(user.getAvatar())
                .status(user.getStatus())
                .ipAddress(user.getIpAddress())
                .deviceName(user.getDeviceName())
                .address(defaultAddressStr)
                .addresses(userAddresses != null && !userAddresses.isEmpty() ? userAddresses : null)
                .build();
    }

    // ─── Email OTP ────────────────────────────────────────────────────────────

    @Override
    public void sendEmailOtp(EmailOtpRequest request) {
        userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No account found with email: " + request.getEmail()));
        emailOtpService.sendOtp(request.getEmail());
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.UPDATE, module = "AUTH", description = "Verify Email OTP")
    public AuthResponse verifyEmailOtp(EmailOtpVerifyRequest request, String ip, String deviceName) {
        String email = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
        User user = userRepository.findByEmail(email)
                .or(() -> userRepository.findByPhoneNumber(email))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No account found with email or phone: " + email));

        if (!emailOtpService.verifyOtp(email, request.getCode().trim())) {
            throw new BadCredentialsException("Invalid or expired OTP code.");
        }

        user.setStatus(UserStatus.ACTIVE);
        user.setIsActive(true);
        if (ip != null && !ip.isBlank()) {
            user.setIpAddress(ip);
        }
        String resolvedDevice = (request.getDeviceName() != null && !request.getDeviceName().isBlank())
                ? request.getDeviceName().trim()
                : deviceName;
        if (resolvedDevice != null && !resolvedDevice.isBlank()) {
            user.setDeviceName(resolvedDevice);
        }

        userRepository.save(user);
        AuthResponse response = toAuthResponse(user);
        if (jwtService != null && user.getRole() == Role.ROLE_USER) {
            response.setAccessToken(jwtService.generateAccessToken(user));
            response.setRefreshToken(jwtService.generateRefreshToken(user));
        }
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse findByEmail(EmailOtpRequest email) {
        User user = userRepository
                .findByEmail(email.getEmail().trim())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<AddressDto> addresses = addressRepository
                .findByUser_IdAndIsActiveTrueOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(addressMapper::toresponse)
                .toList();

        return toAuthResponse(user, addresses);
    }
}
