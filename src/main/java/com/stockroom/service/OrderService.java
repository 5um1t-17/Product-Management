package com.stockroom.service;

import com.stockroom.dto.Dtos.CheckoutRequest;
import com.stockroom.dto.Dtos.OrderView;
import com.stockroom.exception.CartValidationException;
import com.stockroom.exception.InsufficientInventoryException;
import com.stockroom.exception.ResourceNotFoundException;
import com.stockroom.exception.UnauthorizedOperationException;
import com.stockroom.model.Address;
import com.stockroom.model.AppUser;
import com.stockroom.model.CartItem;
import com.stockroom.model.CustomerOrder;
import com.stockroom.model.OrderItem;
import com.stockroom.model.OrderStatus;
import com.stockroom.model.Product;
import com.stockroom.model.Role;
import com.stockroom.repo.AddressRepository;
import com.stockroom.repo.CartItemRepository;
import com.stockroom.repo.CartRepository;
import com.stockroom.repo.OrderItemRepository;
import com.stockroom.repo.OrderRepository;
import com.stockroom.repo.ProductRepository;
import com.stockroom.repo.UserRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles transactional checkout, mandatory pre-payment cart/inventory validation, and order queries.
 */
@Service
public class OrderService {

    private final UserRepository users;
    private final CartRepository carts;
    private final CartItemRepository cartItems;
    private final ProductRepository products;
    private final AddressRepository addresses;
    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final EntityManager entityManager;

    public OrderService(
            UserRepository users,
            CartRepository carts,
            CartItemRepository cartItems,
            ProductRepository products,
            AddressRepository addresses,
            OrderRepository orders,
            OrderItemRepository orderItems,
            EntityManager entityManager) {
        this.users = users;
        this.carts = carts;
        this.cartItems = cartItems;
        this.products = products;
        this.addresses = addresses;
        this.orders = orders;
        this.orderItems = orderItems;
        this.entityManager = entityManager;
    }

    /**
     * Validates cart items and inventory under row-level locks before payment and order creation.
     */
    @Transactional
    public OrderView checkout(Long userId, CheckoutRequest request) {
        Long cartId = carts.lockForUser(userId);
        if (cartId == null) {
            throw new CartValidationException("Your cart is empty", List.of("Your cart is empty"));
        }

        List<CartItem> items = cartItems.findByCartIdOrderByProductIdAsc(cartId);
        if (items.isEmpty()) {
            throw new CartValidationException("Your cart is empty", List.of("Your cart is empty"));
        }

        Address deliveryAddress = addresses.findByIdAndUserId(request.addressId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery address not found"));

        // Lock inventory rows in ascending productId order to prevent deadlocks and read committed stock.
        for (CartItem item : items) {
            products.lockInventoryRow(item.product.id);
            entityManager.refresh(item.product);
        }

        // Mandatory cart validation before payment.
        BigDecimal total = validateItemsBeforePayment(items);

        // Payment authorization executes only after cart and inventory validation succeeds.
        authorizePayment(userId, total);

        AppUser user = users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        CustomerOrder order = new CustomerOrder();
        order.user = user;
        order.address = deliveryAddress;
        order.status = OrderStatus.PLACED;
        order.total = total;
        order = orders.save(order);

        List<OrderItem> savedLines = new ArrayList<>(items.size());
        for (CartItem item : items) {
            Product product = item.product;

            OrderItem line = new OrderItem();
            line.order = order;
            line.product = product;
            line.productName = product.name;
            line.price = product.price;
            line.quantity = item.quantity;
            savedLines.add(orderItems.save(line));

            product.stock = product.stock - item.quantity;
            products.save(product);
        }

        cartItems.deleteAll(items);
        return DtoMapper.toOrderView(order, savedLines);
    }

    @Transactional(readOnly = true)
    public List<OrderView> listOrders(Long userId, Role role) {
        List<CustomerOrder> list = role == Role.SUPER_ADMIN
                ? orders.findAllByOrderByCreatedAtDesc()
                : orders.findByUserIdOrderByCreatedAtDesc(userId);
        return toOrderViews(list);
    }

    @Transactional(readOnly = true)
    public List<OrderView> listAllOrders() {
        return toOrderViews(orders.findAllByOrderByCreatedAtDesc());
    }

    @Transactional(readOnly = true)
    public OrderView getOrder(Long userId, Role role, Long orderId) {
        CustomerOrder order = orders.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        if (role != Role.SUPER_ADMIN && !order.user.id.equals(userId)) {
            throw new UnauthorizedOperationException("You cannot view another user's order");
        }
        List<OrderItem> lines = orderItems.findByOrderIdOrderByIdAsc(order.id);
        return DtoMapper.toOrderView(order, lines);
    }

    @Transactional
    public OrderView updateOrderStatus(Long orderId, OrderStatus status) {
        CustomerOrder order = orders.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        order.status = status;
        order = orders.save(order);
        List<OrderItem> lines = orderItems.findByOrderIdOrderByIdAsc(order.id);
        return DtoMapper.toOrderView(order, lines);
    }

    private BigDecimal validateItemsBeforePayment(List<CartItem> items) {
        List<String> stockErrors = new ArrayList<>();
        List<String> availabilityErrors = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (CartItem item : items) {
            Product product = item.product;
            if (!product.active) {
                availabilityErrors.add("Product '" + product.name + "' is disabled");
                continue;
            }
            int available = product.stock == null ? 0 : product.stock;
            if (available < item.quantity) {
                stockErrors.add(
                    "Insufficient inventory for '" + product.name + "': requested "
                        + item.quantity + ", available " + available
                );
                continue;
            }
            total = total.add(product.price.multiply(BigDecimal.valueOf(item.quantity)));
        }

        if (!availabilityErrors.isEmpty()) {
            List<String> combined = new ArrayList<>(availabilityErrors);
            combined.addAll(stockErrors);
            throw new CartValidationException(String.join("; ", combined), combined);
        }
        if (!stockErrors.isEmpty()) {
            throw new InsufficientInventoryException(String.join("; ", stockErrors));
        }

        return total;
    }

    private void authorizePayment(Long userId, BigDecimal total) {
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new CartValidationException("Order total must be positive", List.of("Order total must be positive"));
        }
    }

    private List<OrderView> toOrderViews(List<CustomerOrder> orderList) {
        if (orderList.isEmpty()) {
            return List.of();
        }
        List<Long> orderIds = orderList.stream().map(o -> o.id).toList();
        Map<Long, List<OrderItem>> itemsByOrderId = orderItems.findByOrderIdInOrderByIdAsc(orderIds).stream()
                .collect(Collectors.groupingBy(item -> item.order.id));
        return orderList.stream()
                .map(o -> DtoMapper.toOrderView(o, itemsByOrderId.getOrDefault(o.id, Collections.emptyList())))
                .toList();
    }
}
