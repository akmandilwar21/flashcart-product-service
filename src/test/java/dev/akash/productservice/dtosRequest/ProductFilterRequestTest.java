
package dev.akash.productservice.dtosRequest;

import dev.akash.productservice.enums.ProductStatus;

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

class ProductFilterRequestTest {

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
    @DisplayName("Validate different admin price ranges")
    void shouldValidatePriceRange(
            String min,
            String max,
            boolean expected
    ) {

        ProductFilterRequest request =
                new ProductFilterRequest(
                        null,
                        null,
                        toBigDecimal(min),
                        toBigDecimal(max),
                        null
                );

        assertEquals(
                expected,
                request.isPriceRangeValid()
        );
    }

    @Test
    @DisplayName("Accept valid admin filter")
    void shouldAcceptValidFilter() {

        ProductFilterRequest request =
                new ProductFilterRequest(
                        "Samsung",
                        1L,
                        new BigDecimal("1000.00"),
                        new BigDecimal("50000.00"),
                        ProductStatus.ACTIVE
                );

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    @DisplayName("Reject minimum price greater than maximum price")
    void shouldRejectInvalidPriceRange() {

        ProductFilterRequest request =
                new ProductFilterRequest(
                        null,
                        null,
                        new BigDecimal("500"),
                        new BigDecimal("100"),
                        null
                );

        assertViolation(request, "priceRangeValid");
    }

    @Test
    @DisplayName("Reject negative minimum price")
    void shouldRejectNegativeMinimumPrice() {

        ProductFilterRequest request =
                new ProductFilterRequest(
                        null,
                        null,
                        new BigDecimal("-1.00"),
                        null,
                        null
                );

        assertViolation(request, "minPrice");
    }

    @Test
    @DisplayName("Reject non-positive category ID")
    void shouldRejectInvalidCategoryId() {

        ProductFilterRequest request =
                new ProductFilterRequest(
                        null,
                        0L,
                        null,
                        null,
                        null
                );

        assertViolation(request, "categoryId");
    }

    @Test
    @DisplayName("Reject search text exceeding 255 characters")
    void shouldRejectLongSearchText() {

        ProductFilterRequest request =
                new ProductFilterRequest(
                        "a".repeat(256),
                        null,
                        null,
                        null,
                        null
                );

        assertViolation(request, "search");
    }

    @Test
    @DisplayName("Reject price with excessive decimal digits")
    void shouldRejectInvalidPricePrecision() {

        ProductFilterRequest request =
                new ProductFilterRequest(
                        null,
                        null,
                        null,
                        new BigDecimal("100.123"),
                        null
                );

        assertViolation(request, "maxPrice");
    }

    private static BigDecimal toBigDecimal(String value) {

        return value == null
                ? null
                : new BigDecimal(value);
    }

    private void assertViolation(
            ProductFilterRequest request,
            String property
    ) {

        Set<ConstraintViolation<ProductFilterRequest>>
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
