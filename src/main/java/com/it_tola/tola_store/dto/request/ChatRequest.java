package com.it_tola.tola_store.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record ChatRequest(
        @NotBlank(message = "message must not be empty") String message,
        UUID sessionId
) {}