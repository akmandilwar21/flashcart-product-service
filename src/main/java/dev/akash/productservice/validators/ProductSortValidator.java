package dev.akash.productservice.validators;

import dev.akash.productservice.exceptions.InvalidSortFieldException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ProductSortValidator {

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of(
                    "id",
                    "name",
                    "price",
                    "createdAt",
                    "updatedAt"
            );

    public void validate(Pageable pageable) {

        for (Sort.Order order : pageable.getSort()) {

            if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {

                throw new InvalidSortFieldException(
                        "Invalid sorting field: " + order.getProperty()
                );
            }
        }
    }
}