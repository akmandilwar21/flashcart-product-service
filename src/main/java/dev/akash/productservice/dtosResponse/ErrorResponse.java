package dev.akash.productservice.dtosResponse;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Map;

@Schema(description = "Standard API error response")
public record ErrorResponse(

        @Schema(
                description = "Timestamp when the error occurred",
                example = "2026-12-17T15:00:00"
        )
        LocalDateTime timestamp,

        @Schema(
                description = "HTTP status code",
                example = "400"
        )
        int status,

        @Schema(
                description = "HTTP error description",
                example = "Bad Request"
        )
        String error,

        @Schema(
                description = "Detailed error message",
                example = "Request validation failed"
        )
        String message,

        @Schema(
                description = "API request path where the error occurred",
                example = "/api/v1/admin/products"
        )
        String path,

        @Schema(
                description = "Field-specific validation error messages, when applicable",
                example = """
                        {
                            "name": "Product name is required",
                            "price": "Price is required"
                        }
                        """
        )
        Map<String, String> fieldErrors

) {
}