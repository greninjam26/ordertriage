package com.ordertriage.order;

import java.time.Instant;

import com.ordertriage.customer.Customer;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long tenantId;
    @ManyToOne(fetch = FetchType.LAZY)
    private Customer customer;
    private String source;
    private String externalOrderId;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private String holdReason;
    private Instant placedAt;
    private Instant updatedAt;

    protected Order() {
    }

    public Long getId() {
        return id;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public Customer getCustomer() {
        return customer;
    }

    public String getSource() {
        return source;
    }

    public String getExternalOrderId() {
        return externalOrderId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public String getHoldReason() {
        return holdReason;
    }

    public Instant getPlacedAt() {
        return placedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void changeStatus(OrderStatus next) {
        if (!status.canChangeTo(next)) {
            throw new InvalidStatusChangeException(status, next);
        }

        status = next;
        // The old reason no longer applies once the order leaves ON_HOLD.
        holdReason = null;
        updatedAt = Instant.now();
    }
}
