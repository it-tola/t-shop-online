package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.ProductMapper;
import com.tola.rupp.kh.store.SkinCareStore.Repository.CategoryRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.OrderItemDetailRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.ProductRepository;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Category;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Product;
import com.tola.rupp.kh.store.SkinCareStore.dto.BestSellingProductDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.ProductDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.CategorySalesReport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryReportServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private OrderItemDetailRepository orderItemDetailRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private CategoryReportServiceImpl categoryReportService;

    @Test
    @DisplayName("Should include categories with 0% and 0 products in the report")
    void getCategoryPercentage_includesZeroPercentCategories() {
        Category cleanser = Category.builder().id(UUID.randomUUID()).name("Cleanser").build();
        Category toner = Category.builder().id(UUID.randomUUID()).name("Toner").build();
        Category sunscreen = Category.builder().id(UUID.randomUUID()).name("Sunscreen").build();

        when(categoryRepository.findAll()).thenReturn(List.of(cleanser, toner, sunscreen));

        // 3 products for Cleanser, 1 for Toner, 0 for Sunscreen -> Total 4 products
        Product p1 = Product.builder().id(UUID.randomUUID()).name("Cleanser A").category(cleanser).build();
        Product p2 = Product.builder().id(UUID.randomUUID()).name("Cleanser B").category(cleanser).build();
        Product p3 = Product.builder().id(UUID.randomUUID()).name("Cleanser C").category(cleanser).build();
        Product p4 = Product.builder().id(UUID.randomUUID()).name("Toner A").category(toner).build();

        when(productRepository.findAll(any(Specification.class))).thenReturn(List.of(p1, p2, p3, p4));

        List<CategorySalesReport> reports = categoryReportService.getCategoryPercentage();

        assertThat(reports).hasSize(3);

        // Cleanser: 3 / 4 = 75.0%
        assertThat(reports.get(0).categoryName()).isEqualTo("Cleanser");
        assertThat(reports.get(0).total()).isEqualTo(3);
        assertThat(reports.get(0).percentage()).isEqualTo(75.0);

        // Toner: 1 / 4 = 25.0%
        assertThat(reports.get(1).categoryName()).isEqualTo("Toner");
        assertThat(reports.get(1).total()).isEqualTo(1);
        assertThat(reports.get(1).percentage()).isEqualTo(25.0);

        // Sunscreen: 0 / 4 = 0.0% (WAS PREVIOUSLY MISSING, NOW INCLUDED!)
        assertThat(reports.get(2).categoryName()).isEqualTo("Sunscreen");
        assertThat(reports.get(2).total()).isEqualTo(0);
        assertThat(reports.get(2).percentage()).isEqualTo(0.0);
    }

    @Test
    @DisplayName("Should return all categories with 0.0% when grand total of products is 0")
    void getCategoryPercentage_whenNoProductsExist_returnsAllCategoriesWithZeroPercent() {
        Category cleanser = Category.builder().id(UUID.randomUUID()).name("Cleanser").build();
        Category moisturizer = Category.builder().id(UUID.randomUUID()).name("Moisturizer").build();

        when(categoryRepository.findAll()).thenReturn(List.of(cleanser, moisturizer));
        when(productRepository.findAll(any(Specification.class))).thenReturn(List.of());

        List<CategorySalesReport> reports = categoryReportService.getCategoryPercentage();

        assertThat(reports).hasSize(2);
        assertThat(reports).allMatch(r -> r.total() == 0 && r.percentage() == 0.0);
    }

    @Test
    @DisplayName("Should return empty list when no best selling products are found")
    void getBestSellingProducts_whenNoRows_returnsEmptyList() {
        when(orderItemDetailRepository.findBestSellingProducts(any(), eq(10)))
                .thenReturn(List.of());

        List<BestSellingProductDto> result = categoryReportService.getBestSellingProducts(null, null, 10);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should enrich best selling products with full product details")
    void getBestSellingProducts_whenRowsExist_returnsEnrichedDtos() {
        UUID prodId = UUID.randomUUID();
        BestSellingProductDto row = new BestSellingProductDto(prodId, 15L, BigDecimal.valueOf(450.0), 5L);

        when(orderItemDetailRepository.findBestSellingProducts(any(), eq(10)))
                .thenReturn(List.of(row));

        Product product = Product.builder()
                .id(prodId)
                .name("Super Serum")
                .thumbnail("https://example.com/serum.jpg")
                .salePrice(BigDecimal.valueOf(30.0))
                .category(Category.builder().name("Serum").build())
                .build();

        ProductDto productDto = ProductDto.builder()
                .id(prodId)
                .name("Super Serum")
                .thumbnail("https://example.com/serum.jpg")
                .salePrice(BigDecimal.valueOf(30.0))
                .categoryName("Serum")
                .build();

        when(productRepository.findAllByIdIn(List.of(prodId))).thenReturn(List.of(product));
        when(productMapper.toResponse(product)).thenReturn(productDto);

        List<BestSellingProductDto> result = categoryReportService.getBestSellingProducts(
                LocalDate.now().minusDays(30),
                LocalDate.now(),
                10
        );

        assertThat(result).hasSize(1);
        BestSellingProductDto dto = result.get(0);
        assertThat(dto.getProductId()).isEqualTo(prodId);
        assertThat(dto.getProductName()).isEqualTo("Super Serum");
        assertThat(dto.getImageUrl()).isEqualTo("https://example.com/serum.jpg");
        assertThat(dto.getPrice()).isEqualTo(BigDecimal.valueOf(30.0));
        assertThat(dto.getCategoryName()).isEqualTo("Serum");
        assertThat(dto.getQuantitySold()).isEqualTo(15L);
        assertThat(dto.getTotalRevenue()).isEqualTo(BigDecimal.valueOf(450.0));
        assertThat(dto.getTotalOrders()).isEqualTo(5L);
        assertThat(dto.getProduct()).isEqualTo(productDto);
    }

    @Test
    @DisplayName("Should cap limit between 1 and 100")
    void getBestSellingProducts_capsLimit() {
        when(orderItemDetailRepository.findBestSellingProducts(any(), eq(100)))
                .thenReturn(List.of());

        categoryReportService.getBestSellingProducts(null, null, 500);
        verify(orderItemDetailRepository).findBestSellingProducts(any(), eq(100));

        when(orderItemDetailRepository.findBestSellingProducts(any(), eq(10)))
                .thenReturn(List.of());
        categoryReportService.getBestSellingProducts(null, null, -5);
        verify(orderItemDetailRepository).findBestSellingProducts(any(), eq(10));
    }
}
