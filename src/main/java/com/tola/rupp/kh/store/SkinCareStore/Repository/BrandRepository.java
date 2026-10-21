package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.Brand;
import org.jspecify.annotations.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BrandRepository extends JpaRepository<Brand , UUID> {

    @NonNull List<Brand> findByIsActive(Boolean isActive);

    @NonNull Optional<Brand> findById(@NonNull UUID id);

    boolean existsByNameIgnoreCase(String name);
    boolean existsBySlug(String slug);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
    boolean existsBySlugAndIdNot(String slug, UUID id);

}
