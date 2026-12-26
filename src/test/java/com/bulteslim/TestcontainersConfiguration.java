package com.bulteslim;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.security.SecureRandom;
import java.util.Base64;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {

        return new PostgreSQLContainer(
                DockerImageName.parse("postgres:17")
        );
    }

    @Bean
    DynamicPropertyRegistrar jwtTestProperties() {

        byte[] keyBytes = new byte[32];

        new SecureRandom().nextBytes(keyBytes);

        String testSecret = Base64.getEncoder()
                .encodeToString(keyBytes);

        return registry -> registry.add(
                "app.jwt.secret",
                () -> testSecret
        );
    }
}