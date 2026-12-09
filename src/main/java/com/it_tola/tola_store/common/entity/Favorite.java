package com.it_tola.tola_store.common.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(
    name = "tbl_favorites",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_user_product_favorite", columnNames = {"user_id", "product_id"})},
        indexes = {@Index(name = "idx_favorite_user", columnList = "user_id"),
                @Index(name = "idx_favorite_product", columnList = "product_id")}
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Favorite extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "favourite_id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;
}
