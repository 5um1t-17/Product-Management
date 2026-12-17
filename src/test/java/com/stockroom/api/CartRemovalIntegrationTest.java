package com.stockroom.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.stockroom.model.AppUser;
import com.stockroom.model.Cart;
import com.stockroom.model.CartItem;
import com.stockroom.model.Category;
import com.stockroom.model.Product;
import com.stockroom.model.Role;
import com.stockroom.model.RoleDefinition;
import com.stockroom.repo.CartItemRepository;
import com.stockroom.repo.CartRepository;
import com.stockroom.repo.CategoryRepository;
import com.stockroom.repo.ProductRepository;
import com.stockroom.repo.RoleRepository;
import com.stockroom.repo.UserRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CartRemovalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoleRepository roles;

    @Autowired
    private UserRepository users;

    @Autowired
    private CategoryRepository categories;

    @Autowired
    private ProductRepository products;

    @Autowired
    private CartRepository carts;

    @Autowired
    private CartItemRepository cartItems;

    @Test
    void faviconRoutesToThePublishedSvgIcon() throws Exception {
        mockMvc.perform(get("/favicon.ico"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/favicon.svg"));

        mockMvc.perform(get("/favicon.svg"))
                .andExpect(status().isOk());
    }

    @Test
    void userCanRemoveOwnCartItem() throws Exception {
        String unique = UUID.randomUUID().toString();
        RoleDefinition userRole = roles.findByName(Role.USER)
                .orElseGet(() -> roles.save(new RoleDefinition(Role.USER)));

        AppUser buyer = new AppUser();
        buyer.name = "Cart Buyer";
        buyer.email = "cart-" + unique + "@example.com";
        buyer.password = "unused-test-password";
        buyer.role = userRole;
        buyer = users.saveAndFlush(buyer);

        Category category = new Category();
        category.name = "Cart " + unique;
        category = categories.saveAndFlush(category);

        Product product = new Product();
        product.name = "Cart item " + unique;
        product.description = "A product for cart removal tests.";
        product.price = new BigDecimal("15.00");
        product.stock = 5;
        product.category = category;
        product = products.saveAndFlush(product);

        Cart cart = new Cart();
        cart.user = buyer;
        cart = carts.saveAndFlush(cart);

        CartItem item = new CartItem();
        item.cart = cart;
        item.product = product;
        item.quantity = 1;
        item = cartItems.saveAndFlush(item);

        mockMvc.perform(delete("/api/cart/{id}", item.id)
                        .with(user(buyer.email).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Cart item removed"));

        org.assertj.core.api.Assertions.assertThat(cartItems.existsById(item.id)).isFalse();
    }

    @Test
    void decreasingQuantityToZeroRemovesOwnCartItem() throws Exception {
        String unique = UUID.randomUUID().toString();
        RoleDefinition userRole = roles.findByName(Role.USER)
                .orElseGet(() -> roles.save(new RoleDefinition(Role.USER)));
        AppUser buyer = createUser(userRole, "decrement-" + unique + "@example.com");

        Category category = new Category();
        category.name = "Decrement " + unique;
        category = categories.saveAndFlush(category);
        Product product = new Product();
        product.name = "Decrement item " + unique;
        product.price = new BigDecimal("15.00");
        product.stock = 5;
        product.category = category;
        product = products.saveAndFlush(product);
        Cart cart = new Cart();
        cart.user = buyer;
        cart = carts.saveAndFlush(cart);
        CartItem item = new CartItem();
        item.cart = cart;
        item.product = product;
        item.quantity = 1;
        item = cartItems.saveAndFlush(item);

        mockMvc.perform(patch("/api/cart/{id}", item.id)
                        .with(user(buyer.email).roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Cart updated"));

        org.assertj.core.api.Assertions.assertThat(cartItems.existsById(item.id)).isFalse();
    }

    @Test
    void userCanSetCartItemQuantityAboveOne() throws Exception {
        String unique = UUID.randomUUID().toString();
        RoleDefinition userRole = roles.findByName(Role.USER)
                .orElseGet(() -> roles.save(new RoleDefinition(Role.USER)));
        AppUser buyer = createUser(userRole, "quantity-" + unique + "@example.com");

        Category category = new Category();
        category.name = "Quantity " + unique;
        category = categories.saveAndFlush(category);
        Product product = new Product();
        product.name = "Quantity item " + unique;
        product.price = new BigDecimal("12.00");
        product.stock = 10;
        product.category = category;
        product = products.saveAndFlush(product);
        Cart cart = new Cart();
        cart.user = buyer;
        cart = carts.saveAndFlush(cart);
        CartItem item = new CartItem();
        item.cart = cart;
        item.product = product;
        item.quantity = 1;
        item = cartItems.saveAndFlush(item);

        mockMvc.perform(patch("/api/cart/{id}", item.id)
                        .with(user(buyer.email).roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Cart updated"));

        mockMvc.perform(get("/api/cart").with(user(buyer.email).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].quantity").value(7));
    }

    @Test
    void userCannotRemoveAnotherUsersCartItem() throws Exception {
        String unique = UUID.randomUUID().toString();
        RoleDefinition userRole = roles.findByName(Role.USER)
                .orElseGet(() -> roles.save(new RoleDefinition(Role.USER)));
        AppUser owner = createUser(userRole, "owner-" + unique + "@example.com");
        AppUser other = createUser(userRole, "other-" + unique + "@example.com");

        Category category = new Category();
        category.name = "Cart ownership " + unique;
        category = categories.saveAndFlush(category);
        Product product = new Product();
        product.name = "Owned cart item " + unique;
        product.price = new BigDecimal("15.00");
        product.stock = 5;
        product.category = category;
        product = products.saveAndFlush(product);
        Cart cart = new Cart();
        cart.user = owner;
        cart = carts.saveAndFlush(cart);
        CartItem item = new CartItem();
        item.cart = cart;
        item.product = product;
        item.quantity = 1;
        item = cartItems.saveAndFlush(item);

        mockMvc.perform(delete("/api/cart/{id}", item.id)
                        .with(user(other.email).roles("USER")))
                .andExpect(status().isNotFound());

        org.assertj.core.api.Assertions.assertThat(cartItems.existsById(item.id)).isTrue();
    }

    private AppUser createUser(RoleDefinition role, String email) {
        AppUser user = new AppUser();
        user.name = "Cart Test User";
        user.email = email;
        user.password = "unused-test-password";
        user.role = role;
        return users.saveAndFlush(user);
    }
}
