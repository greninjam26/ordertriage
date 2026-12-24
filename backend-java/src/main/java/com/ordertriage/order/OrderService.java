package com.ordertriage.order;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ordertriage.inventory.Inventory;
import com.ordertriage.inventory.InventoryRepository;
import com.ordertriage.tenant.CurrentTenant;

@Service
public class OrderService {

    private static final Sort NEWEST_FIRST = Sort.by("placedAt", "id").descending();

    private final OrderRepository orders;
    private final OrderItemRepository orderItems;
    private final CurrentTenant currentTenant;
    private final InventoryRepository inventory;

    public OrderService(
            OrderRepository orders,
            OrderItemRepository orderItems,
            CurrentTenant currentTenant,
            InventoryRepository inventory) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.currentTenant = currentTenant;
        this.inventory = inventory;
    }

    @Transactional(readOnly = true)
    public Page<OrderSummary> search(OrderStatus status, String search, int page, int size) {
        return orders
                .search(currentTenant.id(), status, search.strip(), PageRequest.of(page, size, NEWEST_FIRST))
                .map(OrderSummary::from);
    }

    @Transactional(readOnly = true)
    public OrderDetails get(Long id) {
        Long tenantId = currentTenant.id();

        Order order = orders.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new OrderNotFoundException(id));

        List<OrderItem> items = orderItems.findByTenantIdAndOrderId(tenantId, id);

        return OrderDetails.from(order, items);
    }

    @Transactional(readOnly = true)
    public List<ItemStock> getStock(Long id) {
        Long tenantId = currentTenant.id();

        orders.findByTenantIdAndId(tenantId, id)
                .orElseThrow(() -> new OrderNotFoundException(id));

        List<OrderItem> items = orderItems.findByTenantIdAndOrderId(tenantId, id);

        List<Long> productIds = items.stream()
                .map(item -> item.getProduct().getId())
                .toList();

        Map<Long, List<Inventory>> stockByProduct = inventory
                .findByTenantIdAndProductIdIn(tenantId, productIds).stream()
                .collect(Collectors.groupingBy(stock -> stock.getProductId()));

        return items.stream()
                .map(item -> ItemStock.from(item,
                        stockByProduct.getOrDefault(item.getProduct().getId(), List.of())))
                .toList();
    }
}