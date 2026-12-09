package com.it_tola.tola_store.dto.response;

public record CategorySalesReport(
        String categoryName,
        long total,
        double percentage
) {
}

