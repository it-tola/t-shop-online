package com.tola.rupp.kh.store.SkinCareStore.controller;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.ProductImportHistoryMapper;
import com.tola.rupp.kh.store.SkinCareStore.Mapper.ProductMapper;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Product;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.ProductImportHistory;
import com.tola.rupp.kh.store.SkinCareStore.data.MultipleResponse;
import com.tola.rupp.kh.store.SkinCareStore.data.SingleResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.ProductDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.ProductImportHistoryDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.UploadProductImageDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.request.ProductFilterRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.request.ProductUpdateRequest;
import jakarta.validation.Valid;
import com.tola.rupp.kh.store.SkinCareStore.service.CloudinaryService;
import com.tola.rupp.kh.store.SkinCareStore.service.ProductImportHistoryService;
import com.tola.rupp.kh.store.SkinCareStore.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("product")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final ProductImportHistoryMapper productImportHistoryMapper;
    private final ProductImportHistoryService productImportHistoryService;
    private final CloudinaryService cloudinaryService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ROLE_ADMIN','ROLE_SALE')")
    public ResponseEntity<SingleResponse<ProductDto>> create(@ModelAttribute @Validated ProductDto productDto,
                                                             @RequestParam("image") MultipartFile image){
        String uploadImage = cloudinaryService.uploadImage(image);

        Product request = ProductMapper.INSTANCE.toRequest(productDto);
        request.setThumbnail(uploadImage);
        request =  productService.create(request);
        ProductDto response = ProductMapper.INSTANCE.toResponse(request);

        return ResponseEntity
                .ok(SingleResponse
                        .success("Product is created successfully", response));
    }
    @GetMapping("/getAll")
    public ResponseEntity<SingleResponse<List<ProductDto>>> retrievedProduct(){
        List<ProductDto> products = productService.retrievedProduct();
        return ResponseEntity
                .ok(SingleResponse
                        .success("Retrieved Data successfully",products));
    }

    @PatchMapping("/setSalePrice/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN')")
    public ResponseEntity<SingleResponse<ProductDto>> setSalePrice(@PathVariable UUID id, @RequestBody @Validated ProductDto salePrice){
        Product request = ProductMapper.INSTANCE.toRequest(salePrice);
         request = productService.setSalePrice(id, request);
        ProductDto response = ProductMapper.INSTANCE.toResponse(request);

        return ResponseEntity
                .ok(SingleResponse
                        .success("កំណត់ថ្លៃលក់បានជោគជ័យ", response));
    }

    @GetMapping("{id}")
    public ResponseEntity<SingleResponse<Optional<ProductDto>>> getById(@PathVariable UUID id){
        Optional<ProductDto> byId = productService.getById(id);
        return ResponseEntity
                .ok(SingleResponse
                        .success("Product is created successfully", byId));
    }

    @GetMapping("/search")
    public MultipleResponse<ProductDto> searchProducts(@RequestParam(required = false) String search, Pageable pageable) {
        Page<ProductDto> productDtos = productService.searchProducts(search, pageable);
        return MultipleResponse.success("See product for filter", productDtos);
    }

    @GetMapping
    public ResponseEntity<MultipleResponse<ProductDto>> retrieved(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {Sort sort = sortDir.equalsIgnoreCase("desc")
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<ProductDto> products = productService.getAll(pageable);

        return ResponseEntity.ok(
                MultipleResponse.success("Retrieved successfully.", products)
        );
    }

    @PutMapping("{id}")
    public ResponseEntity<SingleResponse<ProductDto>> update(@PathVariable UUID id, @Valid @RequestBody ProductUpdateRequest request) {
        Product productRequest = ProductMapper.INSTANCE.toRequest(request);
        Product update = productService.update(id, productRequest);
        ProductDto response = ProductMapper.INSTANCE.toResponse(update);

        return ResponseEntity
                .ok(SingleResponse
                        .success("Product is updated successfully", response));
    }

    @PatchMapping("{id}")
    public ResponseEntity<SingleResponse<List<ProductDto>>> deleted(@PathVariable UUID id){
        List<Product> deleted = productService.deleted(id);
        List<ProductDto> list = deleted
                .stream()
                .map(ProductMapper.INSTANCE::toResponse)
                .toList();
        return ResponseEntity.ok(SingleResponse.success("Product is Froze successfully",list));
    }

    @PostMapping("/importProduct")
    public ResponseEntity<SingleResponse<ProductImportHistoryDto>> create(@RequestBody @Validated ProductImportHistoryDto productImportHistoryDto){
        ProductImportHistory entity = productImportHistoryMapper.toEntity(productImportHistoryDto);
        entity = productImportHistoryService.create(entity);
        return ResponseEntity
                .ok(SingleResponse
                .success("Import Product Successfully", productImportHistoryMapper.toResponse(entity)));
    }

    @GetMapping("/importProduct")
    public ResponseEntity<MultipleResponse<ProductImportHistoryDto>> getAll( @RequestParam(defaultValue = "0") int page,
                                                                                   @RequestParam(defaultValue = "10") int size){
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<ProductImportHistoryDto> importHistory = productImportHistoryService.getImportHistory(pageable);
        return ResponseEntity
                .ok(MultipleResponse
                        .success("Import Product Successfully", importHistory));
    }

    @PatchMapping("/importProduct/{id}")
    public ResponseEntity<SingleResponse<ProductImportHistoryDto>> updateStatus(@PathVariable UUID id){
        ProductImportHistoryDto response = productImportHistoryService.deleted(id);
        return ResponseEntity
                .ok(SingleResponse
                        .success("Import Product is Froze Successfully", response));
    }

//    upload images
    @PostMapping(value = "/{productId}/uploadImage", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SingleResponse<List<UploadProductImageDto>>> uploadImage(
            @PathVariable UUID productId,
            @RequestParam("files") List<MultipartFile> files) throws IllegalAccessException {
        List<UploadProductImageDto> result = productService.createProductImage(productId, files);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(SingleResponse.success("upload image successfully", result));
    }


    /**
     * GET /api/products/filter?hasImage=true&categoryId=...&brandId=...&colourId=...&page=0&size=20
     * Every param optional.
     */
    @GetMapping("/filter")
    public ResponseEntity<Page<ProductDto>> filterByQueryParams(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) UUID brandId,
            @RequestParam(required = false) UUID colourId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean inStockOnly,
            @RequestParam(required = false) Boolean hasImage,
            @RequestParam(required = false) Integer minImageCount,
            @PageableDefault(size = 20) Pageable pageable) {
        ProductFilterRequest filter = ProductFilterRequest.builder()
                .name(name)
                .categoryId(categoryId)
                .brandId(brandId)
                .colourId(colourId)
                .minPrice(minPrice)
                .maxPrice(maxPrice)
                .inStockOnly(inStockOnly)
                .hasImage(hasImage)
                .minImageCount(minImageCount)
                .build();

        return ResponseEntity.ok(productService.filterProducts(filter, pageable));
    }

    /**
     * POST /api/products/filter with a JSON body - convenient when you
     * have many optional filters to pass at once.
     */
    @PostMapping(value = "/filter", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MultipleResponse<ProductDto>> filterByBody(@RequestPart(value = "image", required = false) MultipartFile image,
            @RequestPart(value = "filter", required = false) ProductFilterRequest filter, @PageableDefault(size = 20) Pageable pageable) {

        Page<ProductDto> productDtos = productService.filterProducts(filter, image, pageable);

        return ResponseEntity.ok(MultipleResponse.success("",productDtos));
    }
}
