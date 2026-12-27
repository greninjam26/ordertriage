package com.ordertriage.audit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.http.MediaType;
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
class AuditLogTests {

    // Demo password for the made-up users in sample-users.sql, not a real secret.
    private static final String PASSWORD = "123";
    private static final String OPERATOR = "olivia@cards.example";
    private static final String APPROVER = "alex@cards.example";
    private static final String ADMIN = "ada@cards.example";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private TokenService tokens;

    @Test
    void recordsASignIn() throws Exception {
        login(OPERATOR, PASSWORD).andExpect(status().isOk());

        getAs(ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].userEmail").value(OPERATOR))
                .andExpect(jsonPath("$.content[0].action").value("SIGN_IN"))
                .andExpect(jsonPath("$.content[0].success").value(true));
    }

    @Test
    void recordsAFailedSignIn() throws Exception {
        login(OPERATOR, "1").andExpect(status().isUnauthorized());

        getAs(ADMIN)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].userEmail").value(OPERATOR))
                .andExpect(jsonPath("$.content[0].success").value(false));
    }

    @Test
    void doesNotRecordAnUnknownEmail() throws Exception {
        login("nobody@cards.example", PASSWORD).andExpect(status().isUnauthorized());

        getAs(ADMIN).andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void hidesEntriesFromOtherStores() throws Exception {
        login("omar@sneakers.example", PASSWORD).andExpect(status().isOk());

        getAs(ADMIN).andExpect(jsonPath("$.content.length()").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = { OPERATOR, APPROVER })
    void otherRolesCannotViewTheAuditLog(String email) throws Exception {
        getAs(email).andExpect(status().isForbidden());
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(email, password)));
    }

    private ResultActions getAs(String email) throws Exception {
        String token = tokens.create(users.findByEmail(email).orElseThrow());
        return mvc.perform(get("/api/audit-logs").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }
}