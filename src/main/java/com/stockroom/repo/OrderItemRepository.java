package com.stockroom.repo;

import com.stockroom.model.OrderItem;
import com.stockroom.model.OrderStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrderIdOrderByIdAsc(Long orderId);
    List<OrderItem> findByOrderIdInOrderByIdAsc(List<Long> orderIds);

    @Query("""
        select count(item)
        from OrderItem item
        where item.product.id = :productId
          and item.order.user.id = :userId
          and item.order.status = :status
        """)
    long countPurchasesWithStatus(
            @Param("productId") Long productId,
            @Param("userId") Long userId,
            @Param("status") OrderStatus status);
}
