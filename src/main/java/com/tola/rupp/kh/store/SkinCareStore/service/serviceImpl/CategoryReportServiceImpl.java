package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Repository.ProductRepository;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Product;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.CategorySalesReport;
import com.tola.rupp.kh.store.SkinCareStore.service.CategoryReportService;
import com.tola.rupp.kh.store.SkinCareStore.specification.ProductSpecification;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CategoryReportServiceImpl implements CategoryReportService {

    @Autowired
    private ProductRepository productRepository;

    @Override
    public List<CategorySalesReport> getCategoryPercentage() {

        List<Product> allProducts = productRepository.findAll(ProductSpecification.hastcategory());
        long grandTotal = allProducts.size();
        if (grandTotal == 0)
            return List.of();


        return allProducts.stream()
                .collect(Collectors.groupingBy(p -> p.getCategory().getName(),Collectors.counting()))
                .entrySet()
                .stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> new CategorySalesReport(
                        e.getKey(),
                        e.getValue(),
                        BigDecimal.valueOf(e.getValue() * 100.0 / grandTotal)
                                .setScale(2, RoundingMode.HALF_UP)
                                .doubleValue()))
                .toList();
    }
}
