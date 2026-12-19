package com.it_tola.tola_store.common.entity;

import com.it_tola.tola_store.common.enums.BarcodeStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "tbl_product_code")
@Getter
@Setter
public class ProductBarcode extends BaseEntity{

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "barcode_id")
    private UUID id;

    @Column(unique = true, nullable = false,name = "barcode")
    private String barcode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false,name = "barcode_status")
    private BarcodeStatus status = BarcodeStatus.unsold;

    private LocalDateTime soldDate;

}
