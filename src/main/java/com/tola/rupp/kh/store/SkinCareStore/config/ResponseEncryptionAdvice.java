//package com.tola.rupp.kh.store.SkinCareStore.config;
//
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.tola.rupp.kh.store.SkinCareStore.dto.EncryptedResponseDto;
//import com.tola.rupp.kh.store.SkinCareStore.util.AesEncryptionUtil;
//import lombok.NonNull;
//import org.springframework.core.MethodParameter;
//import org.springframework.http.MediaType;
//import org.springframework.http.converter.HttpMessageConverter;
//import org.springframework.http.server.ServerHttpRequest;
//import org.springframework.http.server.ServerHttpResponse;
//import org.springframework.web.bind.annotation.ControllerAdvice;
//import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
//
//@ControllerAdvice
//public class ResponseEncryptionAdvice implements ResponseBodyAdvice<Object> {
//
//    private final ObjectMapper objectMapper;
//
//    public ResponseEncryptionAdvice(ObjectMapper objectMapper) {
//        this.objectMapper = objectMapper;
//    }
//
//    @Override
//    public boolean supports(@NonNull MethodParameter returnType, @NonNull Class<? extends HttpMessageConverter<?>> converterType) {
//        // Safe check to prevent NullPointerException if method is null
//        if (returnType.getMethod() == null) {
//            return false;
//        }
//
//        String className = returnType.getMethod().getDeclaringClass().getName();
//
//        // Skip encryption for SecurityController (public-key endpoint) and Swagger/Actuator if any
//        return !className.contains("SecurityController") && !className.contains("Springfox") && !className.contains("OpenApi");
//    }
//
//    @Override
//    public Object beforeBodyWrite(
//            Object body,
//            @NonNull MethodParameter returnType,
//            @NonNull MediaType selectedContentType,
//            @NonNull Class<? extends HttpMessageConverter<?>> selectedConverterType,
//            @NonNull ServerHttpRequest request,
//            @NonNull ServerHttpResponse response
//    ) {
//        if (body == null) {
//            return null;
//        }
//
//        // Prevent infinite loops if the body is already encrypted
//        if (body instanceof EncryptedResponseDto) {
//            return body;
//        }
//
//        try {
//            // 1. Serialize object response to plain JSON string
//            String jsonString = objectMapper.writeValueAsString(body);
//
//            // 2. Encrypt using AES
//            AesEncryptionUtil.EncryptionResult result = AesEncryptionUtil.encrypt(jsonString);
//
//            // 3. Return the encrypted package structure
//            return new EncryptedResponseDto(result.iv, result.data);
//
//        } catch (Exception e) {
//            throw new RuntimeException("Error encrypting response payload: " + e.getMessage(), e);
//        }
//    }
//}