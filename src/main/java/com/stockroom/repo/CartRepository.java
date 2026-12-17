package com.stockroom.repo;

import com.stockroom.model.Cart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartRepository extends JpaRepository<Cart, Long> {
    Cart findByUserId(Long userId);

    @Query(value = "SELECT id FROM cart WHERE user_id = :userId FOR UPDATE", nativeQuery = true)
    Long lockForUser(@Param("userId") Long userId);
}
