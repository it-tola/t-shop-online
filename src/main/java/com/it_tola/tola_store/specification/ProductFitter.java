package com.it_tola.tola_store.specification;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
public class ProductFitter {
    private String name;
    private String description;
    private String barcode;
    private Integer availableStock;
    private BigDecimal salePrice;
    private String brandName;
    private List<String> colourNames;
    private String categoryName;
}
