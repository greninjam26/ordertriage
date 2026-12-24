package com.ordertriage.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ordertriage.tenant.CurrentTenant;

@Service
public class OrderService {

    private static final Sort NEWEST_FIRST = Sort.by("placedAt", "id").descending();

    private final OrderRepository orders;
    private final CurrentTenant currentTenant;

    public OrderService(OrderRepository orders, CurrentTenant currentTenant) {
        this.orders = orders;
        this.currentTenant = currentTenant;
    }

    @Transactional(readOnly = true)
    public Page<OrderSummary> search(OrderStatus status, String search, int page, int size) {
        return orders
                .search(currentTenant.id(), status, search.strip(), PageRequest.of(page, size, NEWEST_FIRST))
                .map(OrderSummary::from);
    }
}