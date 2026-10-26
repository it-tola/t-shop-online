package com.tola.rupp.kh.store.SkinCareStore.dto;

import com.tola.rupp.kh.store.SkinCareStore.common.enums.BarcodeStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BarCodeDto {
    private UUID id;
    private List<String> barcode;
    private Boolean isActive;
    private UUID productId;
    private String productName;
    private BarcodeStatus status;
    private LocalDate createdAt;
    private LocalDate updatedAt;
}