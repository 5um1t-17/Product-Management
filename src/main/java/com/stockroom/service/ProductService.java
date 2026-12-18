package com.stockroom.service;

import com.stockroom.dto.Dtos.ProductRequest;
import com.stockroom.dto.Dtos.ProductUpdateRequest;
import com.stockroom.dto.Dtos.ProductView;
import com.stockroom.exception.ResourceNotFoundException;
import com.stockroom.model.Category;
import com.stockroom.model.Product;
import com.stockroom.repo.CategoryRepository;
import com.stockroom.repo.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages catalog products, pricing, inventory, activation status, and category assignment.
 */
@Service
public class ProductService {

    private final ProductRepository products;
    private final CategoryRepository categories;

    public ProductService(ProductRepository products, CategoryRepository categories) {
        this.products = products;
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public List<ProductView> listActiveProducts(Long categoryId) {
        List<Product> list;
        if (categoryId != null) {
            ensureCategoryExists(categoryId);
            list = products.findByActiveTrueAndCategoryId(categoryId);
        } else {
            list = products.findByActiveTrue();
        }
        return list.stream().map(DtoMapper::toProductView).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductView> listAllProducts(Long categoryId) {
        List<Product> list;
        if (categoryId != null) {
            ensureCategoryExists(categoryId);
            list = products.findByCategoryId(categoryId);
        } else {
            list = products.findAll();
        }
        return list.stream().map(DtoMapper::toProductView).toList();
    }

    @Transactional(readOnly = true)
    public ProductView getProduct(Long id, boolean includeInactive) {
        Product product = findEntity(id);
        if (!includeInactive && !product.active) {
            throw new ResourceNotFoundException("Product not found with id: " + id);
        }
        return DtoMapper.toProductView(product);
    }

    @Transactional
    public ProductView createProduct(ProductRequest request) {
        Category category = findCategory(request.categoryId());
        Product product = new Product();
        product.name = request.name().trim();
        product.description = request.description();
        product.price = request.price();
        product.stock = request.stock();
        product.image = request.image();
        product.imageScale = request.imageScale() == null ? 100 : request.imageScale();
        product.imagePositionX = request.imagePositionX() == null ? 0 : request.imagePositionX();
        product.imagePositionY = request.imagePositionY() == null ? 0 : request.imagePositionY();
        product.radarImageScale = request.radarImageScale() == null ? 100 : request.radarImageScale();
        product.radarImagePositionX = request.radarImagePositionX() == null ? 0 : request.radarImagePositionX();
        product.radarImagePositionY = request.radarImagePositionY() == null ? 0 : request.radarImagePositionY();
        product.active = request.active() == null || request.active();
        product.featured = request.featured() != null && request.featured();
        product.category = category;
        return DtoMapper.toProductView(products.save(product));
    }

    @Transactional
    public ProductView updateProduct(Long id, ProductUpdateRequest request) {
        Product product = findEntity(id);
        if (request.name() != null) {
            product.name = request.name().trim();
        }
        if (request.description() != null) {
            product.description = request.description();
        }
        if (request.price() != null) {
            product.price = request.price();
        }
        if (request.stock() != null) {
            product.stock = request.stock();
        }
        if (request.image() != null) {
            product.image = request.image();
        }
        if (request.imageScale() != null) {
            product.imageScale = request.imageScale();
        }
        if (request.imagePositionX() != null) {
            product.imagePositionX = request.imagePositionX();
        }
        if (request.imagePositionY() != null) {
            product.imagePositionY = request.imagePositionY();
        }
        if (request.radarImageScale() != null) {
            product.radarImageScale = request.radarImageScale();
        }
        if (request.radarImagePositionX() != null) {
            product.radarImagePositionX = request.radarImagePositionX();
        }
        if (request.radarImagePositionY() != null) {
            product.radarImagePositionY = request.radarImagePositionY();
        }
        if (request.active() != null) {
            product.active = request.active();
        }
        if (request.featured() != null) {
            product.featured = request.featured();
        }
        if (request.categoryId() != null) {
            product.category = findCategory(request.categoryId());
        }
        return DtoMapper.toProductView(products.save(product));
    }

    @Transactional
    public ProductView updatePrice(Long id, BigDecimal price) {
        Product product = findEntity(id);
        product.price = price;
        return DtoMapper.toProductView(products.save(product));
    }

    @Transactional
    public ProductView updateInventory(Long id, Integer quantity) {
        Product product = findEntity(id);
        product.stock = quantity;
        return DtoMapper.toProductView(products.save(product));
    }

    @Transactional
    public ProductView updateStatus(Long id, boolean active) {
        Product product = findEntity(id);
        product.active = active;
        return DtoMapper.toProductView(products.save(product));
    }

    @Transactional
    public ProductView assignCategory(Long id, Long categoryId) {
        Product product = findEntity(id);
        product.category = findCategory(categoryId);
        return DtoMapper.toProductView(products.save(product));
    }

    Product findEntity(Long id) {
        return products.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private Category findCategory(Long categoryId) {
        return categories.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));
    }

    private void ensureCategoryExists(Long categoryId) {
        if (!categories.existsById(categoryId)) {
            throw new ResourceNotFoundException("Category not found with id: " + categoryId);
        }
    }
}
