package com.bulteslim.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bulteslim.security.TokenDetails;
import com.bulteslim.user.UserResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final LoginService loginService;
    private final LogoutService logoutService;

    public AuthController(
            AuthService authService,
            LoginService loginService,
            LogoutService logoutService
    ) {
        this.authService = authService;
        this.loginService = loginService;
        this.logoutService = logoutService;
    }

    @PostMapping(
            value = "/register",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<UserResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {

        UserResponse response = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping(
            value = "/login",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<TokenResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {

        TokenResponse response = loginService.login(request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            Authentication authentication
    ) {

        if (authentication == null
                || !(authentication.getPrincipal()
                        instanceof UserResponse user)
                || !(authentication.getDetails()
                        instanceof TokenDetails details)) {
            throw new InvalidBearerTokenException(
                    "Geçersiz erişim belirteci."
            );
        }

        logoutService.logout(user.id(), details);

        return ResponseEntity.noContent().build();
    }
}