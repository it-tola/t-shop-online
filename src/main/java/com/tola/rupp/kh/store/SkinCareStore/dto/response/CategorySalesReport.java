package com.tola.rupp.kh.store.SkinCareStore.dto.response;

public record CategorySalesReport(
        String categoryName,
        long total,
        double percentage
) {
}

