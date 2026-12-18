
package dev.akash.productservice.dtosResponse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PageResponseTest {

    @Test
    @DisplayName("Map first page and all pagination metadata")
    void shouldMapFirstPage() {

        Page<String> page = new PageImpl<>(
                List.of("Product A", "Product B"),
                PageRequest.of(0, 2),
                5
        );

        PageResponse<String> response =
                PageResponse.from(page);

        assertAll(
                () -> assertEquals(
                        List.of("Product A", "Product B"),
                        response.content()
                ),
                () -> assertEquals(0, response.pageNumber()),
                () -> assertEquals(2, response.pageSize()),
                () -> assertEquals(5L, response.totalElements()),
                () -> assertEquals(3, response.totalPages()),
                () -> assertTrue(response.first()),
                () -> assertFalse(response.last()),
                () -> assertTrue(response.hasNext()),
                () -> assertFalse(response.hasPrevious())
        );
    }

    @Test
    @DisplayName("Map middle page navigation flags")
    void shouldMapMiddlePage() {

        Page<String> page = new PageImpl<>(
                List.of("Product C", "Product D"),
                PageRequest.of(1, 2),
                5
        );

        PageResponse<String> response =
                PageResponse.from(page);

        assertAll(
                () -> assertEquals(1, response.pageNumber()),
                () -> assertEquals(5L, response.totalElements()),
                () -> assertEquals(3, response.totalPages()),
                () -> assertFalse(response.first()),
                () -> assertFalse(response.last()),
                () -> assertTrue(response.hasNext()),
                () -> assertTrue(response.hasPrevious())
        );
    }

    @Test
    @DisplayName("Map last page with partial content")
    void shouldMapLastPage() {

        Page<String> page = new PageImpl<>(
                List.of("Product E"),
                PageRequest.of(2, 2),
                5
        );

        PageResponse<String> response =
                PageResponse.from(page);

        assertAll(
                () -> assertEquals(1, response.content().size()),
                () -> assertEquals(2, response.pageNumber()),
                () -> assertEquals(2, response.pageSize()),
                () -> assertEquals(5L, response.totalElements()),
                () -> assertEquals(3, response.totalPages()),
                () -> assertFalse(response.first()),
                () -> assertTrue(response.last()),
                () -> assertFalse(response.hasNext()),
                () -> assertTrue(response.hasPrevious())
        );
    }

    @Test
    @DisplayName("Map empty page")
    void shouldMapEmptyPage() {

        Page<String> page =
                Page.empty(PageRequest.of(0, 20));

        PageResponse<String> response =
                PageResponse.from(page);

        assertAll(
                () -> assertTrue(response.content().isEmpty()),
                () -> assertEquals(0, response.pageNumber()),
                () -> assertEquals(20, response.pageSize()),
                () -> assertEquals(0L, response.totalElements()),
                () -> assertEquals(0, response.totalPages()),
                () -> assertTrue(response.first()),
                () -> assertTrue(response.last()),
                () -> assertFalse(response.hasNext()),
                () -> assertFalse(response.hasPrevious())
        );
    }

    @Test
    @DisplayName("Support different generic content types")
    void shouldSupportGenericContent() {

        Page<Integer> page = new PageImpl<>(
                List.of(101, 102, 103),
                PageRequest.of(0, 10),
                3
        );

        PageResponse<Integer> response =
                PageResponse.from(page);

        assertAll(
                () -> assertEquals(
                        List.of(101, 102, 103),
                        response.content()
                ),
                () -> assertEquals(3L, response.totalElements()),
                () -> assertEquals(1, response.totalPages()),
                () -> assertTrue(response.first()),
                () -> assertTrue(response.last()),
                () -> assertFalse(response.hasNext()),
                () -> assertFalse(response.hasPrevious())
        );
    }
}
