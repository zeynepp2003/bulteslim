package com.bulteslim.user;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Kullanıcı Repository entegrasyon testleri")
class UserRepositoryIT {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private AppUser createUser() {
        return new AppUser(
                "Ayşe",
                "Yılmaz",
                "student@example.com",
                "encoded-password"
        );
    }

    @Test
    @DisplayName("Kullanıcı veritabanına kaydedilebilmeli")
    void shouldSaveUser() {

        AppUser savedUser = userRepository.saveAndFlush(createUser());

        assertThat(savedUser.getId()).isNotNull();
        assertThat(savedUser.getId()).isPositive();

        entityManager.clear();

        AppUser foundUser = userRepository
                .findById(savedUser.getId())
                .orElseThrow();

        assertThat(foundUser.getFirstName()).isEqualTo("Ayşe");
        assertThat(foundUser.getLastName()).isEqualTo("Yılmaz");
        assertThat(foundUser.getEmail())
                .isEqualTo("student@example.com");
        assertThat(foundUser.getPasswordHash())
                .isEqualTo("encoded-password");
    }

    @Test
    @DisplayName("Kullanıcı e-posta ile bulunabilmeli")
    void shouldFindUserByEmail() {

        AppUser savedUser = userRepository.saveAndFlush(createUser());

        entityManager.clear();

        Optional<AppUser> result =
                userRepository.findByEmail("student@example.com");

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().getId())
                .isEqualTo(savedUser.getId());
    }

    @Test
    @DisplayName("Kayıtlı olmayan e-posta boş sonuç döndürmeli")
    void shouldReturnEmptyForUnknownEmail() {

        Optional<AppUser> result =
                userRepository.findByEmail("unknown@example.com");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Kayıtlı e-posta için true dönmeli")
    void shouldReturnTrueForExistingEmail() {

        userRepository.saveAndFlush(createUser());

        boolean exists =
                userRepository.existsByEmail("student@example.com");

        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Kayıtlı olmayan e-posta için false dönmeli")
    void shouldReturnFalseForUnknownEmail() {

        boolean exists =
                userRepository.existsByEmail("unknown@example.com");

        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Aynı e-posta ile ikinci kayıt engellenmeli")
    void shouldRejectDuplicateEmail() {

        userRepository.saveAndFlush(createUser());

        AppUser duplicateUser = new AppUser(
                "Ali",
                "Kaya",
                "student@example.com",
                "another-encoded-password"
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(duplicateUser)
        );
    }

    @Test
    @DisplayName("Büyük harfli mükerrer e-posta engellenmeli")
    void shouldRejectDuplicateNormalizedEmail() {

        userRepository.saveAndFlush(createUser());

        AppUser duplicateUser = new AppUser(
                "Ali",
                "Kaya",
                "STUDENT@EXAMPLE.COM",
                "another-encoded-password"
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(duplicateUser)
        );
    }

    @Test
    @DisplayName("Aktif kullanıcı bulunabilmeli")
    void shouldFindActiveUser() {

        userRepository.saveAndFlush(createUser());

        entityManager.clear();

        Optional<AppUser> result = userRepository
                .findByEmailAndActiveTrue("student@example.com");

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().isActive()).isTrue();
    }

    @Test
    @DisplayName("Pasif kullanıcı aktif kullanıcı sorgusunda bulunmamalı")
    void shouldNotFindInactiveUser() {

        AppUser user = createUser();
        user.deactivate();

        userRepository.saveAndFlush(user);

        entityManager.clear();

        Optional<AppUser> result = userRepository
                .findByEmailAndActiveTrue("student@example.com");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Pasif kullanıcı normal sorguda bulunabilmeli")
    void shouldFindInactiveUserByEmail() {

        AppUser user = createUser();
        user.deactivate();

        userRepository.saveAndFlush(user);

        entityManager.clear();

        Optional<AppUser> result =
                userRepository.findByEmail("student@example.com");

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().isActive()).isFalse();
    }

    @Test
    @DisplayName("Varsayılan kullanıcı rolü STUDENT olmalı")
    void shouldPersistStudentRoleByDefault() {

        AppUser user = userRepository.saveAndFlush(createUser());

        entityManager.clear();

        AppUser result = userRepository.findById(user.getId())
                .orElseThrow();

        assertThat(result.getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    @DisplayName("Rol değişikliği veritabanına kaydedilmeli")
    void shouldPersistRoleChange() {

        AppUser user = userRepository.saveAndFlush(createUser());

        user.changeRole(Role.STAFF);
        userRepository.flush();

        entityManager.clear();

        AppUser result = userRepository.findById(user.getId())
                .orElseThrow();

        assertThat(result.getRole()).isEqualTo(Role.STAFF);
    }

    @Test
    @DisplayName("Profil değişiklikleri veritabanına kaydedilmeli")
    void shouldPersistProfileUpdate() {

        AppUser user = userRepository.saveAndFlush(createUser());

        user.updateProfile("Elif", "Demir");
        userRepository.flush();

        entityManager.clear();

        AppUser result = userRepository.findById(user.getId())
                .orElseThrow();

        assertThat(result.getFirstName()).isEqualTo("Elif");
        assertThat(result.getLastName()).isEqualTo("Demir");
    }

    @Test
    @DisplayName("Parola özeti değişikliği kaydedilmeli")
    void shouldPersistPasswordChange() {

        AppUser user = userRepository.saveAndFlush(createUser());

        user.changePassword("new-encoded-password");
        userRepository.flush();

        entityManager.clear();

        AppUser result = userRepository.findById(user.getId())
                .orElseThrow();

        assertThat(result.getPasswordHash())
                .isEqualTo("new-encoded-password");
    }

    @Test
    @DisplayName("Oluşturma ve güncelleme zamanları kaydedilmeli")
    void shouldPersistTimestamps() {

        AppUser user = userRepository.saveAndFlush(createUser());

        entityManager.clear();

        AppUser result = userRepository.findById(user.getId())
                .orElseThrow();

        assertThat(result.getCreatedAt()).isNotNull();
        assertThat(result.getUpdatedAt()).isNotNull();
        assertThat(result.getUpdatedAt())
                .isEqualTo(result.getCreatedAt());
    }
}