package com.ordertriage.tenant;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class CurrentTenant {

    public Long id() {
        Authentication login = SecurityContextHolder.getContext().getAuthentication();

        if (login instanceof JwtAuthenticationToken token) {
            Long tenantId = token.getToken().getClaim("tenant_id");
            if (tenantId != null) {
                return tenantId;
            }
        }

        // Stop here rather than guess, so a mistake can never show another store's
        // data.
        throw new IllegalStateException("The login has no tenant");
    }
}