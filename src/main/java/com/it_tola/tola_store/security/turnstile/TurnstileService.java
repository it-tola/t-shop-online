package com.it_tola.tola_store.security.turnstile;

public interface TurnstileService {

    /**
     * Verifies the given Cloudflare Turnstile token.
     *
     * @param token the response token received from client
     * @param remoteIp the client IP address (optional)
     * @return true if token is valid, false otherwise
     */
    boolean verify(String token, String remoteIp);

    /**
     * Verifies the given Cloudflare Turnstile token and returns full verification details.
     *
     * @param token the response token received from client
     * @param remoteIp the client IP address (optional)
     * @return TurnstileVerifyResponse
     */
    TurnstileVerifyResponse verifyDetailed(String token, String remoteIp);
}

