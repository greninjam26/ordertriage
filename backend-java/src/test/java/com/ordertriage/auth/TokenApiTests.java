package com.ordertriage.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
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
class TokenApiTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private TokenService tokens;

    @Autowired
    private JwtEncoder encoder;

    @Autowired
    private JwtDecoder decoder;

    @Test
    void acceptsAValidToken() throws Exception {
        listOrders(tokens.create(olivia())).andExpect(status().isOk());
    }

    @Test
    void putsTheUserStoreAndRolesInTheToken() {
        AppUser olivia = olivia();

        Jwt token = decoder.decode(tokens.create(olivia));

        assertThat(token.getSubject()).isEqualTo(olivia.getId().toString());
        assertThat(token.<Long>getClaim("tenant_id")).isEqualTo(olivia.getTenantId());
        assertThat(token.getClaimAsStringList("roles")).containsExactly("OPERATOR");
    }

    @Test
    void rejectsAMissingToken() throws Exception {
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsAnExpiredToken() throws Exception {
        Instant now = Instant.now();

        listOrders(token(encoder, now.minusSeconds(7200), now.minusSeconds(3600))).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsATokenSignedWithAnotherKey() throws Exception {
        KeyPair otherKeys = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        JwtEncoder otherEncoder = NimbusJwtEncoder
                .withKeyPair((RSAPublicKey) otherKeys.getPublic(), (RSAPrivateKey) otherKeys.getPrivate())
                .build();
        Instant now = Instant.now();

        // The same token with the real key works, so the key must be the reason for the
        // 401.
        listOrders(token(encoder, now, now.plusSeconds(600))).andExpect(status().isOk());
        listOrders(token(otherEncoder, now, now.plusSeconds(600))).andExpect(status().isUnauthorized());
    }

    private AppUser olivia() {
        return users.findByEmail("olivia@cards.example").orElseThrow();
    }

    private String token(JwtEncoder signer, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .subject("1")
                .claim("tenant_id", 1L)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();
        return signer.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }

    private ResultActions listOrders(String token) throws Exception {
        return mvc.perform(get("/api/orders").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }
}