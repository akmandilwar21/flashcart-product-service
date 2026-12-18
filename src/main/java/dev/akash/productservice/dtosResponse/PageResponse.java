package dev.akash.productservice.dtosResponse;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;

@Schema(description = "Generic paginated API response")
public record PageResponse<T>(

        @Schema(
                description = "List of records available on the current page"
        )
        List<T> content,

        @Schema(
                description = "Current page number using zero-based indexing",
                example = "0"
        )
        int pageNumber,

        @Schema(
                description = "Maximum number of records per page",
                example = "20"
        )
        int pageSize,

        @Schema(
                description = "Total number of records matching the query",
                example = "100"
        )
        long totalElements,

        @Schema(
                description = "Total number of available pages",
                example = "5"
        )
        int totalPages,

        @Schema(
                description = "Indicates whether the current page is the first page",
                example = "true"
        )
        boolean first,

        @Schema(
                description = "Indicates whether the current page is the last page",
                example = "false"
        )
        boolean last,

        @Schema(
                description = "Indicates whether a next page is available",
                example = "true"
        )
        boolean hasNext,

        @Schema(
                description = "Indicates whether a previous page is available",
                example = "false"
        )
        boolean hasPrevious

) {

    public static <T> PageResponse<T> from(Page<T> page) {

        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast(),
                page.hasNext(),
                page.hasPrevious()
        );
    }
}