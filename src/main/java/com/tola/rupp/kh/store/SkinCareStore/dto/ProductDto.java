package com.tola.rupp.kh.store.SkinCareStore.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class ProductDto {

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private UUID id;

    private String name;
    private String description;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Current available stock (managed via import history and sales)")
    private Integer availableStock;

    private BigDecimal salePrice;
    private BigDecimal discountPrice;

    private UUID brandId;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String brandName;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<UUID> colourIds;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private List<ColourDto>  colourDto;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private List<UploadProductImageDto> productImages;

    private UUID categoryId;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String categoryName;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Boolean isActive;

    private String thumbnail;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDate createdDate;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDate updatedAt;
}
