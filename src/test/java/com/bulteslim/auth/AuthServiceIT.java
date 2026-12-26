package com.bulteslim.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.exception.EmailAlreadyExistsException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;
import com.bulteslim.user.UserResponse;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Kullanıcı kayıt servisi entegrasyon testleri")
class AuthServiceIT {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private RegisterRequest createRequest() {

        return new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                "student@example.com",
                "Test1234"
        );
    }

    private String getStoredPasswordHash(Long userId) {

        return jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE id = ?",
                String.class,
                userId
        );
    }

    @Test
    @DisplayName("FR-01 Kullanıcı başarıyla kaydedilmeli")
    void shouldRegisterUserSuccessfully() {

        RegisterRequest request = createRequest();

        UserResponse response = authService.register(request);

        assertThat(response.id()).isNotNull();
        assertThat(response.id()).isPositive();
        assertThat(response.firstName()).isEqualTo("Ayşe");
        assertThat(response.lastName()).isEqualTo("Yılmaz");
        assertThat(response.email())
                .isEqualTo("student@example.com");

        entityManager.clear();

        assertThat(userRepository.findById(response.id()))
                .isPresent();
    }

    @Test
    @DisplayName("FR-02 Aynı e-posta ikinci kez kaydedilmemeli")
    void shouldRejectDuplicateEmail() {

        RegisterRequest request = createRequest();

        authService.register(request);

        assertThrows(
                EmailAlreadyExistsException.class,
                () -> authService.register(request)
        );

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email = ?",
                Integer.class,
                request.email()
        );

        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("BR-04 Büyük harfli mükerrer e-posta reddedilmeli")
    void shouldRejectDuplicateEmailIgnoringCase() {

        authService.register(createRequest());

        RegisterRequest duplicate = new RegisterRequest(
                "Ali",
                "Kaya",
                "STUDENT@EXAMPLE.COM",
                "Another123"
        );

        assertThrows(
                EmailAlreadyExistsException.class,
                () -> authService.register(duplicate)
        );
    }

    @Test
    @DisplayName("BR-04 E-posta normalize edilerek kaydedilmeli")
    void shouldPersistNormalizedEmail() {

        RegisterRequest request = new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                "  STUDENT@EXAMPLE.COM  ",
                "Test1234"
        );

        UserResponse response = authService.register(request);

        entityManager.clear();

        AppUser user = userRepository
                .findById(response.id())
                .orElseThrow();

        assertThat(user.getEmail())
                .isEqualTo("student@example.com");
    }

    @Test
    @DisplayName("FR-03 Varsayılan rol STUDENT olmalı")
    void shouldPersistStudentRole() {

        UserResponse response =
                authService.register(createRequest());

        entityManager.clear();

        AppUser user = userRepository
                .findById(response.id())
                .orElseThrow();

        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        assertThat(response.role()).isEqualTo(Role.STUDENT);
    }

    @Test
    @DisplayName("BR-07 Yeni hesap aktif olmalı")
    void shouldPersistActiveAccount() {

        UserResponse response =
                authService.register(createRequest());

        entityManager.clear();

        AppUser user = userRepository
                .findById(response.id())
                .orElseThrow();

        assertThat(user.isActive()).isTrue();
        assertThat(response.active()).isTrue();
    }

    @Test
    @DisplayName("NFR-02 Parola açık metin olarak saklanmamalı")
    void shouldNotStorePlainTextPassword() {

        RegisterRequest request = createRequest();

        UserResponse response = authService.register(request);

        String storedHash = getStoredPasswordHash(response.id());

        assertThat(storedHash).isNotBlank();
        assertThat(storedHash).isNotEqualTo(request.password());
    }

    @Test
    @DisplayName("NFR-01 Doğru parola BCrypt ile doğrulanabilmeli")
    void shouldMatchCorrectPassword() {

        RegisterRequest request = createRequest();

        UserResponse response = authService.register(request);

        String storedHash = getStoredPasswordHash(response.id());

        assertThat(passwordEncoder.matches(
                request.password(),
                storedHash
        )).isTrue();
    }

    @Test
    @DisplayName("Yanlış parola doğrulanmamalı")
    void shouldRejectIncorrectPassword() {

        UserResponse response =
                authService.register(createRequest());

        String storedHash = getStoredPasswordHash(response.id());

        assertThat(passwordEncoder.matches(
                "WrongPassword123",
                storedHash
        )).isFalse();
    }

    @Test
    @DisplayName("Aynı parolalar farklı özetler üretmeli")
    void shouldGenerateDifferentHashesForSamePassword() {

        RegisterRequest firstRequest = createRequest();

        RegisterRequest secondRequest = new RegisterRequest(
                "Ali",
                "Kaya",
                "second@example.com",
                "Test1234"
        );

        UserResponse first = authService.register(firstRequest);
        UserResponse second = authService.register(secondRequest);

        String firstHash = getStoredPasswordHash(first.id());
        String secondHash = getStoredPasswordHash(second.id());

        assertThat(firstHash).isNotEqualTo(secondHash);

        assertThat(passwordEncoder.matches(
                firstRequest.password(),
                firstHash
        )).isTrue();

        assertThat(passwordEncoder.matches(
                secondRequest.password(),
                secondHash
        )).isTrue();
    }

    @Test
    @DisplayName("BR-01 Null kayıt isteği reddedilmeli")
    void shouldRejectNullRequest() {

        assertThrows(
                ConstraintViolationException.class,
                () -> authService.register(null)
        );
    }

    @Test
    @DisplayName("BR-01 Boş isimle kayıt yapılamamalı")
    void shouldRejectBlankFirstName() {

        RegisterRequest request = new RegisterRequest(
                "   ",
                "Yılmaz",
                "student@example.com",
                "Test1234"
        );

        assertThrows(
                ConstraintViolationException.class,
                () -> authService.register(request)
        );

        assertThat(userRepository.existsByEmail(request.email()))
                .isFalse();
    }

    @Test
    @DisplayName("BR-03 Geçersiz e-posta reddedilmeli")
    void shouldRejectInvalidEmail() {

        RegisterRequest request = new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                "invalid-email",
                "Test1234"
        );

        assertThrows(
                ConstraintViolationException.class,
                () -> authService.register(request)
        );

        assertThat(userRepository.existsByEmail(request.email()))
                .isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Test123",
        "test1234",
        "TEST1234",
        "TestTest",
        "12345678"
    })
    @DisplayName("BR-05 Geçersiz parolalar reddedilmeli")
    void shouldRejectInvalidPassword(String password) {

        RegisterRequest request = new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                "student@example.com",
                password
        );

        assertThrows(
                ConstraintViolationException.class,
                () -> authService.register(request)
        );

        assertThat(userRepository.existsByEmail(request.email()))
                .isFalse();
    }
}