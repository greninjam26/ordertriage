package com.ordertriage.auth;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import com.ordertriage.audit.AuditAction;
import com.ordertriage.audit.AuditService;

@Service
public class LoginService {

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository users;
    private final TokenService tokens;
    private final AuditService audit;

    public LoginService(
            AuthenticationManager authenticationManager,
            AppUserRepository users,
            TokenService tokens,
            AuditService audit) {
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.tokens = tokens;
        this.audit = audit;
    }

    public LoginResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password()));
        } catch (BadCredentialsException | DisabledException e) {
            // An unknown email belongs to no store, so there is no audit log to put it in.
            users.findByEmail(request.email())
                    .ifPresent(user -> audit.add(user, AuditAction.SIGN_IN, false));
            throw e;
        }

        AppUser user = users.findByEmail(request.email()).orElseThrow();
        String token = tokens.create(user);
        audit.add(user, AuditAction.SIGN_IN, true);

        return LoginResponse.from(user, token);
    }
}