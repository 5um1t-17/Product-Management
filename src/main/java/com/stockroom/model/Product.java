package com.stockroom.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.SecondaryTable;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;

/**
 * Product entity mapped to {@code products} with stock tracked in the normalized {@code inventory} table.
 */
@Entity
@Table(name = "products")
@SecondaryTable(name = "inventory", pkJoinColumns = @PrimaryKeyJoinColumn(name = "product_id"))
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public String name;

    @Column(columnDefinition = "TEXT")
    public String description;

    @Column(nullable = false, precision = 10, scale = 2)
    public BigDecimal price;

    @Column(name = "quantity", table = "inventory", nullable = false)
    public Integer stock = 0;

    @Version
    @Column(nullable = false)
    public Long version = 0L;

    @Column(length = 2048)
    public String image;

    @Column(name = "image_scale", nullable = false)
    public Integer imageScale = 100;

    @Column(name = "image_position_x", nullable = false)
    public Integer imagePositionX = 0;

    @Column(name = "image_position_y", nullable = false)
    public Integer imagePositionY = 0;

    @Column(name = "radar_image_scale", nullable = false)
    public Integer radarImageScale = 100;

    @Column(name = "radar_image_position_x", nullable = false)
    public Integer radarImagePositionX = 0;

    @Column(name = "radar_image_position_y", nullable = false)
    public Integer radarImagePositionY = 0;

    @Column(nullable = false)
    public boolean active = true;

    @Column(nullable = false)
    public boolean featured = false;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    public Category category;

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Integer getStock() {
        return stock;
    }

    public Long getVersion() {
        return version;
    }

    public String getImage() {
        return image;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isFeatured() {
        return featured;
    }

    public Category getCategory() {
        return category;
    }
}
