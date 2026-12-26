package com.bulteslim.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.exception.InvalidCurrentPasswordException;
import com.bulteslim.exception.UserNotFoundException;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Kullanıcı servisi entegrasyon testleri")
class UserServiceIT {

    private static final String EMAIL = "student@example.com";

    private static final String PASSWORD = "Test1234";

    private static final String NEW_PASSWORD = "NewPassword123";

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    private AppUser user;

    private UpdateProfileRequest profileRequest;

    private ChangePasswordRequest passwordRequest;

    @BeforeEach
    void setUp() {

        user = new AppUser(
                "Ayşe",
                "Yılmaz",
                EMAIL,
                passwordEncoder.encode(PASSWORD)
        );

        user = userRepository.saveAndFlush(user);

        profileRequest = new UpdateProfileRequest(
                "Zeynep",
                "Kaya"
        );

        passwordRequest = new ChangePasswordRequest(
                PASSWORD,
                NEW_PASSWORD
        );
    }

    private AppUser reloadUser() {

        entityManager.clear();

        return userRepository.findById(user.getId())
                .orElseThrow();
    }

    @Test
    @DisplayName("FR-12 Profil güncellemesi veritabanına yansımalı")
    void shouldPersistUpdatedProfile() {

        userService.updateProfile(
                user.getId(),
                profileRequest
        );

        AppUser updated = reloadUser();

        assertThat(updated.getFirstName()).isEqualTo("Zeynep");
        assertThat(updated.getLastName()).isEqualTo("Kaya");
    }

    @Test
    @DisplayName("Profil güncellemesi doğru yanıt dönmeli")
    void shouldReturnUpdatedUserResponse() {

        UserResponse response = userService.updateProfile(
                user.getId(),
                profileRequest
        );

        assertThat(response.id()).isEqualTo(user.getId());
        assertThat(response.firstName()).isEqualTo("Zeynep");
        assertThat(response.lastName()).isEqualTo("Kaya");
        assertThat(response.email()).isEqualTo(EMAIL);
        assertThat(response.active()).isTrue();
    }

    @Test
    @DisplayName("Profil güncellemesi diğer bilgileri korumalı")
    void shouldPreserveOtherFields() {

        String originalHash = user.getPasswordHash();

        userService.updateProfile(
                user.getId(),
                profileRequest
        );

        AppUser updated = reloadUser();

        assertThat(updated.getEmail()).isEqualTo(EMAIL);
        assertThat(updated.getRole()).isEqualTo(Role.STUDENT);
        assertThat(updated.isActive()).isTrue();
        assertThat(updated.getPasswordHash()).isEqualTo(originalHash);
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @DisplayName("Bütün roller profil güncelleyebilmeli")
    void shouldAllowAllRolesToUpdateProfile(Role role) {

        user.changeRole(role);
        userRepository.saveAndFlush(user);

        userService.updateProfile(
                user.getId(),
                profileRequest
        );

        AppUser updated = reloadUser();

        assertThat(updated.getRole()).isEqualTo(role);
        assertThat(updated.getFirstName()).isEqualTo("Zeynep");
    }

    @Test
    @DisplayName("Bilinmeyen kullanıcı güncellenememeli")
    void shouldRejectUnknownUser() {

        assertThatThrownBy(
                () -> userService.updateProfile(
                        Long.MAX_VALUE,
                        profileRequest
                )
        ).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("Pasif kullanıcı profili güncellenememeli")
    void shouldRejectInactiveUser() {

        user.deactivate();
        userRepository.saveAndFlush(user);

        assertThatThrownBy(
                () -> userService.updateProfile(
                        user.getId(),
                        profileRequest
                )
        ).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("Geçersiz profil bilgileri reddedilmeli")
    void shouldRejectInvalidProfile() {

        UpdateProfileRequest invalid =
                new UpdateProfileRequest("A", "B");

        assertThatThrownBy(
                () -> userService.updateProfile(
                        user.getId(),
                        invalid
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Null profil isteği reddedilmeli")
    void shouldRejectNullProfileRequest() {

        assertThatThrownBy(
                () -> userService.updateProfile(
                        user.getId(),
                        null
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("FR-13 Yeni parola veritabanına kaydedilmeli")
    void shouldPersistNewPassword() {

        userService.changePassword(
                user.getId(),
                passwordRequest
        );

        AppUser updated = reloadUser();

        assertThat(passwordEncoder.matches(
                NEW_PASSWORD,
                updated.getPasswordHash()
        )).isTrue();
    }

    @Test
    @DisplayName("Parola değişikliğinden sonra eski parola geçersiz olmalı")
    void shouldInvalidateOldPassword() {

        userService.changePassword(
                user.getId(),
                passwordRequest
        );

        AppUser updated = reloadUser();

        assertThat(passwordEncoder.matches(
                PASSWORD,
                updated.getPasswordHash()
        )).isFalse();
    }

    @Test
    @DisplayName("Yeni parola açık metin olarak saklanmamalı")
    void shouldStoreEncodedPassword() {

        String originalHash = user.getPasswordHash();

        userService.changePassword(
                user.getId(),
                passwordRequest
        );

        AppUser updated = reloadUser();

        assertThat(updated.getPasswordHash())
                .isNotEqualTo(NEW_PASSWORD)
                .isNotEqualTo(originalHash)
                .hasSize(60);
    }

    @Test
    @DisplayName("BR-15 Yanlış mevcut parola reddedilmeli")
    void shouldRejectIncorrectCurrentPassword() {

        ChangePasswordRequest invalid =
                new ChangePasswordRequest(
                        "Wrong1234",
                        NEW_PASSWORD
                );

        assertThatThrownBy(
                () -> userService.changePassword(
                        user.getId(),
                        invalid
                )
        ).isInstanceOf(InvalidCurrentPasswordException.class);

        AppUser unchanged = reloadUser();

        assertThat(passwordEncoder.matches(
                PASSWORD,
                unchanged.getPasswordHash()
        )).isTrue();
    }

    @Test
    @DisplayName("Zayıf yeni parola reddedilmeli")
    void shouldRejectWeakNewPassword() {

        ChangePasswordRequest invalid =
                new ChangePasswordRequest(
                        PASSWORD,
                        "abc"
                );

        assertThatThrownBy(
                () -> userService.changePassword(
                        user.getId(),
                        invalid
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Aynı parola yeniden kullanılmamalı")
    void shouldRejectSamePassword() {

        ChangePasswordRequest invalid =
                new ChangePasswordRequest(
                        PASSWORD,
                        PASSWORD
                );

        assertThatThrownBy(
                () -> userService.changePassword(
                        user.getId(),
                        invalid
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Pasif kullanıcının parolası değiştirilememeli")
    void shouldRejectInactiveUserPasswordChange() {

        user.deactivate();
        userRepository.saveAndFlush(user);

        assertThatThrownBy(
                () -> userService.changePassword(
                        user.getId(),
                        passwordRequest
                )
        ).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("Null parola değiştirme isteği reddedilmeli")
    void shouldRejectNullPasswordRequest() {

        assertThatThrownBy(
                () -> userService.changePassword(
                        user.getId(),
                        null
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Profil güncellemesi başka kullanıcıyı etkilememeli")
    void shouldPreserveOtherUserProfile() {

        AppUser secondUser = new AppUser(
                "Mehmet",
                "Demir",
                "mehmet@example.com",
                passwordEncoder.encode("Example123")
        );

        secondUser = userRepository.saveAndFlush(secondUser);

        userService.updateProfile(
                user.getId(),
                profileRequest
        );

        entityManager.clear();

        AppUser unchanged = userRepository
                .findById(secondUser.getId())
                .orElseThrow();

        assertThat(unchanged.getFirstName()).isEqualTo("Mehmet");
        assertThat(unchanged.getLastName()).isEqualTo("Demir");
    }
}