package com.ordertriage.order;

import java.time.Instant;

public record OrderSummary(
        Long id,
        String orderNumber,
        String customerName,
        OrderStatus status,
        String holdReason,
        Instant placedAt) {

    static OrderSummary from(Order order) {
        return new OrderSummary(
                order.getId(),
                order.getExternalOrderId(),
                order.getCustomer().getName(),
                order.getStatus(),
                order.getHoldReason(),
                order.getPlacedAt());
    }
}