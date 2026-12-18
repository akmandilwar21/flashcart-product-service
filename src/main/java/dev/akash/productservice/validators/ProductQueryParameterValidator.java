package dev.akash.productservice.validators;

import dev.akash.productservice.exceptions.InvalidQueryParameterException;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ProductQueryParameterValidator {

    private static final Set<String> PUBLIC_ALLOWED_PARAMS =
            Set.of(
                    "search",
                    "categoryId",
                    "minPrice",
                    "maxPrice",
                    "page",
                    "size",
                    "sort"
            );

    private static final Set<String> ADMIN_ALLOWED_PARAMS =
            Set.of(
                    "search",
                    "categoryId",
                    "minPrice",
                    "maxPrice",
                    "status",
                    "page",
                    "size",
                    "sort"
            );

    public void validatePublic(Set<String> parameterNames) {
        validate(parameterNames, PUBLIC_ALLOWED_PARAMS);
    }

    public void validateAdmin(Set<String> parameterNames) {
        validate(parameterNames, ADMIN_ALLOWED_PARAMS);
    }

    private void validate(
            Set<String> parameterNames,
            Set<String> allowedParams
    ) {
        for (String parameterName : parameterNames) {

            if (!allowedParams.contains(parameterName)) {
                throw new InvalidQueryParameterException(
                        "Invalid query parameter: " + parameterName
                );
            }
        }
    }
}