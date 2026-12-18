
package dev.akash.productservice.repositories;

import dev.akash.productservice.models.Category;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class CategoryRepositoryTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private EntityManager entityManager;

    private Category electronics;
    private Category fashion;

    @BeforeEach
    void setUp() {

        // Verify that tests use the isolated database.
        String database = (String) entityManager
                .createNativeQuery("SELECT DATABASE()")
                .getSingleResult();

        assertEquals("flashcart_product_test", database);

        electronics = createCategory(
                "Electronics",
                "Electronic products"
        );

        fashion = createCategory(
                "Fashion",
                "Fashion products"
        );

        entityManager.flush();
        entityManager.clear();
    }

    // ==========================================
    // Helper Method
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

    // ==========================================
    // Basic Persistence Tests
    // ==========================================

    @Test
    void shouldSaveCategoryAndGenerateId() {

        Category category = createCategory(
                "Books",
                "Educational books"
        );

        assertNotNull(category.getId());
        assertTrue(category.getId() > 0);

        Long categoryId = category.getId();

        entityManager.clear();

        Category savedCategory = categoryRepository
                .findById(categoryId)
                .orElseThrow();

        assertAll(
                () -> assertEquals(
                        categoryId,
                        savedCategory.getId()
                ),
                () -> assertEquals(
                        "Books",
                        savedCategory.getName()
                ),
                () -> assertEquals(
                        "Educational books",
                        savedCategory.getDescription()
                )
        );
    }

    @Test
    void shouldFindCategoryById() {

        Optional<Category> result =
                categoryRepository.findById(
                        electronics.getId()
                );

        assertTrue(result.isPresent());

        Category category = result.orElseThrow();

        assertEquals(
                electronics.getId(),
                category.getId()
        );

        assertEquals(
                "Electronics",
                category.getName()
        );

        assertEquals(
                "Electronic products",
                category.getDescription()
        );
    }

    @Test
    void shouldReturnEmptyWhenCategoryDoesNotExist() {

        Optional<Category> result =
                categoryRepository.findById(-1L);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldFindAllCategories() {

        List<Category> categories =
                categoryRepository.findAll();

        assertEquals(2, categories.size());

        List<String> categoryNames = categories
                .stream()
                .map(Category::getName)
                .toList();

        assertTrue(categoryNames.contains("Electronics"));
        assertTrue(categoryNames.contains("Fashion"));
    }

    @Test
    void shouldUpdateExistingCategory() {

        Category category = categoryRepository
                .findById(electronics.getId())
                .orElseThrow();

        category.setName("Mobiles");
        category.setDescription("Mobile phones");

        categoryRepository.saveAndFlush(category);

        entityManager.clear();

        Category updatedCategory = categoryRepository
                .findById(electronics.getId())
                .orElseThrow();

        assertEquals(
                electronics.getId(),
                updatedCategory.getId()
        );

        assertEquals(
                "Mobiles",
                updatedCategory.getName()
        );

        assertEquals(
                "Mobile phones",
                updatedCategory.getDescription()
        );
    }

    @Test
    void shouldDeleteUnusedCategory() {

        categoryRepository.deleteById(fashion.getId());
        categoryRepository.flush();

        entityManager.clear();

        assertTrue(
                categoryRepository.findById(
                        fashion.getId()
                ).isEmpty()
        );

        assertTrue(
                categoryRepository.findById(
                        electronics.getId()
                ).isPresent()
        );
    }

    // ==========================================
    // Derived Query Method Tests
    // ==========================================

    @Test
    void shouldReturnTrueWhenCategoryNameExists() {

        assertTrue(
                categoryRepository.existsByNameIgnoreCase(
                        "Electronics"
                )
        );
    }

    @Test
    void shouldFindCategoryNameIgnoringCase() {

        assertAll(
                () -> assertTrue(
                        categoryRepository
                                .existsByNameIgnoreCase(
                                        "electronics"
                                )
                ),
                () -> assertTrue(
                        categoryRepository
                                .existsByNameIgnoreCase(
                                        "ELECTRONICS"
                                )
                ),
                () -> assertTrue(
                        categoryRepository
                                .existsByNameIgnoreCase(
                                        "eLeCtRoNiCs"
                                )
                )
        );
    }

    @Test
    void shouldReturnFalseWhenCategoryNameDoesNotExist() {

        assertFalse(
                categoryRepository.existsByNameIgnoreCase(
                        "Unknown Category"
                )
        );
    }

    @Test
    void shouldExcludeCurrentCategoryFromNameCheck() {

        assertFalse(
                categoryRepository
                        .existsByNameIgnoreCaseAndIdNot(
                                "Electronics",
                                electronics.getId()
                        )
        );
    }

    @Test
    void shouldDetectNameBelongingToAnotherCategory() {

        assertTrue(
                categoryRepository
                        .existsByNameIgnoreCaseAndIdNot(
                                "Fashion",
                                electronics.getId()
                        )
        );
    }

    @Test
    void shouldDetectAnotherCategoryIgnoringCase() {

        assertTrue(
                categoryRepository
                        .existsByNameIgnoreCaseAndIdNot(
                                "fAsHiOn",
                                electronics.getId()
                        )
        );
    }

    // ==========================================
    // Database Constraint Tests
    // ==========================================

    @Test
    void shouldRejectDuplicateCategoryName() {

        assertThrows(
                DataIntegrityViolationException.class,
                () -> createCategory(
                        "Electronics",
                        "Duplicate category"
                )
        );
    }

    @Test
    void shouldRejectNullCategoryName() {

        assertThrows(
                DataIntegrityViolationException.class,
                () -> createCategory(
                        null,
                        "Category without name"
                )
        );
    }

    // ==========================================
    // Entity Lifecycle Tests
    // ==========================================

    @Test
    void shouldAutomaticallyPopulateTimestamps() {

        Category category = categoryRepository
                .findById(electronics.getId())
                .orElseThrow();

        assertNotNull(category.getCreatedAt());
        assertNotNull(category.getUpdatedAt());

        assertFalse(
                category.getUpdatedAt()
                        .isBefore(category.getCreatedAt())
        );
    }
}
