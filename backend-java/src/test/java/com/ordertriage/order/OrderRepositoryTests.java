package com.ordertriage.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.ordertriage.TestcontainersConfiguration;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class OrderRepositoryTests {

    @Autowired
    private OrderRepository orders;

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
    }

    @Test
    void findsAnOrder() {
        Order order = orders.findByTenantIdAndId(cardStoreId, orderId).orElseThrow();

        assertThat(order.getExternalOrderId()).isEqualTo("1001");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    void doesNotFindAnotherTenantsOrder() {
        assertThat(orders.findByTenantIdAndId(sneakerShopId, orderId)).isEmpty();
    }

    private Long insert(String sql, Object... values) {
        return jdbc.queryForObject(sql, Long.class, values);
    }
}