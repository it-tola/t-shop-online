package com.tola.rupp.kh.store.SkinCareStore.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tola.rupp.kh.store.SkinCareStore.audit.annotation.EncryptResponse;
import com.tola.rupp.kh.store.SkinCareStore.util.EncryptionUtil;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@ControllerAdvice
@RequiredArgsConstructor
public class EncryptedResponseAdvice implements ResponseBodyAdvice<Object> {

    private final ObjectMapper objectMapper;
    private final EncryptionUtil encryptionUtil;

    @Override
    public boolean supports(MethodParameter returnType, @NonNull Class<? extends HttpMessageConverter<?>> converterType) {
        // Only trigger encryption if the controller method is annotated with @EncryptResponse
        return returnType.hasMethodAnnotation(EncryptResponse.class);
    }

    @Override
    public Object beforeBodyWrite(Object body,
                                  @NonNull MethodParameter returnType,
                                  @NonNull MediaType selectedContentType,
                                  @NonNull Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  @NonNull ServerHttpRequest request,
                                  @NonNull ServerHttpResponse response) {

        if (body == null) {
            return null;
        }

        try {
            String jsonResponse = objectMapper.writeValueAsString(body);

            // 2. Encrypt the JSON string using AES to generate a Base64 encrypted string
            // 3. Set content type to text/plain or application/json depending on how you want to read it.
            // Returning a plain String safely avoids Jackson trying to re-serialize an already encrypted string.
            return encryptionUtil.encrypt(jsonResponse);

        } catch (Exception e) {
            throw new RuntimeException("Failed to encrypt response body: " + e.getMessage(), e);
        }
    }
}