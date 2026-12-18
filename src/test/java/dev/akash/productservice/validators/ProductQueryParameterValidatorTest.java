
package dev.akash.productservice.validators;

import dev.akash.productservice.exceptions.InvalidQueryParameterException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ProductQueryParameterValidatorTest {

    private ProductQueryParameterValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ProductQueryParameterValidator();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "search",
            "categoryId",
            "minPrice",
            "maxPrice",
            "page",
            "size",
            "sort"
    })
    @DisplayName("Accept individual valid public parameters")
    void shouldAcceptValidPublicParameter(String parameter) {

        assertDoesNotThrow(
                () -> validator.validatePublic(
                        Set.of(parameter)
                )
        );
    }

    @Test
    @DisplayName("Accept all public parameters together")
    void shouldAcceptAllPublicParameters() {

        assertDoesNotThrow(
                () -> validator.validatePublic(
                        Set.of(
                                "search",
                                "categoryId",
                                "minPrice",
                                "maxPrice",
                                "page",
                                "size",
                                "sort"
                        )
                )
        );
    }

    @Test
    @DisplayName("Accept all admin parameters including status")
    void shouldAcceptAllAdminParameters() {

        assertDoesNotThrow(
                () -> validator.validateAdmin(
                        Set.of(
                                "search",
                                "categoryId",
                                "minPrice",
                                "maxPrice",
                                "status",
                                "page",
                                "size",
                                "sort"
                        )
                )
        );
    }

    @Test
    @DisplayName("Reject status parameter in public API")
    void shouldRejectStatusInPublicApi() {

        InvalidQueryParameterException exception =
                assertThrows(
                        InvalidQueryParameterException.class,
                        () -> validator.validatePublic(
                                Set.of("status")
                        )
                );

        assertEquals(
                "Invalid query parameter: status",
                exception.getMessage()
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "unknown",
            "category",
            "Search"
    })
    @DisplayName("Reject unsupported public parameters")
    void shouldRejectInvalidPublicParameter(String parameter) {

        InvalidQueryParameterException exception =
                assertThrows(
                        InvalidQueryParameterException.class,
                        () -> validator.validatePublic(
                                Set.of(parameter)
                        )
                );

        assertEquals(
                "Invalid query parameter: " + parameter,
                exception.getMessage()
        );
    }

    @Test
    @DisplayName("Reject unsupported admin parameter")
    void shouldRejectInvalidAdminParameter() {

        InvalidQueryParameterException exception =
                assertThrows(
                        InvalidQueryParameterException.class,
                        () -> validator.validateAdmin(
                                Set.of("unknown")
                        )
                );

        assertEquals(
                "Invalid query parameter: unknown",
                exception.getMessage()
        );
    }

    @Test
    @DisplayName("Accept empty parameter sets")
    void shouldAcceptEmptyParameters() {

        assertAll(
                () -> assertDoesNotThrow(
                        () -> validator.validatePublic(Set.of())
                ),
                () -> assertDoesNotThrow(
                        () -> validator.validateAdmin(Set.of())
                )
        );
    }

    @Test
    @DisplayName("Reject invalid parameter among valid parameters")
    void shouldRejectMixedParameters() {

        InvalidQueryParameterException exception =
                assertThrows(
                        InvalidQueryParameterException.class,
                        () -> validator.validatePublic(
                                Set.of("page", "size", "unknown")
                        )
                );

        assertEquals(
                "Invalid query parameter: unknown",
                exception.getMessage()
        );
    }
}
