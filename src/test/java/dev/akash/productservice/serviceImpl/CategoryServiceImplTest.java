
package dev.akash.productservice.servicesImpl;

import dev.akash.productservice.dtosRequest.CategoryRequest;
import dev.akash.productservice.dtosResponse.CategoryResponse;
import dev.akash.productservice.exceptions.ResourceConflictException;
import dev.akash.productservice.exceptions.ResourceNotFoundException;
import dev.akash.productservice.mappers.CategoryMapper;
import dev.akash.productservice.models.Category;
import dev.akash.productservice.repositories.CategoryRepository;
import dev.akash.productservice.repositories.ProductRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    private CategoryRequest request;
    private Category category;
    private CategoryResponse categoryResponse;

    @BeforeEach
    void setUp() {

        request = new CategoryRequest(
                "Electronics",
                "Electronic products"
        );

        category = new Category();

        category.setId(1L);
        category.setName(request.name());
        category.setDescription(request.description());

        category.setCreatedAt(
                LocalDateTime.of(2026, 12, 17, 10, 0)
        );

        category.setUpdatedAt(
                LocalDateTime.of(2026, 12, 17, 12, 0)
        );

        categoryResponse = new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }

    // ==========================================
    // CREATE CATEGORY
    // ==========================================

    @Test
    @DisplayName("Create category successfully")
    void shouldCreateCategorySuccessfully() {

        when(categoryRepository.existsByNameIgnoreCase(
                request.name()
        )).thenReturn(false);

        when(categoryMapper.toEntity(request))
                .thenReturn(category);

        when(categoryRepository.saveAndFlush(category))
                .thenReturn(category);

        when(categoryMapper.toResponse(category))
                .thenReturn(categoryResponse);

        CategoryResponse result =
                categoryService.createCategory(request);

        assertNotNull(result);
        assertSame(categoryResponse, result);

        verify(categoryRepository)
                .existsByNameIgnoreCase(request.name());

        verify(categoryMapper).toEntity(request);

        verify(categoryRepository).saveAndFlush(category);

        verify(categoryMapper).toResponse(category);
    }

    @Test
    @DisplayName("Reject creation when category name exists")
    void shouldThrowExceptionWhenCategoryAlreadyExists() {

        when(categoryRepository.existsByNameIgnoreCase(
                request.name()
        )).thenReturn(true);

        ResourceConflictException exception = assertThrows(
                ResourceConflictException.class,
                () -> categoryService.createCategory(request)
        );

        assertEquals(
                "Category already exists",
                exception.getMessage()
        );

        verify(categoryRepository)
                .existsByNameIgnoreCase(request.name());

        verify(categoryRepository, never())
                .saveAndFlush(any(Category.class));

        verifyNoInteractions(
                categoryMapper,
                productRepository
        );
    }

    // ==========================================
    // GET CATEGORY BY ID
    // ==========================================

    @Test
    @DisplayName("Fetch category by ID successfully")
    void shouldGetCategoryById() {

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        when(categoryMapper.toResponse(category))
                .thenReturn(categoryResponse);

        CategoryResponse result =
                categoryService.getCategoryById(1L);

        assertSame(categoryResponse, result);

        verify(categoryRepository).findById(1L);

        verify(categoryMapper).toResponse(category);
    }

    @Test
    @DisplayName("Reject lookup when category is missing")
    void shouldThrowExceptionWhenCategoryNotFound() {

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> categoryService.getCategoryById(1L)
        );

        assertEquals(
                "Category not found with ID: 1",
                exception.getMessage()
        );

        verify(categoryRepository).findById(1L);

        verifyNoInteractions(categoryMapper);
    }

    // ==========================================
    // GET ALL CATEGORIES
    // ==========================================

    @Test
    @DisplayName("Return all categories with mapped responses")
    void shouldGetAllCategories() {

        Category secondCategory = new Category();

        secondCategory.setId(2L);
        secondCategory.setName("Fashion");
        secondCategory.setDescription("Fashion products");

        CategoryResponse secondResponse =
                new CategoryResponse(
                        2L,
                        "Fashion",
                        "Fashion products",
                        null,
                        null
                );

        when(categoryRepository.findAll())
                .thenReturn(List.of(
                        category,
                        secondCategory
                ));

        when(categoryMapper.toResponse(category))
                .thenReturn(categoryResponse);

        when(categoryMapper.toResponse(secondCategory))
                .thenReturn(secondResponse);

        List<CategoryResponse> result =
                categoryService.getAllCategories();

        assertAll(
                () -> assertEquals(2, result.size()),
                () -> assertSame(
                        categoryResponse,
                        result.get(0)
                ),
                () -> assertSame(
                        secondResponse,
                        result.get(1)
                )
        );

        verify(categoryRepository).findAll();

        verify(categoryMapper).toResponse(category);

        verify(categoryMapper).toResponse(secondCategory);

        verify(categoryMapper, times(2))
                .toResponse(any(Category.class));
    }

    @Test
    @DisplayName("Return empty list when no categories exist")
    void shouldReturnEmptyCategoryList() {

        when(categoryRepository.findAll())
                .thenReturn(List.of());

        List<CategoryResponse> result =
                categoryService.getAllCategories();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(categoryRepository).findAll();

        verifyNoInteractions(categoryMapper);
    }

    // ==========================================
    // UPDATE CATEGORY
    // ==========================================

    @Test
    @DisplayName("Update category successfully")
    void shouldUpdateCategorySuccessfully() {

        CategoryRequest updateRequest =
                new CategoryRequest(
                        "Mobiles",
                        "Mobile phones"
                );

        Category updatedCategory = new Category();

        updatedCategory.setId(1L);
        updatedCategory.setName(updateRequest.name());
        updatedCategory.setDescription(
                updateRequest.description()
        );

        CategoryResponse updatedResponse =
                new CategoryResponse(
                        1L,
                        updateRequest.name(),
                        updateRequest.description(),
                        category.getCreatedAt(),
                        category.getUpdatedAt()
                );

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        when(categoryRepository.existsByNameIgnoreCaseAndIdNot(
                updateRequest.name(),
                1L
        )).thenReturn(false);

        when(categoryRepository.saveAndFlush(category))
                .thenReturn(updatedCategory);

        when(categoryMapper.toResponse(updatedCategory))
                .thenReturn(updatedResponse);

        CategoryResponse result =
                categoryService.updateCategory(
                        1L,
                        updateRequest
                );

        assertSame(updatedResponse, result);

        verify(categoryRepository).findById(1L);

        verify(categoryRepository)
                .existsByNameIgnoreCaseAndIdNot(
                        updateRequest.name(),
                        1L
                );

        verify(categoryMapper)
                .updateEntity(category, updateRequest);

        verify(categoryRepository).saveAndFlush(category);

        verify(categoryMapper).toResponse(updatedCategory);
    }

    @Test
    @DisplayName("Reject update when category is missing")
    void shouldThrowExceptionWhenUpdateCategoryNotFound() {

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> categoryService.updateCategory(
                        1L, request
                )
        );

        assertEquals(
                "Category not found with ID: 1",
                exception.getMessage()
        );

        verify(categoryRepository, never())
                .existsByNameIgnoreCaseAndIdNot(
                        anyString(),
                        anyLong()
                );

        verify(categoryRepository, never())
                .saveAndFlush(any(Category.class));

        verifyNoInteractions(categoryMapper);
    }

    @Test
    @DisplayName("Reject update when category name is duplicate")
    void shouldThrowExceptionWhenUpdateNameAlreadyExists() {

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        when(categoryRepository.existsByNameIgnoreCaseAndIdNot(
                request.name(),
                1L
        )).thenReturn(true);

        ResourceConflictException exception = assertThrows(
                ResourceConflictException.class,
                () -> categoryService.updateCategory(
                        1L, request
                )
        );

        assertEquals(
                "Category name already exists",
                exception.getMessage()
        );

        verify(categoryRepository, never())
                .saveAndFlush(any(Category.class));

        verifyNoInteractions(categoryMapper);
    }

    // ==========================================
    // DELETE CATEGORY
    // ==========================================

    @Test
    @DisplayName("Delete category without associated products")
    void shouldDeleteCategorySuccessfully() {

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        when(productRepository.existsByCategoryId(1L))
                .thenReturn(false);

        assertDoesNotThrow(
                () -> categoryService.deleteCategory(1L)
        );

        verify(categoryRepository).findById(1L);

        verify(productRepository).existsByCategoryId(1L);

        verify(categoryRepository).delete(category);

        verifyNoInteractions(categoryMapper);
    }

    @Test
    @DisplayName("Reject deletion when category is missing")
    void shouldThrowExceptionWhenDeleteCategoryNotFound() {

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> categoryService.deleteCategory(1L)
        );

        assertEquals(
                "Category not found with ID: 1",
                exception.getMessage()
        );

        verify(categoryRepository, never())
                .delete(any(Category.class));

        verifyNoInteractions(
                productRepository,
                categoryMapper
        );
    }

    @Test
    @DisplayName("Reject deletion when category contains products")
    void shouldThrowExceptionWhenCategoryContainsProducts() {

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(category));

        when(productRepository.existsByCategoryId(1L))
                .thenReturn(true);

        ResourceConflictException exception = assertThrows(
                ResourceConflictException.class,
                () -> categoryService.deleteCategory(1L)
        );

        assertEquals(
                "Category contains products",
                exception.getMessage()
        );

        verify(productRepository).existsByCategoryId(1L);

        verify(categoryRepository, never())
                .delete(any(Category.class));

        verify(categoryRepository, never())
                .deleteById(anyLong());

        verifyNoInteractions(categoryMapper);
    }
}
