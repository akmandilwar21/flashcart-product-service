package dev.akash.productservice.dtosRequest;

import dev.akash.productservice.enums.ProductStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

@Schema(description = "Request payload for creating or updating a product")
public record ProductRequest(

        @Schema(
                description = "Product name",
                example = "Samsung Galaxy S24"
        )
        @NotBlank(message = "Product name is required")
        @Size(max = 255)
        String name,

        @Schema(
                description = "Detailed product description",
                example = "Smartphone with 256GB storage"
        )
        @Size(max = 5000)
        String description,

        @Schema(
                description = "Unique stock keeping unit",
                example = "SAMSUNG-S24-256"
        )
        @NotBlank(message = "SKU is required")
        @Size(max = 100)
        String sku,

        @Schema(
                description = "Product selling price",
                example = "59999.00"
        )
        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.00")
        @Digits(integer = 10, fraction = 2)
        BigDecimal price,

        @Schema(
                description = "Product image URL",
                example = "https://example.com/products/s24.jpg"
        )
        @Size(max = 2048)
        String imageUrl,

        @Schema(
                description = "Product lifecycle status",
                example = "ACTIVE"
        )
        @NotNull(message = "Product status is required")
        ProductStatus status,

        @Schema(
                description = "Identifier of an existing product category",
                example = "1"
        )
        @NotNull(message = "Category ID is required")
        @Positive(message = "Category ID must be positive")
        Long categoryId

) {
}