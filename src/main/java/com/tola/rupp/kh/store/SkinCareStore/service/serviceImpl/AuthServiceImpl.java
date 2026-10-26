package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.tola.rupp.kh.store.SkinCareStore.Repository.UserRepository;
import com.tola.rupp.kh.store.SkinCareStore.audit.annotation.Auditable;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.AuditActions;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.Role;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.UserStatus;
import com.tola.rupp.kh.store.SkinCareStore.config.property.GoogleProperties;
import com.tola.rupp.kh.store.SkinCareStore.exception.TooManyAttemptsException;
import com.tola.rupp.kh.store.SkinCareStore.security.jwt.service.JwtService;
import com.tola.rupp.kh.store.SkinCareStore.dto.request.GoogleLoginRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.auth.RegisterRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.auth.AuthResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.auth.LoginRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.auth.OtpRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.auth.OtpVerifyRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.auth.EmailOtpRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.auth.EmailOtpVerifyRequest;
import com.tola.rupp.kh.store.SkinCareStore.exception.DuplicateResourceException;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;

@Service
@ToString
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TwilioOtpService twilioOtpService;
    private final EmailOtpService  emailOtpService;
    private final GoogleProperties googleConfig;
    private final AuditServiceImpl auditService;
    private final LoginAttemptService loginAttemptService;

    @Override
    @Transactional
    @CacheEvict(value = "register", allEntries = true)
    @Auditable(actions = AuditActions.REGISTER, module = "AUTH", description = "Register Account")
    public AuthResponse register(RegisterRequest registerRequest) {
        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new DuplicateResourceException("Email is already registered.");
        }
        if (userRepository.existsByPhoneNumber(registerRequest.getPhoneNumber())) {
            throw new DuplicateResourceException("Phone number is already registered.");
        }

        User user = User.builder()
                .email(registerRequest.getEmail())
                .phoneNumber(registerRequest.getPhoneNumber())
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .firstName(registerRequest.getFirstName())
                .lastName(registerRequest.getLastName())
                .gender(registerRequest.getGender())
                .provider("System TKL")
                .status(UserStatus.PENDING)
                .role(Role.valueOf(Optional.ofNullable(registerRequest.getRole())
                                .orElse(String.valueOf(Role.ROLE_USER))))
                .build();

        User savedUser = userRepository.save(user);
        twilioOtpService.sendOtp(savedUser.getPhoneNumber());
        return toAuthResponse(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    @CacheEvict(value = "login", allEntries = true)
    @Auditable(actions = AuditActions.LOGIN, module = "AUTH", description = "Login Account")
    public AuthResponse login(LoginRequest loginRequest, String ip) {

        if (loginAttemptService.isBlocked(ip)) {
            throw new TooManyAttemptsException(loginAttemptService.getBlockMessage(ip));
        }

        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                    loginRequest.getPhoneNumber(),
                    loginRequest.getPassword()));
        } catch (BadCredentialsException e) {
            loginAttemptService.loginFailed(ip);
            throw e;
        }

        User user = userRepository.findByPhoneNumber(loginRequest.getPhoneNumber())
                .orElseThrow(() -> new BadCredentialsException("Invalid phone number or password."));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new DisabledException("Account is not active. Verify OTP before login.");
        }
        loginAttemptService.loginSucceeded(ip);
        return toAuthResponse(user);
    }

    @Override
    public String sendOtp(OtpRequest otpRequest) {
        User user = userRepository.findByPhoneNumber(otpRequest.getPhoneNumber())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with phone number: " + otpRequest.getPhoneNumber()));
        return twilioOtpService.sendOtp(user.getPhoneNumber());
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.UPDATE, module = "AUTH", description = "Verify OTP Account")
    public void verifyOtp(OtpVerifyRequest otpVerifyRequest) {
        User user = userRepository.findByPhoneNumber(otpVerifyRequest.getPhoneNumber())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with phone number: " + otpVerifyRequest.getPhoneNumber()));

        if (!twilioOtpService.verifyOtp(user.getPhoneNumber(), otpVerifyRequest.getCode())) {
            throw new BadCredentialsException("Invalid OTP code.");
        }

        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);
    }

    @Override
    @Auditable(actions = AuditActions.LOGIN, module = "AUTH", description = "Login Account With Google")
    public AuthResponse loginGoogle(GoogleLoginRequest request){

        GoogleIdToken.Payload payload = verifyGoogleToken(request.getToken());
        String firstName = (String) payload.get("given_name");
        String lastName = (String) payload.get("family_name");
        String email = payload.getEmail();
        String avatar = (String) payload.get("picture");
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
                            return userRepository.save(newUser);
                        });

        return toAuthResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuthResponse> handleGetAllUser(Pageable pageable) {
        return userRepository.findAll(pageable).map(this::toAuthResponse);
    }

    private GoogleIdToken.Payload verifyGoogleToken(String token){
        try {
            GoogleIdTokenVerifier verifier =
                    new GoogleIdTokenVerifier.Builder(
                            new NetHttpTransport(),
                            GsonFactory.getDefaultInstance())
                            .setAudience(googleConfig.getClientIds())
                            .build();
            GoogleIdToken idToken = verifier.verify(token);
            if(idToken == null){
                throw new RuntimeException("Invalid Google token");
            }
            return idToken.getPayload();
        }catch(Exception e){
            throw new RuntimeException("Google authentication failed");
        }
    }

    private AuthResponse toAuthResponse(User user) {
        return AuthResponse.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole())
                .avatar(user.getAvatar())
                .status(user.getStatus())
                .accessToken(jwtService.generateAccessToken(user))
                .refreshToken(jwtService.generateRefreshToken(user))
                .build();
    }

    // ─── Email OTP ────────────────────────────────────────────────────────────

    @Override
    public void sendEmailOtp(EmailOtpRequest request) {
        // Validate the email belongs to a registered user
        userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No account found with email: " + request.getEmail()));
        emailOtpService.sendOtp(request.getEmail());
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.UPDATE, module = "AUTH", description = "Verify Email OTP")
    public void verifyEmailOtp(EmailOtpVerifyRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No account found with email: " + request.getEmail()));

        if (!emailOtpService.verifyOtp(request.getEmail(), request.getCode())) {
            throw new org.springframework.security.authentication.BadCredentialsException(
                    "Invalid or expired OTP code.");
        }

        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);
    }

    @Override
    public AuthResponse findByEmail(EmailOtpRequest email) {
        User user = userRepository
                .findByEmail(email.getEmail().trim())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return toAuthResponse(user);

    }
}
