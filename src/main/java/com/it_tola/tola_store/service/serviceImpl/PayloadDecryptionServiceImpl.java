package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.dto.EncryptedPayloadDto;
import com.it_tola.tola_store.dto.EncryptedResponseDto;
import com.it_tola.tola_store.service.PayloadDecryptionService;
import com.it_tola.tola_store.service.SecurityKeyService;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class PayloadDecryptionServiceImpl implements PayloadDecryptionService {

    private static final String DEFAULT_SERVER_SECRET = "SkinCareStore-Default-Aes-Key-2026-Secret!";

    private final SecurityKeyService keyService;

    public PayloadDecryptionServiceImpl(SecurityKeyService keyService) {
        this.keyService = keyService;
    }

    @Override
    public byte[] extractAesKey(EncryptedPayloadDto payload) throws Exception {
        if (payload == null || payload.getKey() == null || payload.getKey().isBlank()) {
            throw new IllegalArgumentException("Encrypted payload key is required");
        }
        Cipher rsaCipher = Cipher.getInstance("RSA/ECB/OAEPPadding");
        OAEPParameterSpec oaepParams = new OAEPParameterSpec(
                "SHA-256",
                "MGF1",
                new java.security.spec.MGF1ParameterSpec("SHA-256"),
                PSource.PSpecified.DEFAULT
        );
        rsaCipher.init(Cipher.DECRYPT_MODE, keyService.getPrivateKey(), oaepParams);
        return rsaCipher.doFinal(Base64.getDecoder().decode(payload.getKey()));
    }

    @Override
    public String decryptWithKey(EncryptedPayloadDto payload, byte[] rawAesKey) throws Exception {
        if (payload == null || payload.getIv() == null || payload.getData() == null) {
            throw new IllegalArgumentException("Encrypted payload IV and data are required");
        }
        SecretKeySpec aesKey = new SecretKeySpec(rawAesKey, "AES");
        byte[] iv = Base64.getDecoder().decode(payload.getIv());
        byte[] ciphertext = Base64.getDecoder().decode(payload.getData());
        Cipher aesCipher = Cipher.getInstance("AES/GCM/NoPadding");
        GCMParameterSpec gcmSpec = new GCMParameterSpec(128, iv); // 128-bit tag
        aesCipher.init(Cipher.DECRYPT_MODE, aesKey, gcmSpec);
        byte[] plaintext = aesCipher.doFinal(ciphertext);
        return new String(plaintext, StandardCharsets.UTF_8);
    }

    @Override
    public String decrypt(EncryptedPayloadDto payload) throws Exception {
        byte[] rawAesKey = extractAesKey(payload);
        return decryptWithKey(payload, rawAesKey);
    }

    @Override
    public EncryptedResponseDto encryptWithKey(String plaintextJson, byte[] rawAesKey) throws Exception {
        if (plaintextJson == null) {
            return null;
        }
        SecretKeySpec aesKey = new SecretKeySpec(rawAesKey, "AES");
        byte[] iv = new byte[12]; // standard 12-byte IV for AES-GCM
        new SecureRandom().nextBytes(iv);

        Cipher aesCipher = Cipher.getInstance("AES/GCM/NoPadding");
        GCMParameterSpec gcmSpec = new GCMParameterSpec(128, iv);
        aesCipher.init(Cipher.ENCRYPT_MODE, aesKey, gcmSpec);
        byte[] ciphertext = aesCipher.doFinal(plaintextJson.getBytes(StandardCharsets.UTF_8));

        return EncryptedResponseDto.builder()
                .isEncrypted(true)
                .iv(Base64.getEncoder().encodeToString(iv))
                .data(Base64.getEncoder().encodeToString(ciphertext))
                .build();
    }

    @Override
    public EncryptedResponseDto encryptWithDefaultKey(String plaintextJson) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] defaultAesKey = digest.digest(DEFAULT_SERVER_SECRET.getBytes(StandardCharsets.UTF_8));
        return encryptWithKey(plaintextJson, defaultAesKey);
    }
}
