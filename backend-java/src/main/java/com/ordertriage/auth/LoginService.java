package com.ordertriage.auth;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository users;
    private final TokenService tokens;

    public LoginService(AuthenticationManager authenticationManager, AppUserRepository users, TokenService tokens) {
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.tokens = tokens;
    }

    public LoginResponse login(LoginRequest request) {
        // Throws an exception if the login is wrong, so the code below only runs for a
        // valid user.
        authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password()));

        AppUser user = users.findByEmail(request.email()).orElseThrow();

        return LoginResponse.from(user, tokens.create(user));
    }
}