package com.stockroom.api;

import com.stockroom.dto.Dtos.ApiMessage;
import com.stockroom.dto.Dtos.CategoryRequest;
import com.stockroom.dto.Dtos.CategoryView;
import com.stockroom.dto.Dtos.InventoryUpdateRequest;
import com.stockroom.dto.Dtos.ProductCategoryRequest;
import com.stockroom.dto.Dtos.ProductPriceRequest;
import com.stockroom.dto.Dtos.ProductRequest;
import com.stockroom.dto.Dtos.ProductStatusRequest;
import com.stockroom.dto.Dtos.ProductUpdateRequest;
import com.stockroom.dto.Dtos.ProductView;
import com.stockroom.service.CategoryService;
import com.stockroom.service.ProductImageStorageService;
import com.stockroom.service.ProductService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for catalog browsing, product administration, and category management.
 */
@RestController
@RequestMapping("/api")
public class CatalogController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ProductImageStorageService imageStorageService;

    public CatalogController(
            ProductService productService,
            CategoryService categoryService,
            ProductImageStorageService imageStorageService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.imageStorageService = imageStorageService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("ok", true, "database", "Spring Data JPA");
    }

    @GetMapping("/products")
    public List<ProductView> listActiveProducts(@RequestParam(required = false) Long categoryId) {
        return productService.listActiveProducts(categoryId);
    }

    @GetMapping("/products/{id}")
    public ProductView getActiveProduct(@PathVariable Long id) {
        return productService.getProduct(id, false);
    }

    @GetMapping("/categories/{categoryId}/products")
    public List<ProductView> listActiveProductsByCategory(@PathVariable Long categoryId) {
        return productService.listActiveProducts(categoryId);
    }

    @GetMapping("/admin/products")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public List<ProductView> listAllProducts(@RequestParam(required = false) Long categoryId) {
        return productService.listAllProducts(categoryId);
    }

    @GetMapping("/admin/products/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ProductView getAnyProduct(@PathVariable Long id) {
        return productService.getProduct(id, true);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ProductView createProduct(@Valid @RequestBody ProductRequest request) {
        return productService.createProduct(request);
    }

    @PostMapping(path = "/admin/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public Map<String, String> uploadProductImage(@RequestPart("file") MultipartFile file) {
        return Map.of("url", imageStorageService.store(file));
    }

    @GetMapping("/images/{id}")
    public ResponseEntity<byte[]> getProductImage(@PathVariable String id) {
        if (!id.matches("[a-fA-F0-9-]{36}")) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Product image not found");
        }
        ProductImageStorageService.StoredImage image = imageStorageService.get(id);
        MediaType contentType = MediaType.parseMediaType(image.contentType());
        return ResponseEntity.ok()
                .contentType(contentType)
                .cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(30)).cachePublic())
                .body(image.data());
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ProductView replaceProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {
        ProductUpdateRequest update = new ProductUpdateRequest(
                request.name(),
                request.description(),
                request.price(),
                request.stock(),
                request.categoryId(),
                request.image(),
                request.active(),
                request.featured(),
                request.imageScale(),
                request.imagePositionX(),
                request.imagePositionY(),
                request.radarImageScale(),
                request.radarImagePositionX(),
                request.radarImagePositionY()
        );
        return productService.updateProduct(id, update);
    }

    @PatchMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ProductView updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductUpdateRequest request) {
        return productService.updateProduct(id, request);
    }

    @PatchMapping("/products/{id}/price")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ProductView updatePrice(
            @PathVariable Long id,
            @Valid @RequestBody ProductPriceRequest request) {
        return productService.updatePrice(id, request.price());
    }

    @PatchMapping("/products/{id}/inventory")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ProductView updateInventory(
            @PathVariable Long id,
            @Valid @RequestBody InventoryUpdateRequest request) {
        return productService.updateInventory(id, request.quantity());
    }

    @PatchMapping("/products/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ProductView updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody ProductStatusRequest request) {
        return productService.updateStatus(id, request.active());
    }

    @PatchMapping("/products/{id}/category")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ProductView assignCategory(
            @PathVariable Long id,
            @Valid @RequestBody ProductCategoryRequest request) {
        return productService.assignCategory(id, request.categoryId());
    }

    @GetMapping("/categories")
    public List<CategoryView> listCategories() {
        return categoryService.listAll();
    }

    @GetMapping("/categories/{id}")
    public CategoryView getCategory(@PathVariable Long id) {
        return categoryService.getById(id);
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public CategoryView createCategory(@Valid @RequestBody CategoryRequest request) {
        return categoryService.create(request);
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public CategoryView updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request) {
        return categoryService.update(id, request);
    }

    @DeleteMapping("/categories/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiMessage deleteCategory(@PathVariable Long id) {
        categoryService.delete(id);
        return new ApiMessage(true, "Category deleted");
    }
}
