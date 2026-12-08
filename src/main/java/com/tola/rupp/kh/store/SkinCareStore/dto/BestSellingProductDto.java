package com.tola.rupp.kh.store.SkinCareStore.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BestSellingProductDto {

    private UUID productId;
    private String productName;
    private String imageUrl;
    private BigDecimal price;
    private String categoryName;
    private String brandName;
    private Long quantitySold;
    private BigDecimal totalRevenue;
    private Long totalOrders;
    private ProductDto product;

    /**
     * Constructor required by JPA CriteriaBuilder: cb.construct(BestSellingProductDto.class, ...)
     */
    public BestSellingProductDto(UUID productId, Long quantitySold, BigDecimal totalRevenue, Long totalOrders) {
        this.productId = productId;
        this.quantitySold = quantitySold != null ? quantitySold : 0L;
        this.totalRevenue = totalRevenue != null ? totalRevenue : BigDecimal.ZERO;
        this.totalOrders = totalOrders != null ? totalOrders : 0L;
    }

    /**
     * Constructor enriching row data with full Product details
     */
    public BestSellingProductDto(ProductDto product, Long quantitySold, BigDecimal totalRevenue, Long totalOrders) {
        this.productId = product != null ? product.getId() : null;
        this.productName = product != null ? product.getName() : null;
        this.imageUrl = product != null ? product.getThumbnail() : null;
        this.price = product != null ? product.getSalePrice() : null;
        this.categoryName = product != null ? product.getCategoryName() : null;
        this.brandName = product != null ? product.getBrandName() : null;
        this.quantitySold = quantitySold != null ? quantitySold : 0L;
        this.totalRevenue = totalRevenue != null ? totalRevenue : BigDecimal.ZERO;
        this.totalOrders = totalOrders != null ? totalOrders : 0L;
        this.product = product;
    }
}
