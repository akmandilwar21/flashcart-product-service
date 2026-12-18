package dev.akash.productservice.dtosResponse;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Customer-facing product details")
public record PublicProductResponse(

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
                description = "Associated category identifier",
                example = "1"
        )
        Long categoryId,

        @Schema(
                description = "Associated category name",
                example = "Electronics"
        )
        String categoryName

) {
}