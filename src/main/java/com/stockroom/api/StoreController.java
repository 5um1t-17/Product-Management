package com.stockroom.api;

import com.stockroom.dto.Dtos.AddCartItemRequest;
import com.stockroom.dto.Dtos.AddressRequest;
import com.stockroom.dto.Dtos.AddressView;
import com.stockroom.dto.Dtos.ApiMessage;
import com.stockroom.dto.Dtos.CartItemView;
import com.stockroom.dto.Dtos.CartValidationView;
import com.stockroom.dto.Dtos.CheckoutRequest;
import com.stockroom.dto.Dtos.OrderView;
import com.stockroom.dto.Dtos.UpdateCartItemRequest;
import com.stockroom.dto.Dtos.UserView;
import com.stockroom.service.AddressService;
import com.stockroom.service.AuthService;
import com.stockroom.service.CartService;
import com.stockroom.service.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for authenticated cart operations, delivery addresses, checkout, and order history.
 */
@RestController
@RequestMapping("/api")
public class StoreController {

    private final AuthService authService;
    private final CartService cartService;
    private final AddressService addressService;
    private final OrderService orderService;

    public StoreController(
            AuthService authService,
            CartService cartService,
            AddressService addressService,
            OrderService orderService) {
        this.authService = authService;
        this.cartService = cartService;
        this.addressService = addressService;
        this.orderService = orderService;
    }

    @GetMapping("/cart")
    public List<CartItemView> getCart(Authentication authentication) {
        return cartService.getCart(currentUserId(authentication));
    }

    @PostMapping("/cart")
    @ResponseStatus(HttpStatus.CREATED)
    public CartItemView addToCart(
            Authentication authentication,
            @Valid @RequestBody AddCartItemRequest request) {
        return cartService.addItem(currentUserId(authentication), request);
    }

    @PatchMapping("/cart/{id}")
    public ApiMessage updateCartItem(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody UpdateCartItemRequest request) {
        cartService.updateQuantity(currentUserId(authentication), id, request.quantity());
        return new ApiMessage(true, "Cart updated");
    }

    @DeleteMapping("/cart/{id}")
    public ApiMessage removeCartItem(
            Authentication authentication,
            @PathVariable Long id) {
        cartService.removeItem(currentUserId(authentication), id);
        return new ApiMessage(true, "Cart item removed");
    }

    @DeleteMapping("/cart")
    public ApiMessage clearCart(Authentication authentication) {
        cartService.clearCart(currentUserId(authentication));
        return new ApiMessage(true, "Cart cleared");
    }

    @PostMapping("/cart/validate")
    public CartValidationView validateCart(Authentication authentication) {
        return cartService.validateCart(currentUserId(authentication));
    }

    @GetMapping("/addresses")
    public List<AddressView> listAddresses(Authentication authentication) {
        return addressService.listAddresses(currentUserId(authentication));
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressView addAddress(
            Authentication authentication,
            @Valid @RequestBody AddressRequest request) {
        return addressService.addAddress(currentUserId(authentication), request);
    }

    @DeleteMapping("/addresses/{id}")
    public ApiMessage deleteAddress(
            Authentication authentication,
            @PathVariable Long id) {
        addressService.deleteAddress(currentUserId(authentication), id);
        return new ApiMessage(true, "Address deleted");
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderView checkout(
            Authentication authentication,
            @Valid @RequestBody CheckoutRequest request) {
        return orderService.checkout(currentUserId(authentication), request);
    }

    @GetMapping("/orders")
    public List<OrderView> listOrders(Authentication authentication) {
        UserView user = authService.getCurrentUser(authentication.getName());
        return orderService.listOrders(user.id(), user.role());
    }

    @GetMapping("/orders/{id}")
    public OrderView getOrder(
            Authentication authentication,
            @PathVariable Long id) {
        UserView user = authService.getCurrentUser(authentication.getName());
        return orderService.getOrder(user.id(), user.role(), id);
    }

    private Long currentUserId(Authentication authentication) {
        return authService.resolveUserId(authentication.getName());
    }
}
