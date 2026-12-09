package com.it_tola.tola_store.common.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "tbl_brands")
@Getter
@Setter
public class Brand extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "brand_id")
    private UUID id;

    @Column(name = "brand_name",length = 50)
    private String name;

    @Column(length = 50, nullable = false, name = "brand_slug")
    private String slug;

    @Column(name = "description")
    private String description;

}
