package com.it_tola.tola_store.common.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "tbl_colours")
@Getter
@Setter
public class Colour extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "colour_id")
    private UUID id;

    @Column(name = "color_name")
    private String name;

}
