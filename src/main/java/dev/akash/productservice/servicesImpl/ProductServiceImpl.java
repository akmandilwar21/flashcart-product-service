package dev.akash.productservice.servicesImpl;

import dev.akash.productservice.dtosRequest.ProductFilterRequest;
import dev.akash.productservice.dtosRequest.PublicProductFilterRequest;
import dev.akash.productservice.dtosResponse.PublicProductResponse;
import dev.akash.productservice.exceptions.ResourceConflictException;
import dev.akash.productservice.exceptions.ResourceNotFoundException;
import dev.akash.productservice.services.ProductService;
import dev.akash.productservice.repositories.ProductRepository;
import dev.akash.productservice.repositories.CategoryRepository;
import dev.akash.productservice.mappers.ProductMapper;
import dev.akash.productservice.models.Product;
import dev.akash.productservice.models.Category;
import dev.akash.productservice.enums.ProductStatus;
import dev.akash.productservice.dtosRequest.ProductRequest;
import dev.akash.productservice.dtosResponse.ProductResponse;
import dev.akash.productservice.specifications.ProductSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;

    @Override
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {

        if (productRepository.existsBySku(request.sku())) {
            throw new ResourceConflictException(
                    "Product SKU already exists"
            );
        }

        Category category = findCategory(request.categoryId());

        Product product = productMapper.toEntity(
                request,
                category
        );

        Product savedProduct =
                productRepository.saveAndFlush(product);

        return productMapper.toResponse(savedProduct);
    }

    @Override
    public PublicProductResponse getPublicProductById(Long id) {

        Product product = productRepository
                .findByIdAndStatus(id, ProductStatus.ACTIVE)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with id: " + id
                        )
                );

        return productMapper.toPublicResponse(product);
    }

    @Override
    public ProductResponse getAdminProductById(Long id) {

        Product product = findProduct(id);

        return productMapper.toResponse(product);
    }
    
    @Override
    public Page<PublicProductResponse> getPublicProducts(
            PublicProductFilterRequest filter,
            Pageable pageable) {

        Specification<Product> specification =
                ProductSpecification.filterProducts(
                        filter.search(),
                        filter.categoryId(),
                        filter.minPrice(),
                        filter.maxPrice(),
                        ProductStatus.ACTIVE
                );

        return productRepository
                .findAll(specification, pageable)
                .map(productMapper::toPublicResponse);
    }
    @Override
    public Page<ProductResponse> getAdminProducts(
            ProductFilterRequest filter,
            Pageable pageable) {

        Specification<Product> specification =
                ProductSpecification.filterProducts(
                        filter.search(),
                        filter.categoryId(),
                        filter.minPrice(),
                        filter.maxPrice(),
                        filter.status()
                );

        return productRepository
                .findAll(specification, pageable)
                .map(productMapper::toResponse);
    }
    @Override
    @Transactional
    public ProductResponse updateProduct(
            Long id,
            ProductRequest request,
            Long version
    ) {

        Product product = findProduct(id);

        if (!Objects.equals(product.getVersion(), version)) {
            throw new OptimisticLockingFailureException(
                    "Product has been modified. Fetch the latest product."
            );
        }

        if (productRepository.existsBySkuAndIdNot(
                request.sku(), id
        )) {
            throw new ResourceConflictException(
                    "Product SKU already exists"
            );
        }

        Category category = findCategory(request.categoryId());

        productMapper.updateEntity(
                product,
                request,
                category
        );

        Product updatedProduct =
                productRepository.saveAndFlush(product);

        return productMapper.toResponse(updatedProduct);
    }

    @Override
    @Transactional
    public void deleteProduct(Long id, Long version) {

        Product product = findProduct(id);

        if (!Objects.equals(product.getVersion(), version)) {
            throw new OptimisticLockingFailureException(
                    "Product has been modified. Fetch the latest product."
            );
        }

        product.setStatus(ProductStatus.INACTIVE);

        productRepository.saveAndFlush(product);
    }

    private Product findProduct(Long id) {

        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product not found with ID: " + id
                ));
    }

    private Category findCategory(Long id) {

        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category not found with ID: " + id
                ));
    }
}