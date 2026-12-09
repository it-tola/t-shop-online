package com.it_tola.tola_store.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliverySettingDto {

    private UUID id;

    @NotNull(message = "can not null")
    private String settingKey;

    @NotNull(message = "can not null")
    private BigDecimal settingValue;

    private Boolean isActive;

    private LocalDate createdAt;

    private LocalDate updatedAt;
}