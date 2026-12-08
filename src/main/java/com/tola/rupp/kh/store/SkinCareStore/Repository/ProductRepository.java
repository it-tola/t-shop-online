package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.Product;
import lombok.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {

    @EntityGraph(value = "product.withRelations")
    List<Product> findAllByIdIn(Collection<UUID>  ids);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    @NonNull
    @Override
    @EntityGraph(attributePaths = {
            "category",
            "brand",
            "colours",
            "images"})
    Optional<Product> findById(@NonNull UUID id);

    @NonNull
    @Override
    @EntityGraph(attributePaths = {"category", "brand"})
    List<Product> findAll();

    @EntityGraph(attributePaths = {
            "category",
            "brand"
    })
    Page<Product> findByIsActiveTrue(Pageable pageable);
    long countByIsActiveTrue();

    @NonNull
    @Override
    @EntityGraph(attributePaths = {
            "brand",
            "category"
    })
    Page<Product> findAll(@NonNull Specification<Product> specification, @NonNull Pageable pageable);

    @EntityGraph(attributePaths = {
            "brand",
            "category"
    })
    @Query("""
        SELECT p
        FROM Product p
        WHERE
            LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(p.brand.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(p.category.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
        """)
    Page<Product> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);
}