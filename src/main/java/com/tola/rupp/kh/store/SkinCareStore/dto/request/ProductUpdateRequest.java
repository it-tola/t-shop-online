package com.tola.rupp.kh.store.SkinCareStore.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request body for updating product details. Stock is managed separately via import history.")
public class ProductUpdateRequest {

    @NotBlank(message = "Product name is required")
    @Schema(description = "Product name", example = "Hydrating Facial Cleanser")
    private String name;

    @Schema(description = "Detailed description of the product", example = "A gentle, hydrating cleanser with hyaluronic acid.")
    private String description;

    @NotNull(message = "Sale price is required")
    @PositiveOrZero(message = "Sale price must be positive or zero")
    @Schema(description = "Sale price", example = "25.00")
    private BigDecimal salePrice;

    @PositiveOrZero(message = "Discount price must be positive or zero")
    @Schema(description = "Discounted price if on promotion", example = "20.00")
    private BigDecimal discountPrice;

    @Schema(description = "Thumbnail image URL", example = "https://res.cloudinary.com/...")
    private String thumbnail;

    @NotNull(message = "Brand ID is required")
    @Schema(description = "Brand UUID", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID brandId;

    @NotNull(message = "Category ID is required")
    @Schema(description = "Category UUID", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID categoryId;

    @Schema(description = "List of Colour UUIDs")
    private List<UUID> colourIds;
}

