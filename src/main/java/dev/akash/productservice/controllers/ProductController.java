package dev.akash.productservice.controllers;

import dev.akash.productservice.dtosRequest.PublicProductFilterRequest;
import dev.akash.productservice.dtosResponse.ErrorResponse;
import dev.akash.productservice.dtosResponse.PageResponse;
import dev.akash.productservice.dtosResponse.PublicProductResponse;
import dev.akash.productservice.services.ProductService;
import dev.akash.productservice.validators.ProductQueryParameterValidator;
import dev.akash.productservice.validators.ProductSortValidator;
import dev.akash.productservice.validators.ProductSortNormalizer;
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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(
        name = "Public Product Catalog",
        description = "Customer-facing APIs for browsing active products."
)
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final ProductSortValidator productSortValidator;
    private final ProductSortNormalizer productSortNormalizer;
    private final ProductQueryParameterValidator productQueryParameterValidator;

    @Operation(
            summary = "Get all active products",
            description = """
        Retrieves a paginated list of active products.
        Supports searching, filtering and sorting.
        Only ACTIVE products are returned.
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
    public ResponseEntity<PageResponse<PublicProductResponse>> getAllProducts(

            @ParameterObject @Valid @ModelAttribute PublicProductFilterRequest filter,

            @ParameterObject
            @PageableDefault(
                    size = 20,
                    sort = "id",
                    direction = Sort.Direction.DESC
            ) Pageable pageable,

            HttpServletRequest request
    ) {

        productQueryParameterValidator.validatePublic(
                request.getParameterMap().keySet()
        );

        productSortValidator.validate(pageable);

        Pageable normalizedPageable =
                productSortNormalizer.normalize(pageable);

        Page<PublicProductResponse> productPage =
                productService.getPublicProducts(
                        filter,
                        normalizedPageable
                );

        return ResponseEntity.ok(
                PageResponse.from(productPage)
        );
    }

    @Operation(
            summary = "Get active product by ID",
            description = """
        Retrieves an active product using its unique ID.
        Inactive and draft products are not accessible.
        """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Product retrieved successfully"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Active product not found",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid product ID format",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping("/{id}")
    public ResponseEntity<PublicProductResponse> getProductById(
            @Parameter(
                    description = "Unique product identifier",
                    example = "10",
                    required = true
            )
            @PathVariable("id") Long id
    ) {

        return ResponseEntity.ok(
                productService.getPublicProductById(id)
        );
    }
}