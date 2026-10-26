package com.tola.rupp.kh.store.SkinCareStore.common.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@NamedEntityGraph(name = "Product.withRelations", attributeNodes = {@NamedAttributeNode("category"), @NamedAttributeNode("brand"), @NamedAttributeNode("colours")})
@Table(
    name = "tbl_products",
    indexes = {
        // NOTE: product_name already has a unique index from @Column(unique=true),
        //       so we do NOT add a duplicate @Index for it here.
        @Index(name = "idx_product_brand",           columnList = "brand_id"),
        @Index(name = "idx_product_category",        columnList = "category_id"),
        @Index(name = "idx_product_available_stock", columnList = "available_stock"),
        @Index(name = "idx_product_created_at",      columnList = "created_at"),
        @Index(name = "idx_product_sale_price",      columnList = "sale_price"),
        @Index(name = "idx_product_is_active",       columnList = "is_active")
    }
)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Product extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "product_id")
    private UUID id;

    @Column(name = "product_name",unique = true)
    private String name;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL)
    private List<ProductBarcode> productBarcodes;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "tbl_product_colours",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "colour_id"))
    @BatchSize(size = 50)
    @Builder.Default
    private List<Colour> colours = new ArrayList<>();

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brand_id")
    private Brand brand;

    @Column(name = "available_stock")
    private Integer availableStock;

    @Column(name = "sale_price")
    private BigDecimal salePrice;

    @Column(name = "discount_price")
    private BigDecimal discountPrice;

    @Column(name = "image_url")
    private String thumbnail;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    @Builder.Default
    private List<ProductImage> images = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;
}
