package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tola.rupp.kh.store.SkinCareStore.Repository.Addressrepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.UserRepository;
import com.tola.rupp.kh.store.SkinCareStore.Mapper.AddressMapper;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Addresses;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.Role;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.UserStatus;
import com.tola.rupp.kh.store.SkinCareStore.dto.AddressDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.auth.*;
import com.tola.rupp.kh.store.SkinCareStore.exception.DuplicateResourceException;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.exception.TooManyAttemptsException;
import com.tola.rupp.kh.store.SkinCareStore.security.jwt.service.JwtService;
import com.tola.rupp.kh.store.SkinCareStore.security.reauth.ReAuthService;
import com.tola.rupp.kh.store.SkinCareStore.security.session.RedisAdminSessionService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.core.Authentication;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AuthServiceImpl}.
 * <p>
 * NOTE:
 * - `loginGoogle` is intentionally not covered here: it constructs a
 *   `GoogleIdTokenVerifier` internally (not injected), which makes it
 *   effectively untestable in isolation without refactoring the class
 *   to accept a verifier/factory as a dependency. Consider extracting
 *   Google token verification into its own bean (e.g. a `GoogleTokenVerifier`
 *   interface) so it can be mocked.
 * - This test assumes RegisterRequest/LoginRequest/OtpRequest/OtpVerifyRequest
 *   expose standard Lombok-style getters, and that User/AuthResponse expose
 *   builders as used in AuthServiceImpl. Adjust field names if yours differ.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private SecurityContextRepository securityContextRepository;
    @Mock
    private TwilioOtpService twilioOtpService;
//    @Mock
//    private GoogleConfig googleConfig;
    @Mock
    private AuditServiceImpl auditService;
    @Mock
    private LoginAttemptService loginAttemptService;
    @Mock
    private JwtService jwtService;
    @Mock
    private RedisAdminSessionService redisAdminSessionService;
    @Mock
    private ReAuthService reAuthService;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private EmailOtpService emailOtpService;
    @Mock
    private Addressrepository addressRepository;
    @Mock
    private AddressMapper addressMapper;

    @InjectMocks
    private AuthServiceImpl authService;

    @Autowired
    private RegisterRequest registerRequest;

    private LoginRequest loginRequest;
    private User user;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setEmail("jane@example.com");
        registerRequest.setPhoneNumber("+85512345678");
        registerRequest.setPassword("Password123!");
        registerRequest.setFirstName("Jane");
        registerRequest.setLastName("Doe");

        loginRequest = new LoginRequest();
        loginRequest.setPhoneNumber("+85512345678");
        loginRequest.setPassword("Password123!");

        user = User.builder()
                .id(UUID.randomUUID())
                .email("jane@example.com")
                .phoneNumber("+85512345678")
                .firstName("Jane")
                .lastName("Doe")
                .role(Role.ROLE_USER)
                .status(UserStatus.ACTIVE)
                .build();
    }

    // ---------- register ----------

    @Test
    @DisplayName("register: creates user, sends OTP, returns AuthResponse")
    void register_success() {
        when(userRepository.existsByEmail(registerRequest.getEmail())).thenReturn(false);
        when(userRepository.existsByPhoneNumber(registerRequest.getPhoneNumber())).thenReturn(false);
        when(passwordEncoder.encode(registerRequest.getPassword())).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(UUID.randomUUID());
            u.setStatus(UserStatus.PENDING);
            return u;
        });

        AuthResponse response = authService.register(registerRequest);

        assertThat(response).isNotNull();
        assertThat(response.getEmail()).isEqualTo("jane@example.com");
        assertThat(response.getAccessToken()).isNull();
        assertThat(response.getRefreshToken()).isNull();

        verify(emailOtpService).sendOtp("jane@example.com");
        verifyNoInteractions(twilioOtpService);
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("register: throws DuplicateResourceException when email already registered")
    void register_emailAlreadyExists_throws() {
        when(userRepository.existsByEmail(registerRequest.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Email");

        verify(userRepository, never()).save(any());
        verifyNoInteractions(twilioOtpService);
    }

    @Test
    @DisplayName("register: throws DuplicateResourceException when phone number already registered")
    void register_phoneAlreadyExists_throws() {
        when(userRepository.existsByEmail(registerRequest.getEmail())).thenReturn(false);
        when(userRepository.existsByPhoneNumber(registerRequest.getPhoneNumber())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Phone");

        verify(userRepository, never()).save(any());
        verifyNoInteractions(twilioOtpService);
    }

    // ---------- login ----------

    @Test
    @DisplayName("login: authenticates, records success, returns AuthResponse")
    void login_success() {
        String ip = "127.0.0.1";
        when(loginAttemptService.isBlocked(ip)).thenReturn(false);
        when(userRepository.findByPhoneNumber(loginRequest.getPhoneNumber()))
                .thenReturn(Optional.of(user));

        AuthResponse response = authService.login(loginRequest, ip);

        assertThat(response).isNotNull();
        assertThat(response.getPhoneNumber()).isEqualTo("+85512345678");
        assertThat(response.getAccessToken()).isNull();
        assertThat(response.getRefreshToken()).isNull();
        verify(authenticationManager).authenticate(any());
        verify(loginAttemptService).loginSucceeded(ip);
    }

    @Test
    @DisplayName("login: throws TooManyAttemptsException when ip is blocked")
    void login_blockedIp_throws() {
        String ip = "10.0.0.5";
        when(loginAttemptService.isBlocked(ip)).thenReturn(true);
        when(loginAttemptService.getBlockMessage(ip)).thenReturn("Too many attempts, try again later.");

        assertThatThrownBy(() -> authService.login(loginRequest, ip))
                .isInstanceOf(TooManyAttemptsException.class)
                .hasMessage("Too many attempts, try again later.");

        verifyNoInteractions(authenticationManager);
        verify(userRepository, never()).findByPhoneNumber(anyString());
    }

    @Test
    @DisplayName("login: records failed attempt and rethrows on bad credentials")
    void login_badCredentials_recordsFailureAndRethrows() {
        String ip = "127.0.0.1";
        when(loginAttemptService.isBlocked(ip)).thenReturn(false);
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(loginRequest, ip))
                .isInstanceOf(BadCredentialsException.class);

        verify(loginAttemptService).loginFailed(ip);
        verify(userRepository, never()).findByPhoneNumber(anyString());
    }

    @Test
    @DisplayName("login: throws DisabledException when user status is not ACTIVE")
    void login_inactiveUser_throwsDisabled() {
        String ip = "127.0.0.1";
        user.setStatus(UserStatus.PENDING);
        when(loginAttemptService.isBlocked(ip)).thenReturn(false);
        when(userRepository.findByPhoneNumber(loginRequest.getPhoneNumber()))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(loginRequest, ip))
                .isInstanceOf(DisabledException.class)
                .hasMessageContaining("not active");

        verify(loginAttemptService, never()).loginSucceeded(ip);
    }

    // ---------- sendOtp ----------

    @Test
    @DisplayName("sendOtp: delegates to EmailOtpService when user has email")
    void sendOtp_success() {
        OtpRequest otpRequest = new OtpRequest();
        otpRequest.setPhoneNumber("+85512345678");

        when(userRepository.findByPhoneNumber("+85512345678")).thenReturn(Optional.of(user));

        String result = authService.sendOtp(otpRequest);

        assertThat(result).contains("OTP sent to email");
        verify(emailOtpService).sendOtp("jane@example.com");
        verifyNoInteractions(twilioOtpService);
    }

    @Test
    @DisplayName("sendOtp: throws ResourceNotFoundException when user does not exist")
    void sendOtp_userNotFound_throws() {
        OtpRequest otpRequest = new OtpRequest();
        otpRequest.setPhoneNumber("+85599999999");

        when(userRepository.findByPhoneNumber("+85599999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.sendOtp(otpRequest))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(twilioOtpService);
    }

    // ---------- verifyOtp ----------

    @Test
    @DisplayName("verifyOtp: activates user when code is valid")
    void verifyOtp_success() {
        OtpVerifyRequest request = new OtpVerifyRequest();
        request.setPhoneNumber("+85512345678");
        request.setCode("123456");
        user.setStatus(UserStatus.PENDING);

        when(userRepository.findByPhoneNumber("+85512345678")).thenReturn(Optional.of(user));
        when(emailOtpService.verifyOtp("jane@example.com", "123456")).thenReturn(true);
        when(userRepository.save(user)).thenReturn(user);

        authService.verifyOtp(request);

        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("verifyOtp: throws BadCredentialsException when code is invalid")
    void verifyOtp_invalidCode_throws() {
        OtpVerifyRequest request = new OtpVerifyRequest();
        request.setPhoneNumber("+85512345678");
        request.setCode("000000");

        when(userRepository.findByPhoneNumber("+85512345678")).thenReturn(Optional.of(user));
        when(emailOtpService.verifyOtp("jane@example.com", "000000")).thenReturn(false);
        when(twilioOtpService.verifyOtp("+85512345678", "000000")).thenReturn(false);

        assertThatThrownBy(() -> authService.verifyOtp(request))
                .isInstanceOf(BadCredentialsException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("verifyOtp: throws ResourceNotFoundException when user does not exist")
    void verifyOtp_userNotFound_throws() {
        OtpVerifyRequest request = new OtpVerifyRequest();
        request.setPhoneNumber("+85500000000");
        request.setCode("123456");

        when(userRepository.findByPhoneNumber("+85500000000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.verifyOtp(request))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(twilioOtpService);
    }

    @Test
    @DisplayName("login: admin role triggers MFA challenge, returns mfaRequired=true")
    void login_adminRole_requiresMfa() {
        String ip = "127.0.0.1";
        user.setRole(Role.ROLE_ADMIN);

        when(loginAttemptService.isBlocked(ip)).thenReturn(false);
        when(userRepository.findByPhoneNumber(loginRequest.getPhoneNumber())).thenReturn(Optional.of(user));
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(ops);

        AuthResponse response = authService.login(loginRequest, ip);

        assertThat(response).isNotNull();
        assertThat(response.getMfaRequired()).isTrue();
        assertThat(response.getMfaSessionToken()).isNotNull();
        assertThat(response.getRole()).isEqualTo(Role.ROLE_ADMIN);
        assertThat(response.getAccessToken()).isNull();
    }

    @Test
    @DisplayName("login: user role returns JWT access and refresh tokens")
    void login_userRole_returnsJwtTokens() {
        String ip = "127.0.0.1";
        user.setRole(Role.ROLE_USER);

        when(loginAttemptService.isBlocked(ip)).thenReturn(false);
        when(userRepository.findByPhoneNumber(loginRequest.getPhoneNumber())).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user)).thenReturn("mock-access-token");
        when(jwtService.generateRefreshToken(user)).thenReturn("mock-refresh-token");

        AuthResponse response = authService.login(loginRequest, ip);

        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("mock-access-token");
        assertThat(response.getRefreshToken()).isEqualTo("mock-refresh-token");
        assertThat(response.getMfaRequired()).isNull();
    }

    @Test
    @DisplayName("refreshToken: validates token and returns fresh tokens")
    void refreshToken_success() {
        RefreshTokenRequest request = new RefreshTokenRequest("valid-refresh-token");
        when(jwtService.extractUsername("valid-refresh-token")).thenReturn("jane@example.com");
        when(userRepository.findByPhoneNumber("jane@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(user));
        when(jwtService.isValidRefreshToken("valid-refresh-token", user)).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("new-access-token");
        when(jwtService.generateRefreshToken(user)).thenReturn("new-refresh-token");

        AuthResponse response = authService.refreshToken(request);

        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("new-access-token");
        assertThat(response.getRefreshToken()).isEqualTo("new-refresh-token");
    }

    @Test
    @DisplayName("reAuthenticate: verifies password and grants 5-minute window")
    void reAuthenticate_success() {
        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getName()).thenReturn("jane@example.com");
        when(userRepository.findByPhoneNumber("jane@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password123!", user.getPassword())).thenReturn(true);

        ReAuthRequest request = new ReAuthRequest("Password123!");
        authService.reAuthenticate(request, auth);

        verify(reAuthService).grantReAuth(user.getId());
    }

    @Test
    @DisplayName("changePassword: verifies current password, updates and consumes reauth")
    void changePassword_success() {
        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getName()).thenReturn("jane@example.com");
        when(userRepository.findByPhoneNumber("jane@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("OldPassword123!", user.getPassword())).thenReturn(true);
        when(passwordEncoder.encode("NewPassword123!")).thenReturn("encoded-new-password");

        ChangePasswordRequest request = new ChangePasswordRequest("OldPassword123!", "NewPassword123!", "NewPassword123!");
        authService.changePassword(request, auth);

        verify(passwordEncoder).encode("NewPassword123!");
        verify(userRepository).save(user);
        verify(reAuthService).consumeReAuth(user.getId());
    }

    @Test
    @DisplayName("handleGetAllUser: returns paginated users with address and addresses")
    void handleGetAllUser_returnsUsersWithAddresses() {
        UUID userId1 = UUID.randomUUID();
        User u1 = User.builder()
                .id(userId1)
                .email("u1@example.com")
                .role(Role.ROLE_USER)
                .status(UserStatus.ACTIVE)
                .build();

        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(0, 10);
        org.springframework.data.domain.Page<User> userPage = new org.springframework.data.domain.PageImpl<>(List.of(u1));
        when(userRepository.findAll(pageable)).thenReturn(userPage);

        Addresses addr1 = Addresses.builder()
                .id(UUID.randomUUID())
                .address("Russian Federation Blvd, Phnom Penh")
                .isDefault(true)
                .user(u1)
                .build();
        when(addressRepository.findActiveByUserIds(Set.of(userId1))).thenReturn(List.of(addr1));

        AddressDto addrDto = AddressDto.builder()
                .address("Russian Federation Blvd, Phnom Penh")
                .isDefault(true)
                .userId(userId1)
                .build();
        when(addressMapper.toresponse(addr1)).thenReturn(addrDto);

        org.springframework.data.domain.Page<AuthResponse> result = authService.handleGetAllUser(pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        AuthResponse res = result.getContent().get(0);
        assertThat(res.getEmail()).isEqualTo("u1@example.com");
        assertThat(res.getAddress()).isEqualTo("Russian Federation Blvd, Phnom Penh");
        assertThat(res.getAddresses()).hasSize(1);
        assertThat(res.getAddresses().get(0).getAddress()).isEqualTo("Russian Federation Blvd, Phnom Penh");
    }
}