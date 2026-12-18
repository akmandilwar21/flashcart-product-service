package dev.akash.productservice.dtosResponse;

import dev.akash.productservice.enums.ProductStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(
        description = "Detailed product response for administration"
)
public record ProductResponse(

        @Schema(
                description = "Unique product identifier",
                example = "101"
        )
        Long id,

        @Schema(
                description = "Product name",
                example = "Samsung Galaxy S24"
        )
        String name,

        @Schema(
                description = "Detailed product description",
                example = "Smartphone with 256GB storage"
        )
        String description,

        @Schema(
                description = "Unique stock keeping unit",
                example = "SAMSUNG-S24-256"
        )
        String sku,

        @Schema(
                description = "Product selling price",
                example = "59999.00"
        )
        BigDecimal price,

        @Schema(
                description = "Product image URL",
                example = "https://example.com/products/s24.jpg"
        )
        String imageUrl,

        @Schema(
                description = "Current product lifecycle status",
                example = "ACTIVE"
        )
        ProductStatus status,

        @Schema(
                description = "Associated category identifier",
                example = "1"
        )
        Long categoryId,

        @Schema(
                description = "Associated category name",
                example = "Electronics"
        )
        String categoryName,

        @Schema(
                description = "Product creation timestamp",
                example = "2026-12-17T10:00:00"
        )
        LocalDateTime createdAt,

        @Schema(
                description = "Last product modification timestamp",
                example = "2026-12-17T12:00:00"
        )
        LocalDateTime updatedAt,

        @Schema(
                description = "Current product version used for optimistic locking",
                example = "0"
        )
        Long version

) {
}