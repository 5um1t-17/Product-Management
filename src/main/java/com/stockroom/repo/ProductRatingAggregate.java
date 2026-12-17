package com.stockroom.repo;

public interface ProductRatingAggregate {
    Long getProductId();
    Double getAverageScore();
    Long getRatingCount();
}
