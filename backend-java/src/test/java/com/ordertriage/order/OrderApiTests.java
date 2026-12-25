package com.ordertriage.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ordertriage.TestcontainersConfiguration;
import com.ordertriage.auth.AppUserRepository;
import com.ordertriage.auth.TokenService;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@Sql({ "file:../database/sample-data.sql", "file:../database/sample-users.sql" })
class OrderApiTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private TokenService tokens;

    @Autowired
    private JwtDecoder decoder;

    @BeforeEach
    void logInAsOlivia() {
        String token = tokens.create(users.findByEmail("olivia@cards.example").orElseThrow());
        TestSecurityContextHolder.setAuthentication(new JwtAuthenticationToken(decoder.decode(token), List.of()));
    }

    @Test
    void listsOnlyThisStoresOrders() throws Exception {
        mvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(8))
                .andExpect(jsonPath("$.content[0].orderNumber").value("1005"));
    }

    @Test
    void combinesStatusAndSearch() throws Exception {
        mvc.perform(get("/api/orders").param("status", "PAID").param("search", "leo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].orderNumber").value("1001"));
    }

    @Test
    void splitsResultsIntoPages() throws Exception {
        mvc.perform(get("/api/orders").param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2));
    }

    @Test
    void rejectsInvalidFilters() throws Exception {
        mvc.perform(get("/api/orders").param("status", "LOST")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/orders").param("size", "1000")).andExpect(status().isBadRequest());
    }

    @Test
    void showsAnOrderWithItsItems() throws Exception {
        mvc.perform(get("/api/orders/" + orderId("Card Store", "1001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderNumber").value("1001"))
                .andExpect(jsonPath("$.items[0].productName").value("Booster Box"));
    }

    @Test
    void returns404ForAMissingOrder() throws Exception {
        mvc.perform(get("/api/orders/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Order 999999 was not found"));
    }

    @Test
    void returns404ForAnotherStoresOrder() throws Exception {
        Long id = orderId("Sneaker Shop", "1001");

        mvc.perform(get("/api/orders/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Order " + id + " was not found"));
    }

    private Long orderId(String store, String orderNumber) {
        return jdbc.queryForObject("""
                SELECT o.id
                FROM business.orders o
                JOIN business.tenants t ON t.id = o.tenant_id
                WHERE t.name = ? AND o.external_order_id = ?
                """, Long.class, store, orderNumber);
    }

    @Test
    void showsStockForAnOrder() throws Exception {
        mvc.perform(get("/api/orders/" + orderId("Card Store", "1001") + "/inventory"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].needed").value(3))
                .andExpect(jsonPath("$[0].warehouses[0].free").value(1));
    }

    @Test
    void showsNoWarehousesWhenTheInventoryRecordIsMissing() throws Exception {
        mvc.perform(get("/api/orders/" + orderId("Card Store", "1004") + "/inventory"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].warehouses.length()").value(0));
    }

    @Test
    void hidesStockForAnotherStoresOrder() throws Exception {
        Long id = orderId("Sneaker Shop", "1001");

        mvc.perform(get("/api/orders/" + id + "/inventory"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Order " + id + " was not found"));
    }
}