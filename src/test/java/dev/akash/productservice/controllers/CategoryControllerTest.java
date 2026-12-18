
package dev.akash.productservice.controllers;

import dev.akash.productservice.dtosRequest.CategoryRequest;
import dev.akash.productservice.dtosResponse.CategoryResponse;
import dev.akash.productservice.exceptions.GlobalExceptionHandler;
import dev.akash.productservice.exceptions.ResourceConflictException;
import dev.akash.productservice.exceptions.ResourceNotFoundException;
import dev.akash.productservice.services.CategoryService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CategoryController.class)
@Import(GlobalExceptionHandler.class)
class CategoryControllerTest {

    private static final String BASE_URL =
            "/api/v1/categories";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    private CategoryResponse categoryResponse;

    private String validRequestBody;

    @BeforeEach
    void setUp() {

        categoryResponse = new CategoryResponse(
                1L,
                "Electronics",
                "Electronic products",
                LocalDateTime.of(2026, 12, 17, 10, 0),
                LocalDateTime.of(2026, 12, 17, 12, 0)
        );

        validRequestBody = """
                {
                    "name": "Electronics",
                    "description": "Electronic products"
                }
                """;
    }

    // ==========================================
    // POST - CREATE CATEGORY
    // ==========================================

    @Test
    @DisplayName("Create category and return HTTP 201")
    void shouldCreateCategory() throws Exception {

        when(categoryService.createCategory(
                any(CategoryRequest.class)
        )).thenReturn(categoryResponse);

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody)
                )
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name")
                        .value("Electronics"))
                .andExpect(jsonPath("$.description")
                        .value("Electronic products"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());

        ArgumentCaptor<CategoryRequest> captor =
                ArgumentCaptor.forClass(CategoryRequest.class);

        verify(categoryService).createCategory(
                captor.capture()
        );

        CategoryRequest request = captor.getValue();

        assertAll(
                () -> assertEquals(
                        "Electronics",
                        request.name()
                ),
                () -> assertEquals(
                        "Electronic products",
                        request.description()
                )
        );
    }

    @Test
    @DisplayName("Reject blank category name")
    void shouldRejectBlankCategoryName() throws Exception {

        String invalidBody = """
                {
                    "name": "",
                    "description": "Electronic products"
                }
                """;

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.name")
                        .value("Category name is required"));

        verifyNoInteractions(categoryService);
    }

    @Test
    @DisplayName("Reject missing category name")
    void shouldRejectMissingCategoryName() throws Exception {

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name")
                        .value("Category name is required"));

        verifyNoInteractions(categoryService);
    }

    @Test
    @DisplayName("Reject category name exceeding maximum length")
    void shouldRejectLongCategoryName() throws Exception {

        String invalidBody = """
                {
                    "name": "%s",
                    "description": "Electronic products"
                }
                """.formatted("a".repeat(101));

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());

        verifyNoInteractions(categoryService);
    }

    @Test
    @DisplayName("Reject malformed category JSON")
    void shouldRejectMalformedJson() throws Exception {

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\":")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Invalid or malformed request body"));

        verifyNoInteractions(categoryService);
    }

    @Test
    @DisplayName("Return 409 when category already exists")
    void shouldRejectDuplicateCategory() throws Exception {

        when(categoryService.createCategory(
                any(CategoryRequest.class)
        )).thenThrow(
                new ResourceConflictException(
                        "Category already exists"
                )
        );

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message")
                        .value("Category already exists"))
                .andExpect(jsonPath("$.path").value(BASE_URL));

        verify(categoryService).createCategory(
                any(CategoryRequest.class)
        );
    }

    // ==========================================
    // GET - ALL CATEGORIES
    // ==========================================

    @Test
    @DisplayName("Return all categories as a JSON array")
    void shouldGetAllCategories() throws Exception {

        CategoryResponse secondCategory =
                new CategoryResponse(
                        2L,
                        "Fashion",
                        "Fashion products",
                        LocalDateTime.of(2026, 12, 17, 10, 0),
                        LocalDateTime.of(2026, 12, 17, 12, 0)
                );

        when(categoryService.getAllCategories())
                .thenReturn(
                        List.of(
                                categoryResponse,
                                secondCategory
                        )
                );

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name")
                        .value("Electronics"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].name")
                        .value("Fashion"));

        verify(categoryService).getAllCategories();
    }

    @Test
    @DisplayName("Return empty JSON array when no categories exist")
    void shouldReturnEmptyCategoryList() throws Exception {

        when(categoryService.getAllCategories())
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty())
                .andExpect(content().json("[]"));

        verify(categoryService).getAllCategories();
    }

    // ==========================================
    // GET - CATEGORY BY ID
    // ==========================================

    @Test
    @DisplayName("Return category details by ID")
    void shouldGetCategoryById() throws Exception {

        when(categoryService.getCategoryById(1L))
                .thenReturn(categoryResponse);

        mockMvc.perform(get(BASE_URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name")
                        .value("Electronics"))
                .andExpect(jsonPath("$.description")
                        .value("Electronic products"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());

        verify(categoryService).getCategoryById(1L);
    }

    @Test
    @DisplayName("Return 404 when category is not found")
    void shouldReturnCategoryNotFound() throws Exception {

        when(categoryService.getCategoryById(999L))
                .thenThrow(
                        new ResourceNotFoundException(
                                "Category not found with ID: 999"
                        )
                );

        mockMvc.perform(get(BASE_URL + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message")
                        .value("Category not found with ID: 999"))
                .andExpect(jsonPath("$.path")
                        .value(BASE_URL + "/999"));

        verify(categoryService).getCategoryById(999L);
    }

    @Test
    @DisplayName("Reject invalid category ID format")
    void shouldRejectInvalidCategoryId() throws Exception {

        mockMvc.perform(get(BASE_URL + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Invalid value for parameter: id"));

        verifyNoInteractions(categoryService);
    }

    // ==========================================
    // PUT - UPDATE CATEGORY
    // ==========================================

    @Test
    @DisplayName("Update category successfully")
    void shouldUpdateCategory() throws Exception {

        CategoryResponse updatedResponse =
                new CategoryResponse(
                        1L,
                        "Mobiles",
                        "Mobile phones",
                        categoryResponse.createdAt(),
                        LocalDateTime.of(2026, 12, 17, 13, 0)
                );

        String updatedBody = """
                {
                    "name": "Mobiles",
                    "description": "Mobile phones"
                }
                """;

        when(categoryService.updateCategory(
                eq(1L),
                any(CategoryRequest.class)
        )).thenReturn(updatedResponse);

        mockMvc.perform(
                        put(BASE_URL + "/1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updatedBody)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Mobiles"))
                .andExpect(jsonPath("$.description")
                        .value("Mobile phones"));

        ArgumentCaptor<CategoryRequest> captor =
                ArgumentCaptor.forClass(CategoryRequest.class);

        verify(categoryService).updateCategory(
                eq(1L),
                captor.capture()
        );

        assertAll(
                () -> assertEquals(
                        "Mobiles",
                        captor.getValue().name()
                ),
                () -> assertEquals(
                        "Mobile phones",
                        captor.getValue().description()
                )
        );
    }

    @Test
    @DisplayName("Reject update with invalid category body")
    void shouldRejectInvalidUpdateBody() throws Exception {

        mockMvc.perform(
                        put(BASE_URL + "/1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name")
                        .value("Category name is required"));

        verifyNoInteractions(categoryService);
    }

    @Test
    @DisplayName("Return 404 when updating nonexistent category")
    void shouldRejectUpdateCategoryNotFound() throws Exception {

        when(categoryService.updateCategory(
                eq(999L),
                any(CategoryRequest.class)
        )).thenThrow(
                new ResourceNotFoundException(
                        "Category not found with ID: 999"
                )
        );

        mockMvc.perform(
                        put(BASE_URL + "/999")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Category not found with ID: 999"));

        verify(categoryService).updateCategory(
                eq(999L),
                any(CategoryRequest.class)
        );
    }

    @Test
    @DisplayName("Return 409 when updated category name already exists")
    void shouldRejectDuplicateCategoryNameOnUpdate()
            throws Exception {

        when(categoryService.updateCategory(
                eq(1L),
                any(CategoryRequest.class)
        )).thenThrow(
                new ResourceConflictException(
                        "Category name already exists"
                )
        );

        mockMvc.perform(
                        put(BASE_URL + "/1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Category name already exists"));

        verify(categoryService).updateCategory(
                eq(1L),
                any(CategoryRequest.class)
        );
    }

    @Test
    @DisplayName("Reject update with invalid category ID")
    void shouldRejectInvalidUpdateCategoryId()
            throws Exception {

        mockMvc.perform(
                        put(BASE_URL + "/abc")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid value for parameter: id"));

        verifyNoInteractions(categoryService);
    }

    // ==========================================
    // DELETE - CATEGORY
    // ==========================================

    @Test
    @DisplayName("Delete category and return HTTP 204")
    void shouldDeleteCategory() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(categoryService).deleteCategory(1L);
    }

    @Test
    @DisplayName("Return 404 when deleting nonexistent category")
    void shouldRejectDeleteCategoryNotFound()
            throws Exception {

        doThrow(
                new ResourceNotFoundException(
                        "Category not found with ID: 999"
                )
        ).when(categoryService).deleteCategory(999L);

        mockMvc.perform(delete(BASE_URL + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Category not found with ID: 999"));

        verify(categoryService).deleteCategory(999L);
    }

    @Test
    @DisplayName("Return 409 when category contains products")
    void shouldRejectDeleteCategoryContainingProducts()
            throws Exception {

        doThrow(
                new ResourceConflictException(
                        "Category contains products"
                )
        ).when(categoryService).deleteCategory(1L);

        mockMvc.perform(delete(BASE_URL + "/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message")
                        .value("Category contains products"))
                .andExpect(jsonPath("$.path")
                        .value(BASE_URL + "/1"));

        verify(categoryService).deleteCategory(1L);
    }

    @Test
    @DisplayName("Reject delete with invalid category ID")
    void shouldRejectInvalidDeleteCategoryId()
            throws Exception {

        mockMvc.perform(delete(BASE_URL + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Invalid value for parameter: id"));

        verifyNoInteractions(categoryService);
    }
}
