package com.stockroom.web;

import com.stockroom.model.Category;
import com.stockroom.model.Product;
import com.stockroom.model.Role;
import com.stockroom.model.RoleDefinition;
import com.stockroom.repo.CategoryRepository;
import com.stockroom.repo.ProductRepository;
import com.stockroom.repo.RoleRepository;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

/**
 * Seeds required role rows and initial catalog entries when the database is empty.
 */
@Configuration
public class DemoCatalogInitializer {

    @Bean
    @Order(1)
    CommandLineRunner seedRolesAndCatalog(
            RoleRepository roles,
            CategoryRepository categories,
            ProductRepository products) {
        return args -> {
            for (Role role : Role.values()) {
                roles.findByName(role).orElseGet(() -> roles.save(new RoleDefinition(role)));
            }

            Category audio = ensureCategory(categories, "Audio", "Sound for every day");
            Category carry = ensureCategory(categories, "Carry", "Everyday bags and essentials");
            Category workspace = ensureCategory(categories, "Workspace", "Useful things for focused work");
            ensureCategory(categories, "Home", "Useful objects for the home");
            ensureCategory(categories, "Stationery", "Paper goods for plans and ideas");
            ensureCategory(categories, "Accessories", "Small everyday essentials");
            ensureCategory(categories, "Travel", "Useful companions for getting away");

            if (products.count() > 0) {
                return;
            }

            createProduct(products, "Studio Headphones", "Warm, detailed sound with all-day comfort.", "149.00", 24, audio);
            createProduct(products, "Everyday Tote", "A durable canvas carryall for daily essentials.", "58.00", 18, carry);
            createProduct(products, "Desk Lamp Mini", "Soft, adjustable light for focused work.", "86.00", 12, workspace);
            createProduct(products, "Field Notebook Set", "Three recycled-paper notebooks. Ideas welcome.", "24.00", 40, workspace);
            createProduct(products, "Wireless Speaker", "Pocket-sized sound with a surprisingly full voice.", "119.00", 9, audio);
            createProduct(products, "Weekender Pack", "A lightweight bag for short trips and long days.", "132.00", 7, carry);
        };
    }

    private Category ensureCategory(CategoryRepository repo, String name, String description) {
        return repo.findByNameIgnoreCase(name).orElseGet(() -> {
            Category category = new Category();
            category.name = name;
            category.description = description;
            return repo.save(category);
        });
    }

    private void createProduct(
            ProductRepository repo,
            String name,
            String description,
            String price,
            int stock,
            Category category) {
        Product product = new Product();
        product.name = name;
        product.description = description;
        product.price = new BigDecimal(price);
        product.stock = stock;
        product.category = category;
        product.active = true;
        repo.save(product);
    }
}
