package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.ProductMapper;
import com.tola.rupp.kh.store.SkinCareStore.Repository.*;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.*;
import com.tola.rupp.kh.store.SkinCareStore.dto.ProductDto;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.service.CloudinaryService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ProductServiceImpl}.
 * <p>
 * NOTE: Entity/DTO field names (Product, Category, Brand, Colour, ProductImage,
 * ProductDto, ColourDto, UploadProductImageDto) were inferred from how they're
 * used inside ProductServiceImpl, since the entity/DTO source files weren't
 * available. If your actual classes use different field/getter names, adjust
 * the builder/setter calls below accordingly - the test structure itself will
 * still apply.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock private ProductRepository productRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private BrandRepository brandRepository;
    @Mock private ColourRepository colourRepository;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private ProductImageRepository productImageRepository;
    @Mock private ProductMapper productMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    private UUID productId;
    private UUID categoryId;
    private UUID brandId;
    private UUID colourId;

    private Category category;
    private Brand brand;
    private Colour colour;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        categoryId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        colourId = UUID.randomUUID();

        category = new Category();
        category.setId(categoryId);
        category.setName("Moisturizer");

        brand = new Brand();
        brand.setId(brandId);
        brand.setName("CeraVe");

        colour = new Colour();
        colour.setId(colourId);
        colour.setName("White");
    }

    // Helpers

    private Product buildInputProduct() {
        Product product = new Product();
        product.setName("Hydrating Cleanser");
        product.setDescription("Gentle daily cleanser");

        Category catRef = new Category();
        catRef.setId(categoryId);
        product.setCategory(catRef);

        Brand brandRef = new Brand();
        brandRef.setId(brandId);
        product.setBrand(brandRef);

        Colour colourRef = new Colour();
        colourRef.setId(colourId);
        product.setColours(new ArrayList<>(List.of(colourRef)));

        product.setSalePrice(BigDecimal.valueOf(19.99));
        product.setDiscountPrice(BigDecimal.valueOf(14.99));
        product.setThumbnail("thumb.jpg");
        return product;
    }

    // create()

    @Nested
    @DisplayName("create()")
    class CreateTests {

        @Test
        @DisplayName("creates a product successfully when category, brand, colours all exist")
        void create_Success() {
            Product input = buildInputProduct();

            when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));
            when(colourRepository.findAllById(List.of(colourId))).thenReturn(List.of(colour));
            when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

            Product result = productService.create(input);

            assertThat(result).isNotNull();
            assertThat(result.getCategory()).isEqualTo(category);
            assertThat(result.getBrand()).isEqualTo(brand);
            assertThat(result.getColours()).containsExactly(colour);
            assertThat(result.getIsActive()).isTrue();
            assertThat(result.getAvailableStock()).isEqualTo(0);
            assertThat(result.getCreatedAt()).isNotNull();
            assertThat(result.getUpdatedAt()).isNotNull();

            verify(productRepository, times(1)).save(input);
        }

        @Test
        @DisplayName("keeps provided availableStock instead of defaulting to 0")
        void create_KeepsProvidedAvailableStock() {
            Product input = buildInputProduct();
            input.setAvailableStock(50);

            when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));
            when(colourRepository.findAllById(List.of(colourId))).thenReturn(List.of(colour));
            when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

            Product result = productService.create(input);

            assertThat(result.getAvailableStock()).isEqualTo(50);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when category does not exist")
        void create_CategoryNotFound_Throws() {
            Product input = buildInputProduct();
            when(categoryRepository.findById(categoryId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.create(input))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Category not found");

            verify(productRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when product has no category set")
        void create_NullCategory_Throws() {
            Product input = buildInputProduct();
            input.setCategory(null);

            assertThatThrownBy(() -> productService.create(input))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Category not found");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when brand does not exist")
        void create_BrandNotFound_Throws() {
            Product input = buildInputProduct();
            when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
            when(brandRepository.findById(brandId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.create(input))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Brand not found");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when colours list is null")
        void create_NullColours_Throws() {
            Product input = buildInputProduct();
            input.setColours(null);
            when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> productService.create(input))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Colour not found");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when colours list is empty")
        void create_EmptyColours_Throws() {
            Product input = buildInputProduct();
            input.setColours(new ArrayList<>());
            when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> productService.create(input))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Colour not found");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when a colour id in the list is null")
        void create_NullColourIdInList_Throws() {
            Product input = buildInputProduct();
            Colour badColour = new Colour();
            badColour.setId(null);
            input.setColours(new ArrayList<>(List.of(badColour)));

            when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));

            assertThatThrownBy(() -> productService.create(input))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Colour not found");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when repository can't resolve all requested colour ids")
        void create_ColourIdsNotFullyResolved_Throws() {
            Product input = buildInputProduct();
            when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));
            // Repository returns fewer colours than requested ids.
            when(colourRepository.findAllById(List.of(colourId))).thenReturn(List.of());

            assertThatThrownBy(() -> productService.create(input))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Colour not found");
        }

        @Test
        @DisplayName("de-duplicates repeated colour ids before hitting the repository")
        void create_DeduplicatesColourIds() {
            Product input = buildInputProduct();
            Colour dupRef = new Colour();
            dupRef.setId(colourId);
            input.setColours(new ArrayList<>(List.of(dupRef, dupRef)));

            when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));
            when(colourRepository.findAllById(List.of(colourId))).thenReturn(List.of(colour));
            when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

            Product result = productService.create(input);

            assertThat(result.getColours()).hasSize(1).containsExactly(colour);
            verify(colourRepository).findAllById(List.of(colourId));
        }
    }

    // createProductImage()

    @Nested
    @DisplayName("createProductImage()")
    class CreateProductImageTests {

        @Test
        @DisplayName("uploads and persists images for an existing product")
        void createProductImage_Success() throws Exception {
            Product product = buildInputProduct();
            product.setId(productId);

            MultipartFile file = new MockMultipartFile(
                    "file", "cleanser.png", "image/png", "fake-image-bytes".getBytes());

            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(cloudinaryService.uploadImages(anyList())).thenReturn(List.of("https://cdn.example.com/cleanser.png"));

            ProductImage saved = ProductImage.builder()
                    .product(product)
                    .imageUrl("https://cdn.example.com/cleanser.png")
                    .sortOrder(0)
                    .build();
            saved.setId(UUID.randomUUID());
            saved.setIsActive(true);

            when(productImageRepository.saveAll(anyList())).thenReturn(List.of(saved));

            var result = productService.createProductImage(productId, List.of(file));

            assertThat(result).hasSize(1);
            assertThat(result.getFirst().getUrl()).isEqualTo("https://cdn.example.com/cleanser.png");
            assertThat(result.getFirst().getProductId()).isEqualTo(productId);
            assertThat(result.getFirst().getIsActive()).isTrue();

            verify(cloudinaryService, times(1)).uploadImages(anyList());
            verify(productImageRepository, times(1)).saveAll(anyList());
        }

        @Test
        @DisplayName("throws IllegalAccessException when no images are provided")
        void createProductImage_EmptyImages_Throws() {
            Product product = buildInputProduct();
            product.setId(productId);
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));

            assertThatThrownBy(() -> productService.createProductImage(productId, List.of()))
                    .isInstanceOf(IllegalAccessException.class);

            verifyNoInteractions(cloudinaryService);
            verify(productImageRepository, never()).saveAll(anyList());
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when product does not exist")
        void createProductImage_ProductNotFound_Throws() {
            when(productRepository.findById(productId)).thenReturn(Optional.empty());

            MultipartFile file = new MockMultipartFile("file", "x.png", "image/png", "bytes".getBytes());

            assertThatThrownBy(() -> productService.createProductImage(productId, List.of(file)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("wraps IOException from cloudinary upload into a RuntimeException")
        void createProductImage_UploadFails_ThrowsRuntimeException() throws Exception {
            Product product = buildInputProduct();
            product.setId(productId);
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(cloudinaryService.uploadImages(anyList())).thenThrow(new java.io.IOException("cloudinary down"));

            MultipartFile file = new MockMultipartFile("file", "x.png", "image/png", "bytes".getBytes());

            assertThatThrownBy(() -> productService.createProductImage(productId, List.of(file)))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("Failed to upload images");
        }
    }

    // getById()

    @Nested
    @DisplayName("getById()")
    class GetByIdTests {

        @Test
        @DisplayName("returns a ProductDto for an existing product")
        void getById_Success() {
            Product product = buildInputProduct();
            product.setId(productId);
            product.setCategory(category);
            product.setBrand(brand);
            product.setColours(new ArrayList<>(List.of(colour)));
            product.setIsActive(true);

            when(productRepository.findById(productId)).thenReturn(Optional.of(product));

            Optional<ProductDto> result = productService.getById(productId);

            assertThat(result).isPresent();
            ProductDto dto = result.get();
            assertThat(dto.getId()).isEqualTo(productId);
            assertThat(dto.getCategoryName()).isEqualTo("Moisturizer");
            assertThat(dto.getBrandName()).isEqualTo("CeraVe");
            assertThat(dto.getBrandId()).isEqualTo(brandId);
            assertThat(dto.getColourDto()).hasSize(1);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when product does not exist")
        void getById_NotFound_Throws() {
            when(productRepository.findById(productId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.getById(productId))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // update()

    @Nested
    @DisplayName("update()")
    class UpdateTests {

        @Test
        @DisplayName("updates an existing product's mutable fields")
        void update_Success() {
            Product existing = buildInputProduct();
            existing.setId(productId);
            existing.setAvailableStock(5);

            Product changes = buildInputProduct();
            changes.setName("Updated Name");
            changes.setDescription("Updated description");
            changes.setAvailableStock(null); // should fall back to existing value
            changes.setSalePrice(BigDecimal.valueOf(29.99));
            changes.setDiscountPrice(BigDecimal.valueOf(24.99));
            changes.setThumbnail("new-thumb.jpg");

            when(productRepository.findById(productId)).thenReturn(Optional.of(existing));
            when(categoryRepository.findById(categoryId)).thenReturn(Optional.of(category));
            when(brandRepository.findById(brandId)).thenReturn(Optional.of(brand));
            when(colourRepository.findAllById(List.of(colourId))).thenReturn(List.of(colour));
            when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

            Product result = productService.update(productId, changes);

            assertThat(result.getName()).isEqualTo("Updated Name");
            assertThat(result.getDescription()).isEqualTo("Updated description");
            assertThat(result.getAvailableStock()).isEqualTo(5); // preserved, since changes had null
            assertThat(result.getSalePrice()).isEqualTo(BigDecimal.valueOf(29.99));
            assertThat(result.getDiscountPrice()).isEqualTo(BigDecimal.valueOf(24.99));
            assertThat(result.getThumbnail()).isEqualTo("new-thumb.jpg");
            assertThat(result.getUpdatedAt()).isNotNull();
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when product to update does not exist")
        void update_NotFound_Throws() {
            Product changes = buildInputProduct();
            when(productRepository.findById(productId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.update(productId, changes))
                    .isInstanceOf(ResourceNotFoundException.class);

            verify(productRepository, never()).save(any());
        }
    }

    // getAll() / getCachedContent()

    @Test
    @DisplayName("getAll() returns a page built from active products and the active count")
    void getAll_ReturnsPagedActiveProducts() {
        Product product = buildInputProduct();
        product.setId(productId);
        product.setCategory(category);
        product.setBrand(brand);
        product.setColours(new ArrayList<>(List.of(colour)));
        product.setIsActive(true);

        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> page = new PageImpl<>(List.of(product), pageable, 1);

        when(productRepository.findByIsActiveTrue(pageable)).thenReturn(page);

        Page<ProductDto> result = productService.getAll(pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getId()).isEqualTo(productId);
    }

    // retrievedProduct()

    @Test
    @DisplayName("retrievedProduct() maps every product via ProductMapper")
    void retrievedProduct_ReturnsAllMappedProducts() {
        Product product = buildInputProduct();
        product.setId(productId);
        when(productRepository.findAll()).thenReturn(List.of(product));

        List<ProductDto> result = productService.retrievedProduct();

        assertThat(result).isNotNull();
        verify(productRepository, times(1)).findAll();
    }

    // deleted()  -- actually toggles isActive

    @Nested
    @DisplayName("deleted()")
    class DeletedTests {

        @Test
        @DisplayName("toggles isActive from true to false")
        void deleted_TogglesActiveToInactive() {
            Product product = buildInputProduct();
            product.setId(productId);
            product.setIsActive(true);

            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

            List<Product> result = productService.deleted(productId);

            assertThat(result).hasSize(1);
            assertThat(result.getFirst().getIsActive()).isFalse();
            verify(productRepository).save(product);
        }

        @Test
        @DisplayName("toggles isActive from false back to true")
        void deleted_TogglesInactiveToActive() {
            Product product = buildInputProduct();
            product.setId(productId);
            product.setIsActive(false);

            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

            List<Product> result = productService.deleted(productId);

            assertThat(result.getFirst().getIsActive()).isTrue();
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when product does not exist")
        void deleted_NotFound_Throws() {
            when(productRepository.findById(productId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.deleted(productId))
                    .isInstanceOf(ResourceNotFoundException.class);

            verify(productRepository, never()).save(any());
        }
    }

    // setSalePrice()

    @Nested
    @DisplayName("setSalePrice()")
    class SetSalePriceTests {

        @Test
        @DisplayName("updates only the sale price of an existing product")
        void setSalePrice_Success() {
            Product existing = buildInputProduct();
            existing.setId(productId);
            existing.setSalePrice(BigDecimal.valueOf(10.0));

            Product priceUpdate = new Product();
            priceUpdate.setSalePrice(BigDecimal.valueOf(15.5));

            when(productRepository.findById(productId)).thenReturn(Optional.of(existing));
            when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

            Product result = productService.setSalePrice(productId, priceUpdate);

            assertThat(result.getSalePrice()).isEqualTo(BigDecimal.valueOf(15.5));
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when product does not exist")
        void setSalePrice_NotFound_Throws() {
            Product priceUpdate = new Product();
            priceUpdate.setSalePrice(BigDecimal.valueOf(15.5));

            when(productRepository.findById(productId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.setSalePrice(productId, priceUpdate))
                    .isInstanceOf(ResourceNotFoundException.class);

            verify(productRepository, never()).save(any());
        }
    }

    // -------------------------------------------------------------------
    // searchProducts()
    // -------------------------------------------------------------------

    @Test
    @DisplayName("searchProducts() delegates to the specification and maps results")
    void searchProducts_ReturnsMappedPage() {
        Product product = buildInputProduct();
        product.setId(productId);

        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> page = new PageImpl<>(List.of(product), pageable, 1);

        ProductDto dto = ProductDto.builder().id(productId).name(product.getName()).build();

        when(productRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class), eq(pageable)))
                .thenReturn(page);
        when(productMapper.toResponse(product)).thenReturn(dto);

        Page<ProductDto> result = productService.searchProducts("cleanser", pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().getFirst().getId()).isEqualTo(productId);
    }

    // -------------------------------------------------------------------
    // getAllProducts() / getProductById()
    // -------------------------------------------------------------------

    @Test
    @DisplayName("getAllProducts() maps every persisted product to a DTO")
    void getAllProducts_ReturnsAllMapped() {
        Product product = buildInputProduct();
        product.setId(productId);
        product.setCategory(category);
        product.setBrand(brand);

        when(productRepository.findAll()).thenReturn(List.of(product));

        List<ProductDto> result = productService.getAllProducts();

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getBrandName()).isEqualTo("CeraVe");
        assertThat(result.getFirst().getCategoryName()).isEqualTo("Moisturizer");
    }

    @Test
    @DisplayName("getProductById() returns a mapped DTO when the product exists")
    void getProductById_Success() {
        Product product = buildInputProduct();
        product.setId(productId);
        product.setCategory(category);
        product.setBrand(brand);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        ProductDto result = productService.getProductById(productId);

        assertThat(result.getId()).isEqualTo(productId);
        assertThat(result.getBrandName()).isEqualTo("CeraVe");
    }

    @Test
    @DisplayName("getProductById() throws EntityNotFoundException when the product is missing")
    void getProductById_NotFound_Throws() {
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(productId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Product not found");
    }
}