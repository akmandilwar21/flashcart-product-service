
package dev.akash.productservice.controllers;

import dev.akash.productservice.dtosRequest.PublicProductFilterRequest;
import dev.akash.productservice.dtosResponse.PublicProductResponse;
import dev.akash.productservice.exceptions.GlobalExceptionHandler;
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

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
@Import({
        ProductSortValidator.class,
        ProductSortNormalizer.class,
        ProductQueryParameterValidator.class,
        GlobalExceptionHandler.class
})
class ProductControllerTest {

    private static final String BASE_URL =
            "/api/v1/products";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    private PublicProductResponse productResponse;

    @BeforeEach
    void setUp() {

        productResponse = new PublicProductResponse(
                101L,
                "Samsung Galaxy S24",
                "Smartphone with 256GB storage",
                "SAMSUNG-S24-256",
                new BigDecimal("59999.00"),
                "https://example.com/s24.jpg",
                1L,
                "Electronics"
        );
    }

    // ==========================================
    // GET ALL PRODUCTS
    // ==========================================

    @Test
    @DisplayName("Return paginated public products")
    void shouldGetAllProducts() throws Exception {

        Page<PublicProductResponse> page =
                new PageImpl<>(
                        List.of(productResponse),
                        PageRequest.of(0, 20),
                        1
                );

        when(productService.getPublicProducts(
                any(PublicProductFilterRequest.class),
                any(Pageable.class)
        )).thenReturn(page);

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(101))
                .andExpect(jsonPath("$.content[0].name")
                        .value("Samsung Galaxy S24"))
                .andExpect(jsonPath("$.pageNumber").value(0))
                .andExpect(jsonPath("$.pageSize").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        verify(productService).getPublicProducts(
                any(PublicProductFilterRequest.class),
                any(Pageable.class)
        );
    }

    @Test
    @DisplayName("Apply default pagination and ID descending sort")
    void shouldApplyDefaultPagination() throws Exception {

        mockEmptyPage();

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(productService).getPublicProducts(
                any(PublicProductFilterRequest.class),
                captor.capture()
        );

        Pageable pageable = captor.getValue();

        assertAll(
                () -> assertEquals(0, pageable.getPageNumber()),
                () -> assertEquals(20, pageable.getPageSize()),
                () -> assertEquals(
                        Sort.by("id").descending(),
                        pageable.getSort()
                )
        );
    }

    @Test
    @DisplayName("Bind custom page number and page size")
    void shouldApplyCustomPagination() throws Exception {

        mockEmptyPage();

        mockMvc.perform(
                        get(BASE_URL)
                                .param("page", "2")
                                .param("size", "10")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageNumber").value(2))
                .andExpect(jsonPath("$.pageSize").value(10));

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(productService).getPublicProducts(
                any(PublicProductFilterRequest.class),
                captor.capture()
        );

        assertAll(
                () -> assertEquals(
                        2,
                        captor.getValue().getPageNumber()
                ),
                () -> assertEquals(
                        10,
                        captor.getValue().getPageSize()
                )
        );
    }

    @Test
    @DisplayName("Bind search query parameter")
    void shouldBindSearchParameter() throws Exception {

        mockEmptyPage();

        mockMvc.perform(
                        get(BASE_URL)
                                .param("search", "Samsung")
                )
                .andExpect(status().isOk());

        ArgumentCaptor<PublicProductFilterRequest> captor =
                ArgumentCaptor.forClass(
                        PublicProductFilterRequest.class
                );

        verify(productService).getPublicProducts(
                captor.capture(),
                any(Pageable.class)
        );

        assertEquals(
                "Samsung",
                captor.getValue().search()
        );
    }

    @Test
    @DisplayName("Bind category and price filter parameters")
    void shouldBindCategoryAndPriceFilters() throws Exception {

        mockEmptyPage();

        mockMvc.perform(
                        get(BASE_URL)
                                .param("categoryId", "1")
                                .param("minPrice", "1000.00")
                                .param("maxPrice", "50000.00")
                )
                .andExpect(status().isOk());

        ArgumentCaptor<PublicProductFilterRequest> captor =
                ArgumentCaptor.forClass(
                        PublicProductFilterRequest.class
                );

        verify(productService).getPublicProducts(
                captor.capture(),
                any(Pageable.class)
        );

        PublicProductFilterRequest filter =
                captor.getValue();

        assertAll(
                () -> assertEquals(1L, filter.categoryId()),
                () -> assertEquals(
                        new BigDecimal("1000.00"),
                        filter.minPrice()
                ),
                () -> assertEquals(
                        new BigDecimal("50000.00"),
                        filter.maxPrice()
                )
        );
    }

    @Test
    @DisplayName("Normalize sorting with ID tie-breaker")
    void shouldNormalizeSorting() throws Exception {

        mockEmptyPage();

        mockMvc.perform(
                        get(BASE_URL)
                                .param("sort", "price,asc")
                )
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(productService).getPublicProducts(
                any(PublicProductFilterRequest.class),
                captor.capture()
        );

        assertEquals(
                List.of(
                        Sort.Order.asc("price"),
                        Sort.Order.asc("id")
                ),
                captor.getValue()
                        .getSort()
                        .stream()
                        .toList()
        );
    }

    @Test
    @DisplayName("Return empty paginated product list")
    void shouldReturnEmptyProductList() throws Exception {

        mockEmptyPage();

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    @DisplayName("Exclude internal fields from public product list")
    void shouldExcludeInternalFields() throws Exception {

        Page<PublicProductResponse> page =
                new PageImpl<>(
                        List.of(productResponse),
                        PageRequest.of(0, 20),
                        1
                );

        when(productService.getPublicProducts(
                any(PublicProductFilterRequest.class),
                any(Pageable.class)
        )).thenReturn(page);

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(101))
                .andExpect(jsonPath("$.content[0].status")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].version")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].createdAt")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].updatedAt")
                        .doesNotHaveJsonPath());
    }

    // ==========================================
    // INVALID QUERY PARAMETERS
    // ==========================================

    @Test
    @DisplayName("Reject invalid sorting field")
    void shouldRejectInvalidSortField() throws Exception {

        mockMvc.perform(
                        get(BASE_URL)
                                .param("sort", "sku,asc")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Invalid sorting field: sku"))
                .andExpect(jsonPath("$.path").value(BASE_URL));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject unsupported query parameter")
    void shouldRejectUnsupportedParameter() throws Exception {

        mockMvc.perform(
                        get(BASE_URL)
                                .param("unknown", "value")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Invalid query parameter: unknown"));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject status filter in public API")
    void shouldRejectStatusParameter() throws Exception {

        mockMvc.perform(
                        get(BASE_URL)
                                .param("status", "ACTIVE")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Invalid query parameter: status"));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject invalid price range")
    void shouldRejectInvalidPriceRange() throws Exception {

        mockMvc.perform(
                        get(BASE_URL)
                                .param("minPrice", "500")
                                .param("maxPrice", "100")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.priceRangeValid")
                        .value(
                                "Minimum price must not exceed maximum price"
                        ));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject negative category ID")
    void shouldRejectNegativeCategoryId() throws Exception {

        mockMvc.perform(
                        get(BASE_URL)
                                .param("categoryId", "-1")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.categoryId")
                        .value("Category ID must be positive"));

        verifyNoInteractions(productService);
    }

    @Test
    @DisplayName("Reject non-numeric category ID")
    void shouldRejectInvalidCategoryIdType() throws Exception {

        mockMvc.perform(
                        get(BASE_URL)
                                .param("categoryId", "abc")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(productService);
    }

    // ==========================================
    // GET PRODUCT BY ID
    // ==========================================

    @Test
    @DisplayName("Return public product by ID")
    void shouldGetProductById() throws Exception {

        when(productService.getPublicProductById(101L))
                .thenReturn(productResponse);

        mockMvc.perform(get(BASE_URL + "/101"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.name")
                        .value("Samsung Galaxy S24"))
                .andExpect(jsonPath("$.sku")
                        .value("SAMSUNG-S24-256"))
                .andExpect(jsonPath("$.price").value(59999.00))
                .andExpect(jsonPath("$.categoryId").value(1))
                .andExpect(jsonPath("$.categoryName")
                        .value("Electronics"))
                .andExpect(jsonPath("$.status")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.version")
                        .doesNotHaveJsonPath());

        verify(productService).getPublicProductById(101L);
    }

    @Test
    @DisplayName("Return 404 when active product is not found")
    void shouldReturnNotFound() throws Exception {

        when(productService.getPublicProductById(999L))
                .thenThrow(
                        new ResourceNotFoundException(
                                "Product not found with id: 999"
                        )
                );

        mockMvc.perform(get(BASE_URL + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message")
                        .value("Product not found with id: 999"))
                .andExpect(jsonPath("$.path")
                        .value(BASE_URL + "/999"));

        verify(productService).getPublicProductById(999L);
    }

    @Test
    @DisplayName("Reject invalid product ID format")
    void shouldRejectInvalidProductId() throws Exception {

        mockMvc.perform(get(BASE_URL + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Invalid value for parameter: id"));

        verifyNoInteractions(productService);
    }

    // ==========================================
    // COMMON TEST HELPER
    // ==========================================

    private void mockEmptyPage() {

        when(productService.getPublicProducts(
                any(PublicProductFilterRequest.class),
                any(Pageable.class)
        )).thenAnswer(invocation -> {

            Pageable pageable = invocation.getArgument(1);

            return Page.<PublicProductResponse>empty(pageable);
        });
    }
}
