package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.data.SingleResponse;
import com.it_tola.tola_store.dto.BestSellingProductDto;
import com.it_tola.tola_store.dto.response.CategorySalesReport;
import com.it_tola.tola_store.service.CategoryReportService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class CategoryReportController {

    private final CategoryReportService categoryReportService;

    @GetMapping({"/category-percentage", "/reports/category-percentage"})
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_SUPER_ADMIN')")
    public ResponseEntity<SingleResponse<List<CategorySalesReport>>> categoryPercentage() {
        List<CategorySalesReport> categoryPercentage = categoryReportService.getCategoryPercentage();
        return ResponseEntity
                .ok(SingleResponse
                        .success("Category percentage retrieved successfully", categoryPercentage));
    }

    @GetMapping({"/best-selling-products", "/best-selling-product", "/reports/best-selling-products", "/reports/best-selling-product"})
    public ResponseEntity<SingleResponse<List<BestSellingProductDto>>> bestSelling(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {

        List<BestSellingProductDto> result = categoryReportService.getBestSellingProducts(from, to, limit);
        return ResponseEntity.ok(SingleResponse.success("Best selling products retrieved successfully", result));
    }
}
