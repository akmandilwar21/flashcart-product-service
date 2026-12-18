package dev.akash.productservice.dtosResponse;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Detailed product category response")
public record CategoryResponse(

        @Schema(
                description = "Unique category identifier",
                example = "1"
        )
        Long id,

        @Schema(
                description = "Product category name",
                example = "Electronics"
        )
        String name,

        @Schema(
                description = "Detailed description of the product category",
                example = "Smartphones, laptops and electronic accessories"
        )
        String description,

        @Schema(
                description = "Category creation timestamp",
                example = "2026-12-17T10:00:00"
        )
        LocalDateTime createdAt,

        @Schema(
                description = "Last category modification timestamp",
                example = "2026-12-17T12:00:00"
        )
        LocalDateTime updatedAt

) {
}