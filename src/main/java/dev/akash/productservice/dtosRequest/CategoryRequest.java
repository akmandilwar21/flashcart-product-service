package dev.akash.productservice.dtosRequest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(

        @NotBlank(message = "Category name is required")
        @Size(max = 100)
        String name,

        @Size(max = 5000)
        String description

) {
}