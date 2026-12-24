package com.ordertriage.inventory;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    List<Inventory> findByTenantIdAndProductId(Long tenantId, Long productId);

    List<Inventory> findByTenantIdAndProductIdIn(Long tenantId, List<Long> productIds);
}