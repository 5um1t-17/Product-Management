package com.stockroom.repo;

import com.stockroom.model.ProductRating;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRatingRepository extends JpaRepository<ProductRating, Long> {

    Optional<ProductRating> findByProduct_IdAndUser_Id(Long productId, Long userId);

    @Query("""
        select rating.product.id as productId,
               avg(rating.rating) as averageScore,
               count(rating.id) as ratingCount
        from ProductRating rating
        where rating.product.id in :productIds
        group by rating.product.id
        """)
    List<ProductRatingAggregate> summarizeProducts(@Param("productIds") List<Long> productIds);
}
