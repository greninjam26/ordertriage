package com.ordertriage.order;

import java.util.List;

import com.ordertriage.inventory.Inventory;

public record ItemStock(
        String sku,
        String productName,
        int needed,
        String reservedWarehouse,
        List<Warehouse> warehouses) {

    public record Warehouse(String name, int onHand, int reserved, int free) {

        static Warehouse from(Inventory stock) {
            return new Warehouse(
                    stock.getWarehouse(),
                    stock.getOnHand(),
                    stock.getReserved(),
                    stock.getFree());
        }
    }

    static ItemStock from(OrderItem item, List<Inventory> stock) {
        return new ItemStock(
                item.getProduct().getSku(),
                item.getProduct().getName(),
                item.getQuantity(),
                item.getReservedWarehouse(),
                stock.stream().map(Warehouse::from).toList());
    }
}