package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Repository.CategoryRepository;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Category;
import com.tola.rupp.kh.store.SkinCareStore.dto.CategoryDto;
import com.tola.rupp.kh.store.SkinCareStore.exception.DuplicateResourceException;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.service.CategoryService;
import com.tola.rupp.kh.store.SkinCareStore.util.SlugUtil;
import com.tola.rupp.kh.store.SkinCareStore.audit.annotation.Auditable;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.AuditActions;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    @Override
    @Transactional
    @CacheEvict(value = "category", allEntries = true) // Clear Redis cache on create
    @Auditable(actions = AuditActions.CREATE, module = "CATEGORY", description = "Created Category")
    public Category create(Category category) {
        if (category.getName() != null) {
            category.setName(category.getName().trim());
            if (category.getName().length() > 150) {
                category.setName(category.getName().substring(0, 150));
            }
        }

        if (category.getSlug() == null || category.getSlug().isBlank()) {
            category.setSlug(SlugUtil.toSlug(category.getName(), 150));
        } else {
            category.setSlug(SlugUtil.toSlug(category.getSlug(), 150));
        }

        if (category.getDescription() == null || category.getDescription().isBlank()) {
            category.setDescription(category.getName() != null ? category.getName() : "");
        } else if (category.getDescription().length() > 150) {
            category.setDescription(category.getDescription().substring(0, 150));
        }

        if (categoryRepository.existsByNameIgnoreCase(category.getName())) {
            throw new DuplicateResourceException("Category name already exists: " + category.getName());
        }
        if (categoryRepository.existsBySlug(category.getSlug())) {
            throw new DuplicateResourceException("Category slug already exists: " + category.getSlug());
        }

        category.setIsActive(true);
        category.setCreatedAt(LocalDate.now());
        return categoryRepository.save(category);
    }

    @Override
    public Optional<Category> findById(UUID id) {
        String message = "category id not found " + id;
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(message));

        return Optional.of(category);
    }

    @Override
    @Transactional
    @CacheEvict(value = "category", allEntries = true) // Clear Redis cache on update
    @Auditable(actions = AuditActions.UPDATE, module = "CATEGORY", description = "Updated Category")
    public Category update(UUID id, Category category) {
        String message = "Category id not found " + id;

        Category existingCategory = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(message));

        if (category.getName() != null) {
            category.setName(category.getName().trim());
            if (category.getName().length() > 150) {
                category.setName(category.getName().substring(0, 150));
            }
        }

        if (category.getSlug() == null || category.getSlug().isBlank()) {
            category.setSlug(SlugUtil.toSlug(category.getName(), 150));
        } else {
            category.setSlug(SlugUtil.toSlug(category.getSlug(), 150));
        }

        if (category.getDescription() == null || category.getDescription().isBlank()) {
            category.setDescription(category.getName() != null ? category.getName() : "");
        } else if (category.getDescription().length() > 150) {
            category.setDescription(category.getDescription().substring(0, 150));
        }

        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(category.getName(), id)) {
            throw new DuplicateResourceException("Category name already exists: " + category.getName());
        }
        if (categoryRepository.existsBySlugAndIdNot(category.getSlug(), id)) {
            throw new DuplicateResourceException("Category slug already exists: " + category.getSlug());
        }

        existingCategory.setName(category.getName());
        existingCategory.setSlug(category.getSlug());
        existingCategory.setDescription(category.getDescription());

        if (category.getIsActive() != null) {
            existingCategory.setIsActive(category.getIsActive());
        }

        existingCategory.setUpdatedAt(LocalDate.now());

        return categoryRepository.save(existingCategory);
    }

    @Override
    @Transactional
    @CacheEvict(value = "category", allEntries = true) // Clear Redis cache on soft delete/toggle
    @Auditable(actions = AuditActions.DELETE, module = "CATEGORY", description = "Deleted/Toggled Category")
    public Category delete(UUID id) {
        String message = "category id not found " + id;
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(message));

        category.setIsActive(!category.getIsActive());

        return categoryRepository.save(category);
    }

    @Override
    public List<Category> getAll() {
        return categoryRepository.findAll();
    }

    @Override
    @Cacheable(value = "category", key = "'active:' + #active")
    @Transactional(readOnly = true)
    public List<CategoryDto> findByActive(Boolean active) {
        List<Category> categories = categoryRepository.findByIsActive(active);
        if (categories.isEmpty()) {
            throw new ResourceNotFoundException(
                    "No categories found with status: " + active
            );
        }
        return categories
                .stream()
                .map(c -> CategoryDto.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .description(c.getDescription())
                        .slug(c.getSlug())
                        .createdAt(c.getCreatedAt())
                        .updatedAt(c.getUpdatedAt())
                        .isActive(c.getIsActive())
                        .build()
                )
                .toList();
    }
}