
package dev.akash.productservice.dtosRequest;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PublicProductFilterRequestTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {

        validatorFactory.close();
    }

    @ParameterizedTest
    @CsvSource(
            value = {
                    "NULL, NULL, true",
                    "100, NULL, true",
                    "NULL, 500, true",
                    "100, 500, true",
                    "100.0, 100.00, true",
                    "500, 100, false"
            },
            nullValues = "NULL"
    )
    @DisplayName("Validate different public price ranges")
    void shouldValidatePriceRange(
            String min,
            String max,
            boolean expected
    ) {

        PublicProductFilterRequest request =
                new PublicProductFilterRequest(
                        null,
                        null,
                        toBigDecimal(min),
                        toBigDecimal(max)
                );

        assertEquals(
                expected,
                request.isPriceRangeValid()
        );
    }

    @Test
    @DisplayName("Accept valid public filter")
    void shouldAcceptValidFilter() {

        PublicProductFilterRequest request =
                new PublicProductFilterRequest(
                        "Samsung",
                        1L,
                        new BigDecimal("1000.00"),
                        new BigDecimal("50000.00")
                );

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("Reject minimum price greater than maximum price")
    void shouldRejectInvalidPriceRange() {

        PublicProductFilterRequest request =
                new PublicProductFilterRequest(
                        null,
                        null,
                        new BigDecimal("500"),
                        new BigDecimal("100")
                );

        assertViolation(request, "priceRangeValid");
    }

    @Test
    @DisplayName("Reject negative maximum price")
    void shouldRejectNegativeMaximumPrice() {

        PublicProductFilterRequest request =
                new PublicProductFilterRequest(
                        null,
                        null,
                        null,
                        new BigDecimal("-1.00")
                );

        assertViolation(request, "maxPrice");
    }

    @Test
    @DisplayName("Reject negative category ID")
    void shouldRejectInvalidCategoryId() {

        PublicProductFilterRequest request =
                new PublicProductFilterRequest(
                        null,
                        -1L,
                        null,
                        null
                );

        assertViolation(request, "categoryId");
    }

    @Test
    @DisplayName("Reject search text exceeding 255 characters")
    void shouldRejectLongSearchText() {

        PublicProductFilterRequest request =
                new PublicProductFilterRequest(
                        "a".repeat(256),
                        null,
                        null,
                        null
                );

        assertViolation(request, "search");
    }

    @Test
    @DisplayName("Reject price exceeding allowed integer digits")
    void shouldRejectInvalidPricePrecision() {

        PublicProductFilterRequest request =
                new PublicProductFilterRequest(
                        null,
                        null,
                        new BigDecimal("10000000000.00"),
                        null
                );

        assertViolation(request, "minPrice");
    }

    private static BigDecimal toBigDecimal(String value) {

        return value == null
                ? null
                : new BigDecimal(value);
    }

    private void assertViolation(
            PublicProductFilterRequest request,
            String property
    ) {

        Set<ConstraintViolation<PublicProductFilterRequest>>
                violations = validator.validate(request);

        assertTrue(
                violations.stream().anyMatch(
                        violation -> violation
                                .getPropertyPath()
                                .toString()
                                .equals(property)
                ),
                "Expected validation error for: " + property
        );
    }
}
