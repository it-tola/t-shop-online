package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Repository.CategoryRepository;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Category;
import com.tola.rupp.kh.store.SkinCareStore.dto.CategoryDto;
import com.tola.rupp.kh.store.SkinCareStore.service.CloudinaryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CloudinaryService cloudinaryService;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    @DisplayName("Should create category with imageUrl directly from JSON")
    void create_withImageUrl_savesCorrectly() {
        Category input = Category.builder()
                .name("Cleanser")
                .description("Gentle facial cleansers")
                .imageUrl("https://res.cloudinary.com/demo/image/upload/v1/cleanser.jpg")
                .build();

        when(categoryRepository.existsByNameIgnoreCase("Cleanser")).thenReturn(false);
        when(categoryRepository.existsBySlug(any())).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category c = invocation.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        Category saved = categoryService.create(input);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("Cleanser");
        assertThat(saved.getImageUrl()).isEqualTo("https://res.cloudinary.com/demo/image/upload/v1/cleanser.jpg");
        assertThat(saved.getIsActive()).isTrue();
    }

    @Test
    @DisplayName("Should create category with MultipartFile image upload to Cloudinary")
    void create_withImageFile_uploadsToCloudinaryAndSaves() {
        Category input = Category.builder()
                .name("Moisturizer")
                .description("Hydrating cream")
                .build();

        MockMultipartFile image = new MockMultipartFile(
                "image", "moisturizer.png", "image/png", "fake image bytes".getBytes()
        );

        when(cloudinaryService.uploadImage(image)).thenReturn("https://res.cloudinary.com/demo/image/upload/v1/moisturizer.png");
        when(categoryRepository.existsByNameIgnoreCase("Moisturizer")).thenReturn(false);
        when(categoryRepository.existsBySlug(any())).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category c = invocation.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        Category saved = categoryService.create(input, image);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("Moisturizer");
        assertThat(saved.getImageUrl()).isEqualTo("https://res.cloudinary.com/demo/image/upload/v1/moisturizer.png");
        verify(cloudinaryService, times(1)).uploadImage(image);
    }

    @Test
    @DisplayName("Should upload category image and update existing category")
    void uploadImage_updatesExistingCategory() {
        UUID categoryId = UUID.randomUUID();
        Category existing = Category.builder()
                .id(categoryId)
                .name("Serum")
                .description("Anti-aging serum")
                .imageUrl("https://old-image.com/serum.jpg")
                .build();

        MockMultipartFile newImage = new MockMultipartFile(
                "image", "serum-new.png", "image/png", "new bytes".getBytes()
        );

        when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(existing));
        when(cloudinaryService.uploadImage(newImage)).thenReturn("https://res.cloudinary.com/demo/image/upload/v2/serum-new.png");
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category updated = categoryService.uploadImage(categoryId, newImage);

        assertThat(updated.getImageUrl()).isEqualTo("https://res.cloudinary.com/demo/image/upload/v2/serum-new.png");
        verify(cloudinaryService).uploadImage(newImage);
        verify(categoryRepository).save(existing);
    }

    @Test
    @DisplayName("Should return CategoryDto with imageUrl in findByActive")
    void findByActive_includesImageUrl() {
        Category cat = Category.builder()
                .id(UUID.randomUUID())
                .name("Sunscreen")
                .description("SPF 50 Protection")
                .slug("sunscreen")
                .imageUrl("https://res.cloudinary.com/demo/image/upload/v1/sunscreen.jpg")
                .build();
        cat.setIsActive(true);

        when(categoryRepository.findByIsActive(true)).thenReturn(List.of(cat));

        List<CategoryDto> results = categoryService.findByActive(true);

        assertThat(results).hasSize(1);
        CategoryDto dto = results.get(0);
        assertThat(dto.getName()).isEqualTo("Sunscreen");
        assertThat(dto.getImageUrl()).isEqualTo("https://res.cloudinary.com/demo/image/upload/v1/sunscreen.jpg");
    }
}
