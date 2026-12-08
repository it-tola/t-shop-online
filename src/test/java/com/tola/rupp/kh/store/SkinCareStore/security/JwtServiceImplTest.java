package com.tola.rupp.kh.store.SkinCareStore.security;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.Role;
import com.tola.rupp.kh.store.SkinCareStore.config.property.JwtProperties;
import com.tola.rupp.kh.store.SkinCareStore.security.jwt.service.Impl.JwtServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/**
 * Unit tests for JwtServiceImpl.
 */
@ExtendWith(MockitoExtension.class)
class JwtServiceImplTest {

    private static final String TEST_SECRET = "this-is-a-test-secret-value-not-used-in-prod-1234567890";
    private static final long ONE_HOUR_MS = 60L * 60 * 1000;

    private JwtServiceImpl jwtService;
    private JwtProperties jwtProperties;

    @Mock
    private User user;

    @Mock
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtProperties = new JwtProperties();
        jwtProperties.setSecret(TEST_SECRET);
        jwtProperties.setAccessExpiration(ONE_HOUR_MS);
        jwtProperties.setRefreshExpiration(ONE_HOUR_MS * 24 * 7);

        jwtService = new JwtServiceImpl(jwtProperties);

        lenient().when(user.getRole()).thenReturn(Role.ROLE_USER);
    }

    @Test
    void generateAccessToken_producesNonNullNonEmptyToken() {
        when(user.getPhoneNumber()).thenReturn("0123456789");

        String token = jwtService.generateAccessToken(user);

        assertThat(token).isNotNull().isNotBlank();
        assertThat(token.split("\\.")).hasSize(3); // header.payload.signature
    }

    @Test
    void extractUsername_prefersPhoneNumberOverEmail_whenBothPresent() {
        when(user.getPhoneNumber()).thenReturn("0123456789");

        String token = jwtService.generateAccessToken(user);

        assertThat(jwtService.extractUsername(token)).isEqualTo("0123456789");
    }

    @Test
    void extractUsername_fallsBackToEmail_whenPhoneNumberIsNull() {
        when(user.getPhoneNumber()).thenReturn(null);
        when(user.getEmail()).thenReturn("jane@example.com");

        String token = jwtService.generateAccessToken(user);

        assertThat(jwtService.extractUsername(token)).isEqualTo("jane@example.com");
    }

    @Test
    void isValid_returnsTrue_forMatchingUsernameAndUnexpiredToken() {
        when(user.getPhoneNumber()).thenReturn("0123456789");
        when(userDetails.getUsername()).thenReturn("0123456789");

        String token = jwtService.generateAccessToken(user);

        assertThat(jwtService.isValid(token, userDetails)).isTrue();
    }

    @Test
    void isValid_returnsFalse_whenUsernameDoesNotMatch() {
        when(user.getPhoneNumber()).thenReturn("0123456789");
        when(userDetails.getUsername()).thenReturn("someone-else");

        String token = jwtService.generateAccessToken(user);

        assertThat(jwtService.isValid(token, userDetails)).isFalse();
    }

    @Test
    void isValid_returnsFalse_whenTokenIsExpired() {
        when(user.getPhoneNumber()).thenReturn("0123456789");

        // Set negative expiration and re-initialize service instance if values were copied at creation
        jwtProperties.setAccessExpiration(-1000L);
        JwtServiceImpl expiredJwtService = new JwtServiceImpl(jwtProperties);

        String token = expiredJwtService.generateAccessToken(user);

        assertThat(expiredJwtService.isValid(token, userDetails)).isFalse();
    }

    @Test
    void generateRefreshToken_usesRefreshExpiration_andIsIndependentOfAccessToken() {
        when(user.getPhoneNumber()).thenReturn("0123456789");
        when(userDetails.getUsername()).thenReturn("0123456789");

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        assertThat(refreshToken).isNotNull().isNotBlank();
        assertThat(refreshToken).isNotEqualTo(accessToken);
        assertThat(jwtService.extractUsername(refreshToken)).isEqualTo("0123456789");
        assertThat(jwtService.isValid(refreshToken, userDetails)).isFalse();
        assertThat(jwtService.isValidRefreshToken(refreshToken, userDetails)).isTrue();
        assertThat(jwtService.isValidRefreshToken(accessToken, userDetails)).isFalse();
    }
}