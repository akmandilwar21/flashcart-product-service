package dev.akash.productservice.dtosRequest;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(
        description = "Request payload for creating or updating a product category"
)
public record CategoryRequest(

        @Schema(
                description = "Unique category name",
                example = "Electronics"
        )
        @NotBlank(message = "Category name is required")
        @Size(max = 100)
        String name,

        @Schema(
                description = "Detailed description of the product category",
                example = "Smartphones, laptops and electronic accessories"
        )
        @Size(max = 5000)
        String description

) {
}