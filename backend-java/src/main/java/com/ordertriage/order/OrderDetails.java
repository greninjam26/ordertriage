package com.ordertriage.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderDetails(
        Long id,
        String orderNumber,
        String customerName,
        OrderStatus status,
        String holdReason,
        Instant placedAt,
        List<Item> items) {

    public record Item(
            String sku,
            String productName,
            int quantity,
            BigDecimal unitPrice,
            String reservedWarehouse) {

        static Item from(OrderItem item) {
            return new Item(
                    item.getProduct().getSku(),
                    item.getProduct().getName(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getReservedWarehouse());
        }
    }

    static OrderDetails from(Order order, List<OrderItem> items) {
        return new OrderDetails(
                order.getId(),
                order.getExternalOrderId(),
                order.getCustomer().getName(),
                order.getStatus(),
                order.getHoldReason(),
                order.getPlacedAt(),
                items.stream().map(Item::from).toList());
    }
}