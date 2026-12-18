package dev.akash.productservice.dtosRequest;

import dev.akash.productservice.enums.ProductStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

@Schema(description = "Filters for administrative product search")
public record ProductFilterRequest(

        @Schema(
                description = "Search products by name",
                example = "Samsung"
        )
        @Size(max = 255)
        String search,

        @Schema(
                description = "Filter products by category identifier",
                example = "1"
        )
        @Positive(message = "Category ID must be positive")
        Long categoryId,

        @Schema(
                description = "Minimum product price",
                example = "1000.00"
        )
        @DecimalMin(value = "0.00")
        @Digits(integer = 10, fraction = 2)
        BigDecimal minPrice,

        @Schema(
                description = "Maximum product price",
                example = "50000.00"
        )
        @DecimalMin(value = "0.00")
        @Digits(integer = 10, fraction = 2)
        BigDecimal maxPrice,

        @Schema(
                description = "Filter products by lifecycle status. "
                        + "If omitted, products of all statuses are returned.",
                example = "ACTIVE"
        )
        ProductStatus status

) {

        @Schema(hidden = true)
        @AssertTrue(
                message = "Minimum price must not exceed maximum price"
        )
        public boolean isPriceRangeValid() {

                if (minPrice == null || maxPrice == null) {
                        return true;
                }

                return minPrice.compareTo(maxPrice) <= 0;
        }
}