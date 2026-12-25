package com.ordertriage.tenant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.ordertriage.TestcontainersConfiguration;
import com.ordertriage.auth.AppUserRepository;
import com.ordertriage.auth.TokenService;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@Sql({ "file:../database/sample-data.sql", "file:../database/sample-users.sql" })
class TenantSeparationTests {

    private static final String CARD_STORE_USER = "olivia@cards.example";
    private static final String SNEAKER_SHOP_USER = "omar@sneakers.example";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private TokenService tokens;

    @Test
    void eachStoreSeesOnlyItsOwnOrders() throws Exception {
        getAs(CARD_STORE_USER, "/api/orders").andExpect(jsonPath("$.page.totalElements").value(8));
        getAs(SNEAKER_SHOP_USER, "/api/orders").andExpect(jsonPath("$.page.totalElements").value(6));
    }

    @Test
    void searchFindsOnlyThisStoresOrder() throws Exception {
        // Both stores have an order 1001.
        getAs(SNEAKER_SHOP_USER, "/api/orders?search=1001")
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].customerName").value("Sam"));
    }

    @Test
    void hidesOrderDetailsFromTheOtherStore() throws Exception {
        String url = "/api/orders/" + orderId("Card Store", "1001");

        // The owner can open it, so the 404 must come from the store check.
        getAs(CARD_STORE_USER, url).andExpect(status().isOk());
        getAs(SNEAKER_SHOP_USER, url).andExpect(status().isNotFound());
    }

    @Test
    void hidesStockFromTheOtherStore() throws Exception {
        String url = "/api/orders/" + orderId("Card Store", "1001") + "/inventory";

        getAs(CARD_STORE_USER, url).andExpect(status().isOk());
        getAs(SNEAKER_SHOP_USER, url).andExpect(status().isNotFound());
    }

    private ResultActions getAs(String email, String url) throws Exception {
        String token = tokens.create(users.findByEmail(email).orElseThrow());
        return mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private Long orderId(String store, String orderNumber) {
        return jdbc.queryForObject("""
                SELECT o.id
                FROM business.orders o
                JOIN business.tenants t ON t.id = o.tenant_id
                WHERE t.name = ? AND o.external_order_id = ?
                """, Long.class, store, orderNumber);
    }
}