package dev.akash.productservice.validators;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
public class ProductSortNormalizer {

    public Pageable normalize(Pageable pageable) {

        Sort sort = pageable.getSort();

        if (sort.getOrderFor("id") == null) {

            sort = sort.and(Sort.by("id").ascending());
        }

        return PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                sort
        );
    }
}