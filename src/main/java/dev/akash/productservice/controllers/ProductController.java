package dev.akash.productservice.controllers;

import dev.akash.productservice.dtosRequest.ProductRequest;
import dev.akash.productservice.dtosResponse.PageResponse;
import dev.akash.productservice.dtosResponse.ProductResponse;
import dev.akash.productservice.services.ProductService;
import dev.akash.productservice.validators.ProductSortNormalizer;
import dev.akash.productservice.validators.ProductSortValidator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final ProductSortValidator productSortValidator;
    private final ProductSortNormalizer productSortNormalizer;

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody ProductRequest request
    ) {
        ProductResponse response =
                productService.createProduct(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<PageResponse<ProductResponse>> getAllProducts(
            @PageableDefault(
                    size = 20,
                    sort = "id",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        productSortValidator.validate(pageable);
        Pageable normalizedPageable =
                productSortNormalizer.normalize(pageable);
        Page<ProductResponse> productPage =
                productService.getAllProducts(normalizedPageable);
        PageResponse<ProductResponse> response =
                PageResponse.from(productPage);

        return ResponseEntity.ok(
               response
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(
            @PathVariable("id") Long id
    ) {
        return ResponseEntity.ok(
                productService.getProductById(id)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable("id") Long id,
            @RequestParam("version") Long version,
            @Valid @RequestBody ProductRequest request
    ) {
        return ResponseEntity.ok(
                productService.updateProduct(
                        id,
                        request,
                        version
                )
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable("id") Long id
    ) {
        productService.deleteProduct(id);

        return ResponseEntity.noContent().build();
    }
}