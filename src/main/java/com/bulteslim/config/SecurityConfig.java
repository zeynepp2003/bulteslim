package com.bulteslim.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import com.bulteslim.security.JwtUserAuthenticationConverter;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtUserAuthenticationConverter jwtConverter
    ) throws Exception {

        http
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers(request ->
                                "POST".equals(request.getMethod())
                                        && (
                                        "/api/auth/register".equals(
                                                request.getRequestURI()
                                        )
                                        || "/api/auth/login".equals(
                                                request.getRequestURI()
                                        )
                                        || "/api/auth/logout".equals(
                                                request.getRequestURI()
                                        )
                                )
                        )
                )

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/register",
                                "/api/auth/login"
                        ).permitAll()
                                                .requestMatchers(
                                HttpMethod.GET,
                                "/",
                                "/index.html",
                                "/login.html",
                                "/register.html",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/icons/**",
                                "/favicon.ico"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/actuator/health"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/users/me"
                        ).authenticated()

                        .requestMatchers(
                                "/api/admin/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/items",
                                "/api/items/*/photo"
                        ).hasRole("STUDENT")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/items/my"
                        ).hasRole("STUDENT")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/items/*"
                        ).hasRole("STUDENT")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/items/*"
                        ).hasRole("STUDENT")

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/items/*/close"
                        ).hasRole("STUDENT")

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/items/*/remove"
                        ).hasRole("STAFF")
                                                .requestMatchers(
                                HttpMethod.POST,
                                "/api/items/*/receive"
                        ).hasRole("STAFF")
                                                .requestMatchers(
                                HttpMethod.POST,
                                "/api/items/*/claims"
                        ).hasRole("STUDENT")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/claims/my"
                        ).hasRole("STUDENT")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/claims"
                        ).hasRole("STAFF")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/claims/*"
                        ).hasAnyRole("STUDENT", "STAFF")

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/claims/*/cancel"
                        ).hasRole("STUDENT")
                                                .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/claims/*/approve",
                                "/api/claims/*/reject"
                        ).hasRole("STAFF")
                                                .requestMatchers(
                                HttpMethod.POST,
                                "/api/claims/*/deliver"
                        ).hasRole("STAFF")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/deliveries",
                                "/api/deliveries/pending"
                        ).hasRole("STAFF")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/deliveries/my"
                        ).hasRole("STUDENT")

                        .anyRequest().authenticated()
                )

                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtConverter
                                )
                        )
                )

                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(
                                        HttpStatus.UNAUTHORIZED
                                )
                        )
                );

        return http.build();
    }
}