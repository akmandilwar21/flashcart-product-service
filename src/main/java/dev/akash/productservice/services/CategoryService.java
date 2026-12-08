package dev.akash.productservice.services;

import dev.akash.productservice.dtosRequest.CategoryRequest;
import dev.akash.productservice.dtosResponse.CategoryResponse;

import java.util.List;

public interface CategoryService {

    CategoryResponse createCategory(CategoryRequest request);

    CategoryResponse getCategoryById(Long id);

    List<CategoryResponse> getAllCategories();

    CategoryResponse updateCategory(
            Long id, CategoryRequest request
    );

    void deleteCategory(Long id);
}