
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
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@Import(MySQLTestContainerConfig.class)
class CategoryApiIntegrationTest {

    private static final String BASE_URL =
            "/api/v1/categories";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Category electronics;
    private Category fashion;

    @BeforeEach
    void setUp() {

        // Verify database before destructive cleanup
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

        electronics = createCategory(
                "Electronics",
                "Electronic products"
        );

        fashion = createCategory(
                "Fashion",
                "Fashion products"
        );
    }

    // ==========================================
    // CREATE CATEGORY
    // ==========================================

    @Test
    void shouldCreateCategoryAndPersistInDatabase()
            throws Exception {

        String body = categoryRequest(
                "Books",
                "Programming books"
        );

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Books"))
                .andExpect(jsonPath("$.description")
                        .value("Programming books"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());

        assertEquals(3L, categoryRepository.count());

        Category savedCategory = categoryRepository.findAll()
                .stream()
                .filter(c -> "Books".equals(c.getName()))
                .findFirst()
                .orElseThrow();

        assertEquals(
                "Programming books",
                savedCategory.getDescription()
        );

        assertNotNull(savedCategory.getCreatedAt());
        assertNotNull(savedCategory.getUpdatedAt());
    }

    @Test
    void shouldRejectDuplicateCategoryName()
            throws Exception {

        String body = categoryRequest(
                "Electronics",
                "Duplicate category"
        );

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Category already exists"));

        assertEquals(2L, categoryRepository.count());
    }

    @Test
    void shouldRejectDuplicateNameIgnoringCase()
            throws Exception {

        String body = categoryRequest(
                "eLeCtRoNiCs",
                "Duplicate category"
        );

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());

        assertEquals(2L, categoryRepository.count());
    }

    @Test
    void shouldRejectInvalidCategoryRequest()
            throws Exception {

        String body = categoryRequest(
                "",
                "Invalid category"
        );

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());

        assertEquals(2L, categoryRepository.count());
    }

    // ==========================================
    // READ CATEGORY
    // ==========================================

    @Test
    void shouldFetchAllCategories() throws Exception {

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].name",
                        containsInAnyOrder(
                                "Electronics",
                                "Fashion"
                        )));
    }

    @Test
    void shouldFetchCategoryById() throws Exception {

        mockMvc.perform(get(
                        BASE_URL + "/{id}",
                        electronics.getId()
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(electronics.getId().longValue()))
                .andExpect(jsonPath("$.name")
                        .value("Electronics"))
                .andExpect(jsonPath("$.description")
                        .value("Electronic products"));
    }

    @Test
    void shouldReturnNotFoundForNonexistentCategory()
            throws Exception {

        mockMvc.perform(get(
                        BASE_URL + "/{id}",
                        Long.MAX_VALUE
                ))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // UPDATE CATEGORY
    // ==========================================

    @Test
    void shouldUpdateCategoryAndPersistChanges()
            throws Exception {

        String body = categoryRequest(
                "Mobiles",
                "Mobile phones and accessories"
        );

        mockMvc.perform(put(
                        BASE_URL + "/{id}",
                        electronics.getId()
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mobiles"))
                .andExpect(jsonPath("$.description")
                        .value("Mobile phones and accessories"));

        Category updatedCategory = categoryRepository
                .findById(electronics.getId())
                .orElseThrow();

        assertEquals(
                "Mobiles",
                updatedCategory.getName()
        );

        assertEquals(
                "Mobile phones and accessories",
                updatedCategory.getDescription()
        );

        assertEquals(2L, categoryRepository.count());
    }

    @Test
    void shouldAllowUpdateWithSameCategoryName()
            throws Exception {

        String body = categoryRequest(
                "Electronics",
                "Updated electronics description"
        );

        mockMvc.perform(put(
                        BASE_URL + "/{id}",
                        electronics.getId()
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Electronics"))
                .andExpect(jsonPath("$.description")
                        .value("Updated electronics description"));

        Category updatedCategory = categoryRepository
                .findById(electronics.getId())
                .orElseThrow();

        assertEquals(
                "Updated electronics description",
                updatedCategory.getDescription()
        );

        assertEquals(2L, categoryRepository.count());
    }

    @Test
    void shouldRejectNameBelongingToAnotherCategory()
            throws Exception {

        String body = categoryRequest(
                "fAsHiOn",
                "Conflicting category name"
        );

        mockMvc.perform(put(
                        BASE_URL + "/{id}",
                        electronics.getId()
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Category name already exists"));

        Category persistedCategory = categoryRepository
                .findById(electronics.getId())
                .orElseThrow();

        assertEquals(
                "Electronics",
                persistedCategory.getName()
        );

        assertEquals(
                "Electronic products",
                persistedCategory.getDescription()
        );

        assertEquals(2L, categoryRepository.count());
    }

    @Test
    void shouldRejectUpdateForNonexistentCategory()
            throws Exception {

        String body = categoryRequest(
                "Books",
                "Programming books"
        );

        mockMvc.perform(put(
                        BASE_URL + "/{id}",
                        Long.MAX_VALUE
                )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound());

        assertEquals(2L, categoryRepository.count());
    }

    // ==========================================
    // DELETE CATEGORY
    // ==========================================

    @Test
    void shouldDeleteUnusedCategoryPermanently()
            throws Exception {

        mockMvc.perform(delete(
                        BASE_URL + "/{id}",
                        fashion.getId()
                ))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        assertFalse(
                categoryRepository.existsById(fashion.getId())
        );

        assertTrue(
                categoryRepository.existsById(electronics.getId())
        );

        assertEquals(1L, categoryRepository.count());

        mockMvc.perform(get(
                        BASE_URL + "/{id}",
                        fashion.getId()
                ))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectDeletionWhenActiveProductExists()
            throws Exception {

        Product product = createProduct(
                "Samsung Galaxy S24",
                "SAMSUNG-S24",
                ProductStatus.ACTIVE,
                electronics
        );

        mockMvc.perform(delete(
                        BASE_URL + "/{id}",
                        electronics.getId()
                ))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Category contains products"));

        assertTrue(
                categoryRepository.existsById(electronics.getId())
        );

        assertTrue(
                productRepository.existsById(product.getId())
        );

        assertEquals(2L, categoryRepository.count());
        assertEquals(1L, productRepository.count());
    }

    @Test
    void shouldRejectDeletionWhenInactiveProductExists()
            throws Exception {

        Product product = createProduct(
                "Samsung Galaxy S24",
                "SAMSUNG-S24",
                ProductStatus.INACTIVE,
                electronics
        );

        mockMvc.perform(delete(
                        BASE_URL + "/{id}",
                        electronics.getId()
                ))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Category contains products"));

        assertTrue(
                categoryRepository.existsById(electronics.getId())
        );

        Product persistedProduct = productRepository
                .findById(product.getId())
                .orElseThrow();

        assertEquals(
                ProductStatus.INACTIVE,
                persistedProduct.getStatus()
        );

        assertEquals(2L, categoryRepository.count());
        assertEquals(1L, productRepository.count());
    }

    @Test
    void shouldRejectDeletionForNonexistentCategory()
            throws Exception {

        mockMvc.perform(delete(
                        BASE_URL + "/{id}",
                        Long.MAX_VALUE
                ))
                .andExpect(status().isNotFound());

        assertEquals(2L, categoryRepository.count());
    }

    // ==========================================
    // HELPER METHODS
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
            ProductStatus status,
            Category category
    ) {

        Product product = new Product();

        product.setName(name);
        product.setSku(sku);
        product.setDescription("Integration test product");
        product.setPrice(new BigDecimal("60000.00"));
        product.setImageUrl(
                "https://example.com/product.jpg"
        );
        product.setStatus(status);
        product.setCategory(category);

        return productRepository.saveAndFlush(product);
    }

    private String categoryRequest(
            String name,
            String description
    ) {

        return """
                {
                    "name": "%s",
                    "description": "%s"
                }
                """.formatted(name, description);
    }
}
