package com.it_tola.tola_store.service;

import com.it_tola.tola_store.common.entity.Product;
import com.it_tola.tola_store.common.entity.ProductImportHistory;
import com.it_tola.tola_store.dto.ProductImportHistoryDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface ProductImportHistoryService {

    ProductImportHistory create(ProductImportHistory productImportHistory);

    Product findById(UUID id);

    Page<ProductImportHistoryDto> getImportHistory(Pageable pageable);

    List<ProductImportHistoryDto> getCachedContent(Pageable pageable);

    ProductImportHistoryDto deleted(UUID id);
}
