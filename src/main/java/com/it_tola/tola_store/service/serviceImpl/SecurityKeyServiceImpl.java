package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.service.SecurityKeyService;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.util.Base64;

/**
 * Holds the RSA-OAEP keypair used to receive hybrid-encrypted request
 * payloads from the frontend.
 * <p>
 * PRODUCTION NOTE: this generates a fresh keypair every time the app
 * restarts, held only in memory. That's fine for local dev, but in
 * production you want to:
 *   - Generate it once and persist it (file, secrets manager, KMS)
 *   - Load the same keypair on every startup, so a restart doesn't
 *     invalidate keys the frontend cached in the browser mid-session
 *   - Never log or expose the private key
 */
@Service
public class SecurityKeyServiceImpl implements SecurityKeyService {

    private KeyPair keyPair;

    @PostConstruct
    public void init() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        this.keyPair = generator.generateKeyPair();
    }

    @Override
    public String getPublicKeyBase64() {
        return Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
    }

    @Override
    public PrivateKey getPrivateKey() {
        return keyPair.getPrivate();
    }
}
