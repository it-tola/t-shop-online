package com.tola.rupp.kh.store.SkinCareStore.controllerTest;

import com.tola.rupp.kh.store.SkinCareStore.controller.CategoryReportController;
import com.tola.rupp.kh.store.SkinCareStore.dto.BestSellingProductDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.ProductDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.CategorySalesReport;
import com.tola.rupp.kh.store.SkinCareStore.service.CategoryReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CategoryReportControllerTest {

    @Mock
    private CategoryReportService categoryReportService;

    @InjectMocks
    private CategoryReportController categoryReportController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(categoryReportController).build();
    }

    @Test
    @DisplayName("GET /best-selling-products returns 200 with SingleResponse wrapping list")
    void getBestSellingProducts_noParams_returnsSuccess() throws Exception {
        UUID productId = UUID.randomUUID();
        ProductDto productDto = ProductDto.builder()
                .id(productId)
                .name("Hydrating Cleanser")
                .salePrice(BigDecimal.valueOf(25.0))
                .thumbnail("https://example.com/img.jpg")
                .build();

        BestSellingProductDto dto = new BestSellingProductDto(
                productDto,
                10L,
                BigDecimal.valueOf(250.0),
                5L
        );

        when(categoryReportService.getBestSellingProducts(null, null, 10))
                .thenReturn(List.of(dto));

        mockMvc.perform(get("/best-selling-products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Best selling products retrieved successfully"))
                .andExpect(jsonPath("$.data[0].productId").value(productId.toString()))
                .andExpect(jsonPath("$.data[0].productName").value("Hydrating Cleanser"))
                .andExpect(jsonPath("$.data[0].price").value(25.0))
                .andExpect(jsonPath("$.data[0].imageUrl").value("https://example.com/img.jpg"))
                .andExpect(jsonPath("$.data[0].quantitySold").value(10))
                .andExpect(jsonPath("$.data[0].totalRevenue").value(250.0))
                .andExpect(jsonPath("$.data[0].totalOrders").value(5));
    }

    @Test
    @DisplayName("GET /reports/best-selling-products alias works with query params")
    void getBestSellingProducts_withParams_returnsSuccess() throws Exception {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 11, 19);

        when(categoryReportService.getBestSellingProducts(eq(from), eq(to), eq(5)))
                .thenReturn(List.of());

        mockMvc.perform(get("/reports/best-selling-products")
                        .param("from", "2026-01-01")
                        .param("to", "2026-11-19")
                        .param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    @DisplayName("GET /category-percentage returns 200 with categories")
    void getCategoryPercentage_returnsSuccess() throws Exception {
        CategorySalesReport report = new CategorySalesReport("Cleanser", 5L, 50.0);

        when(categoryReportService.getCategoryPercentage())
                .thenReturn(List.of(report));

        mockMvc.perform(get("/category-percentage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].categoryName").value("Cleanser"))
                .andExpect(jsonPath("$.data[0].total").value(5))
                .andExpect(jsonPath("$.data[0].percentage").value(50.0));
    }
}
