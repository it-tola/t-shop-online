package com.it_tola.tola_store.security;

import com.it_tola.tola_store.security.turnstile.TurnstileProperties;
import com.it_tola.tola_store.security.turnstile.TurnstileServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TurnstileServiceImplTest {

    private TurnstileProperties properties;
    private TurnstileServiceImpl service;

    @BeforeEach
    void setUp() {
        properties = new TurnstileProperties();
        properties.setEnabled(true);
        properties.setSecretKey("0x4AAAAAAFxIoopF502UsxF7TfZIcuCIa40");
        properties.setVerifyUrl("https://challenges.cloudflare.com/turnstile/v0/siteverify");
        properties.setFailOpen(false);

        service = new TurnstileServiceImpl(properties);
    }

    @Test
    @DisplayName("When Turnstile is disabled, verify returns true immediately")
    void verify_whenDisabled_returnsTrue() {
        properties.setEnabled(false);

        boolean result = service.verify("any-token", "127.0.0.1");

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("When token is null or blank, verify returns false")
    void verify_whenTokenBlank_returnsFalse() {
        assertThat(service.verify(null, "127.0.0.1")).isFalse();
        assertThat(service.verify("", "127.0.0.1")).isFalse();
        assertThat(service.verify("   ", "127.0.0.1")).isFalse();
    }

    @Test
    @DisplayName("When Cloudflare siteverify fails and fail-open is enabled, returns true")
    void verify_whenNetworkErrorAndFailOpenTrue_returnsTrue() {
        properties.setFailOpen(true);
        properties.setVerifyUrl("http://non-existent-domain-123456789.invalid/siteverify");

        boolean result = service.verify("some-token", "127.0.0.1");

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("When Cloudflare siteverify fails and fail-open is disabled, returns false")
    void verify_whenNetworkErrorAndFailOpenFalse_returnsFalse() {
        properties.setFailOpen(false);
        properties.setVerifyUrl("http://non-existent-domain-123456789.invalid/siteverify");

        boolean result = service.verify("some-token", "127.0.0.1");

        assertThat(result).isFalse();
    }
}

