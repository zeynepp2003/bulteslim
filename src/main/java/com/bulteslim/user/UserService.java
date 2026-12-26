package com.bulteslim.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.exception.InvalidCurrentPasswordException;
import com.bulteslim.exception.UserNotFoundException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Service
@Validated
public class UserService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse updateProfile(
            @NotNull @Positive Long userId,
            @NotNull @Valid UpdateProfileRequest request
    ) {

        AppUser user = findActiveUser(userId);

        user.updateProfile(
                request.firstName(),
                request.lastName()
        );

        AppUser savedUser = userRepository.saveAndFlush(user);

        return UserResponse.from(savedUser);
    }

    @Transactional
    public void changePassword(
            @NotNull @Positive Long userId,
            @NotNull @Valid ChangePasswordRequest request
    ) {

        AppUser user = findActiveUser(userId);

        boolean correctPassword = user.matchesPassword(
                request.currentPassword(),
                passwordEncoder
        );

        if (!correctPassword) {
            throw new InvalidCurrentPasswordException();
        }

        String newPasswordHash = passwordEncoder.encode(
                request.newPassword()
        );

        user.changePassword(newPasswordHash);

        userRepository.saveAndFlush(user);
    }

    private AppUser findActiveUser(Long userId) {

        return userRepository.findById(userId)
                .filter(AppUser::isActive)
                .orElseThrow(UserNotFoundException::new);
    }
}