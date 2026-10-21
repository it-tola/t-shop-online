package com.tola.rupp.kh.store.SkinCareStore.dto;

import com.tola.rupp.kh.store.SkinCareStore.common.enums.MediaType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.UUID;


@Data
@Builder
public class UserMediaDto {

    private UUID id;

    @NotBlank(message = "image is required")
    @NotNull
    @NotEmpty
    private String url;

    @NotNull
    @NotBlank(message = "type image is required")
    private MediaType mediaType;

    private LocalDate createdAt;

    private LocalDate updatedAt;

    private Boolean isActive;

    @NotNull(message = "user is required")
    private UUID userId;
}