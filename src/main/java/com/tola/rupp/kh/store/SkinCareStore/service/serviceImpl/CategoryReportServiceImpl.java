package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.ProductMapper;
import com.tola.rupp.kh.store.SkinCareStore.Repository.CategoryRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.OrderItemDetailRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.ProductRepository;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Category;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.OrderItemDetail;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Product;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.OrderStatus;
import com.tola.rupp.kh.store.SkinCareStore.dto.BestSellingProductDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.ProductDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.CategorySalesReport;
import com.tola.rupp.kh.store.SkinCareStore.service.CategoryReportService;
import com.tola.rupp.kh.store.SkinCareStore.specification.OrderItemSpecification;
import com.tola.rupp.kh.store.SkinCareStore.specification.ProductSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryReportServiceImpl implements CategoryReportService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderItemDetailRepository orderItemDetailRepository;
    private final ProductMapper productMapper;

    private static final List<OrderStatus> SOLD_STATUSES = List.of(
            OrderStatus.PAID,
            OrderStatus.PROCESSING,
            OrderStatus.SHIPPING,
            OrderStatus.DELIVERED
    );

    @Override
    @Transactional(readOnly = true)
    public List<CategorySalesReport> getCategoryPercentage() {
        List<Category> allCategories = categoryRepository.findAll();
        List<Product> allProducts = productRepository.findAll(ProductSpecification.hastcategory());
        long grandTotal = allProducts.size();

        // Count products grouped by category name
        Map<String, Long> productCountByCategory = allProducts.stream()
                .filter(p -> p.getCategory() != null && p.getCategory().getName() != null)
                .collect(Collectors.groupingBy(p -> p.getCategory().getName(), Collectors.counting()));

        // Ensure ALL categories are included, even those with 0 products (0% percentage)
        Map<String, Long> completeCategoryCounts = new LinkedHashMap<>();
        for (Category category : allCategories) {
            if (category.getName() != null && !category.getName().isBlank()) {
                completeCategoryCounts.put(category.getName(), productCountByCategory.getOrDefault(category.getName(), 0L));
            }
        }

        // Also include any category from products in case it wasn't in allCategories
        productCountByCategory.forEach(completeCategoryCounts::putIfAbsent);

        return completeCategoryCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .map(e -> {
                    long count = e.getValue();
                    double percentage = grandTotal > 0
                            ? BigDecimal.valueOf(count * 100.0 / grandTotal)
                                    .setScale(2, RoundingMode.HALF_UP)
                                    .doubleValue()
                            : 0.0;
                    return new CategorySalesReport(e.getKey(), count, percentage);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BestSellingProductDto> getBestSellingProducts(LocalDate from, LocalDate to, int limits) {
        int safeLimit = limits > 0 ? Math.min(limits, 100) : 10;
        Specification<OrderItemDetail> spec = soldBetween(from, to);

        List<BestSellingProductDto> rows =
                orderItemDetailRepository.findBestSellingProducts(spec, safeLimit);

        if (rows.isEmpty()){
            return List.of();
        }
        Map<UUID, Product> products = loadProducts(rows);
        return rows.stream()
                .map(row -> toDto(row, products.get(row.getProductId())))
                .toList();
    }

    private Specification<OrderItemDetail> soldBetween(LocalDate from, LocalDate to) {
        List<Specification<OrderItemDetail>> specs = new ArrayList<>();
        specs.add(OrderItemSpecification.orderStatusIn(SOLD_STATUSES));
        if (from != null) {
            specs.add(OrderItemSpecification.orderCreatedFrom(from));
        }
        if (to != null) {
            specs.add(OrderItemSpecification.orderCreatedBefore(to));
        }
        return Specification.allOf(specs);
    }

    private Map<UUID, Product> loadProducts(List<BestSellingProductDto> rows) {
        List<UUID> ids = rows.stream().map(BestSellingProductDto::getProductId).toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return productRepository.findAllByIdIn(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity(), (p1, p2) -> p1));
    }

    private BestSellingProductDto toDto(BestSellingProductDto row, Product product) {
        ProductDto productDto = product != null ? productMapper.toResponse(product) : null;
        return new BestSellingProductDto(
                productDto,
                row.getQuantitySold(),
                row.getTotalRevenue(),
                row.getTotalOrders()
        );
    }
}
