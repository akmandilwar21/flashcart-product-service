package dev.akash.productservice.repositories;

import dev.akash.productservice.enums.ProductStatus;
import dev.akash.productservice.models.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    boolean existsBySku(String Sku);
    boolean existsBySkuAndIdNot(String sku, Long id);

    boolean existsByCategoryId(Long categoryId);

    @Override
    @EntityGraph(attributePaths = {"category"})
    Page<Product> findAll(
            Specification<Product> specification,
            Pageable pageable);

    @EntityGraph(attributePaths = {"category"})
    Optional<Product> findByIdAndStatus(
            Long id,
            ProductStatus status
    );
}
