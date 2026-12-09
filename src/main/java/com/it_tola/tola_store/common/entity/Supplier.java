package com.it_tola.tola_store.common.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Table(name = "tbl_suppliers")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Supplier extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "supplier_id")
    private UUID id;

    @Column(name = "supplier_name")
    private String supplierName;

    @Column(name = "supplier_gender")
    private Byte supplierGender;

    @Column(name = "supplier_phone_number")
    private String supplierPhoneNumber;

}
