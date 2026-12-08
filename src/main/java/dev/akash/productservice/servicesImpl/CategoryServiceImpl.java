package dev.akash.productservice.servicesImpl;

import dev.akash.productservice.exceptions.ResourceConflictException;
import dev.akash.productservice.exceptions.ResourceNotFoundException;
import dev.akash.productservice.services.CategoryService;
import dev.akash.productservice.repositories.CategoryRepository;
import dev.akash.productservice.repositories.ProductRepository;
import dev.akash.productservice.mappers.CategoryMapper;
import dev.akash.productservice.models.Category;
import dev.akash.productservice.dtosRequest.CategoryRequest;
import dev.akash.productservice.dtosResponse.CategoryResponse;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final CategoryMapper categoryMapper;

    @Override
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {

        if (categoryRepository.existsByNameIgnoreCase(request.name())) {
            throw new ResourceConflictException(
                    "Category already exists"
            );
        }

        Category category = categoryMapper.toEntity(request);

        Category savedCategory =
                categoryRepository.saveAndFlush(category);

        return categoryMapper.toResponse(savedCategory);
    }

    @Override
    public CategoryResponse getCategoryById(Long id) {

        Category category = findCategory(id);

        return categoryMapper.toResponse(category);
    }

    @Override
    public List<CategoryResponse> getAllCategories() {

        return categoryRepository.findAll()
                .stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(
            Long id, CategoryRequest request
    ) {

        Category category = findCategory(id);

        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(
                request.name(), id
        )) {
            throw new ResourceConflictException(
                    "Category name already exists"
            );
        }

        categoryMapper.updateEntity(category, request);

        Category updatedCategory =
                categoryRepository.saveAndFlush(category);

        return categoryMapper.toResponse(updatedCategory);
    }

    @Override
    @Transactional
    public void deleteCategory(Long id) {

        Category category = findCategory(id);

        if (productRepository.existsByCategoryId(id)) {
            throw new ResourceConflictException(
                    "Category contains products"
            );
        }

        categoryRepository.delete(category);
    }

    private Category findCategory(Long id) {

        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Category not found with ID: " + id
                ));
    }
}