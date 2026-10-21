package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Repository.BrandRepository;
import com.tola.rupp.kh.store.SkinCareStore.audit.annotation.Auditable;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Brand;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.AuditActions;
import com.tola.rupp.kh.store.SkinCareStore.exception.DuplicateResourceException;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.service.BrandService;
import com.tola.rupp.kh.store.SkinCareStore.util.SlugUtil;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BrandServiceImpl implements BrandService {

    private final BrandRepository brandRepository;

//    @Override
//    @Transactional
//    @Auditable(actions = AuditActions.CREATE, module = "BRAND", description = "Created Brand")
//    public Brand create(Brand brand) {
//        brand.setIsActive(true);
//        brand.setCreatedAt(LocalDate.now());
//        brand.setUpdatedAt(LocalDate.now());
//        return brandRepository.save(brand);
//    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.CREATE, module = "BRAND", description = "Created Brand")
    public Brand create(Brand brand) {
        if (brand.getName() != null) {
            brand.setName(brand.getName().trim());
            if (brand.getName().length() > 50) {
                brand.setName(brand.getName().substring(0, 50));
            }
        }

        if (brand.getSlug() == null || brand.getSlug().isBlank()) {
            brand.setSlug(SlugUtil.toSlug(brand.getName(), 50));
        } else {
            brand.setSlug(SlugUtil.toSlug(brand.getSlug(), 50));
        }

        if (brandRepository.existsByNameIgnoreCase(brand.getName())) {
            throw new DuplicateResourceException("Brand name already exists: " + brand.getName());
        }
        if (brandRepository.existsBySlug(brand.getSlug())) {
            throw new DuplicateResourceException("Brand slug already exists: " + brand.getSlug());
        }

        brand.setIsActive(true);
        brand.setCreatedAt(LocalDate.now());
        brand.setUpdatedAt(LocalDate.now());
        return brandRepository.save(brand);
    }

    @Override
    public List<Brand> findAll(Boolean isActive) {
        return brandRepository.findByIsActive(true);
    }

    @Override
    public Optional<Brand> findById(@NonNull UUID id) throws ResourceNotFoundException {
        String message = "Not Found Brand with id: " + id;
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(message));
        return Optional.of(brand);
    }

//    @Override
//    @Transactional
//    @Auditable(actions = AuditActions.UPDATE, module = "BRAND", description = "Updated Brand")
//    public Brand update(UUID id, Brand brand) {
//        String message = "Not Found Brand with id: " + id;
//        Brand existing = brandRepository.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException(message));
//
//        existing.setName(brand.getName());
//        existing.setSlug(brand.getSlug());
//        existing.setUpdatedAt(LocalDate.now());
//
//        return brandRepository.save(existing);
//    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.UPDATE, module = "BRAND", description = "Updated Brand")
    public Brand update(UUID id, Brand brand) {
        Brand existing = brandRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Not Found Brand with id: " + id));

        if (brand.getName() != null) {
            brand.setName(brand.getName().trim());
            if (brand.getName().length() > 50) {
                brand.setName(brand.getName().substring(0, 50));
            }
        }

        if (brand.getSlug() == null || brand.getSlug().isBlank()) {
            brand.setSlug(SlugUtil.toSlug(brand.getName(), 50));
        } else {
            brand.setSlug(SlugUtil.toSlug(brand.getSlug(), 50));
        }

        if (brandRepository.existsByNameIgnoreCaseAndIdNot(brand.getName(), id)) {
            throw new DuplicateResourceException("Brand name already exists: " + brand.getName());
        }
        if (brandRepository.existsBySlugAndIdNot(brand.getSlug(), id)) {
            throw new DuplicateResourceException("Brand slug already exists: " + brand.getSlug());
        }

        existing.setName(brand.getName());
        existing.setSlug(brand.getSlug());
        existing.setDescription(brand.getDescription());
        existing.setUpdatedAt(LocalDate.now());
        return brandRepository.save(existing);
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.DELETE, module = "BRAND", description = "Deleted Brand")
    public void delete(UUID id) {
        brandRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Brand with id: " + id));

        brandRepository.deleteById(id);
    }
}
