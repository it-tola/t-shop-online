package com.it_tola.tola_store.dto;


import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FavoriteDto {

    private UUID id;

    private String productName;
    private String productDescription;
    private UUID productId;

    private Integer availableStock;
    private BigDecimal salePrice;
    private String thumbnail;
    private BigDecimal discountPrice;

    private UUID userId;
}
