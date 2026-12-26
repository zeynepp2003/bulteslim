package com.bulteslim.admin;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.audit.AuditLogRepository;
import com.bulteslim.audit.AuditLogService;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@DisplayName("Yönetici işlemleri rollback entegrasyon testleri")
class AdminUserManagementRollbackIT {

    private static final String HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    private static final String AUDIT_ERROR =
            "Denetim servisi hatası";

    @Autowired
    private AdminUserManagementService service;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private AuditLogService auditLogService;

    private AppUser admin;

    private AppUser student;

    @BeforeEach
    void setUp() {

        admin = createUser(Role.ADMIN);

        student = createUser(Role.STUDENT);
    }

    private AppUser createUser(Role role) {

        AppUser user = new AppUser(
                "Zeynep",
                "Demir",
                UUID.randomUUID() + "@example.com",
                HASH
        );

        user.changeRole(role);

        return userRepository.saveAndFlush(user);
    }

    @AfterEach
    void cleanUp() {

        if (student != null) {
            userRepository.deleteById(student.getId());
        }

        if (admin != null) {
            userRepository.deleteById(admin.getId());
        }
    }

    private AppUser reloadStudent() {

        return userRepository.findById(student.getId())
                .orElseThrow();
    }

    private void changeRole() {

        service.changeRole(
                admin.getId(),
                student.getId(),
                student.getVersion(),
                new ChangeRoleRequest(Role.STAFF)
        );
    }

    private void changeStatus(boolean active) {

        service.changeStatus(
                admin.getId(),
                student.getId(),
                student.getVersion(),
                new ChangeStatusRequest(active)
        );
    }

    private void simulateRoleAuditFailure() {

        doThrow(new IllegalStateException(AUDIT_ERROR))
                .when(auditLogService)
                .logRoleChange(
                        admin.getId(),
                        student.getId(),
                        Role.STUDENT,
                        Role.STAFF
                );
    }

    private void simulateStatusAuditFailure(
            boolean previousStatus,
            boolean newStatus
    ) {

        doThrow(new IllegalStateException(AUDIT_ERROR))
                .when(auditLogService)
                .logAccountStatusChange(
                        admin.getId(),
                        student.getId(),
                        previousStatus,
                        newStatus
                );
    }

    private void assertRoleFailure() {

        assertThatThrownBy(this::changeRole)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(AUDIT_ERROR);
    }

    private void assertStatusFailure(boolean active) {

        assertThatThrownBy(() -> changeStatus(active))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(AUDIT_ERROR);
    }

    @Test
    @DisplayName("Denetim hatasında rol değişikliği geri alınmalı")
    void shouldRollbackRoleChangeWhenAuditFails() {

        simulateRoleAuditFailure();

        assertRoleFailure();

        AppUser updated = reloadStudent();

        assertThat(updated.getRole()).isEqualTo(Role.STUDENT);

        verify(auditLogService).logRoleChange(
                admin.getId(),
                student.getId(),
                Role.STUDENT,
                Role.STAFF
        );
    }

    @Test
    @DisplayName("Rol değişikliği rollback sonrası sürüm korunmalı")
    void shouldPreserveVersionAfterRoleRollback() {

        long version = student.getVersion();

        simulateRoleAuditFailure();

        assertRoleFailure();

        assertThat(reloadStudent().getVersion())
                .isEqualTo(version);
    }

    @Test
    @DisplayName("Rol rollback sonrası hesap durumu korunmalı")
    void shouldPreserveStatusAfterRoleRollback() {

        simulateRoleAuditFailure();

        assertRoleFailure();

        assertThat(reloadStudent().isActive()).isTrue();
    }

    @Test
    @DisplayName("Rol rollback sonrası profil bilgileri korunmalı")
    void shouldPreserveProfileAfterRoleRollback() {

        simulateRoleAuditFailure();

        assertRoleFailure();

        AppUser updated = reloadStudent();

        assertThat(updated.getFirstName())
                .isEqualTo(student.getFirstName());

        assertThat(updated.getLastName())
                .isEqualTo(student.getLastName());

        assertThat(updated.getEmail())
                .isEqualTo(student.getEmail());
    }

    @Test
    @DisplayName("Rol rollback sonrası denetim kaydı oluşmamalı")
    void shouldNotPersistAuditAfterRoleFailure() {

        simulateRoleAuditFailure();

        assertRoleFailure();

        assertThat(
                auditLogRepository.countByEntityTypeAndEntityId(
                        "USER",
                        student.getId()
                )
        ).isZero();
    }

    @Test
    @DisplayName("Rol değişikliği denetimden önce yazılmalı")
    void shouldFlushRoleBeforeAuditAndRollback() {

        doAnswer(invocation -> {

            String role = jdbcTemplate.queryForObject(
                    "SELECT role FROM users WHERE id = ?",
                    String.class,
                    student.getId()
            );

            assertThat(role).isEqualTo("STAFF");

            throw new IllegalStateException(AUDIT_ERROR);

        }).when(auditLogService).logRoleChange(
                admin.getId(),
                student.getId(),
                Role.STUDENT,
                Role.STAFF
        );

        assertRoleFailure();

        assertThat(reloadStudent().getRole())
                .isEqualTo(Role.STUDENT);
    }

    @Test
    @DisplayName("Denetim bütünlük hatasında rol geri alınmalı")
    void shouldRollbackRoleOnIntegrityFailure() {

        doThrow(new DataIntegrityViolationException(
                "Audit persistence error"
        )).when(auditLogService).logRoleChange(
                admin.getId(),
                student.getId(),
                Role.STUDENT,
                Role.STAFF
        );

        assertThatThrownBy(this::changeRole)
                .isInstanceOf(DataIntegrityViolationException.class);

        AppUser updated = reloadStudent();

        assertThat(updated.getRole()).isEqualTo(Role.STUDENT);

        assertThat(updated.getVersion())
                .isEqualTo(student.getVersion());
    }

    @Test
    @DisplayName("Denetim hatasında pasifleştirme geri alınmalı")
    void shouldRollbackDeactivation() {

        simulateStatusAuditFailure(true, false);

        assertStatusFailure(false);

        assertThat(reloadStudent().isActive()).isTrue();

        verify(auditLogService).logAccountStatusChange(
                admin.getId(),
                student.getId(),
                true,
                false
        );
    }

    @Test
    @DisplayName("Denetim hatasında aktifleştirme geri alınmalı")
    void shouldRollbackActivation() {

        student.deactivate();

        student = userRepository.saveAndFlush(student);

        simulateStatusAuditFailure(false, true);

        assertStatusFailure(true);

        assertThat(reloadStudent().isActive()).isFalse();

        verify(auditLogService).logAccountStatusChange(
                admin.getId(),
                student.getId(),
                false,
                true
        );
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Durum rollback sonrası sürüm korunmalı")
    void shouldPreserveVersionAfterStatusRollback(
            boolean initialStatus
    ) {

        if (!initialStatus) {
            student.deactivate();

            student = userRepository.saveAndFlush(student);
        }

        long version = student.getVersion();

        simulateStatusAuditFailure(
                initialStatus,
                !initialStatus
        );

        assertStatusFailure(!initialStatus);

        AppUser updated = reloadStudent();

        assertThat(updated.getVersion()).isEqualTo(version);

        assertThat(updated.isActive()).isEqualTo(initialStatus);
    }

    @Test
    @DisplayName("Durum rollback sonrası rol korunmalı")
    void shouldPreserveRoleAfterStatusRollback() {

        simulateStatusAuditFailure(true, false);

        assertStatusFailure(false);

        assertThat(reloadStudent().getRole())
                .isEqualTo(Role.STUDENT);
    }

    @Test
    @DisplayName("Durum rollback sonrası denetim kaydı oluşmamalı")
    void shouldNotPersistAuditAfterStatusFailure() {

        simulateStatusAuditFailure(true, false);

        assertStatusFailure(false);

        assertThat(
                auditLogRepository.countByEntityTypeAndEntityId(
                        "USER",
                        student.getId()
                )
        ).isZero();
    }

    @Test
    @DisplayName("Durum değişikliği denetimden önce yazılmalı")
    void shouldFlushStatusBeforeAuditAndRollback() {

        doAnswer(invocation -> {

            Boolean active = jdbcTemplate.queryForObject(
                    "SELECT is_active FROM users WHERE id = ?",
                    Boolean.class,
                    student.getId()
            );

            assertThat(active).isFalse();

            throw new IllegalStateException(AUDIT_ERROR);

        }).when(auditLogService).logAccountStatusChange(
                admin.getId(),
                student.getId(),
                true,
                false
        );

        assertStatusFailure(false);

        assertThat(reloadStudent().isActive()).isTrue();
    }

    @Test
    @DisplayName("Denetim bütünlük hatasında durum geri alınmalı")
    void shouldRollbackStatusOnIntegrityFailure() {

        doThrow(new DataIntegrityViolationException(
                "Audit persistence error"
        )).when(auditLogService).logAccountStatusChange(
                admin.getId(),
                student.getId(),
                true,
                false
        );

        assertThatThrownBy(() -> changeStatus(false))
                .isInstanceOf(DataIntegrityViolationException.class);

        AppUser updated = reloadStudent();

        assertThat(updated.isActive()).isTrue();

        assertThat(updated.getVersion())
                .isEqualTo(student.getVersion());
    }

    @Test
    @DisplayName("Rollback sonrasında parola özeti korunmalı")
    void shouldPreservePasswordAfterRollback() {

        simulateRoleAuditFailure();

        assertRoleFailure();

        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE id = ?",
                String.class,
                student.getId()
        );

        assertThat(passwordHash).isEqualTo(HASH);
    }

    @Test
    @DisplayName("Rollback yönetici hesabını etkilememeli")
    void shouldPreserveAdministratorAfterRollback() {

        simulateRoleAuditFailure();

        assertRoleFailure();

        AppUser updatedAdmin = userRepository
                .findById(admin.getId())
                .orElseThrow();

        assertThat(updatedAdmin.getRole()).isEqualTo(Role.ADMIN);

        assertThat(updatedAdmin.isActive()).isTrue();

        assertThat(updatedAdmin.getVersion())
                .isEqualTo(admin.getVersion());
    }
}