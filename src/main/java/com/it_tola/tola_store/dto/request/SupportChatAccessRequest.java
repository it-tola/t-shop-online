package com.it_tola.tola_store.dto.request;

import jakarta.validation.constraints.NotNull;

public record SupportChatAccessRequest(@NotNull Boolean enabled) {}
