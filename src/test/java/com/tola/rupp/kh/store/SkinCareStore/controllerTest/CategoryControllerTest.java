package com.tola.rupp.kh.store.SkinCareStore.controllerTest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Category;
import com.tola.rupp.kh.store.SkinCareStore.controller.CategoryController;
import com.tola.rupp.kh.store.SkinCareStore.dto.CategoryDto;
import com.tola.rupp.kh.store.SkinCareStore.service.CategoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CategoryControllerTest {

    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private CategoryController categoryController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(categoryController).build();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("POST /category JSON creates category with imageUrl")
    void create_json_returnsCreatedCategoryWithImageUrl() throws Exception {
        UUID id = UUID.randomUUID();
        CategoryDto requestDto = CategoryDto.builder()
                .name("Toner")
                .description("Soothing toner")
                .imageUrl("https://example.com/toner.jpg")
                .build();

        Category saved = Category.builder()
                .id(id)
                .name("Toner")
                .description("Soothing toner")
                .slug("toner")
                .imageUrl("https://example.com/toner.jpg")
                .build();
        saved.setIsActive(true);

        when(categoryService.create(any(Category.class))).thenReturn(saved);

        mockMvc.perform(post("/category")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.name").value("Toner"))
                .andExpect(jsonPath("$.data.imageUrl").value("https://example.com/toner.jpg"));
    }

    @Test
    @DisplayName("POST /category/with-image Multipart creates category with uploaded image")
    void create_multipart_returnsCreatedCategoryWithUploadedImage() throws Exception {
        UUID id = UUID.randomUUID();
        MockMultipartFile image = new MockMultipartFile(
                "image", "cleanser.jpg", "image/jpeg", "image bytes".getBytes()
        );

        Category saved = Category.builder()
                .id(id)
                .name("Cleanser")
                .description("Facial wash")
                .slug("cleanser")
                .imageUrl("https://res.cloudinary.com/demo/cleanser.jpg")
                .build();
        saved.setIsActive(true);

        when(categoryService.create(any(Category.class), any())).thenReturn(saved);

        mockMvc.perform(multipart("/category")
                        .file(image)
                        .param("name", "Cleanser")
                        .param("description", "Facial wash"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Cleanser"))
                .andExpect(jsonPath("$.data.imageUrl").value("https://res.cloudinary.com/demo/cleanser.jpg"));
    }

    @Test
    @DisplayName("POST /category/{id}/image uploads image for existing category")
    void uploadImage_returnsUpdatedCategory() throws Exception {
        UUID id = UUID.randomUUID();
        MockMultipartFile image = new MockMultipartFile(
                "image", "new-avatar.jpg", "image/jpeg", "bytes".getBytes()
        );

        Category updated = Category.builder()
                .id(id)
                .name("Serum")
                .slug("serum")
                .description("Serum desc")
                .imageUrl("https://res.cloudinary.com/demo/new-avatar.jpg")
                .build();

        when(categoryService.uploadImage(eq(id), any())).thenReturn(updated);

        mockMvc.perform(multipart("/category/" + id + "/image")
                        .file(image))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.imageUrl").value("https://res.cloudinary.com/demo/new-avatar.jpg"));
    }

    @Test
    @DisplayName("GET /category/{id} returns category with imageUrl")
    void findById_returnsCategoryWithImageUrl() throws Exception {
        UUID id = UUID.randomUUID();
        Category cat = Category.builder()
                .id(id)
                .name("Exfoliator")
                .slug("exfoliator")
                .description("Scrub")
                .imageUrl("https://res.cloudinary.com/demo/exfoliator.jpg")
                .build();
        cat.setIsActive(true);

        when(categoryService.findById(id)).thenReturn(Optional.of(cat));

        mockMvc.perform(get("/category/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Exfoliator"))
                .andExpect(jsonPath("$.data.imageUrl").value("https://res.cloudinary.com/demo/exfoliator.jpg"));
    }
}
