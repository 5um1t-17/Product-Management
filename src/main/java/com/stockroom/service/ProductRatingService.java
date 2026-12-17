package com.stockroom.service;

import com.stockroom.dto.Dtos.ProductRatingSummary;
import com.stockroom.exception.BusinessException;
import com.stockroom.exception.ResourceNotFoundException;
import com.stockroom.model.AppUser;
import com.stockroom.model.OrderStatus;
import com.stockroom.model.Product;
import com.stockroom.model.ProductRating;
import com.stockroom.repo.OrderItemRepository;
import com.stockroom.repo.ProductRatingAggregate;
import com.stockroom.repo.ProductRatingRepository;
import com.stockroom.repo.ProductRepository;
import com.stockroom.repo.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductRatingService {

    private final ProductRatingRepository ratings;
    private final OrderItemRepository orderItems;
    private final ProductRepository products;
    private final UserRepository users;

    public ProductRatingService(
            ProductRatingRepository ratings,
            OrderItemRepository orderItems,
            ProductRepository products,
            UserRepository users) {
        this.ratings = ratings;
        this.orderItems = orderItems;
        this.products = products;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public Map<Long, ProductRatingSummary> summariesFor(List<Long> productIds) {
        if (productIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, ProductRatingSummary> summaries = new HashMap<>();
        for (ProductRatingAggregate aggregate : ratings.summarizeProducts(productIds)) {
            summaries.put(aggregate.getProductId(), toSummary(aggregate, null, false));
        }
        for (Long productId : productIds) {
            summaries.putIfAbsent(productId, emptySummary());
        }
        return summaries;
    }

    @Transactional(readOnly = true)
    public ProductRatingSummary summary(Long productId, Long userId) {
        findActiveProduct(productId);
        ProductRatingAggregate aggregate = ratings.summarizeProducts(List.of(productId)).stream()
                .findFirst()
                .orElse(null);
        Integer userRating = userId == null
                ? null
                : ratings.findByProduct_IdAndUser_Id(productId, userId)
                        .map(rating -> rating.rating)
                        .orElse(null);
        boolean eligible = userId != null && hasDeliveredPurchase(productId, userId);
        return aggregate == null
                ? emptySummary(userRating, eligible)
                : toSummary(aggregate, userRating, eligible);
    }

    @Transactional
    public ProductRatingSummary rate(Long productId, Long userId, int score) {
        Product product = findActiveProduct(productId);
        if (!hasDeliveredPurchase(productId, userId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "Only customers with a delivered order can rate this product");
        }
        AppUser user = users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        ProductRating rating = ratings.findByProduct_IdAndUser_Id(productId, userId)
                .orElseGet(ProductRating::new);
        Instant now = Instant.now();
        if (rating.id == null) {
            rating.product = product;
            rating.user = user;
            rating.createdAt = now;
        }
        rating.rating = score;
        rating.updatedAt = now;
        ratings.save(rating);
        return summary(productId, userId);
    }

    private Product findActiveProduct(Long productId) {
        Product product = products.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));
        if (!product.active) {
            throw new ResourceNotFoundException("Product not found with id: " + productId);
        }
        return product;
    }

    private boolean hasDeliveredPurchase(Long productId, Long userId) {
        return orderItems.countPurchasesWithStatus(productId, userId, OrderStatus.DELIVERED) > 0;
    }

    private ProductRatingSummary toSummary(
            ProductRatingAggregate aggregate, Integer userRating, boolean eligible) {
        BigDecimal average = BigDecimal.valueOf(aggregate.getAverageScore())
                .setScale(1, RoundingMode.HALF_UP);
        return new ProductRatingSummary(
                average,
                aggregate.getRatingCount(),
                userRating,
                eligible,
                stars(average));
    }

    private ProductRatingSummary emptySummary() {
        return emptySummary(null, false);
    }

    private ProductRatingSummary emptySummary(Integer userRating, boolean eligible) {
        return new ProductRatingSummary(BigDecimal.ZERO.setScale(1), 0, userRating, eligible, "☆☆☆☆☆");
    }

    private String stars(BigDecimal average) {
        int filled = average.setScale(0, RoundingMode.HALF_UP).intValue();
        return "★".repeat(filled) + "☆".repeat(5 - filled);
    }
}
