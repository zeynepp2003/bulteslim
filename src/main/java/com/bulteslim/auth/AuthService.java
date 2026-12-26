package com.bulteslim.auth;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.audit.AuditLogService;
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

    private final AuditLogService auditLogService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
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

        AppUser savedUser;

        try {
            savedUser = userRepository.saveAndFlush(user);

        } catch (DataIntegrityViolationException exception) {

            if (isDuplicateEmail(exception)) {
                throw new EmailAlreadyExistsException(exception);
            }

            throw exception;
        }

        auditLogService.logUserRegistration(
                savedUser.getId()
        );

        return UserResponse.from(savedUser);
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