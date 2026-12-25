package com.ordertriage.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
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
class LoginApiTests {

    // Demo password for the made-up users in sample-users.sql, not a real secret.
    private static final String PASSWORD = "123";

    @Autowired
    private MockMvc mvc;

    @Test
    void logsInWithTheCorrectPassword() throws Exception {
        // Capital O on purpose: letter case in the email should not matter.
        login("Olivia@cards.example", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Olivia"))
                .andExpect(jsonPath("$.roles[0]").value("OPERATOR"));
    }

    @Test
    void rejectsAWrongPassword() throws Exception {
        login("olivia@cards.example", "wrong")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email or password is incorrect"));
    }

    @Test
    void rejectsAnUnknownEmail() throws Exception {
        login("ash@cars.example", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email or password is incorrect"));
    }

    @Test
    void rejectsADisabledUser() throws Exception {
        login("dan@cards.example", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Email or password is incorrect"));
    }

    @Test
    void rejectsABlankPassword() throws Exception {
        login("olivia@cards.example", "")
                .andExpect(status().isBadRequest());
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(email, password)));
    }
}