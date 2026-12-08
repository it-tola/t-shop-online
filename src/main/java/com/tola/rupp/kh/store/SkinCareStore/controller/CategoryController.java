package com.tola.rupp.kh.store.SkinCareStore.controller;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.CategoryMapper;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Category;
import com.tola.rupp.kh.store.SkinCareStore.data.SingleResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.CategoryDto;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/category")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryService categoryService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SingleResponse<CategoryDto>> create(@RequestBody @Validated CategoryDto categoryDto) {
        Category request = CategoryMapper.INSTANCE.toRequest(categoryDto);
        request = categoryService.create(request);
        CategoryDto response = CategoryMapper.INSTANCE.toResponse(request);

        return ResponseEntity
                .ok(SingleResponse.success("Category is created", response));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SingleResponse<CategoryDto>> createWithImage(
            @ModelAttribute @Validated CategoryDto categoryDto,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        Category request = CategoryMapper.INSTANCE.toRequest(categoryDto);
        request = categoryService.create(request, image);
        CategoryDto response = CategoryMapper.INSTANCE.toResponse(request);

        return ResponseEntity
                .ok(SingleResponse.success("Category is created", response));
    }

    @PostMapping(value = {"/{id}/image", "/{id}/upload-image"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SingleResponse<CategoryDto>> uploadImage(
            @PathVariable UUID id,
            @RequestParam("image") MultipartFile image) {
        Category category = categoryService.uploadImage(id, image);
        CategoryDto response = CategoryMapper.INSTANCE.toResponse(category);

        return ResponseEntity
                .ok(SingleResponse.success("Category image uploaded successfully", response));
    }

    @GetMapping("/getAll")
    public ResponseEntity<SingleResponse<List<CategoryDto>>> getALl() {
        List<Category> categories = categoryService.getAll();

        List<CategoryDto> response = categories
                .stream()
                .map(CategoryMapper.INSTANCE::toResponse)
                .toList();

        return ResponseEntity.ok(
                SingleResponse.success("Category retrieved successfully", response));
    }

    @GetMapping
    public ResponseEntity<SingleResponse<List<CategoryDto>>> retrievedData(
            @RequestParam(required = false) Boolean status) {
        List<CategoryDto> response;
        if (status == null) {
            response = categoryService.getAll()
                    .stream()
                    .map(CategoryMapper.INSTANCE::toResponse)
                    .toList();
        } else {
            response = categoryService.findByActive(status);
        }

        return ResponseEntity.ok(
                SingleResponse.success("Category retrieved successfully", response)
        );
    }

    @GetMapping("{id}")
    public ResponseEntity<SingleResponse<CategoryDto>> findById(@PathVariable UUID id) {
        Category category = categoryService.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        CategoryDto response = CategoryMapper.INSTANCE.toResponse(category);

        return ResponseEntity
                .ok(SingleResponse.success("Retrieved By id Successfully", response));
    }

    @PutMapping(value = "{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SingleResponse<CategoryDto>> update(
            @PathVariable UUID id,
            @RequestBody @Validated CategoryDto categoryDto) {
        Category update = categoryService.update(id, CategoryMapper.INSTANCE.toRequest(categoryDto));
        CategoryDto response = CategoryMapper.INSTANCE.toResponse(update);
        return ResponseEntity
                .ok(SingleResponse.success("Category is updated successfully", response));
    }

    @PutMapping(value = "{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SingleResponse<CategoryDto>> updateWithImage(
            @PathVariable UUID id,
            @ModelAttribute @Validated CategoryDto categoryDto,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        Category update = categoryService.update(id, CategoryMapper.INSTANCE.toRequest(categoryDto), image);
        CategoryDto response = CategoryMapper.INSTANCE.toResponse(update);
        return ResponseEntity
                .ok(SingleResponse.success("Category is updated successfully", response));
    }

    @PatchMapping("{id}")
    public ResponseEntity<SingleResponse<CategoryDto>> delete(@PathVariable UUID id) {
        Category delete = categoryService.delete(id);
        CategoryDto response = CategoryMapper.INSTANCE.toResponse(delete);
        return ResponseEntity
                .ok(SingleResponse.success("Category is deleted successfully", response));
    }
}
