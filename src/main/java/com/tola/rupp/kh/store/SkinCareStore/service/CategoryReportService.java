package com.tola.rupp.kh.store.SkinCareStore.service;

import com.tola.rupp.kh.store.SkinCareStore.dto.response.CategorySalesReport;

import java.util.List;

public interface CategoryReportService {

    List<CategorySalesReport> getCategoryPercentage();
}
