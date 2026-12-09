package com.it_tola.tola_store.RepositoryTest;


import com.it_tola.tola_store.Repository.BrandRepository;
import com.it_tola.tola_store.common.entity.Brand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Repository-slice tests for {@link com.it_tola.tola_store.Repository.BrandRepository}.
 * <p>
 * NOTE: This test assumes the Brand entity exposes at least the fields
 * "name" (String) and "isActive" (Boolean) via a builder or setters.
 * Adjust the construction of `activeBrand` / `inactiveBrand` below to
 * match your actual Brand entity if the field names/types differ.
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class BrandRepositoryTest{

    @Autowired
    private BrandRepository brandRepository;

    private Brand activeBrand;

    @BeforeEach
    void setUp() {
        brandRepository.deleteAll();

        activeBrand = new Brand();
        activeBrand.setName("CeraVe");
        activeBrand.setSlug("cerave");
        activeBrand.setIsActive(true);

        Brand inactiveBrand = new Brand();
        inactiveBrand.setName("Discontinued Co");
        inactiveBrand.setSlug("discontinued-co");
        inactiveBrand.setIsActive(false);

        activeBrand = brandRepository.save(activeBrand);
        brandRepository.save(inactiveBrand);
    }

    @Test
    @DisplayName("findByIsActive(true) returns only active brands")
    void findByIsActive_true_returnsActiveBrandsOnly() {
        List<Brand> result = brandRepository.findByIsActive(true);

        assertThat(result)
                .isNotEmpty()
                .extracting(Brand::getName)
                .contains("CeraVe")
                .doesNotContain("Discontinued Co");
    }

    @Test
    @DisplayName("findByIsActive(false) returns only inactive brands")
    void findByIsActive_false_returnsInactiveBrandsOnly() {
        List<Brand> result = brandRepository.findByIsActive(false);

        assertThat(result)
                .isNotEmpty()
                .extracting(Brand::getName)
                .contains("Discontinued Co")
                .doesNotContain("CeraVe");
    }

    @Test
    @DisplayName("findByIsActive returns empty list when no brands match")
    void findByIsActive_noMatches_returnsEmptyList() {
        brandRepository.deleteAll();

        List<Brand> result = brandRepository.findByIsActive(true);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("findById returns the brand when it exists")
    void findById_existingId_returnsBrand() {
        Optional<Brand> result = brandRepository.findById(activeBrand.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("CeraVe");
    }

    @Test
    @DisplayName("findById returns empty Optional when the brand does not exist")
    void findById_nonExistingId_returnsEmptyOptional() {
        Optional<Brand> result = brandRepository.findById(UUID.randomUUID());

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("save persists a brand and generates an id")
    void save_persistsBrandWithGeneratedId() {
        Brand newBrand = new Brand();
        newBrand.setName("La Roche-Posay");
        newBrand.setIsActive(true);

        Brand saved = brandRepository.save(newBrand);

        assertThat(saved.getId()).isNotNull();
        assertThat(brandRepository.findById(saved.getId())).isPresent();
    }
}