package com.ordertriage;

import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer(
                DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"));
    }

    @Bean
    DynamicPropertyRegistrar testAiPassword() {
        return registry -> registry.add("AI_DB_PASSWORD", () -> "test");
    }

    // A new key for each test run, so tests never need the real one.
    @Bean
    DynamicPropertyRegistrar testJwtKey() throws NoSuchAlgorithmException {
        byte[] key = KeyPairGenerator.getInstance("RSA").generateKeyPair().getPrivate().getEncoded();
        String keyText = Base64.getEncoder().encodeToString(key);
        return registry -> registry.add("JWT_PRIVATE_KEY", () -> keyText);
    }
}