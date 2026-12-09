package com.it_tola.tola_store.dto;

import lombok.*;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class SupplierDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private UUID id;
    private String supplierName;
    private Byte supplierGender;
    private String supplierPhoneNumber;
    private Boolean isActive;
    private LocalDate createdAt;
    private LocalDate updatedAt;

}
