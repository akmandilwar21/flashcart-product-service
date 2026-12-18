
package dev.akash.productservice.mappers;

import dev.akash.productservice.dtosRequest.CategoryRequest;
import dev.akash.productservice.dtosResponse.CategoryResponse;
import dev.akash.productservice.models.Category;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class CategoryMapperTest {

    private CategoryMapper categoryMapper;
    private CategoryRequest request;
    private Category category;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @BeforeEach
    void setUp() {

        categoryMapper = new CategoryMapper();

        request = new CategoryRequest(
                "Electronics",
                "Electronic products"
        );

        createdAt = LocalDateTime.of(
                2026, 12, 17, 10, 0
        );

        updatedAt = LocalDateTime.of(
                2026, 12, 17, 12, 0
        );

        category = new Category();

        category.setId(1L);
        category.setName("Old Category");
        category.setDescription("Old Description");
        category.setCreatedAt(createdAt);
        category.setUpdatedAt(updatedAt);
    }

    @Test
    @DisplayName("Map category request to entity")
    void shouldMapRequestToEntity() {

        Category result = categoryMapper.toEntity(request);

        assertNotNull(result);

        assertAll(
                () -> assertEquals(
                        request.name(),
                        result.getName()
                ),
                () -> assertEquals(
                        request.description(),
                        result.getDescription()
                )
        );
    }

    @Test
    @DisplayName("Update existing category entity")
    void shouldUpdateExistingCategory() {

        categoryMapper.updateEntity(category, request);

        assertAll(
                () -> assertEquals(
                        request.name(),
                        category.getName()
                ),
                () -> assertEquals(
                        request.description(),
                        category.getDescription()
                )
        );
    }

    @Test
    @DisplayName("Preserve category metadata during mapping")
    void shouldPreserveCategoryMetadata() {

        categoryMapper.updateEntity(category, request);

        assertAll(
                () -> assertEquals(
                        1L,
                        category.getId()
                ),
                () -> assertEquals(
                        createdAt,
                        category.getCreatedAt()
                ),
                () -> assertEquals(
                        updatedAt,
                        category.getUpdatedAt()
                )
        );
    }

    @Test
    @DisplayName("Map category entity to response")
    void shouldMapEntityToResponse() {

        CategoryResponse result =
                categoryMapper.toResponse(category);

        assertNotNull(result);

        assertAll(
                () -> assertEquals(
                        category.getId(),
                        result.id()
                ),
                () -> assertEquals(
                        category.getName(),
                        result.name()
                ),
                () -> assertEquals(
                        category.getDescription(),
                        result.description()
                ),
                () -> assertEquals(
                        category.getCreatedAt(),
                        result.createdAt()
                ),
                () -> assertEquals(
                        category.getUpdatedAt(),
                        result.updatedAt()
                )
        );
    }
}
