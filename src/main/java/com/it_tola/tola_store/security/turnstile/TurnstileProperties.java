package com.it_tola.tola_store.security.turnstile;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "captcha.turnstile")
public class TurnstileProperties {

    /**
     * Whether Cloudflare Turnstile token validation is enabled.
     */
    private boolean enabled = true;

    /**
     * Cloudflare Turnstile Secret Key (site secret).
     */
    private String secretKey = "0x4AAAAAAFxIoopF502UsxF7TfZIcuCIa40";

    /**
     * Cloudflare Turnstile verification URL.
     */
    private String verifyUrl = "https://challenges.cloudflare.com/turnstile/v0/siteverify";

    /**
     * If Cloudflare API is unreachable, whether to allow the request (fail-open) or block it (fail-closed).
     */
    private boolean failOpen = false;

    /**
     * Timeout in milliseconds for Cloudflare siteverify HTTP call.
     */
    private int timeoutMs = 5000;

    /**
     * Header names to check for the Turnstile response token.
     */
    private List<String> headers = List.of(
            "CF-Turnstile-Response",
            "X-Turnstile-Token",
            "Turnstile-Token"
    );

    /**
     * HTTP methods to enforce Turnstile check on (e.g. POST, PUT, PATCH).
     */
    private List<String> methods = List.of("POST", "PUT", "PATCH");

    /**
     * Protected paths (Ant-style matching relative to servlet context or full request URI).
     */
    private List<String> protectedPaths = new ArrayList<>(List.of(
            "/auth/login",
            "/auth/register",
            "/auth/otp/**",
            "/auth/mfa/**"
    ));

    /**
     * Excluded paths that bypass Turnstile check even if they match protectedPaths.
     */
    private List<String> excludedPaths = new ArrayList<>(List.of(
            "/auth/csrf",
            "/security/public-key"
    ));
}

