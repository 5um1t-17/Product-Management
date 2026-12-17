package com.stockroom.repo;

import com.stockroom.model.Product;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByActiveTrue();
    List<Product> findByActiveTrueAndCategoryId(Long categoryId);
    List<Product> findByCategoryId(Long categoryId);
    boolean existsByCategoryId(Long categoryId);

    @Query(value = "SELECT product_id FROM inventory WHERE product_id = :id FOR UPDATE", nativeQuery = true)
    Long lockInventoryRow(@Param("id") Long id);
}
