package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.Mapper.ProductImportHistoryMapper;
import com.it_tola.tola_store.Repository.ProductImportHistoryRepository;
import com.it_tola.tola_store.Repository.ProductRepository;
import com.it_tola.tola_store.Repository.SupplierRepository;
import com.it_tola.tola_store.audit.annotation.Auditable;
import com.it_tola.tola_store.common.entity.Product;
import com.it_tola.tola_store.common.entity.ProductImportHistory;
import com.it_tola.tola_store.common.entity.Supplier;
import com.it_tola.tola_store.common.enums.AuditActions;
import com.it_tola.tola_store.dto.ProductImportHistoryDto;
import com.it_tola.tola_store.exception.ResourceNotFoundException;
import com.it_tola.tola_store.service.ProductImportHistoryService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;


@Service
@RequiredArgsConstructor
public class ProductImportHistoryServiceImpl implements ProductImportHistoryService {
    private final ProductImportHistoryRepository productImportHistoryRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final ProductImportHistoryMapper productImportHistoryMapper;

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public Product findById(UUID id){
        return productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    @Override
    public List<ProductImportHistoryDto> getCachedContent(Pageable pageable) {
        return productImportHistoryRepository.findAll(pageable)
                .map(p -> ProductImportHistoryDto.builder()
                        .id(p.getId())
                        .stockQuantity(p.getStockQuantity())
                        .importPrice(p.getImportPrice())
                        .productId(p.getProduct().getId())
                        .productName(p.getProduct().getName())
                        .supplierId(p.getSupplier().getId())
                        .supplierName(p.getSupplier().getSupplierName())
                        .supplierGender(p.getSupplier().getSupplierGender())
                        .supplierPhoneNumber(p.getSupplier().getSupplierPhoneNumber())
                        .isActive(p.getIsActive())
                        .createdAt(p.getCreatedAt())
                        .updatedAt(p.getUpdatedAt())
                        .build())
                .getContent();
    }

    @Override
    @Transactional
    @CacheEvict(value = "productImportHistory", allEntries = true)
    @Auditable(actions = AuditActions.DELETE, module = "Import Product", description = "Deleted Import Product History")
    public ProductImportHistoryDto deleted(UUID id) {
        ProductImportHistory importHistory = productImportHistoryRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found " + id));

        importHistory.setIsActive(!importHistory.getIsActive());
        ProductImportHistory saved = productImportHistoryRepository.save(importHistory);

        return productImportHistoryMapper.toResponse(saved); // ← mapping moved here, session still open
    }

    @Override
    @Cacheable(
            value = "productImportHistory",
            key = "'page:' + #pageable.pageNumber + ':size:' + #pageable.pageSize + ':sort:' + #pageable.sort")
    public Page<ProductImportHistoryDto> getImportHistory(Pageable pageable) {
        Page<ProductImportHistory> historyPage = productImportHistoryRepository.findAll(pageable);
        List<ProductImportHistoryDto> content = historyPage.getContent()
                .stream()
                .map(productImportHistoryMapper::toResponse)
                .toList();
        return new PageImpl<>(content, pageable, historyPage.getTotalElements());
    }

    @Override
    @Transactional
    @CacheEvict(value = "productImportHistory", allEntries = true)
    @Auditable(actions = AuditActions.CREATE,
            module = "Import Product",
            description = "Import Product")
    public ProductImportHistory create(ProductImportHistory productImportHistory) {

        UUID productId = Optional.ofNullable(productImportHistory.getProduct())
                .map(Product::getId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));

        Integer currentStock = Optional.ofNullable(product.getAvailableStock())
                .orElse(0);

        Integer importStock = Optional.ofNullable(productImportHistory.getStockQuantity())
                .orElse(0);

        product.setAvailableStock(currentStock + importStock);
        productRepository.saveAndFlush(product);

        UUID supplierId = Optional.ofNullable(productImportHistory.getSupplier())
                .map(Supplier::getId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));

        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));

        Optional<ProductImportHistory> existingOpt = productImportHistoryRepository
                .findByProductIdAndSupplierId(productId, supplierId);

        if (existingOpt.isPresent()) {
            ProductImportHistory existing = existingOpt.get();
            existing.setStockQuantity(Optional.ofNullable(existing.getStockQuantity()).orElse(0) + importStock);
            if (productImportHistory.getImportPrice() != null) {
                existing.setImportPrice(productImportHistory.getImportPrice());
            }
            existing.setIsActive(true);
            return productImportHistoryRepository.save(existing);
        }

        productImportHistory.setProduct(product);
        productImportHistory.setSupplier(supplier);
        productImportHistory.setIsActive(true);

        return productImportHistoryRepository.save(productImportHistory);
    }
}
