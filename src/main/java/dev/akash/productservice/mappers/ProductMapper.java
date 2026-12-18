package dev.akash.productservice.mappers;

import dev.akash.productservice.dtosResponse.PublicProductResponse;
import dev.akash.productservice.models.Product;
import dev.akash.productservice.models.Category;
import dev.akash.productservice.dtosRequest.ProductRequest;
import dev.akash.productservice.dtosResponse.ProductResponse;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public Product toEntity(
            ProductRequest request,
            Category category
    ) {

        Product product = new Product();

        updateEntity(product, request, category);

        return product;
    }

    public void updateEntity(
            Product product,
            ProductRequest request,
            Category category
    ) {

        product.setName(request.name());
        product.setDescription(request.description());
        product.setSku(request.sku());
        product.setPrice(request.price());
        product.setImageUrl(request.imageUrl());
        product.setStatus(request.status());
        product.setCategory(category);
    }

    public ProductResponse toResponse(Product product) {

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getSku(),
                product.getPrice(),
                product.getImageUrl(),
                product.getStatus(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getCreatedAt(),
                product.getUpdatedAt(),
                product.getVersion()
        );
    }

    public PublicProductResponse toPublicResponse(Product product){

        return new PublicProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getSku(),
                product.getPrice(),
                product.getImageUrl(),
                product.getCategory().getId(),
                product.getCategory().getName()
        );
    }
}