package com.ordertriage.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OrderStatusTests {

    @ParameterizedTest
    @CsvSource({
            "CREATED, PAID",
            "CREATED, CANCELLED",
            "PAID, PROCESSING",
            "PAID, ON_HOLD",
            "PAID, CANCELLED",
            "PROCESSING, SHIPPED",
            "PROCESSING, ON_HOLD",
            "PROCESSING, CANCELLED",
            "ON_HOLD, PROCESSING",
            "ON_HOLD, CANCELLED",
            "SHIPPED, DELIVERED"
    })
    void allowsTheChangesInThePlan(OrderStatus from, OrderStatus to) {
        assertThat(from.canChangeTo(to)).isTrue();
    }

    @Test
    void blocksEveryOtherChange() {
        int allowed = 0;
        for (OrderStatus from : OrderStatus.values()) {
            for (OrderStatus to : OrderStatus.values()) {
                if (from.canChangeTo(to)) {
                    allowed++;
                }
            }
        }

        // The test above covers all 11 allowed changes, so any extra one is a mistake.
        assertThat(allowed).isEqualTo(11);
    }
}