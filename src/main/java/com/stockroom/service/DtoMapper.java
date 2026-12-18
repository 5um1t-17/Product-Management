package com.stockroom.service;

import com.stockroom.dto.Dtos.AddressView;
import com.stockroom.dto.Dtos.CartItemView;
import com.stockroom.dto.Dtos.CategoryView;
import com.stockroom.dto.Dtos.OrderLineView;
import com.stockroom.dto.Dtos.OrderView;
import com.stockroom.dto.Dtos.ProductView;
import com.stockroom.dto.Dtos.UserView;
import com.stockroom.model.Address;
import com.stockroom.model.AppUser;
import com.stockroom.model.CartItem;
import com.stockroom.model.Category;
import com.stockroom.model.CustomerOrder;
import com.stockroom.model.OrderItem;
import com.stockroom.model.Product;
import java.math.BigDecimal;
import java.util.List;

/**
 * Shared mapping helpers converting JPA entities into API DTO views.
 */
final class DtoMapper {

    private DtoMapper() {}

    static UserView toUserView(AppUser user) {
        return new UserView(user.id, user.name, user.email, user.role.name);
    }

    static CategoryView toCategoryView(Category category) {
        if (category == null) {
            return null;
        }
        return new CategoryView(category.id, category.name, category.description);
    }

    static ProductView toProductView(Product product) {
        return new ProductView(
            product.id,
            product.name,
            product.description,
            product.price,
            product.stock,
            product.image,
            product.active,
            toCategoryView(product.category),
            product.featured,
            product.imageScale,
            product.imagePositionX,
            product.imagePositionY,
            product.radarImageScale,
            product.radarImagePositionX,
            product.radarImagePositionY
        );
    }

    static CartItemView toCartItemView(CartItem item) {
        BigDecimal lineTotal = item.product.price.multiply(BigDecimal.valueOf(item.quantity));
        return new CartItemView(item.id, item.quantity, lineTotal, toProductView(item.product));
    }

    static AddressView toAddressView(Address address) {
        return new AddressView(
            address.id,
            address.label,
            address.line1,
            address.city,
            address.region,
            address.postalCode,
            address.country
        );
    }

    static OrderLineView toOrderLineView(OrderItem item) {
        BigDecimal lineTotal = item.price.multiply(BigDecimal.valueOf(item.quantity));
        Long productId = item.product != null ? item.product.id : null;
        return new OrderLineView(productId, item.productName, item.price, item.quantity, lineTotal);
    }

    static OrderView toOrderView(CustomerOrder order, List<OrderItem> items) {
        List<OrderLineView> lines = items.stream().map(DtoMapper::toOrderLineView).toList();
        return new OrderView(
            order.id,
            order.user.id,
            order.status.name(),
            order.total,
            order.createdAt,
            toAddressView(order.address),
            lines
        );
    }
}
