package com.stockroom.dto;

import com.stockroom.model.OrderStatus;
import com.stockroom.model.Role;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Request and response DTO contracts for the Stockroom REST API.
 */
public final class Dtos {

    private Dtos() {}

    public record SignupRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 255, message = "Name must be at most 255 characters")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255, message = "Email must be at most 255 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        String password
    ) {}

    public record LoginRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        String email,

        @NotBlank(message = "Password is required")
        String password
    ) {}

    public record UserView(Long id, String name, String email, Role role) {}

    public record AuthView(String token, UserView user) {}

    public record CreateUserRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 255)
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72)
        String password,

        @NotNull(message = "Role is required")
        Role role
    ) {}

    public record UpdateUserRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 255)
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255)
        String email
    ) {}

    public record RoleUpdateRequest(@NotNull(message = "Role is required") Role role) {}

    public record CategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(max = 255, message = "Category name must be at most 255 characters")
        String name,

        @Size(max = 255, message = "Description must be at most 255 characters")
        String description
    ) {}

    public record CategoryView(Long id, String name, String description) {}

    public record ProductRequest(
        @NotBlank(message = "Product name is required")
        @Size(max = 255)
        String name,

        @Size(max = 5000)
        String description,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than zero")
        @Digits(integer = 8, fraction = 2)
        BigDecimal price,

        @NotNull(message = "Stock quantity is required")
        @Min(value = 0, message = "Stock quantity cannot be negative")
        Integer stock,

        @NotNull(message = "Category id is required")
        Long categoryId,

        @Size(max = 2048)
        String image,

        Boolean active,
        Boolean featured,
        @Min(value = 50, message = "Image scale must be between 50 and 200")
        @Max(value = 200, message = "Image scale must be between 50 and 200")
        Integer imageScale,
        @Min(value = -50, message = "Horizontal image position must be between -50 and 50")
        @Max(value = 50, message = "Horizontal image position must be between -50 and 50")
        Integer imagePositionX,
        @Min(value = -50, message = "Vertical image position must be between -50 and 50")
        @Max(value = 50, message = "Vertical image position must be between -50 and 50")
        Integer imagePositionY,
        @Min(value = 50, message = "Radar image scale must be between 50 and 200")
        @Max(value = 200, message = "Radar image scale must be between 50 and 200")
        Integer radarImageScale,
        @Min(value = -50, message = "Radar horizontal position must be between -50 and 50")
        @Max(value = 50, message = "Radar horizontal position must be between -50 and 50")
        Integer radarImagePositionX,
        @Min(value = -50, message = "Radar vertical position must be between -50 and 50")
        @Max(value = 50, message = "Radar vertical position must be between -50 and 50")
        Integer radarImagePositionY
    ) {}

    public record ProductUpdateRequest(
        @Size(min = 1, max = 255, message = "Product name cannot be empty")
        String name,

        @Size(max = 5000)
        String description,

        @DecimalMin(value = "0.01", message = "Price must be greater than zero")
        @Digits(integer = 8, fraction = 2)
        BigDecimal price,

        @Min(value = 0, message = "Stock quantity cannot be negative")
        Integer stock,

        Long categoryId,

        @Size(max = 2048)
        String image,

        Boolean active,
        Boolean featured,
        @Min(value = 50, message = "Image scale must be between 50 and 200")
        @Max(value = 200, message = "Image scale must be between 50 and 200")
        Integer imageScale,
        @Min(value = -50, message = "Horizontal image position must be between -50 and 50")
        @Max(value = 50, message = "Horizontal image position must be between -50 and 50")
        Integer imagePositionX,
        @Min(value = -50, message = "Vertical image position must be between -50 and 50")
        @Max(value = 50, message = "Vertical image position must be between -50 and 50")
        Integer imagePositionY,
        @Min(value = 50, message = "Radar image scale must be between 50 and 200")
        @Max(value = 200, message = "Radar image scale must be between 50 and 200")
        Integer radarImageScale,
        @Min(value = -50, message = "Radar horizontal position must be between -50 and 50")
        @Max(value = 50, message = "Radar horizontal position must be between -50 and 50")
        Integer radarImagePositionX,
        @Min(value = -50, message = "Radar vertical position must be between -50 and 50")
        @Max(value = 50, message = "Radar vertical position must be between -50 and 50")
        Integer radarImagePositionY
    ) {}

    public record ProductPriceRequest(
        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than zero")
        @Digits(integer = 8, fraction = 2)
        BigDecimal price
    ) {}

    public record InventoryUpdateRequest(
        @NotNull(message = "Quantity is required")
        @Min(value = 0, message = "Quantity cannot be negative")
        Integer quantity
    ) {}

    public record ProductStatusRequest(@NotNull(message = "Active flag is required") Boolean active) {}

    public record ProductCategoryRequest(@NotNull(message = "Category id is required") Long categoryId) {}

    public record ProductView(
        Long id,
        String name,
        String description,
        BigDecimal price,
        Integer stock,
        String image,
        boolean active,
        CategoryView category,
        boolean featured,
        Integer imageScale,
        Integer imagePositionX,
        Integer imagePositionY,
        Integer radarImageScale,
        Integer radarImagePositionX,
        Integer radarImagePositionY
    ) {}

    public record ProductRatingRequest(
        @NotNull(message = "Rating is required")
        @Min(value = 1, message = "Rating must be between 1 and 5")
        @Max(value = 5, message = "Rating must be between 1 and 5")
        Integer rating
    ) {}

    public record ProductRatingSummary(
        BigDecimal averageRating,
        long ratingCount,
        Integer userRating,
        boolean eligibleToRate,
        String stars
    ) {}

    public record AddCartItemRequest(
        @NotNull(message = "Product id is required")
        Long productId,

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        @Max(value = 1000000, message = "Quantity is too large")
        Integer quantity
    ) {}

    public record UpdateCartItemRequest(
        @NotNull(message = "Quantity is required")
        @Min(value = 0, message = "Quantity cannot be negative")
        @Max(value = 1000000, message = "Quantity is too large")
        Integer quantity
    ) {}

    public record CartItemView(Long id, int quantity, BigDecimal lineTotal, ProductView product) {}

    public record CartValidationView(boolean valid, BigDecimal total, List<String> errors) {}

    public record AddressRequest(
        @Size(max = 255)
        String label,

        @NotBlank(message = "Street address is required")
        @Size(max = 255)
        String line1,

        @NotBlank(message = "City is required")
        @Size(max = 255)
        String city,

        @Size(max = 255)
        String region,

        @Size(max = 32)
        String postalCode,

        @Size(max = 100)
        String country
    ) {}

    public record AddressView(
        Long id,
        String label,
        String line1,
        String city,
        String region,
        String postalCode,
        String country
    ) {}

    public record CheckoutRequest(@NotNull(message = "Delivery address id is required") Long addressId) {}

    public record OrderLineView(
        Long productId,
        String productName,
        BigDecimal price,
        int quantity,
        BigDecimal lineTotal
    ) {}

    public record OrderView(
        Long id,
        Long userId,
        String status,
        BigDecimal total,
        Instant createdAt,
        AddressView address,
        List<OrderLineView> items
    ) {}

    public record OrderStatusRequest(@NotNull(message = "Order status is required") OrderStatus status) {}

    public record ApiMessage(boolean ok, String message) {}

    public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors,
        List<String> errors
    ) {}
}
