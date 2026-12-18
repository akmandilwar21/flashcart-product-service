
package dev.akash.productservice.repositories;

import dev.akash.productservice.enums.ProductStatus;
import dev.akash.productservice.models.Category;
import dev.akash.productservice.models.Product;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceUnitUtil;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class ProductRepositoryTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private EntityManager entityManager;

    private Category electronics;
    private Category fashion;

    private Product samsung;
    private Product iphone;
    private Product shirt;

    @BeforeEach
    void setUp() {

        electronics = createCategory(
                "Electronics",
                "Electronic products"
        );

        fashion = createCategory(
                "Fashion",
                "Fashion products"
        );

        samsung = createProduct(
                "Samsung Galaxy S24",
                "SAMSUNG-S24",
                "59999.00",
                ProductStatus.ACTIVE,
                electronics
        );

        iphone = createProduct(
                "Apple iPhone 15",
                "APPLE-IP15",
                "79999.00",
                ProductStatus.INACTIVE,
                electronics
        );

        shirt = createProduct(
                "Cotton Shirt",
                "SHIRT-001",
                "999.00",
                ProductStatus.DRAFT,
                fashion
        );

        entityManager.flush();
        entityManager.clear();
    }

    // ==========================================
    // Helper Methods
    // ==========================================

    private Category createCategory(
            String name,
            String description
    ) {

        Category category = new Category();

        category.setName(name);
        category.setDescription(description);

        return categoryRepository.saveAndFlush(category);
    }

    private Product createProduct(
            String name,
            String sku,
            String price,
            ProductStatus status,
            Category category
    ) {

        Product product = new Product();

        product.setName(name);
        product.setSku(sku);
        product.setDescription("Test product description");
        product.setPrice(new BigDecimal(price));
        product.setImageUrl("https://example.com/product.jpg");
        product.setStatus(status);
        product.setCategory(category);

        return productRepository.saveAndFlush(product);
    }

    private Specification<Product> allProducts() {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.conjunction();
    }

    // ==========================================
    // Basic Persistence Tests
    // ==========================================

    @Test
    void shouldSaveProductAndGenerateId() {

        Product product = createProduct(
                "Laptop",
                "LAPTOP-001",
                "45000.00",
                ProductStatus.ACTIVE,
                electronics
        );

        assertNotNull(product.getId());
        assertTrue(product.getId() > 0);

        Long productId = product.getId();

        entityManager.clear();

        Product savedProduct = productRepository
                .findById(productId)
                .orElseThrow();

        assertEquals("Laptop", savedProduct.getName());
        assertEquals("LAPTOP-001", savedProduct.getSku());
        assertEquals(
                0,
                new BigDecimal("45000.00")
                        .compareTo(savedProduct.getPrice())
        );
        assertEquals(
                ProductStatus.ACTIVE,
                savedProduct.getStatus()
        );
    }

    @Test
    void shouldFindProductById() {

        Optional<Product> result =
                productRepository.findById(samsung.getId());

        assertTrue(result.isPresent());

        Product product = result.orElseThrow();

        assertEquals(samsung.getId(), product.getId());
        assertEquals("Samsung Galaxy S24", product.getName());
        assertEquals("SAMSUNG-S24", product.getSku());
    }

    @Test
    void shouldReturnEmptyWhenProductDoesNotExist() {

        Optional<Product> result =
                productRepository.findById(-1L);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldUpdateExistingProduct() {

        Product product = productRepository
                .findById(samsung.getId())
                .orElseThrow();

        product.setName("Samsung Galaxy S24 Updated");
        product.setPrice(new BigDecimal("54999.00"));

        productRepository.saveAndFlush(product);

        entityManager.clear();

        Product updatedProduct = productRepository
                .findById(samsung.getId())
                .orElseThrow();

        assertEquals(
                "Samsung Galaxy S24 Updated",
                updatedProduct.getName()
        );

        assertEquals(
                0,
                new BigDecimal("54999.00")
                        .compareTo(updatedProduct.getPrice())
        );
    }

    @Test
    void shouldDeleteProduct() {

        productRepository.deleteById(shirt.getId());
        productRepository.flush();

        entityManager.clear();

        assertTrue(
                productRepository.findById(shirt.getId()).isEmpty()
        );
    }

    // ==========================================
    // Derived Query Method Tests
    // ==========================================

    @Test
    void shouldReturnTrueWhenSkuExists() {

        assertTrue(
                productRepository.existsBySku("SAMSUNG-S24")
        );
    }

    @Test
    void shouldReturnFalseWhenSkuDoesNotExist() {

        assertFalse(
                productRepository.existsBySku("UNKNOWN-SKU")
        );
    }

    @Test
    void shouldReturnTrueWhenSkuBelongsToAnotherProduct() {

        assertTrue(
                productRepository.existsBySkuAndIdNot(
                        "APPLE-IP15",
                        samsung.getId()
                )
        );
    }

    @Test
    void shouldExcludeCurrentProductFromSkuCheck() {

        assertFalse(
                productRepository.existsBySkuAndIdNot(
                        "SAMSUNG-S24",
                        samsung.getId()
                )
        );
    }

    @Test
    void shouldReturnTrueWhenCategoryContainsProducts() {

        assertTrue(
                productRepository.existsByCategoryId(
                        electronics.getId()
                )
        );
    }

    @Test
    void shouldReturnFalseWhenCategoryContainsNoProducts() {

        Category books = createCategory(
                "Books",
                "Book products"
        );

        assertFalse(
                productRepository.existsByCategoryId(
                        books.getId()
                )
        );
    }

    @Test
    void shouldFindProductByIdAndMatchingStatus() {

        Optional<Product> result =
                productRepository.findByIdAndStatus(
                        samsung.getId(),
                        ProductStatus.ACTIVE
                );

        assertTrue(result.isPresent());

        assertEquals(
                ProductStatus.ACTIVE,
                result.orElseThrow().getStatus()
        );
    }

    @Test
    void shouldReturnEmptyWhenStatusDoesNotMatch() {

        Optional<Product> result =
                productRepository.findByIdAndStatus(
                        iphone.getId(),
                        ProductStatus.ACTIVE
                );

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldReturnEmptyWhenIdDoesNotExistWithStatus() {

        Optional<Product> result =
                productRepository.findByIdAndStatus(
                        -1L,
                        ProductStatus.ACTIVE
                );

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // Pagination and Sorting Tests
    // ==========================================

    @Test
    void shouldReturnFirstPageWithCorrectMetadata() {

        Pageable pageable = PageRequest.of(
                0,
                2,
                Sort.by("id").ascending()
        );

        Page<Product> page =
                productRepository.findAll(
                        allProducts(),
                        pageable
                );

        assertAll(
                () -> assertEquals(2, page.getContent().size()),
                () -> assertEquals(3L, page.getTotalElements()),
                () -> assertEquals(2, page.getTotalPages()),
                () -> assertEquals(0, page.getNumber()),
                () -> assertEquals(2, page.getSize()),
                () -> assertTrue(page.isFirst()),
                () -> assertFalse(page.isLast()),
                () -> assertTrue(page.hasNext()),
                () -> assertFalse(page.hasPrevious())
        );
    }

    @Test
    void shouldReturnSecondPageWithCorrectMetadata() {

        Pageable pageable = PageRequest.of(
                1,
                2,
                Sort.by("id").ascending()
        );

        Page<Product> page =
                productRepository.findAll(
                        allProducts(),
                        pageable
                );

        assertAll(
                () -> assertEquals(1, page.getContent().size()),
                () -> assertEquals(3L, page.getTotalElements()),
                () -> assertEquals(2, page.getTotalPages()),
                () -> assertEquals(1, page.getNumber()),
                () -> assertFalse(page.isFirst()),
                () -> assertTrue(page.isLast()),
                () -> assertFalse(page.hasNext()),
                () -> assertTrue(page.hasPrevious())
        );
    }

    @Test
    void shouldReturnEmptyPageWhenPageIsOutOfRange() {

        Pageable pageable = PageRequest.of(
                10,
                2,
                Sort.by("id").ascending()
        );

        Page<Product> page =
                productRepository.findAll(
                        allProducts(),
                        pageable
                );

        assertTrue(page.isEmpty());
        assertEquals(3L, page.getTotalElements());
        assertEquals(2, page.getTotalPages());
    }

    @Test
    void shouldSortProductsByPriceAscending() {

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by("price").ascending()
        );

        Page<Product> page =
                productRepository.findAll(
                        allProducts(),
                        pageable
                );

        assertEquals(3, page.getContent().size());

        assertEquals(
                shirt.getId(),
                page.getContent().get(0).getId()
        );

        assertEquals(
                samsung.getId(),
                page.getContent().get(1).getId()
        );

        assertEquals(
                iphone.getId(),
                page.getContent().get(2).getId()
        );
    }

    @Test
    void shouldSortProductsByPriceDescending() {

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by("price").descending()
        );

        Page<Product> page =
                productRepository.findAll(
                        allProducts(),
                        pageable
                );

        assertEquals(3, page.getContent().size());

        assertEquals(
                iphone.getId(),
                page.getContent().get(0).getId()
        );

        assertEquals(
                samsung.getId(),
                page.getContent().get(1).getId()
        );

        assertEquals(
                shirt.getId(),
                page.getContent().get(2).getId()
        );
    }

    // ==========================================
    // EntityGraph Tests
    // ==========================================

    @Test
    void shouldFetchCategoryWithPaginatedProducts() {

        PersistenceUnitUtil persistenceUnitUtil =
                entityManager.getEntityManagerFactory()
                        .getPersistenceUnitUtil();

        Page<Product> page =
                productRepository.findAll(
                        allProducts(),
                        PageRequest.of(0, 10)
                );

        assertEquals(3, page.getContent().size());

        for (Product product : page.getContent()) {

            assertTrue(
                    persistenceUnitUtil.isLoaded(
                            product,
                            "category"
                    )
            );

            assertNotNull(product.getCategory().getName());
        }
    }

    @Test
    void shouldFetchCategoryWhenFindingByIdAndStatus() {

        PersistenceUnitUtil persistenceUnitUtil =
                entityManager.getEntityManagerFactory()
                        .getPersistenceUnitUtil();

        Product product = productRepository
                .findByIdAndStatus(
                        samsung.getId(),
                        ProductStatus.ACTIVE
                )
                .orElseThrow();

        assertTrue(
                persistenceUnitUtil.isLoaded(
                        product,
                        "category"
                )
        );

        assertEquals(
                "Electronics",
                product.getCategory().getName()
        );
    }

    // ==========================================
    // Database Constraint Tests
    // ==========================================

    @Test
    void shouldRejectDuplicateSku() {

        assertThrows(
                DataIntegrityViolationException.class,
                () -> createProduct(
                        "Duplicate Samsung",
                        "SAMSUNG-S24",
                        "50000.00",
                        ProductStatus.ACTIVE,
                        electronics
                )
        );
    }

    @Test
    void shouldRejectDeletionOfReferencedCategory() {

        assertThrows(
                DataIntegrityViolationException.class,
                () -> {

                    categoryRepository.deleteById(
                            electronics.getId()
                    );

                    categoryRepository.flush();
                }
        );
    }

    // ==========================================
    // Entity Lifecycle Tests
    // ==========================================

    @Test
    void shouldAutomaticallyPopulateTimestamps() {

        Product product = productRepository
                .findById(samsung.getId())
                .orElseThrow();

        assertNotNull(product.getCreatedAt());
        assertNotNull(product.getUpdatedAt());

        assertFalse(
                product.getUpdatedAt()
                        .isBefore(product.getCreatedAt())
        );
    }

    @Test
    void shouldInitializeOptimisticLockingVersion() {

        Product product = productRepository
                .findById(samsung.getId())
                .orElseThrow();

        assertNotNull(product.getVersion());
        assertEquals(0L, product.getVersion());
    }
}
