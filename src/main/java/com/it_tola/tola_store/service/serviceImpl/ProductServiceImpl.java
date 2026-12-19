    package com.it_tola.tola_store.service.serviceImpl;
    
    import com.it_tola.tola_store.Mapper.ProductMapper;
    import com.it_tola.tola_store.Repository.*;
    import com.it_tola.tola_store.audit.annotation.Auditable;
    import com.it_tola.tola_store.common.entity.*;
    import com.it_tola.tola_store.common.enums.AuditActions;
    import com.it_tola.tola_store.dto.ColourDto;
    import com.it_tola.tola_store.dto.ProductDto;
    import com.it_tola.tola_store.dto.UploadProductImageDto;
    import com.it_tola.tola_store.dto.request.ProductFilterRequest;
    import com.it_tola.tola_store.exception.DuplicateResourceException;
    import com.it_tola.tola_store.exception.ResourceNotFoundException;
    import com.it_tola.tola_store.service.CloudinaryService;
    import com.it_tola.tola_store.service.ProductService;
    import com.it_tola.tola_store.specification.ProductImageSpecification;
    import com.it_tola.tola_store.specification.ProductSpecification;
    import jakarta.persistence.EntityNotFoundException;
    import lombok.RequiredArgsConstructor;
    import org.springframework.cache.annotation.CacheEvict;
    import org.springframework.cache.annotation.Cacheable;
    import org.springframework.data.domain.Page;
    import org.springframework.data.domain.PageImpl;
    import org.springframework.data.domain.Pageable;
    import org.springframework.data.jpa.domain.Specification;
    import org.springframework.stereotype.Service;
    import org.springframework.transaction.annotation.Transactional;
    import org.springframework.web.multipart.MultipartFile;
    
    import java.io.IOException;
    import java.time.LocalDate;
    import java.util.*;
    import java.util.function.Function;
    import java.util.stream.Collectors;
    
    @Service
    @RequiredArgsConstructor
    public class ProductServiceImpl implements ProductService {
        private final ProductRepository productRepository;
        private final CategoryRepository categoryRepository;
        private final BrandRepository brandRepository;
        private final ColourRepository colourRepository;
        private final CloudinaryService cloudinaryService;
        private final ProductImageRepository productImageRepository;
        private final ProductMapper productMapper;

        @Override
        @Transactional
        @CacheEvict(value = {"products", "product"}, allEntries = true)
        @Auditable(actions = AuditActions.CREATE, module = "PRODUCT", description = "Created Product")
        public Product create(Product product) {
            if (product.getName() != null && !product.getName().isBlank()) {
                product.setName(product.getName().trim());
                if (productRepository.existsByNameIgnoreCase(product.getName())) {
                    throw new DuplicateResourceException("Product name already exists: " + product.getName());
                }
            }

            Category category = findCategory(product);
            Brand brand = findBrand(product);
            List<Colour> colours = findColours(product);
            
            product.setCategory(category);
            product.setBrand(brand);
            product.setColours(colours);
            product.setAvailableStock(Optional.ofNullable(product.getAvailableStock()).orElse(0));
            if (product.getDescription() == null) {
                product.setDescription("");
            }
            product.setIsActive(true);
            product.setCreatedAt(LocalDate.now());
            product.setUpdatedAt(LocalDate.now());
            return productRepository.save(product);
        }

    @Override
    @Transactional
    public Product reduceStock(UUID productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));
        int availableStock = Optional.ofNullable(product.getAvailableStock()).orElse(0);
        if (availableStock < quantity) {
            throw new IllegalStateException("Product not enough stock: " + productId);
        }
        product.setAvailableStock(availableStock - quantity);
        return productRepository.save(product);
    }
    
        @Override
        @Auditable(actions = AuditActions.CREATE, module = "PRODUCT", description = "Uploaded Product Images")
        public List<UploadProductImageDto> createProductImage(UUID productId, List<MultipartFile> images) throws IllegalAccessException {
            Product product = productRepository.findById(productId).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
            if(images.isEmpty()) {
                throw new IllegalAccessException("image no provider");
            }
            List<String> uploadedUrls;
            try {
                uploadedUrls = cloudinaryService.uploadImages(images);
            } catch (IOException e) {
                throw new RuntimeException("Failed to upload images", e);
            }
            List<ProductImage> productImages = uploadedUrls.stream()
                    .map(url -> {
                        ProductImage image = ProductImage.builder()
                                .product(product)
                                .imageUrl(url)
                                .sortOrder(0)
                                .build();
    
                        image.setIsActive(true);
                        return image;
                    })
                    .toList();
    
            List<ProductImage> savedImages = productImageRepository.saveAll(productImages);
    
            return savedImages.stream()
                    .map(pi -> UploadProductImageDto.builder()
                            .id(pi.getId())
                            .productId(pi.getProduct().getId())
                            .url(pi.getImageUrl())
                            .isActive(pi.getIsActive())
                            .createdAt(pi.getCreatedAt())
                            .updatedAt(pi.getUpdatedAt())
                            .build())
                    .toList();
        }
    
        @Override
        @Transactional
        public Optional<ProductDto> getById(UUID id) {
            Product product = productRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found" + id));
    
            ProductDto build = ProductDto
                    .builder()
                    .id(product.getId())
                    .name(product.getName())
                    .availableStock(product.getAvailableStock())
                    .salePrice(product.getSalePrice())
                    .discountPrice(product.getDiscountPrice())
                    .categoryName(product.getCategory().getName())
                    .brandName(product.getBrand().getName())
                    .isActive(product.getIsActive())
                    .description(product.getDescription())
                    .thumbnail(product.getThumbnail())
                    .brandId(product.getBrand().getId())
                    .colourDto(mapColour(product))
                    .createdDate(product.getCreatedAt())
                    .updatedAt(product.getUpdatedAt())
                    .build();
    
            return Optional.of(build);
        }
    
        @Override
        @Transactional
        @CacheEvict(value = {"products", "product"}, allEntries = true)
        @Auditable(actions = AuditActions.UPDATE, module = "PRODUCT", description = "Updated Product")
        public Product update(UUID id, Product product) {
            Product findProduct = productRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found" + id));

            if (product.getName() != null && !product.getName().isBlank()) {
                product.setName(product.getName().trim());
                if (productRepository.existsByNameIgnoreCaseAndIdNot(product.getName(), id)) {
                    throw new DuplicateResourceException("Product name already exists: " + product.getName());
                }
            }

            Category category = findCategory(product);
            Brand brand = findBrand(product);
            List<Colour> colours = findColours(product);

            findProduct.setDescription(product.getDescription() != null ? product.getDescription() : "");
            findProduct.setName(product.getName());
            findProduct.setCategory(category);
            findProduct.setBrand(brand);
            if (findProduct.getColours() == null) {
                findProduct.setColours(new ArrayList<>(colours));
            } else {
                findProduct.getColours().clear();
                findProduct.getColours().addAll(colours);
            }
            // availableStock is not updated here (inventory stock is managed via /importProduct and checkout)
            findProduct.setSalePrice(product.getSalePrice());
            findProduct.setDiscountPrice(product.getDiscountPrice());
            if (product.getThumbnail() != null && !product.getThumbnail().isBlank()) {
                findProduct.setThumbnail(product.getThumbnail());
            }
            findProduct.setUpdatedAt(LocalDate.now());
    
            return productRepository.save(findProduct);
    
        }

        @Override
        @Cacheable(value = "products", key = "'page:' + #pageable.pageNumber + ':size:' + #pageable.pageSize + ':sort:' + #pageable.sort")
        @Transactional(readOnly = true)
        public Page<ProductDto> getAll(Pageable pageable) {
            Page<Product> productPage = productRepository.findByIsActiveTrue(pageable);

            List<ProductDto> content = productPage.getContent()
                    .stream()
                    .map(p -> ProductDto.builder()
                            .id(p.getId())
                            .name(p.getName())
                            .availableStock(p.getAvailableStock())
                            .description(p.getDescription())
                            .thumbnail(p.getThumbnail())
                            .salePrice(p.getSalePrice())
                            .discountPrice(p.getDiscountPrice())
                            .brandId(p.getBrand() != null ? p.getBrand().getId() : null)
                            .brandName(p.getBrand() != null ? p.getBrand().getName() : null)
                            .productImages(mapProductImages(p))
                            .colourDto(mapColour(p))
                            .categoryId(p.getCategory() != null ? p.getCategory().getId() : null)
                            .categoryName(p.getCategory() != null ? p.getCategory().getName() : null)
                            .isActive(p.getIsActive())
                            .createdDate(p.getCreatedAt())
                            .updatedAt(p.getUpdatedAt())
                            .build()
                    )
                    .toList();

            return new PageImpl<>(content, pageable, productPage.getTotalElements());
        }

        @Override
        @Transactional(readOnly = true)
        public List<ProductDto> retrievedProduct() {
            List<Product> products = productRepository.findAll();
            return products
                    .stream()
                    .map(ProductMapper.INSTANCE::toResponse)
                    .toList();
    
        }
    
        @Override
        @Transactional
        @CacheEvict(value = {"products", "product"}, allEntries = true)
        @Auditable(actions = AuditActions.DELETE,
                module = "PRODUCT",
                description = "Deleted Product")
        public List<Product> deleted (UUID id) {
    
            Product product = productRepository
                    .findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found" + id));
    
            product.setIsActive(!product.getIsActive());
            productRepository.save(product);
    
            return List.of(product);
        }
    
        @Override
        @CacheEvict(value = {"products", "product"}, allEntries = true)
        @Auditable(actions = AuditActions.UPDATE,
                module = "PRODUCT",
                description = "Set Sale Price Product")
        public Product setSalePrice(UUID id, Product salePrice) {
            Product product = productRepository
                    .findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found" + id));
            product.setSalePrice(salePrice.getSalePrice());
            return productRepository.save(product);
        }
    
        @Override
        @Transactional(readOnly = true)
        public Page<ProductDto> searchProducts(String search, Pageable pageable) {
            ProductSpecification specification = new ProductSpecification(search);
            Page<Product> products = productRepository.findAll(specification, pageable);
            return products.map(productMapper::toResponse);
        }

        @Override
        @Transactional(readOnly = true)
        public Page<ProductDto> filterProducts(ProductFilterRequest filter, Pageable pageable) {
            Specification<Product> spec = ProductImageSpecification.withFilter(filter);
            Page<Product> page = productRepository.findAll(spec, pageable);
            return page.map(productMapper::toResponse);
        }

        @Override
        @Transactional(readOnly = true)
        public Page<ProductDto> filterProducts(ProductFilterRequest filter, MultipartFile image, Pageable pageable) {
            Specification<Product> spec = ProductImageSpecification.withFilter(filter);
            Page<Product> page = productRepository.findAll(spec, pageable);
            return page.map(productMapper::toResponse);
        }

        @Override
        @Transactional(readOnly = true)
        public List<ProductDto> getAllProducts() {
            return productRepository.findAll()
                    .stream()
                    .map(this::toDto)
                    .toList();
        }
    
        @Override
        @Transactional(readOnly = true)
        @Cacheable(value = "product", key = "#id")
        public ProductDto getProductById(UUID id) {
            Product product = productRepository.findById(id)
                    .orElseThrow(() -> new EntityNotFoundException("Product not found: " + id));
            return toDto(product);
        }
    
        // NOTE: assumes Brand/Category expose getName(). Adjust field names below
        // to match your actual Brand/Category entities if they differ.
        private ProductDto toDto(Product product) {
            return ProductDto.builder()
                    .id(product.getId())
                    .name(product.getName())
                    .description(product.getDescription())
                    .brandName(product.getBrand() != null ? product.getBrand().getName() : null)
                    .categoryName(product.getCategory() != null ? product.getCategory().getName() : null)
                    .salePrice(product.getSalePrice())
                    .discountPrice(product.getDiscountPrice())
                    .availableStock(product.getAvailableStock())
                    .thumbnail(product.getThumbnail())
                    .build();
        }
    
        private Category findCategory(Product product) {
            UUID categoryId = Optional.ofNullable(product)
                    .map(Product::getCategory)
                    .map(Category::getId)
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    
            return categoryRepository.findById(categoryId)
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        }
    
        private Brand findBrand(Product product) {
            UUID brandId = Optional.ofNullable(product)
                    .map(Product::getBrand)
                    .map(Brand::getId)
                    .orElseThrow(() -> new ResourceNotFoundException("Brand not found"));
    
            return brandRepository.findById(brandId)
                    .orElseThrow(() -> new ResourceNotFoundException("Brand not found"));
        }
    
        private List<Colour> findColours(Product product) {
            List<UUID> colourId = Optional.ofNullable(product)
                    .map(Product::getColours)
                    .orElseThrow(() -> new ResourceNotFoundException("Colour not found"))
                    .stream()
                    .map(Colour::getId)
                    .toList();
    
            if (colourId.isEmpty() || colourId.stream().anyMatch(Objects::isNull)) {
                throw new ResourceNotFoundException("Colour not found");
            }
    
            List<UUID> distinctColourIds = new ArrayList<>(new LinkedHashSet<>(colourId));
            List<Colour> colours = colourRepository.findAllById(distinctColourIds);
    
            if (colours.size() != distinctColourIds.size()) {
                throw new ResourceNotFoundException("Colour not found");
            }
    
            Map<UUID, Colour> coloursById = colours.stream()
                    .collect(Collectors.toMap(Colour::getId, Function.identity()));
    
            return distinctColourIds.stream()
                    .map(coloursById::get)
                    .collect(Collectors.toCollection(ArrayList::new));
        }
    
        private List<UploadProductImageDto> mapProductImages(Product product) {
            if (product == null || product.getImages() == null) {
                return List.of();
            }
            return product.getImages().stream()
                    .map(img -> UploadProductImageDto.builder()
                            .id(img.getId())
                            .productId(product.getId())
                            .url(img.getImageUrl())
                            .build())
                    .toList();
        }
    
        private List<ColourDto> mapColour(Product product) {
            if (product.getColours() == null) {
                return List.of();
            }
            return product.getColours()
                    .stream()
                    .map(
                            colour -> ColourDto
                                    .builder()
                                    .id(colour.getId())
                                    .name(colour.getName())
                                    .build()
                    )
                    .toList();
        }
    }
