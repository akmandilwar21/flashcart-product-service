
package dev.akash.productservice.validators;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProductSortNormalizerTest {

    private ProductSortNormalizer normalizer;

    @BeforeEach
    void setUp() {
        normalizer = new ProductSortNormalizer();
    }

    @Test
    @DisplayName("Append ID ascending when ID sorting is absent")
    void shouldAppendIdSort() {

        Pageable pageable = PageRequest.of(
                0,
                20,
                Sort.by("price").ascending()
        );

        Pageable result = normalizer.normalize(pageable);

        assertEquals(
                List.of(
                        Sort.Order.asc("price"),
                        Sort.Order.asc("id")
                ),
                result.getSort().stream().toList()
        );
    }

    @Test
    @DisplayName("Preserve existing ID descending sort")
    void shouldPreserveExistingIdSort() {

        Pageable pageable = PageRequest.of(
                0,
                20,
                Sort.by("id").descending()
        );

        Pageable result = normalizer.normalize(pageable);

        assertEquals(
                List.of(Sort.Order.desc("id")),
                result.getSort().stream().toList()
        );
    }

    @Test
    @DisplayName("Append ID after multiple sorting fields")
    void shouldAppendIdAfterMultipleFields() {

        Pageable pageable = PageRequest.of(
                0,
                20,
                Sort.by(
                        Sort.Order.asc("price"),
                        Sort.Order.desc("name")
                )
        );

        Pageable result = normalizer.normalize(pageable);

        assertEquals(
                List.of(
                        Sort.Order.asc("price"),
                        Sort.Order.desc("name"),
                        Sort.Order.asc("id")
                ),
                result.getSort().stream().toList()
        );
    }

    @Test
    @DisplayName("Apply ID sorting to unsorted pageable")
    void shouldNormalizeUnsortedPageable() {

        Pageable pageable = PageRequest.of(0, 20);

        Pageable result = normalizer.normalize(pageable);

        assertEquals(
                Sort.by("id").ascending(),
                result.getSort()
        );
    }

    @Test
    @DisplayName("Preserve page number and page size")
    void shouldPreservePaginationMetadata() {

        Pageable pageable = PageRequest.of(
                3,
                50,
                Sort.by("price").descending()
        );

        Pageable result = normalizer.normalize(pageable);

        assertAll(
                () -> assertEquals(3, result.getPageNumber()),
                () -> assertEquals(50, result.getPageSize()),
                () -> assertEquals(
                        List.of(
                                Sort.Order.desc("price"),
                                Sort.Order.asc("id")
                        ),
                        result.getSort().stream().toList()
                )
        );
    }
}
