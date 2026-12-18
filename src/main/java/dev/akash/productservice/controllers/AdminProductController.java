package dev.akash.productservice.controllers;

import dev.akash.productservice.dtosRequest.ProductFilterRequest;
import dev.akash.productservice.dtosRequest.ProductRequest;
import dev.akash.productservice.dtosResponse.ErrorResponse;
import dev.akash.productservice.dtosResponse.PageResponse;
import dev.akash.productservice.dtosResponse.ProductResponse;
import dev.akash.productservice.services.ProductService;
import dev.akash.productservice.validators.ProductQueryParameterValidator;
import dev.akash.productservice.validators.ProductSortNormalizer;
import dev.akash.productservice.validators.ProductSortValidator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(
        name = "Admin Product Management",
        description = "APIs for managing products and their lifecycle."
)
@RestController
@RequestMapping("/api/v1/admin/products")
@RequiredArgsConstructor
public class AdminProductController {

    private final ProductService productService;
    private final ProductSortValidator productSortValidator;
    private final ProductSortNormalizer productSortNormalizer;
    private final ProductQueryParameterValidator productQueryParameterValidator;

    @Operation(
            summary = "Create a product",
            description = "Creates a new product with a unique SKU."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Product created successfully"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid product request",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Category not found",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Product SKU already exists",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody ProductRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(productService.createProduct(request));
    }

    @Operation(
            summary = "Get all products",
            description = """
        Retrieves a paginated list of products.
        Supports searching, filtering, sorting and status filtering.
        Includes ACTIVE, INACTIVE and DRAFT products.
        """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Products retrieved successfully"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid filter or query parameters",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping
    public ResponseEntity<PageResponse<ProductResponse>> getAllProducts(

          @ParameterObject  @Valid @ModelAttribute ProductFilterRequest filter,

            @ParameterObject
            @PageableDefault(
                    size = 20,
                    sort = "id",
                    direction = Sort.Direction.DESC
            ) Pageable pageable,

            HttpServletRequest request
    ) {

        productQueryParameterValidator.validateAdmin(
                request.getParameterMap().keySet()
        );

        productSortValidator.validate(pageable);

        Pageable normalizedPageable =
                productSortNormalizer.normalize(pageable);

        Page<ProductResponse> productPage =
                productService.getAdminProducts(
                        filter,
                        normalizedPageable
                );

        return ResponseEntity.ok(
                PageResponse.from(productPage)
        );
    }

    @Operation(
            summary = "Get product by ID",
            description = "Retrieves a product regardless of its status."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Product retrieved successfully"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid product ID format",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Product not found",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(
            @PathVariable("id") Long id
    ) {
        return ResponseEntity.ok(
                productService.getAdminProductById(id)
        );
    }

    @Operation(
            summary = "Update a product",
            description = """
        Updates an existing product.
        Requires the current product version for optimistic locking.
        """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Product updated successfully"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request or parameters",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Product or category not found",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Product version conflict or data integrity conflict",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @Parameter(
                    description = "Current product version for optimistic locking",
                    example = "0",
                    required = true
            )
            @PathVariable("id") Long id,
            @RequestParam("version") Long version,
            @Valid @RequestBody ProductRequest request
    ) {
        return ResponseEntity.ok(
                productService.updateProduct(id, request, version)
        );
    }

    @Operation(
            summary = "Deactivate a product",
            description = """
        Performs a soft delete by changing the product status
        to INACTIVE. The product is not physically deleted
        from the database.
        Requires the current product version.
        """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Product deactivated successfully",
                    content = @Content
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid or missing request parameters",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Product not found",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Product version conflict",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable("id") Long id,
            @RequestParam("version") Long version
    ) {
        productService.deleteProduct(id,version);

        return ResponseEntity.noContent().build();
    }
}