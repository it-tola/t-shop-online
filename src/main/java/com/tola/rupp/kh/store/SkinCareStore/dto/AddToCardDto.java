package com.tola.rupp.kh.store.SkinCareStore.dto;

import lombok.Data;

import java.util.UUID;

@Data
public class AddToCardDto {
    private UUID userId;
    private UUID productId;
    private Integer quantity;
}

