package dev.akash.productservice.services;

import dev.akash.productservice.dtosRequest.ProductFilterRequest;
import dev.akash.productservice.dtosRequest.ProductRequest;
import dev.akash.productservice.dtosRequest.PublicProductFilterRequest;
import dev.akash.productservice.dtosResponse.ProductResponse;
import dev.akash.productservice.dtosResponse.PublicProductResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProductService {


    PublicProductResponse getPublicProductById(Long id);

    Page<PublicProductResponse> getPublicProducts(
            PublicProductFilterRequest filter,
            Pageable pageable
    );

    // Admin operations

    ProductResponse getAdminProductById(Long id);

    Page<ProductResponse> getAdminProducts(
            ProductFilterRequest filter,
            Pageable pageable
    );
    ProductResponse updateProduct(
            Long id,
            ProductRequest request,
            Long version
    );
    ProductResponse createProduct(ProductRequest request);
    void deleteProduct(Long id, Long version);
}
