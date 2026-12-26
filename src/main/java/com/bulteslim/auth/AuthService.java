package com.bulteslim.auth;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.exception.EmailAlreadyExistsException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.UserRepository;
import com.bulteslim.user.UserResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Service
@Validated
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(
            @NotNull @Valid RegisterRequest request
    ) {

        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException();
        }

        String passwordHash =
                passwordEncoder.encode(request.password());

        AppUser user = new AppUser(
                request.firstName(),
                request.lastName(),
                request.email(),
                passwordHash
        );

        try {
            AppUser savedUser = userRepository.saveAndFlush(user);

            return UserResponse.from(savedUser);

        } catch (DataIntegrityViolationException exception) {

            if (isDuplicateEmail(exception)) {
                throw new EmailAlreadyExistsException(exception);
            }

            throw exception;
        }
    }

    private boolean isDuplicateEmail(Throwable exception) {

        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof ConstraintViolationException violation
                    && "uk_users_email".equals(
                            violation.getConstraintName()
                    )) {
                return true;
            }

            cause = cause.getCause();
        }

        return false;
    }
}