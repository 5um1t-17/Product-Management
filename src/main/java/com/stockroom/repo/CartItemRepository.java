package com.stockroom.repo;

import com.stockroom.model.CartItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByCartIdOrderByIdAsc(Long cartId);
    List<CartItem> findByCartIdOrderByProductIdAsc(Long cartId);
    Optional<CartItem> findByCartIdAndProductId(Long cartId, Long productId);
    void deleteByCartId(Long cartId);

    @Query("select item from CartItem item join fetch item.cart cart where item.id = :itemId and cart.user.id = :userId")
    Optional<CartItem> findOwnedItem(@Param("itemId") Long itemId, @Param("userId") Long userId);

    @Modifying
    @Query("delete from CartItem item where item.id = :itemId and item.cart.id in "
            + "(select cart.id from Cart cart where cart.user.id = :userId)")
    int deleteOwnedItem(@Param("itemId") Long itemId, @Param("userId") Long userId);
}
