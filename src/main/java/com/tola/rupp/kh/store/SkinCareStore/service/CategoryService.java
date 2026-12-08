package com.tola.rupp.kh.store.SkinCareStore.service;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.Category;
import com.tola.rupp.kh.store.SkinCareStore.dto.CategoryDto;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryService {

    Category create(Category category);

    Category create(Category category, MultipartFile image);

    Optional<Category> findById(UUID id);

    Category update(UUID id, Category category);

    Category update(UUID id, Category category, MultipartFile image);

    Category uploadImage(UUID id, MultipartFile image);

    Category delete(UUID id);

    List<Category> getAll();

    List<CategoryDto> findByActive(Boolean active);

}
