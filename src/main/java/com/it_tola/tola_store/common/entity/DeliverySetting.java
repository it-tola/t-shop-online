package com.it_tola.tola_store.common.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.UUID;

@EqualsAndHashCode(callSuper = true)
@Entity(name = "tbl_settings")

@Data
public class DeliverySetting extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, nullable = false)
    private String settingKey;

    @Column(nullable = false)
    private BigDecimal settingValue;
}
