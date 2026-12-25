package com.ordertriage.auth;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration
public class JwtConfig {

    static final String ISSUER = "ordertriage";

    @Bean
    KeyPair jwtKeys(@Value("${JWT_PRIVATE_KEY}") String privateKeyText) throws GeneralSecurityException {
        KeyFactory rsa = KeyFactory.getInstance("RSA");
        byte[] keyBytes = Base64.getDecoder().decode(privateKeyText);
        RSAPrivateCrtKey privateKey = (RSAPrivateCrtKey) rsa.generatePrivate(new PKCS8EncodedKeySpec(keyBytes));

        // The public key can be worked out from the private key, so only one key needs
        // to be stored.
        return new KeyPair(
                rsa.generatePublic(new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent())),
                privateKey);
    }

    @Bean
    JwtEncoder jwtEncoder(KeyPair jwtKeys) {
        return NimbusJwtEncoder
                .withKeyPair((RSAPublicKey) jwtKeys.getPublic(), (RSAPrivateCrtKey) jwtKeys.getPrivate())
                .build();
    }

    @Bean
    JwtDecoder jwtDecoder(KeyPair jwtKeys) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) jwtKeys.getPublic()).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
        return decoder;
    }
}