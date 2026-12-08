package com.tola.rupp.kh.store.SkinCareStore.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record ChatRequest(
        @NotBlank(message = "message must not be empty") String message,
        UUID sessionId
) {}