package com.it_tola.tola_store.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.it_tola.tola_store.audit.annotation.EncryptResponse;
import com.it_tola.tola_store.dto.EncryptedResponseDto;
import com.it_tola.tola_store.service.PayloadDecryptionService;
import com.it_tola.tola_store.util.EncryptedPayloadHelper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@ControllerAdvice
@RequiredArgsConstructor
@Slf4j
public class EncryptedResponseAdvice implements ResponseBodyAdvice<Object> {

    private final ObjectMapper objectMapper;
    private final PayloadDecryptionService payloadDecryptionService;

    @Override
    public boolean supports(@NonNull MethodParameter returnType, @NonNull Class<? extends HttpMessageConverter<?>> converterType) {
        if (returnType.getMethod() == null) {
            return false;
        }
        String className = returnType.getMethod().getDeclaringClass().getName();
        // Do not intercept SecurityController (public key), Swagger, or OpenAPI docs
        if (className.contains("SecurityController") || className.contains("springdoc") || className.contains("OpenApi")) {
            return false;
        }
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body,
                                  @NonNull MethodParameter returnType,
                                  @NonNull MediaType selectedContentType,
                                  @NonNull Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  @NonNull ServerHttpRequest request,
                                  @NonNull ServerHttpResponse response) {

        if (body == null || body instanceof EncryptedResponseDto) {
            return body;
        }

        HttpServletRequest servletRequest = null;
        if (request instanceof ServletServerHttpRequest servletServerHttpRequest) {
            servletRequest = servletServerHttpRequest.getServletRequest();
        }

        boolean hasAnnotation = returnType.hasMethodAnnotation(EncryptResponse.class)
                || (returnType.getMethod() != null && returnType.getMethod().getDeclaringClass().isAnnotationPresent(EncryptResponse.class));

        boolean hasHeader = "true".equalsIgnoreCase(request.getHeaders().getFirst("X-Encrypt-Response"));

        boolean requestWasEncrypted = servletRequest != null
                && Boolean.TRUE.equals(servletRequest.getAttribute(EncryptedPayloadHelper.REQUEST_WAS_ENCRYPTED_ATTR));

        // Only encrypt response if requested by client or annotated
        if (!hasAnnotation && !hasHeader && !requestWasEncrypted) {
            return body;
        }

        try {
            String jsonResponse = objectMapper.writeValueAsString(body);
            byte[] clientAesKey = servletRequest != null
                    ? (byte[]) servletRequest.getAttribute(EncryptedPayloadHelper.CLIENT_AES_KEY_ATTR)
                    : null;

            if (clientAesKey != null) {
                return payloadDecryptionService.encryptWithKey(jsonResponse, clientAesKey);
            } else {
                return payloadDecryptionService.encryptWithDefaultKey(jsonResponse);
            }
        } catch (Exception e) {
            log.error("Failed to encrypt response body: {}", e.getMessage(), e);
            throw new RuntimeException("Error encrypting response payload: " + e.getMessage(), e);
        }
    }
}
