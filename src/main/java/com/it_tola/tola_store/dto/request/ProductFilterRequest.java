package com.it_tola.tola_store.dto.request;

import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Every field is optional - the Specification only applies conditions
 * for the fields that are non-null.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductFilterRequest {

    private String name;

    private UUID categoryId;
    private UUID brandId;
    private UUID colourId;

    private BigDecimal minPrice;
    private BigDecimal maxPrice;

    private Boolean inStockOnly;

    /**
     * Core "filter by image" flag:
     *  true  -> product has a thumbnail OR at least one ProductImage
     *  false -> product has neither thumbnail nor any ProductImage
     *  null  -> don't filter on this
     */
    private Boolean hasImage;

    /** Only products with at least this many gallery images (ProductImage rows). */
    private Integer minImageCount;
}