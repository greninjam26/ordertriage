package com.ordertriage.auth;

import java.util.List;

public record UserSummary(Long id, String email, String displayName, boolean enabled, List<String> roles) {

    static UserSummary from(AppUser user) {
        return new UserSummary(user.getId(), user.getEmail(), user.getDisplayName(), user.isEnabled(),
                user.getRoles().stream().map(Role::getName).toList());
    }
}