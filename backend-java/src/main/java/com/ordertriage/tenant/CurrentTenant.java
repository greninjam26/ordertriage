package com.ordertriage.tenant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

// Temporary: the tenant will come from the login once that exists.
@Component
public class CurrentTenant {

    private final JdbcTemplate jdbc;
    private final String tenantName;

    public CurrentTenant(JdbcTemplate jdbc, @Value("${ordertriage.temporary-tenant}") String tenantName) {
        this.jdbc = jdbc;
        this.tenantName = tenantName;
    }

    public Long id() {
        return jdbc.queryForObject("SELECT id FROM business.tenants WHERE name = ?", Long.class, tenantName);
    }
}