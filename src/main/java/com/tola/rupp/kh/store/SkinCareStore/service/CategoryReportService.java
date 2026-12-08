package com.tola.rupp.kh.store.SkinCareStore.service;

import com.tola.rupp.kh.store.SkinCareStore.dto.BestSellingProductDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.CategorySalesReport;

import java.time.LocalDate;
import java.util.List;

public interface CategoryReportService {

    List<CategorySalesReport> getCategoryPercentage();

    List<BestSellingProductDto> getBestSellingProducts(LocalDate from, LocalDate to, int limits);

}
