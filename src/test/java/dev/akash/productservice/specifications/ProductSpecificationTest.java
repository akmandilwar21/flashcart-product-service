
package dev.akash.productservice.specifications;

import dev.akash.productservice.enums.ProductStatus;
import dev.akash.productservice.models.Category;
import dev.akash.productservice.models.Product;
import dev.akash.productservice.repositories.CategoryRepository;
import dev.akash.productservice.repositories.ProductRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class ProductSpecificationTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private EntityManager entityManager;

    private Category electronics;
    private Category fashion;
    private Category books;

    @BeforeEach
    void setUp() {

        String database = (String) entityManager
                .createNativeQuery("SELECT DATABASE()")
                .getSingleResult();

        assertEquals("flashcart_product_test", database);

        electronics = createCategory("Electronics");
        fashion = createCategory("Fashion");
        books = createCategory("Books");

        createProduct(
                "Samsung Galaxy S24",
                "SAMSUNG-S24",
                "60000.00",
                ProductStatus.ACTIVE,
                electronics
        );

        createProduct(
                "Samsung Galaxy A54",
                "SAMSUNG-A54",
                "30000.00",
                ProductStatus.ACTIVE,
                electronics
        );

        createProduct(
                "Apple iPhone 15",
                "APPLE-IP15",
                "80000.00",
                ProductStatus.INACTIVE,
                electronics
        );

        createProduct(
                "Dell Laptop",
                "DELL-001",
                "50000.00",
                ProductStatus.DRAFT,
                electronics
        );

        createProduct(
                "Cotton Shirt",
                "SHIRT-001",
                "1000.00",
                ProductStatus.ACTIVE,
                fashion
        );

        createProduct(
                "Denim Jeans",
                "JEANS-001",
                "2000.00",
                ProductStatus.INACTIVE,
                fashion
        );

        createProduct(
                "Java Programming",
                "BOOK-001",
                "1500.00",
                ProductStatus.ACTIVE,
                books
        );

        createProduct(
                "50% Cotton T-Shirt",
                "TSHIRT-001",
                "500.00",
                ProductStatus.ACTIVE,
                fashion
        );

        createProduct(
                "Model_X Headphones",
                "HEADPHONE-001",
                "3000.00",
                ProductStatus.ACTIVE,
                electronics
        );

        createProduct(
                "Wow! Speaker",
                "SPEAKER-001",
                "4000.00",
                ProductStatus.ACTIVE,
                electronics
        );

        entityManager.flush();
        entityManager.clear();
    }

    // ==========================================
    // Helper Methods
    // ==========================================

    private Category createCategory(String name) {

        Category category = new Category();

        category.setName(name);
        category.setDescription("Test category");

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
        product.setDescription("Test product");
        product.setPrice(new BigDecimal(price));
        product.setStatus(status);
        product.setCategory(category);
        product.setImageUrl("https://example.com/product.jpg");

        return productRepository.saveAndFlush(product);
    }

    private List<Product> filterProducts(
            String search,
            Long categoryId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            ProductStatus status
    ) {

        Specification<Product> specification =
                ProductSpecification.filterProducts(
                        search,
                        categoryId,
                        minPrice,
                        maxPrice,
                        status
                );

        return productRepository.findAll(
                specification,
                PageRequest.of(
                        0,
                        100,
                        Sort.by("id").ascending()
                )
        ).getContent();
    }

    private BigDecimal price(String value) {

        return new BigDecimal(value);
    }

    private void assertProductNames(
            List<Product> products,
            String... expectedNames
    ) {

        Set<String> actualNames = products.stream()
                .map(Product::getName)
                .collect(Collectors.toSet());

        assertEquals(
                expectedNames.length,
                products.size()
        );

        assertEquals(
                Set.of(expectedNames),
                actualNames
        );
    }

    // ==========================================
    // Basic Filtering Tests
    // ==========================================

    @Test
    void shouldReturnAllProductsWhenFiltersAreNull() {

        List<Product> products = filterProducts(
                null, null, null, null, null
        );

        assertEquals(10, products.size());
    }

    @Test
    void shouldIgnoreEmptySearch() {

        List<Product> products = filterProducts(
                "", null, null, null, null
        );

        assertEquals(10, products.size());
    }

    @Test
    void shouldIgnoreWhitespaceOnlySearch() {

        List<Product> products = filterProducts(
                "   ", null, null, null, null
        );

        assertEquals(10, products.size());
    }

    // ==========================================
    // Search Filtering Tests
    // ==========================================

    @Test
    void shouldSearchByPartialProductName() {

        List<Product> products = filterProducts(
                "Galaxy", null, null, null, null
        );

        assertProductNames(
                products,
                "Samsung Galaxy S24",
                "Samsung Galaxy A54"
        );
    }

    @Test
    void shouldSearchIgnoringCase() {

        List<Product> products = filterProducts(
                "sAmSuNg", null, null, null, null
        );

        assertProductNames(
                products,
                "Samsung Galaxy S24",
                "Samsung Galaxy A54"
        );
    }

    @Test
    void shouldTrimSearchBeforeFiltering() {

        List<Product> products = filterProducts(
                "   Samsung   ",
                null, null, null, null
        );

        assertProductNames(
                products,
                "Samsung Galaxy S24",
                "Samsung Galaxy A54"
        );
    }

    @Test
    void shouldReturnEmptyForNonexistentProductName() {

        List<Product> products = filterProducts(
                "Unknown Product",
                null, null, null, null
        );

        assertTrue(products.isEmpty());
    }

    @Test
    void shouldNotSearchBySku() {

        List<Product> products = filterProducts(
                "BOOK-001",
                null, null, null, null
        );

        assertTrue(products.isEmpty());
    }

    // ==========================================
    // Category Filtering Tests
    // ==========================================

    @Test
    void shouldFilterByCategoryId() {

        List<Product> products = filterProducts(
                null,
                electronics.getId(),
                null,
                null,
                null
        );

        assertProductNames(
                products,
                "Samsung Galaxy S24",
                "Samsung Galaxy A54",
                "Apple iPhone 15",
                "Dell Laptop",
                "Model_X Headphones",
                "Wow! Speaker"
        );
    }

    @Test
    void shouldReturnEmptyForNonexistentCategory() {

        List<Product> products = filterProducts(
                null, -1L, null, null, null
        );

        assertTrue(products.isEmpty());
    }

    // ==========================================
    // Price Filtering Tests
    // ==========================================

    @Test
    void shouldFilterByMinimumPrice() {

        List<Product> products = filterProducts(
                null,
                null,
                price("40000.00"),
                null,
                null
        );

        assertProductNames(
                products,
                "Samsung Galaxy S24",
                "Apple iPhone 15",
                "Dell Laptop"
        );
    }

    @Test
    void shouldFilterByMaximumPrice() {

        List<Product> products = filterProducts(
                null,
                null,
                null,
                price("2500.00"),
                null
        );

        assertProductNames(
                products,
                "Cotton Shirt",
                "Denim Jeans",
                "Java Programming",
                "50% Cotton T-Shirt"
        );
    }

    @Test
    void shouldFilterByPriceRange() {

        List<Product> products = filterProducts(
                null,
                null,
                price("1000.00"),
                price("4000.00"),
                null
        );

        assertProductNames(
                products,
                "Cotton Shirt",
                "Denim Jeans",
                "Java Programming",
                "Model_X Headphones",
                "Wow! Speaker"
        );
    }

    @Test
    void shouldIncludeMinimumPriceBoundary() {

        List<Product> products = filterProducts(
                null,
                null,
                price("80000.00"),
                null,
                null
        );

        assertProductNames(
                products,
                "Apple iPhone 15"
        );
    }

    @Test
    void shouldIncludeMaximumPriceBoundary() {

        List<Product> products = filterProducts(
                null,
                null,
                null,
                price("500.00"),
                null
        );

        assertProductNames(
                products,
                "50% Cotton T-Shirt"
        );
    }

    @Test
    void shouldSupportEqualMinimumAndMaximumPrice() {

        List<Product> products = filterProducts(
                null,
                null,
                price("1500.00"),
                price("1500.00"),
                null
        );

        assertProductNames(
                products,
                "Java Programming"
        );
    }

    @Test
    void shouldReturnEmptyWhenPriceRangeHasNoMatches() {

        List<Product> products = filterProducts(
                null,
                null,
                price("90000.00"),
                price("100000.00"),
                null
        );

        assertTrue(products.isEmpty());
    }

    // ==========================================
    // Status Filtering Tests
    // ==========================================

    @Test
    void shouldFilterActiveProducts() {

        List<Product> products = filterProducts(
                null,
                null,
                null,
                null,
                ProductStatus.ACTIVE
        );

        assertProductNames(
                products,
                "Samsung Galaxy S24",
                "Samsung Galaxy A54",
                "Cotton Shirt",
                "Java Programming",
                "50% Cotton T-Shirt",
                "Model_X Headphones",
                "Wow! Speaker"
        );
    }

    @Test
    void shouldFilterInactiveProducts() {

        List<Product> products = filterProducts(
                null,
                null,
                null,
                null,
                ProductStatus.INACTIVE
        );

        assertProductNames(
                products,
                "Apple iPhone 15",
                "Denim Jeans"
        );
    }

    @Test
    void shouldFilterDraftProducts() {

        List<Product> products = filterProducts(
                null,
                null,
                null,
                null,
                ProductStatus.DRAFT
        );

        assertProductNames(
                products,
                "Dell Laptop"
        );
    }

    // ==========================================
    // Combined Filtering Tests
    // ==========================================

    @Test
    void shouldCombineAllFiltersUsingAnd() {

        List<Product> products = filterProducts(
                "Samsung",
                electronics.getId(),
                price("25000.00"),
                price("40000.00"),
                ProductStatus.ACTIVE
        );

        assertProductNames(
                products,
                "Samsung Galaxy A54"
        );
    }

    @Test
    void shouldReturnEmptyWhenFiltersConflict() {

        List<Product> products = filterProducts(
                "Samsung",
                fashion.getId(),
                null,
                null,
                ProductStatus.ACTIVE
        );

        assertTrue(products.isEmpty());
    }

    // ==========================================
    // LIKE Wildcard Escaping Tests
    // ==========================================

    @Test
    void shouldTreatPercentAsLiteralCharacter() {

        List<Product> products = filterProducts(
                "%", null, null, null, null
        );

        assertProductNames(
                products,
                "50% Cotton T-Shirt"
        );
    }

    @Test
    void shouldTreatUnderscoreAsLiteralCharacter() {

        List<Product> products = filterProducts(
                "_", null, null, null, null
        );

        assertProductNames(
                products,
                "Model_X Headphones"
        );
    }

    @Test
    void shouldTreatEscapeCharacterAsLiteralCharacter() {

        List<Product> products = filterProducts(
                "!", null, null, null, null
        );

        assertProductNames(
                products,
                "Wow! Speaker"
        );
    }
}
