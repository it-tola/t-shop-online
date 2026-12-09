package com.it_tola.tola_store.dto;

import lombok.*;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class BrandDto {
    private UUID id;
    private String name;
    private String slug;
    private String description;
    private Boolean isActive;
    private LocalDate  createdAt;
    private LocalDate updatedAt;
}
