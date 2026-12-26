package com.bulteslim.auth;

import java.util.Optional;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.exception.InvalidCredentialsException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.UserRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Service
@Validated
public class LoginService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final String dummyPasswordHash;

    public LoginService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            TokenService tokenService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;

        this.dummyPasswordHash = passwordEncoder.encode(
                UUID.randomUUID().toString()
        );
    }

    @Transactional(readOnly = true)
    public TokenResponse login(
            @NotNull @Valid LoginRequest request
    ) {

        Optional<AppUser> optionalUser =
                userRepository.findByEmail(request.email());

        if (optionalUser.isEmpty()) {
            passwordEncoder.matches(
                    request.password(),
                    dummyPasswordHash
            );

            throw new InvalidCredentialsException();
        }

        AppUser user = optionalUser.get();

        boolean passwordMatches = user.matchesPassword(
                request.password(),
                passwordEncoder
        );

        if (!passwordMatches || !user.isActive()) {
            throw new InvalidCredentialsException();
        }

        return tokenService.generateToken(user);
    }
}