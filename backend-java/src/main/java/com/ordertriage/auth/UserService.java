package com.ordertriage.auth;

import java.util.List;

import org.springframework.stereotype.Service;

import com.ordertriage.tenant.CurrentTenant;

@Service
public class UserService {

    private final AppUserRepository users;
    private final CurrentTenant currentTenant;

    public UserService(AppUserRepository users, CurrentTenant currentTenant) {
        this.users = users;
        this.currentTenant = currentTenant;
    }

    public List<UserSummary> list() {
        return users.findByTenantIdOrderByDisplayName(currentTenant.id()).stream().map(UserSummary::from).toList();
    }
}