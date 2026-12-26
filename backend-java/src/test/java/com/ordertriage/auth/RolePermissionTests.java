package com.ordertriage.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.ordertriage.TestcontainersConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@Sql({ "file:../database/sample-data.sql", "file:../database/sample-users.sql" })
class RolePermissionTests {

    private static final String OPERATOR = "olivia@cards.example";
    private static final String APPROVER = "alex@cards.example";
    private static final String ADMIN = "ada@cards.example";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private TokenService tokens;

    @ParameterizedTest
    @ValueSource(strings = { OPERATOR, APPROVER, ADMIN })
    void everyRoleCanViewOrders(String email) throws Exception {
        getAs(email, "/api/orders").andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = { OPERATOR, APPROVER })
    void otherRolesCannotListUsers(String email) throws Exception {
        getAs(email, "/api/users").andExpect(status().isForbidden());
    }

    @Test
    void adminListsOnlyTheirOwnStoresUsers() throws Exception {
        getAs(ADMIN, "/api/users")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].displayName").value("Ada"))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    private ResultActions getAs(String email, String url) throws Exception {
        String token = tokens.create(users.findByEmail(email).orElseThrow());
        return mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }
}