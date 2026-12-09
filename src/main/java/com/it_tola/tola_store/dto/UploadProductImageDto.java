package com.it_tola.tola_store.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadProductImageDto {

    private UUID id;

    private UUID productId;

    private String url;

    private Boolean isActive;

    private LocalDate createdAt;

    private LocalDate updatedAt;
}
