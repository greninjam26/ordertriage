package com.ordertriage;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@Sql("file:../database/sample-data.sql")
class SampleDataTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void bothStoresHaveAnOrder1001() {
        assertThat(count("SELECT count(*) FROM business.orders WHERE external_order_id = '1001'")).isEqualTo(2);
    }

    @Test
    void oneOrderedProductHasNoInventoryRecord() {
        assertThat(count("""
                SELECT count(*)
                FROM business.order_items oi
                LEFT JOIN business.inventory i ON i.tenant_id = oi.tenant_id AND i.product_id = oi.product_id
                WHERE i.id IS NULL
                """)).isEqualTo(1);
    }

    @Test
    void reservedStockMatchesTheOrders() {
        assertThat(count("""
                SELECT count(*)
                FROM business.inventory i
                WHERE i.reserved <> (
                    SELECT coalesce(sum(oi.quantity), 0)
                    FROM business.order_items oi
                    WHERE oi.tenant_id = i.tenant_id
                      AND oi.product_id = i.product_id
                      AND oi.reserved_warehouse = i.warehouse
                )
                """)).isZero();
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }
}