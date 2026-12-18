
package dev.akash.productservice.validators;

import dev.akash.productservice.exceptions.InvalidSortFieldException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.*;

class ProductSortValidatorTest {

    private ProductSortValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ProductSortValidator();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "id",
            "name",
            "price",
            "createdAt",
            "updatedAt"
    })
    @DisplayName("Accept allowed sorting fields")
    void shouldAcceptValidSortField(String field) {

        Pageable pageable = PageRequest.of(
                0,
                20,
                Sort.by(field)
        );

        assertDoesNotThrow(
                () -> validator.validate(pageable)
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "sku",
            "status",
            "category",
            "unknown"
    })
    @DisplayName("Reject unsupported sorting fields")
    void shouldRejectInvalidSortField(String field) {

        Pageable pageable = PageRequest.of(
                0,
                20,
                Sort.by(field)
        );

        InvalidSortFieldException exception =
                assertThrows(
                        InvalidSortFieldException.class,
                        () -> validator.validate(pageable)
                );

        assertEquals(
                "Invalid sorting field: " + field,
                exception.getMessage()
        );
    }

    @Test
    @DisplayName("Accept multiple valid sorting fields")
    void shouldAcceptMultipleSortFields() {

        Pageable pageable = PageRequest.of(
                0,
                20,
                Sort.by(
                        Sort.Order.asc("price"),
                        Sort.Order.desc("id")
                )
        );

        assertDoesNotThrow(
                () -> validator.validate(pageable)
        );
    }

    @Test
    @DisplayName("Reject invalid field among valid sort fields")
    void shouldRejectMixedSortFields() {

        Pageable pageable = PageRequest.of(
                0,
                20,
                Sort.by(
                        Sort.Order.asc("price"),
                        Sort.Order.desc("unknown")
                )
        );

        InvalidSortFieldException exception =
                assertThrows(
                        InvalidSortFieldException.class,
                        () -> validator.validate(pageable)
                );

        assertEquals(
                "Invalid sorting field: unknown",
                exception.getMessage()
        );
    }

    @Test
    @DisplayName("Accept unsorted pageable")
    void shouldAcceptUnsortedPageable() {

        Pageable pageable = PageRequest.of(0, 20);

        assertDoesNotThrow(
                () -> validator.validate(pageable)
        );
    }
}
