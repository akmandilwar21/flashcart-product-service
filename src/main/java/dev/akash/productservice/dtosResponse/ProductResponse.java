package dev.akash.productservice.dtosResponse;

import dev.akash.productservice.enums.ProductStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponse(

        Long id,
        String name,
        String description,
        String sku,
        BigDecimal price,
        String imageUrl,
        ProductStatus status,
        Long categoryId,
        String categoryName,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Long version

) {
}