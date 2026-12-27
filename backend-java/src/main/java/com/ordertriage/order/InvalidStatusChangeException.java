package com.ordertriage.order;

public class InvalidStatusChangeException extends RuntimeException {

    public InvalidStatusChangeException(OrderStatus from, OrderStatus to) {
        super("An order cannot change from " + from + " to " + to);
    }
}
