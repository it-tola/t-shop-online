package com.it_tola.tola_store.service;

import com.it_tola.tola_store.common.entity.Product;
import com.it_tola.tola_store.dto.ProductDto;
import com.it_tola.tola_store.dto.UploadProductImageDto;
import com.it_tola.tola_store.dto.request.ProductFilterRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductService {
    Product create(Product product);

    List<UploadProductImageDto> createProductImage(UUID productId, List<MultipartFile> images) throws IllegalAccessException;

    Optional<ProductDto> getById(UUID id);

    Product update(UUID id, Product product);

    Page<ProductDto> getAll(Pageable pageable);

    List<ProductDto> retrievedProduct();

    List<Product> deleted(UUID id);

    Product setSalePrice(UUID id, Product  salePrice);

    /** Deduct a quantity from a product's available stock. */
    Product reduceStock(UUID productId, int quantity);

//    Page<Product> getProduct(Map<String, String> param, Pageable pageable);

    List<ProductDto> getAllProducts();

    ProductDto getProductById(UUID id);

    Page<ProductDto> searchProducts(String search, Pageable pageable);

    Page<ProductDto> filterProducts(ProductFilterRequest filter, Pageable pageable);

    Page<ProductDto> filterProducts(
            ProductFilterRequest filter,
            MultipartFile image,
            Pageable pageable
    );

}
