
package dev.akash.productservice.servicesImpl;

import dev.akash.productservice.dtosRequest.ProductRequest;
import dev.akash.productservice.dtosRequest.ProductFilterRequest;
import dev.akash.productservice.dtosRequest.PublicProductFilterRequest;
import dev.akash.productservice.dtosResponse.ProductResponse;
import dev.akash.productservice.dtosResponse.PublicProductResponse;
import dev.akash.productservice.enums.ProductStatus;
import dev.akash.productservice.exceptions.ResourceConflictException;
import dev.akash.productservice.exceptions.ResourceNotFoundException;
import dev.akash.productservice.mappers.ProductMapper;
import dev.akash.productservice.models.Category;
import dev.akash.productservice.models.Product;
import dev.akash.productservice.repositories.CategoryRepository;
import dev.akash.productservice.repositories.ProductRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    private ProductRequest request;
    private Product product;
    private Category category;

    private ProductResponse productResponse;
    private PublicProductResponse publicProductResponse;

    private Pageable pageable;

    @BeforeEach
    void setUp() {

        category = new Category();
        category.setId(1L);
        category.setName("Electronics");

        request = new ProductRequest(
                "Samsung Galaxy S24",
                "Smartphone with 256GB storage",
                "SAMSUNG-S24-256",
                new BigDecimal("59999.00"),
                "https://example.com/s24.jpg",
                ProductStatus.ACTIVE,
                1L
        );

        product = new Product();
        product.setId(101L);
        product.setName(request.name());
        product.setDescription(request.description());
        product.setSku(request.sku());
        product.setPrice(request.price());
        product.setImageUrl(request.imageUrl());
        product.setStatus(ProductStatus.ACTIVE);
        product.setCategory(category);
        product.setVersion(2L);

        product.setCreatedAt(
                LocalDateTime.of(2026, 12, 17, 10, 0)
        );

        product.setUpdatedAt(
                LocalDateTime.of(2026, 12, 17, 12, 0)
        );

        productResponse = new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getSku(),
                product.getPrice(),
                product.getImageUrl(),
                product.getStatus(),
                category.getId(),
                category.getName(),
                product.getCreatedAt(),
                product.getUpdatedAt(),
                product.getVersion()
        );

        publicProductResponse = new PublicProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getSku(),
                product.getPrice(),
                product.getImageUrl(),
                category.getId(),
                category.getName()
        );

        pageable = PageRequest.of(0, 20);
    }

    // ==========================================
    // CREATE PRODUCT
    // ==========================================

    @Test
    @DisplayName("Create product successfully")
    void shouldCreateProductSuccessfully() {

        // Arrange
        when(productRepository.existsBySku(request.sku()))
                .thenReturn(false);

        when(categoryRepository.findById(request.categoryId()))
                .thenReturn(Optional.of(category));

        when(productMapper.toEntity(request, category))
                .thenReturn(product);

        when(productRepository.saveAndFlush(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(productResponse);

        // Act
        ProductResponse result =
                productService.createProduct(request);

        // Assert
        assertNotNull(result);
        assertSame(productResponse, result);

        verify(productRepository).existsBySku(request.sku());

        verify(categoryRepository).findById(request.categoryId());

        verify(productMapper).toEntity(request, category);

        verify(productRepository).saveAndFlush(product);

        verify(productMapper).toResponse(product);
    }

    @Test
    @DisplayName("Reject product creation when SKU already exists")
    void shouldThrowExceptionWhenSkuAlreadyExists() {

        when(productRepository.existsBySku(request.sku()))
                .thenReturn(true);

        ResourceConflictException exception = assertThrows(
                ResourceConflictException.class,
                () -> productService.createProduct(request)
        );

        assertEquals(
                "Product SKU already exists",
                exception.getMessage()
        );

        verify(productRepository).existsBySku(request.sku());

        verify(productRepository, never())
                .saveAndFlush(any(Product.class));

        verifyNoInteractions(categoryRepository, productMapper);
    }

    @Test
    @DisplayName("Reject product creation when category is missing")
    void shouldThrowExceptionWhenCategoryNotFoundDuringCreate() {

        when(productRepository.existsBySku(request.sku()))
                .thenReturn(false);

        when(categoryRepository.findById(request.categoryId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.createProduct(request)
        );

        assertEquals(
                "Category not found with ID: 1",
                exception.getMessage()
        );

        verify(categoryRepository).findById(1L);

        verify(productRepository, never())
                .saveAndFlush(any(Product.class));

        verifyNoInteractions(productMapper);
    }

    // ==========================================
    // GET PUBLIC PRODUCT BY ID
    // ==========================================

    @Test
    @DisplayName("Fetch active public product successfully")
    void shouldGetPublicProductById() {

        when(productRepository.findByIdAndStatus(
                101L,
                ProductStatus.ACTIVE
        )).thenReturn(Optional.of(product));

        when(productMapper.toPublicResponse(product))
                .thenReturn(publicProductResponse);

        PublicProductResponse result =
                productService.getPublicProductById(101L);

        assertSame(publicProductResponse, result);

        verify(productRepository).findByIdAndStatus(
                101L,
                ProductStatus.ACTIVE
        );

        verify(productMapper).toPublicResponse(product);
    }

    @Test
    @DisplayName("Reject public lookup when active product is missing")
    void shouldThrowExceptionWhenPublicProductNotFound() {

        when(productRepository.findByIdAndStatus(
                101L,
                ProductStatus.ACTIVE
        )).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.getPublicProductById(101L)
        );

        assertEquals(
                "Product not found with id: 101",
                exception.getMessage()
        );

        verifyNoInteractions(productMapper);
    }

    // ==========================================
    // GET ADMIN PRODUCT BY ID
    // ==========================================

    @Test
    @DisplayName("Fetch admin product successfully")
    void shouldGetAdminProductById() {

        when(productRepository.findById(101L))
                .thenReturn(Optional.of(product));

        when(productMapper.toResponse(product))
                .thenReturn(productResponse);

        ProductResponse result =
                productService.getAdminProductById(101L);

        assertSame(productResponse, result);

        verify(productRepository).findById(101L);

        verify(productMapper).toResponse(product);
    }

    @Test
    @DisplayName("Reject admin lookup when product is missing")
    void shouldThrowExceptionWhenAdminProductNotFound() {

        when(productRepository.findById(101L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.getAdminProductById(101L)
        );

        assertEquals(
                "Product not found with ID: 101",
                exception.getMessage()
        );

        verifyNoInteractions(productMapper);
    }

    // ==========================================
    // GET PUBLIC PRODUCTS
    // ==========================================

    @Test
    @DisplayName("Return paginated public products")
    void shouldGetPublicProducts() {

        PublicProductFilterRequest filter =
                new PublicProductFilterRequest(
                        "Samsung",
                        1L,
                        new BigDecimal("10000.00"),
                        new BigDecimal("70000.00")
                );

        Page<Product> productPage = new PageImpl<>(
                List.of(product),
                pageable,
                1
        );

        when(productRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(productPage);

        when(productMapper.toPublicResponse(product))
                .thenReturn(publicProductResponse);

        Page<PublicProductResponse> result =
                productService.getPublicProducts(filter, pageable);

        assertAll(
                () -> assertEquals(1, result.getContent().size()),
                () -> assertEquals(1L, result.getTotalElements()),
                () -> assertEquals(1, result.getTotalPages()),
                () -> assertEquals(0, result.getNumber()),
                () -> assertEquals(20, result.getSize()),
                () -> assertSame(
                        publicProductResponse,
                        result.getContent().get(0)
                )
        );

        verify(productRepository).findAll(
                any(Specification.class),
                eq(pageable)
        );

        verify(productMapper).toPublicResponse(product);
    }

    @Test
    @DisplayName("Return empty public product page")
    void shouldReturnEmptyPublicProductPage() {

        PublicProductFilterRequest filter =
                new PublicProductFilterRequest(
                        null, null, null, null
                );

        when(productRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(Page.empty(pageable));

        Page<PublicProductResponse> result =
                productService.getPublicProducts(filter, pageable);

        assertTrue(result.isEmpty());
        assertEquals(0L, result.getTotalElements());

        verifyNoInteractions(productMapper);
    }

    // ==========================================
    // GET ADMIN PRODUCTS
    // ==========================================

    @Test
    @DisplayName("Return paginated admin products")
    void shouldGetAdminProducts() {

        ProductFilterRequest filter =
                new ProductFilterRequest(
                        null,
                        null,
                        null,
                        null,
                        ProductStatus.ACTIVE
                );

        Page<Product> productPage = new PageImpl<>(
                List.of(product),
                pageable,
                1
        );

        when(productRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(productPage);

        when(productMapper.toResponse(product))
                .thenReturn(productResponse);

        Page<ProductResponse> result =
                productService.getAdminProducts(filter, pageable);

        assertAll(
                () -> assertEquals(1, result.getContent().size()),
                () -> assertEquals(1L, result.getTotalElements()),
                () -> assertEquals(1, result.getTotalPages()),
                () -> assertEquals(0, result.getNumber()),
                () -> assertEquals(20, result.getSize()),
                () -> assertSame(
                        productResponse,
                        result.getContent().get(0)
                )
        );

        verify(productRepository).findAll(
                any(Specification.class),
                eq(pageable)
        );

        verify(productMapper).toResponse(product);
    }

    @Test
    @DisplayName("Return empty admin product page")
    void shouldReturnEmptyAdminProductPage() {

        ProductFilterRequest filter =
                new ProductFilterRequest(
                        null, null, null, null, null
                );

        when(productRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(Page.empty(pageable));

        Page<ProductResponse> result =
                productService.getAdminProducts(filter, pageable);

        assertTrue(result.isEmpty());
        assertEquals(0L, result.getTotalElements());

        verifyNoInteractions(productMapper);
    }

    // ==========================================
    // UPDATE PRODUCT
    // ==========================================

    @Test
    @DisplayName("Update product successfully")
    void shouldUpdateProductSuccessfully() {

        when(productRepository.findById(101L))
                .thenReturn(Optional.of(product));

        when(productRepository.existsBySkuAndIdNot(
                request.sku(), 101L
        )).thenReturn(false);

        when(categoryRepository.findById(request.categoryId()))
                .thenReturn(Optional.of(category));

        when(productRepository.saveAndFlush(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(productResponse);

        ProductResponse result = productService.updateProduct(
                101L,
                request,
                2L
        );

        assertSame(productResponse, result);

        verify(productRepository).findById(101L);

        verify(productRepository).existsBySkuAndIdNot(
                request.sku(), 101L
        );

        verify(categoryRepository).findById(1L);

        verify(productMapper).updateEntity(
                product,
                request,
                category
        );

        verify(productRepository).saveAndFlush(product);

        verify(productMapper).toResponse(product);
    }

    @Test
    @DisplayName("Reject update when product is missing")
    void shouldThrowExceptionWhenProductNotFoundDuringUpdate() {

        when(productRepository.findById(101L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.updateProduct(
                        101L, request, 2L
                )
        );

        assertEquals(
                "Product not found with ID: 101",
                exception.getMessage()
        );

        verify(productRepository, never())
                .saveAndFlush(any(Product.class));

        verifyNoInteractions(categoryRepository, productMapper);
    }

    @Test
    @DisplayName("Reject update when product version is stale")
    void shouldThrowExceptionWhenUpdateVersionMismatch() {

        when(productRepository.findById(101L))
                .thenReturn(Optional.of(product));

        OptimisticLockingFailureException exception = assertThrows(
                OptimisticLockingFailureException.class,
                () -> productService.updateProduct(
                        101L, request, 1L
                )
        );

        assertEquals(
                "Product has been modified. Fetch the latest product.",
                exception.getMessage()
        );

        verify(productRepository, never())
                .existsBySkuAndIdNot(anyString(), anyLong());

        verify(productRepository, never())
                .saveAndFlush(any(Product.class));

        verifyNoInteractions(categoryRepository, productMapper);
    }

    @Test
    @DisplayName("Reject update when SKU belongs to another product")
    void shouldThrowExceptionWhenUpdateSkuAlreadyExists() {

        when(productRepository.findById(101L))
                .thenReturn(Optional.of(product));

        when(productRepository.existsBySkuAndIdNot(
                request.sku(), 101L
        )).thenReturn(true);

        ResourceConflictException exception = assertThrows(
                ResourceConflictException.class,
                () -> productService.updateProduct(
                        101L, request, 2L
                )
        );

        assertEquals(
                "Product SKU already exists",
                exception.getMessage()
        );

        verify(productRepository, never())
                .saveAndFlush(any(Product.class));

        verifyNoInteractions(categoryRepository, productMapper);
    }

    @Test
    @DisplayName("Reject update when category is missing")
    void shouldThrowExceptionWhenCategoryNotFoundDuringUpdate() {

        when(productRepository.findById(101L))
                .thenReturn(Optional.of(product));

        when(productRepository.existsBySkuAndIdNot(
                request.sku(), 101L
        )).thenReturn(false);

        when(categoryRepository.findById(request.categoryId()))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.updateProduct(
                        101L, request, 2L
                )
        );

        assertEquals(
                "Category not found with ID: 1",
                exception.getMessage()
        );

        verify(productRepository, never())
                .saveAndFlush(any(Product.class));

        verifyNoInteractions(productMapper);
    }

    // ==========================================
    // DELETE PRODUCT
    // ==========================================

    @Test
    @DisplayName("Soft delete product successfully")
    void shouldSoftDeleteProductSuccessfully() {

        when(productRepository.findById(101L))
                .thenReturn(Optional.of(product));

        productService.deleteProduct(101L, 2L);

        ArgumentCaptor<Product> productCaptor =
                ArgumentCaptor.forClass(Product.class);

        verify(productRepository)
                .saveAndFlush(productCaptor.capture());

        Product capturedProduct = productCaptor.getValue();

        assertAll(
                () -> assertSame(product, capturedProduct),
                () -> assertEquals(
                        ProductStatus.INACTIVE,
                        capturedProduct.getStatus()
                ),
                () -> assertEquals(
                        101L,
                        capturedProduct.getId()
                )
        );

        verify(productRepository, never()).delete(product);

        verify(productRepository, never()).deleteById(101L);
    }

    @Test
    @DisplayName("Reject delete when product is missing")
    void shouldThrowExceptionWhenProductNotFoundDuringDelete() {

        when(productRepository.findById(101L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.deleteProduct(101L, 2L)
        );

        assertEquals(
                "Product not found with ID: 101",
                exception.getMessage()
        );

        verify(productRepository, never())
                .saveAndFlush(any(Product.class));
    }

    @Test
    @DisplayName("Reject delete when product version is stale")
    void shouldThrowExceptionWhenDeleteVersionMismatch() {

        when(productRepository.findById(101L))
                .thenReturn(Optional.of(product));

        OptimisticLockingFailureException exception = assertThrows(
                OptimisticLockingFailureException.class,
                () -> productService.deleteProduct(101L, 1L)
        );

        assertEquals(
                "Product has been modified. Fetch the latest product.",
                exception.getMessage()
        );

        assertEquals(ProductStatus.ACTIVE, product.getStatus());

        verify(productRepository, never())
                .saveAndFlush(any(Product.class));
    }
}
