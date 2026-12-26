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
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.audit.AuditAction;
import com.bulteslim.audit.AuditLogRepository;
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
    private AuditLogRepository auditLogRepository;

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
        @Test
    @DisplayName("BR-90 Başarılı kayıt denetim kaydı oluşturmalı")
    void shouldCreateRegistrationAuditLog() {

        long before = auditLogRepository.count();

        authService.register(createRequest());

        entityManager.flush();
        entityManager.clear();

        assertThat(auditLogRepository.count())
                .isEqualTo(before + 1);
    }

    @Test
    @DisplayName("Kayıt işlemi USER_REGISTERED olarak saklanmalı")
    void shouldCreateCorrectAuditAction() {

        long before = auditLogRepository.countByAction(
                AuditAction.USER_REGISTERED
        );

        authService.register(createRequest());

        entityManager.flush();

        long after = auditLogRepository.countByAction(
                AuditAction.USER_REGISTERED
        );

        assertThat(after).isEqualTo(before + 1);
    }

    @Test
    @DisplayName("FR-82 Denetim kaydı doğru kullanıcıya bağlanmalı")
    void shouldLinkAuditLogToRegisteredUser() {

        UserResponse response =
                authService.register(createRequest());

        entityManager.flush();

        long count = auditLogRepository
                .countByEntityTypeAndEntityId(
                        "USER",
                        response.id()
                );

        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("Kayıt işleminde aktör kimliği doğru saklanmalı")
    void shouldStoreCorrectRegistrationActor() {

        UserResponse response =
                authService.register(createRequest());

        entityManager.flush();

        Long actorId = jdbcTemplate.queryForObject(
                """
                SELECT actor_id
                FROM audit_logs
                WHERE action = 'USER_REGISTERED'
                AND entity_type = 'USER'
                AND entity_id = ?
                """,
                Long.class,
                response.id()
        );

        assertThat(actorId).isEqualTo(response.id());
    }

    @Test
    @DisplayName("Kayıt işleminde eski JSON değeri boş olmalı")
    void shouldStoreNullOldAuditValue() {

        UserResponse response =
                authService.register(createRequest());

        entityManager.flush();

        Boolean oldValueIsNull = jdbcTemplate.queryForObject(
                """
                SELECT old_value IS NULL
                FROM audit_logs
                WHERE action = 'USER_REGISTERED'
                AND entity_type = 'USER'
                AND entity_id = ?
                """,
                Boolean.class,
                response.id()
        );

        assertThat(oldValueIsNull).isTrue();
    }

    @Test
    @DisplayName("Kayıt işleminde varsayılan rol doğru saklanmalı")
    void shouldStoreStudentRoleInAuditLog() {

        UserResponse response =
                authService.register(createRequest());

        entityManager.flush();

        String role = jdbcTemplate.queryForObject(
                """
                SELECT new_value ->> 'role'
                FROM audit_logs
                WHERE action = 'USER_REGISTERED'
                AND entity_type = 'USER'
                AND entity_id = ?
                """,
                String.class,
                response.id()
        );

        assertThat(role).isEqualTo("STUDENT");
    }

    @Test
    @DisplayName("Kayıt işleminde aktiflik bilgisi saklanmalı")
    void shouldStoreActiveStatusInAuditLog() {

        UserResponse response =
                authService.register(createRequest());

        entityManager.flush();

        String active = jdbcTemplate.queryForObject(
                """
                SELECT new_value ->> 'active'
                FROM audit_logs
                WHERE action = 'USER_REGISTERED'
                AND entity_type = 'USER'
                AND entity_id = ?
                """,
                String.class,
                response.id()
        );

        assertThat(active).isEqualTo("true");
    }

    @Test
    @DisplayName("Kayıt denetiminde işlem zamanı oluşturulmalı")
    void shouldGenerateRegistrationAuditTimestamp() {

        UserResponse response =
                authService.register(createRequest());

        entityManager.flush();

        Boolean hasTimestamp = jdbcTemplate.queryForObject(
                """
                SELECT created_at IS NOT NULL
                FROM audit_logs
                WHERE action = 'USER_REGISTERED'
                AND entity_type = 'USER'
                AND entity_id = ?
                """,
                Boolean.class,
                response.id()
        );

        assertThat(hasTimestamp).isTrue();
    }

    @Test
    @DisplayName("BR-92 Hassas bilgiler denetim kaydına yazılmamalı")
    void shouldNotStoreSensitiveRegistrationData() {

        UserResponse response =
                authService.register(createRequest());

        entityManager.flush();

        String hash = getStoredPasswordHash(response.id());

        String auditData = jdbcTemplate.queryForObject(
                """
                SELECT
                    COALESCE(old_value::text, '') ||
                    COALESCE(new_value::text, '') ||
                    COALESCE(description, '')
                FROM audit_logs
                WHERE action = 'USER_REGISTERED'
                AND entity_type = 'USER'
                AND entity_id = ?
                """,
                String.class,
                response.id()
        );

        assertThat(auditData)
                .doesNotContain("Test1234")
                .doesNotContain(hash)
                .doesNotContain("student@example.com")
                .doesNotContain("password")
                .doesNotContain("passwordHash")
                .doesNotContain("accessToken")
                .doesNotContain("passwordVersion");
    }

    @Test
    @DisplayName("Mükerrer kayıt yeni denetim kaydı oluşturmamalı")
    void shouldNotAuditDuplicateRegistration() {

        authService.register(createRequest());

        entityManager.flush();

        long before = auditLogRepository.count();

        assertThrows(
                EmailAlreadyExistsException.class,
                () -> authService.register(createRequest())
        );

        assertThat(auditLogRepository.count())
                .isEqualTo(before);
    }

    @Test
    @DisplayName("Geçersiz e-posta denetim kaydı oluşturmamalı")
    void shouldNotAuditInvalidEmail() {

        long before = auditLogRepository.count();

        RegisterRequest invalid = new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                "invalid-email",
                "Test1234"
        );

        assertThrows(
                ConstraintViolationException.class,
                () -> authService.register(invalid)
        );

        assertThat(auditLogRepository.count())
                .isEqualTo(before);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "12345678",
            "abcdefgh",
            "ABCDEFGH",
            "Test123",
            "test1234"
    })
    @DisplayName("Geçersiz parola denetim kaydı oluşturmamalı")
    void shouldNotAuditInvalidPassword(String password) {

        long before = auditLogRepository.count();

        RegisterRequest invalid = new RegisterRequest(
                "Ayşe",
                "Yılmaz",
                "invalidpassword@example.com",
                password
        );

        assertThrows(
                ConstraintViolationException.class,
                () -> authService.register(invalid)
        );

        assertThat(auditLogRepository.count())
                .isEqualTo(before);
    }

    @Test
    @DisplayName("Farklı kullanıcı kayıtları ayrı denetim kaydı oluşturmalı")
    void shouldCreateSeparateRegistrationLogs() {

        UserResponse first =
                authService.register(createRequest());

        UserResponse second = authService.register(
                new RegisterRequest(
                        "Mehmet",
                        "Kaya",
                        "second@example.com",
                        "Test1234"
                )
        );

        entityManager.flush();

        assertThat(
                auditLogRepository.countByActorId(first.id())
        ).isEqualTo(1);

        assertThat(
                auditLogRepository.countByActorId(second.id())
        ).isEqualTo(1);
    }

    @Test
    @DisplayName("Rollback kullanıcı ve denetim kaydını geri almalı")
    void shouldRollbackRegistrationAndAuditTogether() {

        UserResponse response =
                authService.register(createRequest());

        entityManager.flush();

        Long userId = response.id();

        assertThat(userRepository.existsById(userId))
                .isTrue();

        assertThat(
                auditLogRepository.countByActorId(userId)
        ).isEqualTo(1);

        TestTransaction.flagForRollback();
        TestTransaction.end();

        assertThat(userRepository.existsById(userId))
                .isFalse();

        assertThat(
                auditLogRepository.countByActorId(userId)
        ).isZero();
    }
}