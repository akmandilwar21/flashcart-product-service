package dev.akash.productservice.mappers;

import dev.akash.productservice.dtosRequest.ProductRequest;
import dev.akash.productservice.dtosResponse.ProductResponse;
import dev.akash.productservice.dtosResponse.PublicProductResponse;
import dev.akash.productservice.enums.ProductStatus;
import dev.akash.productservice.models.Category;
import dev.akash.productservice.models.Product;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ProductMapperTest {

    private ProductMapper productMapper;
    private ProductRequest productRequest;
    private Product product;
    private Category category;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @BeforeEach
    void setUp() {

        productMapper = new ProductMapper();

        createdAt = LocalDateTime.of(2026, 12, 17, 10, 0);
        updatedAt = LocalDateTime.of(2026, 12, 17, 12, 0);

        // Prepare category

        category = new Category();
        category.setId(1L);
        category.setName("Electronics");
        category.setDescription("Electronic products");

        // Prepare request DTO

        productRequest = new ProductRequest(
                "Samsung Galaxy S24",
                "Smartphone with 256GB storage",
                "SAMSUNG-S24-256",
                new BigDecimal("59999.00"),
                "https://example.com/s24.jpg",
                ProductStatus.ACTIVE,
                1L
        );

        // Prepare existing product entity

        product = new Product();

        product.setId(101L);
        product.setName("Old Product");
        product.setDescription("Old Description");
        product.setSku("OLD-SKU");
        product.setPrice(new BigDecimal("10000.00"));
        product.setImageUrl("https://example.com/old.jpg");
        product.setStatus(ProductStatus.DRAFT);
        product.setCategory(category);
        product.setCreatedAt(createdAt);
        product.setUpdatedAt(updatedAt);
        product.setVersion(2L);
    }

    @Test
    @DisplayName("Should map product request to product entity")
    void shouldMapRequestToProductEntity() {

        // Act

        Product result = productMapper.toEntity(
                productRequest,
                category
        );

        // Assert

        assertNotNull(result);

        assertAll(
                () -> assertEquals(
                        productRequest.name(), result.getName()),

                () -> assertEquals(
                        productRequest.description(), result.getDescription()),

                () -> assertEquals(
                        productRequest.sku(), result.getSku()),

                () -> assertEquals(
                        productRequest.price(), result.getPrice()),

                () -> assertEquals(
                        productRequest.imageUrl(), result.getImageUrl()),

                () -> assertEquals(
                        productRequest.status(), result.getStatus())
        );
    }

    @Test
    @DisplayName("Should assign the provided category to product")
    void shouldAssignCategoryToProduct() {

        // Act

        Product result = productMapper.toEntity(
                productRequest,
                category
        );

        // Assert

        assertSame(category, result.getCategory());
    }

    @Test
    @DisplayName("Should update existing product fields")
    void shouldUpdateExistingProduct() {

        // Arrange

        Category newCategory = new Category();
        newCategory.setId(2L);
        newCategory.setName("Mobiles");

        ProductRequest updateRequest = new ProductRequest(
                productRequest.name(),
                productRequest.description(),
                productRequest.sku(),
                productRequest.price(),
                productRequest.imageUrl(),
                productRequest.status(),
                2L
        );

        // Act

        productMapper.updateEntity(
                product,
                updateRequest,
                newCategory
        );

        // Assert

        assertAll(
                () -> assertEquals(
                        updateRequest.name(), product.getName()),

                () -> assertEquals(
                        updateRequest.description(), product.getDescription()),

                () -> assertEquals(
                        updateRequest.sku(), product.getSku()),

                () -> assertEquals(
                        updateRequest.price(), product.getPrice()),

                () -> assertEquals(
                        updateRequest.imageUrl(), product.getImageUrl()),

                () -> assertEquals(
                        updateRequest.status(), product.getStatus()),

                () -> assertSame(
                        newCategory, product.getCategory())
        );
    }

    @Test
    @DisplayName("Should preserve existing product metadata during mapping")
    void shouldPreserveExistingProductMetadata() {

        // Act

        productMapper.updateEntity(
                product,
                productRequest,
                category
        );

        // Assert

        assertAll(
                () -> assertEquals(101L, product.getId()),

                () -> assertEquals(2L, product.getVersion()),

                () -> assertEquals(createdAt, product.getCreatedAt()),

                () -> assertEquals(updatedAt, product.getUpdatedAt())
        );
    }

    @Test
    @DisplayName("Should map product entity to admin response")
    void shouldMapProductToAdminResponse() {

        // Act

        ProductResponse response = productMapper.toResponse(product);

        // Assert

        assertNotNull(response);

        assertAll(
                () -> assertEquals(product.getId(), response.id()),

                () -> assertEquals(product.getName(), response.name()),

                () -> assertEquals(
                        product.getDescription(), response.description()),

                () -> assertEquals(product.getSku(), response.sku()),

                () -> assertEquals(product.getPrice(), response.price()),

                () -> assertEquals(product.getImageUrl(), response.imageUrl()),

                () -> assertEquals(product.getStatus(), response.status()),

                () -> assertEquals(category.getId(), response.categoryId()),

                () -> assertEquals(category.getName(), response.categoryName()),

                () -> assertEquals(
                        product.getCreatedAt(), response.createdAt()),

                () -> assertEquals(
                        product.getUpdatedAt(), response.updatedAt()),

                () -> assertEquals(product.getVersion(), response.version())
        );
    }

    @Test
    @DisplayName("Should map product entity to public response")
    void shouldMapProductToPublicResponse() {

        // Act

        PublicProductResponse response =
                productMapper.toPublicResponse(product);

        // Assert

        assertNotNull(response);

        assertAll(
                () -> assertEquals(product.getId(), response.id()),

                () -> assertEquals(product.getName(), response.name()),

                () -> assertEquals(
                        product.getDescription(), response.description()),

                () -> assertEquals(product.getSku(), response.sku()),

                () -> assertEquals(product.getPrice(), response.price()),

                () -> assertEquals(product.getImageUrl(), response.imageUrl()),

                () -> assertEquals(category.getId(), response.categoryId()),

                () -> assertEquals(category.getName(), response.categoryName())
        );
    }
}