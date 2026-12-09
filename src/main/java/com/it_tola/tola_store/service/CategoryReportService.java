package com.it_tola.tola_store.service;

import com.it_tola.tola_store.dto.BestSellingProductDto;
import com.it_tola.tola_store.dto.response.CategorySalesReport;

import java.time.LocalDate;
import java.util.List;

public interface CategoryReportService {

    List<CategorySalesReport> getCategoryPercentage();

    List<BestSellingProductDto> getBestSellingProducts(LocalDate from, LocalDate to, int limits);

}
