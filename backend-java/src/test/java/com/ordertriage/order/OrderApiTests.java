package com.ordertriage.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ordertriage.TestcontainersConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@Sql("file:../database/sample-data.sql")
class OrderApiTests {

    @Autowired
    private MockMvc mvc;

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
}