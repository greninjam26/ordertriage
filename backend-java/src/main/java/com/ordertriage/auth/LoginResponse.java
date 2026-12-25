package com.ordertriage.auth;

import java.util.List;

public record LoginResponse(String email, String displayName, List<String> roles) {

    static LoginResponse from(AppUser user) {
        return new LoginResponse(user.getEmail(), user.getDisplayName(),
                user.getRoles().stream().map(Role::getName).toList());
    }
}