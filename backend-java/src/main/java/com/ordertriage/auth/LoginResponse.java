package com.ordertriage.auth;

import java.util.List;

public record LoginResponse(String token, String email, String displayName, List<String> roles) {

    static LoginResponse from(AppUser user, String token) {
        return new LoginResponse(token, user.getEmail(), user.getDisplayName(),
                user.getRoles().stream().map(Role::getName).toList());
    }
}