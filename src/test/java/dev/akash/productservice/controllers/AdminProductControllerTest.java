
package dev.akash.productservice.controllers;

import dev.akash.productservice.dtosRequest.ProductFilterRequest;
import dev.akash.productservice.dtosRequest.ProductRequest;
import dev.akash.productservice.dtosResponse.ProductResponse;
import dev.akash.productservice.enums.ProductStatus;
import dev.akash.productservice.exceptions.GlobalExceptionHandler;
import dev.akash.productservice.exceptions.ResourceConflictException;
import dev.akash.productservice.exceptions.ResourceNotFoundException;
import dev.akash.productservice.services.ProductService;
import dev.akash.productservice.validators.ProductQueryParameterValidator;
import dev.akash.productservice.validators.ProductSortNormalizer;
import dev.akash.productservice.validators.ProductSortValidator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminProductController.class)
@Import({
        ProductSortValidator.class,
        ProductSortNormalizer.class,
        ProductQueryParameterValidator.class,
        GlobalExceptionHandler.class
})
class AdminProductControllerTest {

    private static final String BASE_URL =
            "/api/v1/admin/products";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    private ProductResponse productResponse;

    private String validRequestBody;

    @BeforeEach
    void setUp() {

        productResponse = new ProductResponse(
                101L,
                "Samsung Galaxy S24",
                "Smartphone with 256GB storage",
                "SAMSUNG-S24-256",
                new BigDecimal("59999.00"),
                "https://example.com/s24.jpg",
                ProductStatus.ACTIVE,
                1L,
                "Electronics",
                LocalDateTime.of(2026, 12, 17, 10, 0),
                LocalDateTime.of(2026, 12, 17, 12, 0),
                2L
        );

        validRequestBody = """
                {
                    "name": "Samsung Galaxy S24",
                    "description": "Smartphone with 256GB storage",
                    "sku": "SAMSUNG-S24-256",
                    "price": 59999.00,
                    "imageUrl": "https://example.com/s24.jpg",
                    "status": "ACTIVE",
                    "categoryId": 1
                }
                """;
    }

    // ==========================================
    // POST - CREATE PRODUCT
    // ==========================================

    @Test
    @DisplayName("Create product and return HTTP 201")
    void shouldCreateProduct() throws Exception {

        when(productService.createProduct(
                any(ProductRequest.class)
        )).thenReturn(productResponse);

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody)
                )
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.name")
                        .value("Samsung Galaxy S24"))
                .andExpect(jsonPath("$.sku")
                        .value("SAMSUNG-S24-256"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.categoryId").value(1));

        ArgumentCaptor<ProductRequest> captor =
                ArgumentCaptor.forClass(ProductRequest.class);

        verify(productService).createProduct(captor.capture());

        ProductRequest request = captor.getValue();

        assertAll(
                () -> assertEquals(
                        "Samsung Galaxy S24",
                        request.name()
                ),
                () -> assertEquals(
                        "Smartphone with 256GB storage",
                        request.description()
                ),
                () -> assertEquals(
                        "SAMSUNG-S24-256",
                        request.sku()
                ),
                () -> assertEquals(
                        0,
                        new BigDecimal("59999.00")
                                .compareTo(request.price())
                ),
                () -> assertEquals(
                        "https://example.com/s24.jpg",
                        request.imageUrl()
                ),
                () -> assertEquals(
                        ProductStatus.ACTIVE,
                        request.status()
                ),
                () -> assertEquals(1L, request.categoryId())
        );
    }

    @Test
    @DisplayName("Reject blank product name")
    void shouldRejectBlankName() throws Exception {

        String invalidBody = validRequestBody.replace(
                "\"Samsung Galaxy S24\"",
                "\"\""
        );

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.name")
                        .value("Product name is required"));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject negative product price")
    void shouldRejectNegativePrice() throws Exception {

        String invalidBody = validRequestBody.replace(
                "59999.00",
                "-500.00"
        );

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price").exists());

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject missing required product fields")
    void shouldRejectMissingRequiredFields() throws Exception {

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.sku").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists())
                .andExpect(jsonPath("$.fieldErrors.status").exists())
                .andExpect(jsonPath("$.fieldErrors.categoryId").exists());

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject invalid product status enum")
    void shouldRejectInvalidStatus() throws Exception {

        String invalidBody = validRequestBody.replace(
                "\"ACTIVE\"",
                "\"UNKNOWN\""
        );

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid or malformed request body"));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject malformed JSON")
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

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Return 409 when product SKU already exists")
    void shouldRejectDuplicateSku() throws Exception {

        when(productService.createProduct(
                any(ProductRequest.class)
        )).thenThrow(
                new ResourceConflictException(
                        "Product SKU already exists"
                )
        );

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Product SKU already exists"));

        verify(productService).createProduct(
                any(ProductRequest.class)
        );
    }

    @Test
    @DisplayName("Return 404 when category does not exist")
    void shouldReturnCategoryNotFound() throws Exception {

        when(productService.createProduct(
                any(ProductRequest.class)
        )).thenThrow(
                new ResourceNotFoundException(
                        "Category not found with ID: 1"
                )
        );

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Category not found with ID: 1"));

        verify(productService).createProduct(
                any(ProductRequest.class)
        );
    }

    @Test
    @DisplayName("Return 409 for database constraint violation")
    void shouldHandleDatabaseConstraintViolation() throws Exception {

        when(productService.createProduct(
                any(ProductRequest.class)
        )).thenThrow(
                new DataIntegrityViolationException(
                        "Duplicate database key"
                )
        );

        mockMvc.perform(
                        post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Request conflicts with a database constraint"
                        ));

        verify(productService).createProduct(
                any(ProductRequest.class)
        );
    }

    // ==========================================
    // GET - ALL PRODUCTS
    // ==========================================

    @Test
    @DisplayName("Return paginated admin products with internal fields")
    void shouldGetAllProducts() throws Exception {

        Page<ProductResponse> page = new PageImpl<>(
                List.of(productResponse),
                PageRequest.of(0, 20),
                1
        );

        when(productService.getAdminProducts(
                any(ProductFilterRequest.class),
                any(Pageable.class)
        )).thenReturn(page);

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(101))
                .andExpect(jsonPath("$.content[0].status")
                        .value("ACTIVE"))
                .andExpect(jsonPath("$.content[0].version").value(2))
                .andExpect(jsonPath("$.content[0].createdAt").exists())
                .andExpect(jsonPath("$.content[0].updatedAt").exists())
                .andExpect(jsonPath("$.pageNumber").value(0))
                .andExpect(jsonPath("$.pageSize").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));

        verify(productService).getAdminProducts(
                any(ProductFilterRequest.class),
                any(Pageable.class)
        );
    }

    @Test
    @DisplayName("Bind admin status filter")
    void shouldBindStatusFilter() throws Exception {

        mockEmptyPage();

        mockMvc.perform(
                        get(BASE_URL)
                                .param("status", "INACTIVE")
                )
                .andExpect(status().isOk());

        ArgumentCaptor<ProductFilterRequest> captor =
                ArgumentCaptor.forClass(ProductFilterRequest.class);

        verify(productService).getAdminProducts(
                captor.capture(),
                any(Pageable.class)
        );

        assertEquals(
                ProductStatus.INACTIVE,
                captor.getValue().status()
        );
    }

    @Test
    @DisplayName("Bind search, category and price filters")
    void shouldBindAdminFilters() throws Exception {

        mockEmptyPage();

        mockMvc.perform(
                        get(BASE_URL)
                                .param("search", "Samsung")
                                .param("categoryId", "1")
                                .param("minPrice", "1000.00")
                                .param("maxPrice", "60000.00")
                                .param("status", "ACTIVE")
                )
                .andExpect(status().isOk());

        ArgumentCaptor<ProductFilterRequest> captor =
                ArgumentCaptor.forClass(ProductFilterRequest.class);

        verify(productService).getAdminProducts(
                captor.capture(),
                any(Pageable.class)
        );

        ProductFilterRequest filter = captor.getValue();

        assertAll(
                () -> assertEquals("Samsung", filter.search()),
                () -> assertEquals(1L, filter.categoryId()),
                () -> assertEquals(
                        new BigDecimal("1000.00"),
                        filter.minPrice()
                ),
                () -> assertEquals(
                        new BigDecimal("60000.00"),
                        filter.maxPrice()
                ),
                () -> assertEquals(
                        ProductStatus.ACTIVE,
                        filter.status()
                )
        );
    }

    @Test
    @DisplayName("Bind custom pagination and normalize sorting")
    void shouldApplyPaginationAndSorting() throws Exception {

        mockEmptyPage();

        mockMvc.perform(
                        get(BASE_URL)
                                .param("page", "2")
                                .param("size", "10")
                                .param("sort", "price,desc")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageNumber").value(2))
                .andExpect(jsonPath("$.pageSize").value(10));

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(productService).getAdminProducts(
                any(ProductFilterRequest.class),
                captor.capture()
        );

        Pageable pageable = captor.getValue();

        assertAll(
                () -> assertEquals(2, pageable.getPageNumber()),
                () -> assertEquals(10, pageable.getPageSize()),
                () -> assertEquals(
                        List.of(
                                Sort.Order.desc("price"),
                                Sort.Order.asc("id")
                        ),
                        pageable.getSort().stream().toList()
                )
        );
    }

    @Test
    @DisplayName("Return empty admin product list")
    void shouldReturnEmptyProductList() throws Exception {

        mockEmptyPage();

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    @DisplayName("Reject unsupported admin query parameter")
    void shouldRejectInvalidQueryParameter() throws Exception {

        mockMvc.perform(
                        get(BASE_URL)
                                .param("unknown", "value")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid query parameter: unknown"));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject unsupported admin sorting field")
    void shouldRejectInvalidSortField() throws Exception {

        mockMvc.perform(
                        get(BASE_URL)
                                .param("sort", "sku,asc")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid sorting field: sku"));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject invalid admin price range")
    void shouldRejectInvalidPriceRange() throws Exception {

        mockMvc.perform(
                        get(BASE_URL)
                                .param("minPrice", "500")
                                .param("maxPrice", "100")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.priceRangeValid")
                        .value(
                                "Minimum price must not exceed maximum price"
                        ));

        verifyNoInteractions(productService);
    }

    // ==========================================
    // GET - PRODUCT BY ID
    // ==========================================

    @Test
    @DisplayName("Return admin product details")
    void shouldGetProductById() throws Exception {

        when(productService.getAdminProductById(101L))
                .thenReturn(productResponse);

        mockMvc.perform(get(BASE_URL + "/101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.name")
                        .value("Samsung Galaxy S24"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());

        verify(productService).getAdminProductById(101L);
    }

    @Test
    @DisplayName("Return 404 when admin product is not found")
    void shouldReturnProductNotFound() throws Exception {

        when(productService.getAdminProductById(999L))
                .thenThrow(
                        new ResourceNotFoundException(
                                "Product not found with ID: 999"
                        )
                );

        mockMvc.perform(get(BASE_URL + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Product not found with ID: 999"))
                .andExpect(jsonPath("$.path")
                        .value(BASE_URL + "/999"));

        verify(productService).getAdminProductById(999L);
    }

    @Test
    @DisplayName("Reject non-numeric product ID")
    void shouldRejectInvalidProductId() throws Exception {

        mockMvc.perform(get(BASE_URL + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid value for parameter: id"));

        verifyNoInteractions(productService);
    }

    // ==========================================
    // PUT - UPDATE PRODUCT
    // ==========================================

    @Test
    @DisplayName("Update product with valid version")
    void shouldUpdateProduct() throws Exception {

        ProductResponse updatedResponse = new ProductResponse(
                101L,
                "Samsung Galaxy S24 Updated",
                productResponse.description(),
                productResponse.sku(),
                productResponse.price(),
                productResponse.imageUrl(),
                ProductStatus.ACTIVE,
                1L,
                "Electronics",
                productResponse.createdAt(),
                LocalDateTime.of(2026, 12, 17, 13, 0),
                3L
        );

        String updatedBody = validRequestBody.replace(
                "\"Samsung Galaxy S24\"",
                "\"Samsung Galaxy S24 Updated\""
        );

        when(productService.updateProduct(
                eq(101L),
                any(ProductRequest.class),
                eq(2L)
        )).thenReturn(updatedResponse);

        mockMvc.perform(
                        put(BASE_URL + "/101")
                                .param("version", "2")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(updatedBody)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.name")
                        .value("Samsung Galaxy S24 Updated"))
                .andExpect(jsonPath("$.version").value(3));

        ArgumentCaptor<ProductRequest> captor =
                ArgumentCaptor.forClass(ProductRequest.class);

        verify(productService).updateProduct(
                eq(101L),
                captor.capture(),
                eq(2L)
        );

        assertEquals(
                "Samsung Galaxy S24 Updated",
                captor.getValue().name()
        );
    }

    @Test
    @DisplayName("Reject update without version parameter")
    void shouldRejectMissingUpdateVersion() throws Exception {

        mockMvc.perform(
                        put(BASE_URL + "/101")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Missing required parameter: version"));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject update with invalid version type")
    void shouldRejectInvalidUpdateVersion() throws Exception {

        mockMvc.perform(
                        put(BASE_URL + "/101")
                                .param("version", "abc")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid value for parameter: version"));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Return 409 for stale product version")
    void shouldRejectStaleUpdateVersion() throws Exception {

        when(productService.updateProduct(
                eq(101L),
                any(ProductRequest.class),
                eq(1L)
        )).thenThrow(
                new OptimisticLockingFailureException(
                        "Version mismatch"
                )
        );

        mockMvc.perform(
                        put(BASE_URL + "/101")
                                .param("version", "1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequestBody)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Product has been modified. Fetch the latest product."
                        ));

        verify(productService).updateProduct(
                eq(101L),
                any(ProductRequest.class),
                eq(1L)
        );
    }

    @Test
    @DisplayName("Reject update with invalid request body")
    void shouldRejectInvalidUpdateBody() throws Exception {

        mockMvc.perform(
                        put(BASE_URL + "/101")
                                .param("version", "2")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists());

        verifyNoInteractions(productService);
    }

    // ==========================================
    // DELETE - SOFT DELETE PRODUCT
    // ==========================================

    @Test
    @DisplayName("Deactivate product and return HTTP 204")
    void shouldDeleteProduct() throws Exception {

        mockMvc.perform(
                        delete(BASE_URL + "/101")
                                .param("version", "2")
                )
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(productService).deleteProduct(101L, 2L);
    }

    @Test
    @DisplayName("Reject delete without version")
    void shouldRejectMissingDeleteVersion() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Missing required parameter: version"));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject delete with invalid version type")
    void shouldRejectInvalidDeleteVersion() throws Exception {

        mockMvc.perform(
                        delete(BASE_URL + "/101")
                                .param("version", "abc")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Invalid value for parameter: version"));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Return 404 when deleting nonexistent product")
    void shouldRejectDeleteProductNotFound() throws Exception {

        doThrow(
                new ResourceNotFoundException(
                        "Product not found with ID: 999"
                )
        ).when(productService).deleteProduct(999L, 2L);

        mockMvc.perform(
                        delete(BASE_URL + "/999")
                                .param("version", "2")
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Product not found with ID: 999"));

        verify(productService).deleteProduct(999L, 2L);
    }

    @Test
    @DisplayName("Return 409 when deleting with stale version")
    void shouldRejectStaleDeleteVersion() throws Exception {

        doThrow(
                new OptimisticLockingFailureException(
                        "Version mismatch"
                )
        ).when(productService).deleteProduct(101L, 1L);

        mockMvc.perform(
                        delete(BASE_URL + "/101")
                                .param("version", "1")
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Product has been modified. Fetch the latest product."
                        ));

        verify(productService).deleteProduct(101L, 1L);
    }

    // ==========================================
    // COMMON TEST HELPER
    // ==========================================

    private void mockEmptyPage() {

        when(productService.getAdminProducts(
                any(ProductFilterRequest.class),
                any(Pageable.class)
        )).thenAnswer(invocation -> {

            Pageable pageable = invocation.getArgument(1);

            return Page.<ProductResponse>empty(pageable);
        });
    }
}
