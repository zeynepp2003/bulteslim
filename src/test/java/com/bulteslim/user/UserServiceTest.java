package com.bulteslim.user;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.bulteslim.exception.InvalidCurrentPasswordException;
import com.bulteslim.exception.UserNotFoundException;

@ExtendWith(MockitoExtension.class)
@DisplayName("Kullanıcı servisi birim testleri")
class UserServiceTest {

    private static final Long USER_ID = 1L;

    private static final String EMAIL = "student@example.com";

    private static final String OLD_HASH = "old-password-hash";

    private static final String NEW_HASH = "new-password-hash";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    private AppUser user;

    private UpdateProfileRequest profileRequest;

    private ChangePasswordRequest passwordRequest;

    @BeforeEach
    void setUp() {

        userService = new UserService(
                userRepository,
                passwordEncoder
        );

        user = new AppUser(
                "Ayşe",
                "Yılmaz",
                EMAIL,
                OLD_HASH
        );

        profileRequest = new UpdateProfileRequest(
                "Zeynep",
                "Kaya"
        );

        passwordRequest = new ChangePasswordRequest(
                "Test1234",
                "NewPassword123"
        );
    }

    @Test
    @DisplayName("FR-12 Profil başarıyla güncellenmeli")
    void shouldUpdateProfileSuccessfully() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(userRepository.saveAndFlush(user))
                .thenReturn(user);

        UserResponse result = userService.updateProfile(
                USER_ID,
                profileRequest
        );

        assertThat(result.firstName()).isEqualTo("Zeynep");
        assertThat(result.lastName()).isEqualTo("Kaya");

        verify(userRepository).saveAndFlush(user);
    }

    @Test
    @DisplayName("Profil güncellemesi e-postayı değiştirmemeli")
    void shouldPreserveEmail() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(userRepository.saveAndFlush(user))
                .thenReturn(user);

        UserResponse result = userService.updateProfile(
                USER_ID,
                profileRequest
        );

        assertThat(result.email()).isEqualTo(EMAIL);
    }

    @Test
    @DisplayName("Profil güncellemesi kullanıcı rolünü değiştirmemeli")
    void shouldPreserveRole() {

        user.changeRole(Role.STAFF);

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(userRepository.saveAndFlush(user))
                .thenReturn(user);

        UserResponse result = userService.updateProfile(
                USER_ID,
                profileRequest
        );

        assertThat(result.role()).isEqualTo(Role.STAFF);
    }

    @Test
    @DisplayName("Profil güncellemesi parolayı değiştirmemeli")
    void shouldPreservePasswordHash() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(userRepository.saveAndFlush(user))
                .thenReturn(user);

        userService.updateProfile(USER_ID, profileRequest);

        assertThat(user.getPasswordHash()).isEqualTo(OLD_HASH);

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("Profil bilgilerindeki dış boşluklar temizlenmeli")
    void shouldNormalizeProfileFields() {

        UpdateProfileRequest request = new UpdateProfileRequest(
                "  Zeynep  ",
                "  Kaya  "
        );

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(userRepository.saveAndFlush(user))
                .thenReturn(user);

        UserResponse result = userService.updateProfile(
                USER_ID,
                request
        );

        assertThat(result.firstName()).isEqualTo("Zeynep");
        assertThat(result.lastName()).isEqualTo("Kaya");
    }

    @Test
    @DisplayName("Bulunamayan kullanıcı profili güncellenememeli")
    void shouldRejectUnknownUserForProfileUpdate() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> userService.updateProfile(
                        USER_ID,
                        profileRequest
                )
        ).isInstanceOf(UserNotFoundException.class);

        verify(userRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    @DisplayName("Pasif kullanıcı profili güncellenememeli")
    void shouldRejectInactiveUserForProfileUpdate() {

        user.deactivate();

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(
                () -> userService.updateProfile(
                        USER_ID,
                        profileRequest
                )
        ).isInstanceOf(UserNotFoundException.class);

        verify(userRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    @DisplayName("FR-13 Doğru mevcut parola ile parola değişmeli")
    void shouldChangePasswordSuccessfully() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("Test1234", OLD_HASH))
                .thenReturn(true);

        when(passwordEncoder.encode("NewPassword123"))
                .thenReturn(NEW_HASH);

        userService.changePassword(USER_ID, passwordRequest);

        assertThat(user.getPasswordHash()).isEqualTo(NEW_HASH);

        verify(passwordEncoder).matches("Test1234", OLD_HASH);
        verify(passwordEncoder).encode("NewPassword123");
        verify(userRepository).saveAndFlush(user);
    }

    @Test
    @DisplayName("BR-15 Yanlış mevcut parola reddedilmeli")
    void shouldRejectIncorrectCurrentPassword() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("Test1234", OLD_HASH))
                .thenReturn(false);

        assertThatThrownBy(
                () -> userService.changePassword(
                        USER_ID,
                        passwordRequest
                )
        )
                .isInstanceOf(InvalidCurrentPasswordException.class)
                .hasMessage("Mevcut parola hatalı.");

        assertThat(user.getPasswordHash()).isEqualTo(OLD_HASH);

        verify(passwordEncoder, never()).encode(anyString());

        verify(userRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    @DisplayName("Bulunamayan kullanıcının parolası değişmemeli")
    void shouldRejectUnknownUserForPasswordChange() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> userService.changePassword(
                        USER_ID,
                        passwordRequest
                )
        ).isInstanceOf(UserNotFoundException.class);

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("Pasif kullanıcının parolası değişmemeli")
    void shouldRejectInactiveUserForPasswordChange() {

        user.deactivate();

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(
                () -> userService.changePassword(
                        USER_ID,
                        passwordRequest
                )
        ).isInstanceOf(UserNotFoundException.class);

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    @DisplayName("Parola değişikliği profil bilgilerini korumalı")
    void shouldPreserveProfileAfterPasswordChange() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("Test1234", OLD_HASH))
                .thenReturn(true);

        when(passwordEncoder.encode("NewPassword123"))
                .thenReturn(NEW_HASH);

        userService.changePassword(USER_ID, passwordRequest);

        assertThat(user.getFirstName()).isEqualTo("Ayşe");
        assertThat(user.getLastName()).isEqualTo("Yılmaz");
        assertThat(user.getEmail()).isEqualTo(EMAIL);
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        assertThat(user.isActive()).isTrue();
    }

    @Test
    @DisplayName("Parola kodlama hatası gizlenmemeli")
    void shouldPropagatePasswordEncoderFailure() {

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("Test1234", OLD_HASH))
                .thenReturn(true);

        when(passwordEncoder.encode("NewPassword123"))
                .thenThrow(new IllegalStateException(
                        "Password encoding failed"
                ));

        assertThatThrownBy(
                () -> userService.changePassword(
                        USER_ID,
                        passwordRequest
                )
        ).isInstanceOf(IllegalStateException.class);

        assertThat(user.getPasswordHash()).isEqualTo(OLD_HASH);

        verify(userRepository, never())
                .saveAndFlush(any(AppUser.class));
    }

    @Test
    @DisplayName("Veritabanı hatası gizlenmemeli")
    void shouldPropagateRepositoryFailure() {

        when(userRepository.findById(USER_ID))
                .thenThrow(new IllegalStateException(
                        "Database unavailable"
                ));

        assertThatThrownBy(
                () -> userService.updateProfile(
                        USER_ID,
                        profileRequest
                )
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Database unavailable");
    }
}