package com.ordertriage.order;

public enum OrderStatus {
    CREATED, PAID, PROCESSING, ON_HOLD, SHIPPED, DELIVERED, CANCELLED;

    public boolean canChangeTo(OrderStatus next) {
        // No default case, so adding a new status will not compile until its rule is
        // written.
        return switch (this) {
            case CREATED -> next == PAID || next == CANCELLED;
            case PAID -> next == PROCESSING || next == ON_HOLD || next == CANCELLED;
            case PROCESSING -> next == SHIPPED || next == ON_HOLD || next == CANCELLED;
            case ON_HOLD -> next == PROCESSING || next == CANCELLED;
            case SHIPPED -> next == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
