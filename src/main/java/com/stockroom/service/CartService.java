package com.stockroom.service;

import com.stockroom.dto.Dtos.AddCartItemRequest;
import com.stockroom.dto.Dtos.CartItemView;
import com.stockroom.dto.Dtos.CartValidationView;
import com.stockroom.exception.BusinessException;
import com.stockroom.exception.InsufficientInventoryException;
import com.stockroom.exception.ResourceNotFoundException;
import com.stockroom.model.AppUser;
import com.stockroom.model.Cart;
import com.stockroom.model.CartItem;
import com.stockroom.model.Product;
import com.stockroom.repo.CartItemRepository;
import com.stockroom.repo.CartRepository;
import com.stockroom.repo.ProductRepository;
import com.stockroom.repo.UserRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages per-user shopping cart items and pre-payment cart validation.
 */
@Service
public class CartService {

    private final CartRepository carts;
    private final CartItemRepository cartItems;
    private final ProductRepository products;
    private final UserRepository users;

    public CartService(
            CartRepository carts,
            CartItemRepository cartItems,
            ProductRepository products,
            UserRepository users) {
        this.carts = carts;
        this.cartItems = cartItems;
        this.products = products;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<CartItemView> getCart(Long userId) {
        Cart cart = carts.findByUserId(userId);
        if (cart == null) {
            return List.of();
        }
        return cartItems.findByCartIdOrderByIdAsc(cart.id).stream()
                .map(DtoMapper::toCartItemView)
                .toList();
    }

    @Transactional
    public CartItemView addItem(Long userId, AddCartItemRequest request) {
        Product product = products.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + request.productId()));
        if (!product.active) {
            throw BusinessException.invalid("Product '" + product.name + "' is currently unavailable");
        }

        Cart cart = getOrCreateCart(userId);
        CartItem item = cartItems.findByCartIdAndProductId(cart.id, product.id)
                .orElseGet(() -> {
                    CartItem created = new CartItem();
                    created.cart = cart;
                    created.product = product;
                    created.quantity = 0;
                    return created;
                });

        int requestedTotal = item.quantity + request.quantity();
        if (product.stock == null || product.stock < requestedTotal) {
            throw new InsufficientInventoryException(
                "Insufficient inventory for '" + product.name + "': requested "
                    + requestedTotal + ", available " + (product.stock == null ? 0 : product.stock)
            );
        }

        item.quantity = requestedTotal;
        return DtoMapper.toCartItemView(cartItems.save(item));
    }

    @Transactional
    public void updateQuantity(Long userId, Long cartItemId, int quantity) {
        if (quantity <= 0) {
            if (cartItems.deleteOwnedItem(cartItemId, userId) == 0) {
                throw new ResourceNotFoundException("Cart item not found");
            }
            return;
        }

        CartItem item = findOwnedCartItem(userId, cartItemId);
        Product product = item.product;
        if (!product.active) {
            throw BusinessException.invalid("Product '" + product.name + "' is currently unavailable");
        }
        if (product.stock == null || product.stock < quantity) {
            throw new InsufficientInventoryException(
                "Insufficient inventory for '" + product.name + "': requested "
                    + quantity + ", available " + (product.stock == null ? 0 : product.stock)
            );
        }
        item.quantity = quantity;
        cartItems.save(item);
    }

    @Transactional
    public void removeItem(Long userId, Long cartItemId) {
        if (cartItems.deleteOwnedItem(cartItemId, userId) == 0) {
            throw new ResourceNotFoundException("Cart item not found");
        }
    }

    @Transactional
    public void clearCart(Long userId) {
        Cart cart = carts.findByUserId(userId);
        if (cart != null) {
            cartItems.deleteByCartId(cart.id);
        }
    }

    @Transactional(readOnly = true)
    public CartValidationView validateCart(Long userId) {
        Cart cart = carts.findByUserId(userId);
        if (cart == null) {
            return new CartValidationView(false, BigDecimal.ZERO, List.of("Your cart is empty"));
        }
        List<CartItem> items = cartItems.findByCartIdOrderByProductIdAsc(cart.id);
        if (items.isEmpty()) {
            return new CartValidationView(false, BigDecimal.ZERO, List.of("Your cart is empty"));
        }

        List<String> errors = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (CartItem item : items) {
            Product product = item.product;
            if (!product.active) {
                errors.add("Product '" + product.name + "' is currently disabled");
                continue;
            }
            int available = product.stock == null ? 0 : product.stock;
            if (available < item.quantity) {
                errors.add(
                    "Insufficient inventory for '" + product.name + "': requested "
                        + item.quantity + ", available " + available
                );
                continue;
            }
            total = total.add(product.price.multiply(BigDecimal.valueOf(item.quantity)));
        }

        return new CartValidationView(errors.isEmpty(), total, errors);
    }

    private Cart getOrCreateCart(Long userId) {
        Cart existing = carts.findByUserId(userId);
        if (existing != null) {
            return existing;
        }
        AppUser user = users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Cart cart = new Cart();
        cart.user = user;
        return carts.save(cart);
    }

    private CartItem findOwnedCartItem(Long userId, Long cartItemId) {
        CartItem item = cartItems.findById(cartItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        if (!item.cart.user.id.equals(userId)) {
            throw new ResourceNotFoundException("Cart item not found");
        }
        return item;
    }
}
