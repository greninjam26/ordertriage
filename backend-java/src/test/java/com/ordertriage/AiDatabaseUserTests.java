package com.ordertriage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AiDatabaseUserTests {

    @Autowired
    private PostgreSQLContainer postgres;

    private JdbcTemplate aiUser;

    @BeforeEach
    void signInAsTheAiUser() {
        aiUser = new JdbcTemplate(new DriverManagerDataSource(postgres.getJdbcUrl(), "ordertriage_ai", "test"));
    }

    @Test
    void canReadDocuments() {
        Integer count = aiUser.queryForObject("SELECT count(*) FROM ai.knowledge_documents", Integer.class);

        assertThat(count).isZero();
    }

    @Test
    void cannotReadOrders() {
        assertThatThrownBy(() -> aiUser.queryForList("SELECT * FROM business.orders"))
                .hasStackTraceContaining("permission denied for schema business");
    }

    @Test
    void cannotChangeOrders() {
        assertThatThrownBy(() -> aiUser.update("UPDATE business.orders SET status = 'CANCELLED'"))
                .hasStackTraceContaining("permission denied for schema business");
    }

    @Test
    void cannotCreateTables() {
        assertThatThrownBy(() -> aiUser.update("CREATE TABLE ai.notes (id INT)"))
                .hasStackTraceContaining("permission denied for schema ai");
    }
}