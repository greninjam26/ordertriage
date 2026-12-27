package com.ordertriage.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.ordertriage.TestcontainersConfiguration;
import com.ordertriage.inventory.Inventory;
import com.ordertriage.inventory.InventoryRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class OrderRepositoryTests {

    @Autowired
    private OrderRepository orders;

    @Autowired
    private OrderItemRepository orderItems;

    @Autowired
    private InventoryRepository inventory;

    @Autowired
    private JdbcTemplate jdbc;

    private Long cardStoreId;
    private Long sneakerShopId;
    private Long orderId;

    @BeforeEach
    void addSampleOrder() {
        cardStoreId = insert("INSERT INTO business.tenants (name) VALUES ('Card Store') RETURNING id");
        sneakerShopId = insert("INSERT INTO business.tenants (name) VALUES ('Sneaker Shop') RETURNING id");

        Long customerId = insert("""
                INSERT INTO business.customers (tenant_id, name, email)
                VALUES (?, 'Leo', 'leo@example.com') RETURNING id
                """, cardStoreId);

        orderId = insert("""
                INSERT INTO business.orders
                    (tenant_id, customer_id, source, external_order_id, status, placed_at)
                VALUES (?, ?, 'DEMO', '1001', 'PAID', now()) RETURNING id
                """, cardStoreId, customerId);

        Long productId = insert("""
                INSERT INTO business.products (tenant_id, sku, name)
                VALUES (?, 'BOX-1', 'Booster Box') RETURNING id
                """, cardStoreId);

        insert("""
                INSERT INTO business.inventory (tenant_id, product_id, warehouse, on_hand, reserved)
                VALUES (?, ?, 'Toronto', 5, 4) RETURNING id
                """, cardStoreId, productId);

        insert("""
                INSERT INTO business.order_items (tenant_id, order_id, product_id, quantity, unit_price)
                VALUES (?, ?, ?, 3, 120.00) RETURNING id
                """, cardStoreId, orderId, productId);
    }

    @Test
    void findsAnOrder() {
        Order order = orders.findByTenantIdAndId(cardStoreId, orderId).orElseThrow();

        assertThat(order.getExternalOrderId()).isEqualTo("1001");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(order.getCustomer().getName()).isEqualTo("Leo");
    }

    @Test
    void doesNotFindAnotherTenantsOrder() {
        assertThat(orders.findByTenantIdAndId(sneakerShopId, orderId)).isEmpty();
    }

    @Test
    void showsWhenAnOrderNeedsMoreStockThanIsFree() {
        OrderItem item = orderItems.findByTenantIdAndOrderId(cardStoreId, orderId).getFirst();
        Inventory stock = inventory.findByTenantIdAndProductId(cardStoreId, item.getProduct().getId()).getFirst();

        assertThat(item.getProduct().getName()).isEqualTo("Booster Box");
        assertThat(item.getQuantity()).isEqualTo(3);
        assertThat(stock.getFree()).isEqualTo(1);
    }

    @Test
    void savesAnAllowedStatusChange() {
        jdbc.update("UPDATE business.orders SET status = 'ON_HOLD', hold_reason = 'Check address' WHERE id = ?",
                orderId);
        Order order = orders.findByTenantIdAndId(cardStoreId, orderId).orElseThrow();

        order.changeStatus(OrderStatus.PROCESSING);
        orders.flush();

        assertThat(savedValue("status")).isEqualTo("PROCESSING");
        assertThat(savedValue("hold_reason")).isNull();
    }

    @Test
    void rejectsAnInvalidStatusChange() {
        Order order = orders.findByTenantIdAndId(cardStoreId, orderId).orElseThrow();

        assertThatThrownBy(() -> order.changeStatus(OrderStatus.SHIPPED))
                .isInstanceOf(InvalidStatusChangeException.class)
                .hasMessage("An order cannot change from PAID to SHIPPED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
    }

    private String savedValue(String column) {
        return jdbc.queryForObject("SELECT " + column + " FROM business.orders WHERE id = ?", String.class, orderId);
    }

    private Long insert(String sql, Object... values) {
        return jdbc.queryForObject(sql, Long.class, values);
    }
}