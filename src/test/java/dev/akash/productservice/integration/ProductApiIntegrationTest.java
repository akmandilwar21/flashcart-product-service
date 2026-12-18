
package dev.akash.productservice.integration;

import dev.akash.productservice.config.MySQLTestContainerConfig;
import dev.akash.productservice.enums.ProductStatus;
import dev.akash.productservice.models.Category;
import dev.akash.productservice.models.Product;
import dev.akash.productservice.repositories.CategoryRepository;
import dev.akash.productservice.repositories.ProductRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@Import(MySQLTestContainerConfig.class)
class ProductApiIntegrationTest {

    private static final String ADMIN_URL =
            "/api/v1/admin/products";

    private static final String PUBLIC_URL =
            "/api/v1/products";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Category electronics;
    private Category fashion;

    private Product samsung;
    private Product apple;
    private Product shirt;
    private Product laptop;

    @BeforeEach
    void setUp() {

        // Safety check before deleting test data
        assertEquals(
                "flashcart_integration_test",
                jdbcTemplate.queryForObject(
                        "SELECT DATABASE()",
                        String.class
                )
        );

        // Delete child records before parent records
        productRepository.deleteAllInBatch();
        categoryRepository.deleteAllInBatch();

        electronics = createCategory("Electronics");
        fashion = createCategory("Fashion");

        samsung = createProduct(
                "Samsung Galaxy S24",
                "SAMSUNG-S24",
                "60000.00",
                ProductStatus.ACTIVE,
                electronics
        );

        apple = createProduct(
                "Apple iPhone 15",
                "APPLE-IP15",
                "80000.00",
                ProductStatus.INACTIVE,
                electronics
        );

        shirt = createProduct(
                "Cotton Shirt",
                "SHIRT-001",
                "1000.00",
                ProductStatus.ACTIVE,
                fashion
        );

        laptop = createProduct(
                "Dell Laptop",
                "DELL-001",
                "50000.00",
                ProductStatus.DRAFT,
                electronics
        );
    }

    // ==========================================
    // PRODUCT CREATION
    // ==========================================

    @Test
    void shouldCreateProductAndPersistInDatabase()
            throws Exception {

        String body = productRequest(
                "Sony Headphones",
                "SONY-001",
                "5000.00",
                "ACTIVE",
                electronics.getId()
        );

        mockMvc.perform(post(ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name")
                        .value("Sony Headphones"))
                .andExpect(jsonPath("$.sku")
                        .value("SONY-001"))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"))
                .andExpect(jsonPath("$.version").value(0));

        assertEquals(5L, productRepository.count());

        assertTrue(
                productRepository.existsBySku("SONY-001")
        );

        Product savedProduct = productRepository.findAll()
                .stream()
                .filter(p -> "SONY-001".equals(p.getSku()))
                .findFirst()
                .orElseThrow();

        assertEquals(
                "Sony Headphones",
                savedProduct.getName()
        );

        assertEquals(
                new BigDecimal("5000.00"),
                savedProduct.getPrice()
        );

        assertEquals(
                ProductStatus.ACTIVE,
                savedProduct.getStatus()
        );
    }

    @Test
    void shouldRejectDuplicateSku() throws Exception {

        String body = productRequest(
                "Duplicate Samsung",
                "SAMSUNG-S24",
                "55000.00",
                "ACTIVE",
                electronics.getId()
        );

        mockMvc.perform(post(ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());

        assertEquals(4L, productRepository.count());
    }

    @Test
    void shouldRejectNonexistentCategory() throws Exception {

        String body = productRequest(
                "New Product",
                "NEW-001",
                "1000.00",
                "ACTIVE",
                Long.MAX_VALUE
        );

        mockMvc.perform(post(ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound());

        assertEquals(4L, productRepository.count());
    }

    @Test
    void shouldRejectInvalidRequestBody() throws Exception {

        String body = productRequest(
                "",
                "INVALID-001",
                "-100.00",
                "ACTIVE",
                electronics.getId()
        );

        mockMvc.perform(post(ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists());

        assertEquals(4L, productRepository.count());
    }

    // ==========================================
    // PUBLIC PRODUCT APIs
    // ==========================================

    @Test
    void shouldFetchActiveProductById() throws Exception {

        mockMvc.perform(get(
                        PUBLIC_URL + "/{id}",
                        samsung.getId()
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Samsung Galaxy S24"))
                .andExpect(jsonPath("$.categoryName")
                        .value("Electronics"))
                .andExpect(jsonPath("$.status").doesNotExist())
                .andExpect(jsonPath("$.version").doesNotExist());
    }

    @Test
    void shouldHideInactiveProduct() throws Exception {

        mockMvc.perform(get(
                        PUBLIC_URL + "/{id}",
                        apple.getId()
                ))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldHideDraftProduct() throws Exception {

        mockMvc.perform(get(
                        PUBLIC_URL + "/{id}",
                        laptop.getId()
                ))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnOnlyActiveProducts() throws Exception {

        mockMvc.perform(get(PUBLIC_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void shouldSearchProductsByName() throws Exception {

        mockMvc.perform(get(PUBLIC_URL)
                        .param("search", "sAmSuNg"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name")
                        .value("Samsung Galaxy S24"));
    }

    @Test
    void shouldFilterProductsByCategory() throws Exception {

        mockMvc.perform(get(PUBLIC_URL)
                        .param(
                                "categoryId",
                                fashion.getId().toString()
                        ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name")
                        .value("Cotton Shirt"));
    }

    @Test
    void shouldFilterProductsByPriceRange() throws Exception {

        mockMvc.perform(get(PUBLIC_URL)
                        .param("minPrice", "50000")
                        .param("maxPrice", "70000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name")
                        .value("Samsung Galaxy S24"));
    }

    @Test
    void shouldReturnCorrectPaginationMetadata()
            throws Exception {

        mockMvc.perform(get(PUBLIC_URL)
                        .param("page", "0")
                        .param("size", "1")
                        .param("sort", "id,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.pageNumber").value(0))
                .andExpect(jsonPath("$.pageSize").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.hasPrevious").value(false));
    }

    @Test
    void shouldSortProductsByPriceAscending()
            throws Exception {

        mockMvc.perform(get(PUBLIC_URL)
                        .param("sort", "price,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name")
                        .value("Cotton Shirt"))
                .andExpect(jsonPath("$.content[1].name")
                        .value("Samsung Galaxy S24"));
    }

    // ==========================================
    // ADMIN PRODUCT APIs
    // ==========================================

    @Test
    void shouldReturnProductsOfAllStatuses()
            throws Exception {

        mockMvc.perform(get(ADMIN_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(4))
                .andExpect(jsonPath("$.totalElements").value(4));
    }

    @Test
    void shouldFetchInactiveProductAsAdmin()
            throws Exception {

        mockMvc.perform(get(
                        ADMIN_URL + "/{id}",
                        apple.getId()
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Apple iPhone 15"))
                .andExpect(jsonPath("$.status")
                        .value("INACTIVE"))
                .andExpect(jsonPath("$.version").isNumber());
    }

    @Test
    void shouldUpdateProductAndPersistChanges()
            throws Exception {

        Long originalVersion = samsung.getVersion();

        String body = productRequest(
                "Samsung Galaxy S24 Updated",
                "SAMSUNG-S24",
                "55000.00",
                "ACTIVE",
                electronics.getId()
        );

        mockMvc.perform(put(
                        ADMIN_URL + "/{id}",
                        samsung.getId()
                )
                        .param(
                                "version",
                                originalVersion.toString()
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Samsung Galaxy S24 Updated"))
                .andExpect(jsonPath("$.version")
                        .value(originalVersion.intValue() + 1));

        Product updatedProduct = productRepository
                .findById(samsung.getId())
                .orElseThrow();

        assertEquals(
                "Samsung Galaxy S24 Updated",
                updatedProduct.getName()
        );

        assertEquals(
                new BigDecimal("55000.00"),
                updatedProduct.getPrice()
        );

        assertEquals(
                originalVersion + 1,
                updatedProduct.getVersion()
        );
    }

    @Test
    void shouldRejectUpdateWithStaleVersion()
            throws Exception {

        Long staleVersion = samsung.getVersion();

        // Simulate an earlier successful update
        samsung.setPrice(new BigDecimal("58000.00"));
        Product latestProduct =
                productRepository.saveAndFlush(samsung);

        String body = productRequest(
                "Stale Product Update",
                "SAMSUNG-S24",
                "50000.00",
                "ACTIVE",
                electronics.getId()
        );

        mockMvc.perform(put(
                        ADMIN_URL + "/{id}",
                        samsung.getId()
                )
                        .param(
                                "version",
                                staleVersion.toString()
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());

        Product persistedProduct = productRepository
                .findById(samsung.getId())
                .orElseThrow();

        assertEquals(
                new BigDecimal("58000.00"),
                persistedProduct.getPrice()
        );

        assertEquals(
                latestProduct.getVersion(),
                persistedProduct.getVersion()
        );
    }

    @Test
    void shouldSoftDeleteProduct() throws Exception {

        Long originalVersion = samsung.getVersion();

        mockMvc.perform(delete(
                        ADMIN_URL + "/{id}",
                        samsung.getId()
                )
                        .param(
                                "version",
                                originalVersion.toString()
                        ))
                .andExpect(status().isNoContent());

        Product deletedProduct = productRepository
                .findById(samsung.getId())
                .orElseThrow();

        assertEquals(
                ProductStatus.INACTIVE,
                deletedProduct.getStatus()
        );

        assertEquals(
                originalVersion + 1,
                deletedProduct.getVersion()
        );

        // Physical record must still exist
        assertEquals(4L, productRepository.count());

        // Public API must no longer expose the product
        mockMvc.perform(get(
                        PUBLIC_URL + "/{id}",
                        samsung.getId()
                ))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectDeleteWithStaleVersion()
            throws Exception {

        Long staleVersion = samsung.getVersion();

        samsung.setPrice(new BigDecimal("58000.00"));
        productRepository.saveAndFlush(samsung);

        mockMvc.perform(delete(
                        ADMIN_URL + "/{id}",
                        samsung.getId()
                )
                        .param(
                                "version",
                                staleVersion.toString()
                        ))
                .andExpect(status().isConflict());

        Product persistedProduct = productRepository
                .findById(samsung.getId())
                .orElseThrow();

        assertEquals(
                ProductStatus.ACTIVE,
                persistedProduct.getStatus()
        );

        assertEquals(4L, productRepository.count());
    }

    @Test
    void shouldReturnNotFoundForNonexistentProduct()
            throws Exception {

        mockMvc.perform(get(
                        ADMIN_URL + "/{id}",
                        Long.MAX_VALUE
                ))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // HELPER METHODS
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
        product.setPrice(new BigDecimal(price));
        product.setDescription("Test product description");
        product.setImageUrl(
                "https://example.com/product.jpg"
        );
        product.setStatus(status);
        product.setCategory(category);

        return productRepository.saveAndFlush(product);
    }

    private String productRequest(
            String name,
            String sku,
            String price,
            String status,
            Long categoryId
    ) {

        return """
                {
                    "name": "%s",
                    "description": "Integration test product",
                    "sku": "%s",
                    "price": %s,
                    "imageUrl": "https://example.com/product.jpg",
                    "status": "%s",
                    "categoryId": %d
                }
                """.formatted(
                name,
                sku,
                price,
                status,
                categoryId
        );
    }
}
