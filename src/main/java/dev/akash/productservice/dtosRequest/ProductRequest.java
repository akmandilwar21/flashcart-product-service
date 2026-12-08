package dev.akash.productservice.dtosRequest;

import dev.akash.productservice.enums.ProductStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProductRequest(

        @NotBlank(message = "Product name is required")
        @Size(max = 255)
        String name,

        @Size(max = 5000)
        String description,

        @NotBlank(message = "SKU is required")
        @Size(max = 100)
        String sku,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.00")
        @Digits(integer = 10, fraction = 2)
        BigDecimal price,

        @Size(max = 2048)
        String imageUrl,

        @NotNull(message = "Product status is required")
        ProductStatus status,

        @NotNull(message = "Category ID is required")
        @Positive(message = "Category ID must be positive")
        Long categoryId

) {
}