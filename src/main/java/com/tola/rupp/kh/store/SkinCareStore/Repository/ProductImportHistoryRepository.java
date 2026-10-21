package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.ProductImportHistory;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductImportHistoryRepository extends JpaRepository<ProductImportHistory, UUID> {

    @EntityGraph(value = "ProductImportHistorry.withRelations",attributePaths = {"product", "supplier"})
    @NonNull
    Page<ProductImportHistory> findAll(@NonNull Pageable pageable);
    long countByIsActiveTrue();

    @EntityGraph(attributePaths = {"product"})
    @NonNull
    Optional<ProductImportHistory> findById(@NonNull UUID id);

    Optional<ProductImportHistory> findByProductIdAndSupplierId(UUID productId, UUID supplierId);
}
