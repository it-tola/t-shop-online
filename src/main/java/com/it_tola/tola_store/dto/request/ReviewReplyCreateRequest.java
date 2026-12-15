package com.it_tola.tola_store.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReviewReplyCreateRequest(
        @NotBlank @Size(max = 2000) String comment
) {}
