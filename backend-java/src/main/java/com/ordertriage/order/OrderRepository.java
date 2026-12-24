package com.ordertriage.order;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByTenantIdAndId(Long tenantId, Long id);

    @EntityGraph(attributePaths = "customer")
    @Query("""
            SELECT o FROM Order o
            WHERE o.tenantId = :tenantId
              AND (:status IS NULL OR o.status = :status)
              AND (locate(lower(:search), lower(o.externalOrderId)) > 0
                   OR locate(lower(:search), lower(o.customer.name)) > 0)
            """)
    Page<Order> search(Long tenantId, OrderStatus status, String search, Pageable pageable);
}