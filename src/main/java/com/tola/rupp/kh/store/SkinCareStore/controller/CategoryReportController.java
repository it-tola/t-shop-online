package com.tola.rupp.kh.store.SkinCareStore.controller;

import com.tola.rupp.kh.store.SkinCareStore.data.SingleResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.CategorySalesReport;
import com.tola.rupp.kh.store.SkinCareStore.service.CategoryReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("category-percentage")
@RequiredArgsConstructor
public class CategoryReportController {
    private final CategoryReportService categoryReportService;

    @GetMapping
    public ResponseEntity<SingleResponse<List<CategorySalesReport>>> categoryPercentage(){
        List<CategorySalesReport> categoryPercentage = categoryReportService.getCategoryPercentage();
        return ResponseEntity
                .ok(SingleResponse
                        .success("analysis successfully",categoryPercentage));
    }
}
