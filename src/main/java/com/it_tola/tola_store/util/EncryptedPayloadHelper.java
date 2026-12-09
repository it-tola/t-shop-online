package com.it_tola.tola_store.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.it_tola.tola_store.dto.EncryptedPayloadDto;
import com.it_tola.tola_store.service.PayloadDecryptionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class EncryptedPayloadHelper {

    public static final String CLIENT_AES_KEY_ATTR = "CLIENT_AES_KEY";
    public static final String REQUEST_WAS_ENCRYPTED_ATTR = "REQUEST_WAS_ENCRYPTED";

    private final PayloadDecryptionService decryptionService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    /**
     * Parses the incoming request body.
     * If the payload is encrypted (contains "payload" or direct "data" + "key" + "iv"),
     * it decrypts the body and saves the client's AES key into the request attribute
     * so that the response can be encrypted back with the same key.
     * If the payload is plain JSON, it deserializes directly to the target class.
     * Validates constraints (@NotBlank, @Email, etc.) on the resulting DTO.
     */
    public <T> T parseRequestBody(String rawBody, Class<T> targetClass, HttpServletRequest request) throws Exception {
        if (rawBody == null || rawBody.isBlank()) {
            throw new BadCredentialsException("Request body is empty.");
        }

        JsonNode root = objectMapper.readTree(rawBody);

        EncryptedPayloadDto payload = null;
        if (root.has("payload") && root.get("payload").isObject() && root.get("payload").has("data") && root.get("payload").has("key")) {
            payload = objectMapper.treeToValue(root.get("payload"), EncryptedPayloadDto.class);
        } else if (root.has("key") && root.has("iv") && root.has("data")) {
            payload = objectMapper.treeToValue(root, EncryptedPayloadDto.class);
        } else if (root.has("payload") && root.get("payload").isObject()) {
            JsonNode inner = root.get("payload");
            String key = inner.hasNonNull("key") ? inner.get("key").asText() : (root.hasNonNull("key") ? root.get("key").asText() : null);
            String iv = inner.hasNonNull("iv") ? inner.get("iv").asText() : (root.hasNonNull("iv") ? root.get("iv").asText() : null);
            String data = inner.hasNonNull("data") ? inner.get("data").asText() : (root.hasNonNull("data") ? root.get("data").asText() : null);
            if (key != null && iv != null && data != null) {
                payload = EncryptedPayloadDto.builder()
                        .key(key)
                        .iv(iv)
                        .data(data)
                        .build();
            }
        }

        T result;
        if (payload != null && payload.getKey() != null && payload.getIv() != null && payload.getData() != null) {
            byte[] aesKey;
            try {
                aesKey = decryptionService.extractAesKey(payload);
            } catch (Exception e) {
                log.error("Failed to decrypt AES key from RSA payload: {}", e.getMessage());
                throw new IllegalArgumentException("Failed to decrypt security key. If the server restarted, please reload the latest public key from /security/public-key.");
            }

            if (request != null && aesKey != null) {
                request.setAttribute(CLIENT_AES_KEY_ATTR, aesKey);
                request.setAttribute(REQUEST_WAS_ENCRYPTED_ATTR, true);
            }

            String plaintext;
            try {
                plaintext = decryptionService.decryptWithKey(payload, aesKey);
            } catch (Exception e) {
                log.error("Failed to decrypt ciphertext with AES key: {}", e.getMessage());
                throw new IllegalArgumentException("Failed to decrypt request body. Verify AES-GCM 128-bit tag and 12-byte IV parameters.");
            }

            result = objectMapper.readValue(plaintext, targetClass);
        } else {
            result = objectMapper.treeToValue(root, targetClass);
        }

        if (result == null) {
            throw new BadCredentialsException("Invalid request payload.");
        }

        if (validator != null) {
            Set<ConstraintViolation<T>> violations = validator.validate(result);
            if (!violations.isEmpty()) {
                throw new ConstraintViolationException(violations);
            }
        }

        return result;
    }
}
