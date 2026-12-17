package com.stockroom.service;

import com.stockroom.dto.Dtos.CategoryRequest;
import com.stockroom.dto.Dtos.CategoryView;
import com.stockroom.exception.BusinessException;
import com.stockroom.exception.DuplicateResourceException;
import com.stockroom.exception.ResourceNotFoundException;
import com.stockroom.model.Category;
import com.stockroom.repo.CategoryRepository;
import com.stockroom.repo.ProductRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages product categories (read publicly, mutated by SUPER_ADMIN).
 */
@Service
public class CategoryService {

    private final CategoryRepository categories;
    private final ProductRepository products;

    public CategoryService(CategoryRepository categories, ProductRepository products) {
        this.categories = categories;
        this.products = products;
    }

    @Transactional(readOnly = true)
    public List<CategoryView> listAll() {
        return categories.findAll().stream().map(DtoMapper::toCategoryView).toList();
    }

    @Transactional(readOnly = true)
    public CategoryView getById(Long id) {
        return DtoMapper.toCategoryView(findEntity(id));
    }

    @Transactional
    public CategoryView create(CategoryRequest request) {
        String name = request.name().trim();
        if (categories.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Category '" + name + "' already exists");
        }
        Category category = new Category();
        category.name = name;
        category.description = request.description() != null ? request.description().trim() : null;
        return DtoMapper.toCategoryView(categories.save(category));
    }

    @Transactional
    public CategoryView update(Long id, CategoryRequest request) {
        Category category = findEntity(id);
        String name = request.name().trim();
        if (categories.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Category '" + name + "' already exists");
        }
        category.name = name;
        category.description = request.description() != null ? request.description().trim() : null;
        return DtoMapper.toCategoryView(categories.save(category));
    }

    @Transactional
    public void delete(Long id) {
        Category category = findEntity(id);
        if (products.existsByCategoryId(id)) {
            throw new BusinessException(
                HttpStatus.CONFLICT,
                "Cannot delete category '" + category.name + "' while products are assigned to it"
            );
        }
        categories.delete(category);
    }

    Category findEntity(Long id) {
        return categories.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }
}
