package com.bulteslim.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.audit.AuditLogRepository;
import com.bulteslim.exception.StaleUserVersionException;
import com.bulteslim.exception.UserNotFoundException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Yönetici kullanıcı yönetimi entegrasyon testleri")
class AdminUserManagementServiceIT {

    private static final String HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    @Autowired
    private AdminUserManagementService service;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private AppUser admin;

    private AppUser student;

    private AppUser staff;

    private AppUser otherAdmin;

    @BeforeEach
    void setUp() {

        admin = createUser("admin@example.com", Role.ADMIN);

        student = createUser("student@example.com", Role.STUDENT);

        staff = createUser("staff@example.com", Role.STAFF);

        otherAdmin = createUser("otheradmin@example.com", Role.ADMIN);

        entityManager.flush();
        entityManager.clear();
    }

    private AppUser createUser(String email, Role role) {

        AppUser user = new AppUser(
                "Zeynep",
                "Demir",
                email,
                HASH
        );

        user.changeRole(role);

        return userRepository.saveAndFlush(user);
    }

    private AppUser reloadUser(Long id) {

        entityManager.flush();
        entityManager.clear();

        return userRepository.findById(id)
                .orElseThrow();
    }

    private AdminUserResponse changeRole(
            AppUser target,
            Role role
    ) {

        return service.changeRole(
                admin.getId(),
                target.getId(),
                target.getVersion(),
                new ChangeRoleRequest(role)
        );
    }

    private AdminUserResponse changeStatus(
            AppUser target,
            boolean active
    ) {

        return service.changeStatus(
                admin.getId(),
                target.getId(),
                target.getVersion(),
                new ChangeStatusRequest(active)
        );
    }

    private long auditCount(Long userId) {

        return auditLogRepository
                .countByEntityTypeAndEntityId("USER", userId);
    }

    private void assertAudit(
            Long userId,
            String action,
            String oldValue,
            String newValue
    ) {

        entityManager.flush();

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE actor_id = ?
                  AND entity_type = 'USER'
                  AND entity_id = ?
                  AND action = ?
                  AND old_value = CAST(? AS jsonb)
                  AND new_value = CAST(? AS jsonb)
                  AND created_at IS NOT NULL
                """,
                Long.class,
                admin.getId(),
                userId,
                action,
                oldValue,
                newValue
        );

        assertThat(count).isEqualTo(1L);
    }

    @Test
    @DisplayName("FR-15 Öğrenci görevli yapılabilmeli")
    void shouldChangeStudentToStaff() {

        AdminUserResponse response =
                changeRole(student, Role.STAFF);

        assertThat(response.role()).isEqualTo(Role.STAFF);

        AppUser updated = reloadUser(student.getId());

        assertThat(updated.getRole()).isEqualTo(Role.STAFF);
    }

    @Test
    @DisplayName("FR-15 Görevli öğrenci yapılabilmeli")
    void shouldChangeStaffToStudent() {

        changeRole(staff, Role.STUDENT);

        AppUser updated = reloadUser(staff.getId());

        assertThat(updated.getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    @DisplayName("Rol değişiminde kullanıcı kimliği korunmalı")
    void shouldPreserveUserId() {

        AdminUserResponse response =
                changeRole(student, Role.STAFF);

        assertThat(response.id()).isEqualTo(student.getId());
    }

    @Test
    @DisplayName("Rol değişiminde profil bilgileri korunmalı")
    void shouldPreserveProfileInformation() {

        changeRole(student, Role.STAFF);

        AppUser updated = reloadUser(student.getId());

        assertThat(updated.getFirstName())
                .isEqualTo(student.getFirstName());

        assertThat(updated.getLastName())
                .isEqualTo(student.getLastName());

        assertThat(updated.getEmail())
                .isEqualTo(student.getEmail());
    }

    @Test
    @DisplayName("Rol değişiminde parola özeti korunmalı")
    void shouldPreservePasswordHash() {

        changeRole(student, Role.STAFF);

        String hash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE id = ?",
                String.class,
                student.getId()
        );

        assertThat(hash).isEqualTo(HASH);
    }

    @Test
    @DisplayName("Rol değişimi hesap durumunu değiştirmemeli")
    void shouldPreserveActiveStatus() {

        changeRole(student, Role.STAFF);

        assertThat(reloadUser(student.getId()).isActive())
                .isTrue();
    }

    @Test
    @DisplayName("Rol değişimi sürüm numarasını artırmalı")
    void shouldIncrementVersionAfterRoleChange() {

        long oldVersion = student.getVersion();

        AdminUserResponse response =
                changeRole(student, Role.STAFF);

        AppUser updated = reloadUser(student.getId());

        assertThat(updated.getVersion())
                .isEqualTo(oldVersion + 1);

        assertThat(response.version())
                .isEqualTo(updated.getVersion());
    }

    @Test
    @DisplayName("Aynı rol tekrar atanırsa sürüm değişmemeli")
    void shouldNotIncrementVersionForSameRole() {

        long oldVersion = student.getVersion();

        changeRole(student, Role.STUDENT);

        assertThat(reloadUser(student.getId()).getVersion())
                .isEqualTo(oldVersion);
    }

    @Test
    @DisplayName("Aynı rol için denetim kaydı oluşmamalı")
    void shouldNotAuditSameRole() {

        changeRole(student, Role.STUDENT);

        assertThat(auditCount(student.getId())).isZero();
    }

    @Test
    @DisplayName("FR-17 Yönetici kendi rolünü değiştirememeli")
    void shouldRejectOwnRoleChange() {

        assertThatThrownBy(
                () -> changeRole(admin, Role.STUDENT)
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(auditCount(admin.getId())).isZero();
    }

    @Test
    @DisplayName("Başka yöneticinin rolü değiştirilememeli")
    void shouldRejectOtherAdministratorRoleChange() {

        assertThatThrownBy(
                () -> changeRole(otherAdmin, Role.STAFF)
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(auditCount(otherAdmin.getId())).isZero();
    }

    @Test
    @DisplayName("ADMIN rolü atanması engellenmeli")
    void shouldRejectAdminRoleAssignment() {

        assertThatThrownBy(
                () -> changeRole(student, Role.ADMIN)
        ).isInstanceOf(ConstraintViolationException.class);

        assertThat(auditCount(student.getId())).isZero();
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "STAFF"}
    )
    @DisplayName("Yetkisiz kullanıcı rol değiştirememeli")
    void shouldRejectUnauthorizedRoleChange(Role role) {

        AppUser actor = role == Role.STUDENT
                ? student : staff;

        AppUser target = role == Role.STUDENT
                ? staff : student;

        assertThatThrownBy(
                () -> service.changeRole(
                        actor.getId(),
                        target.getId(),
                        target.getVersion(),
                        new ChangeRoleRequest(role)
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(auditCount(target.getId())).isZero();
    }

    @Test
    @DisplayName("Pasif yönetici rol değiştirememeli")
    void shouldRejectInactiveAdministrator() {

        AppUser actor = reloadUser(admin.getId());

        actor.deactivate();

        userRepository.saveAndFlush(actor);

        entityManager.clear();

        assertThatThrownBy(
                () -> changeRole(student, Role.STAFF)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Olmayan kullanıcının rolü değiştirilememeli")
    void shouldRejectMissingRoleTarget() {

        assertThatThrownBy(
                () -> service.changeRole(
                        admin.getId(),
                        Long.MAX_VALUE,
                        0L,
                        new ChangeRoleRequest(Role.STAFF)
                )
        ).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("FR-16 Kullanıcı pasifleştirilebilmeli")
    void shouldDeactivateUser() {

        AdminUserResponse response =
                changeStatus(student, false);

        assertThat(response.active()).isFalse();

        assertThat(reloadUser(student.getId()).isActive())
                .isFalse();
    }

    @Test
    @DisplayName("FR-16 Kullanıcı aktifleştirilebilmeli")
    void shouldActivateUser() {

        changeStatus(student, false);

        AppUser inactive = reloadUser(student.getId());

        AdminUserResponse response =
                changeStatus(inactive, true);

        assertThat(response.active()).isTrue();

        assertThat(reloadUser(student.getId()).isActive())
                .isTrue();
    }

    @Test
    @DisplayName("Durum değişiminde rol korunmalı")
    void shouldPreserveRoleAfterStatusChange() {

        changeStatus(staff, false);

        assertThat(reloadUser(staff.getId()).getRole())
                .isEqualTo(Role.STAFF);
    }

    @Test
    @DisplayName("Durum değişiminde sürüm artırılmalı")
    void shouldIncrementVersionAfterStatusChange() {

        long oldVersion = student.getVersion();

        AdminUserResponse response =
                changeStatus(student, false);

        assertThat(response.version())
                .isEqualTo(oldVersion + 1);

        assertThat(reloadUser(student.getId()).getVersion())
                .isEqualTo(oldVersion + 1);
    }

    @Test
    @DisplayName("Aynı hesap durumunda sürüm değişmemeli")
    void shouldPreserveVersionForSameStatus() {

        long version = student.getVersion();

        changeStatus(student, true);

        assertThat(reloadUser(student.getId()).getVersion())
                .isEqualTo(version);
    }

    @Test
    @DisplayName("Aynı durum için denetim kaydı oluşmamalı")
    void shouldNotAuditSameStatus() {

        changeStatus(student, true);

        assertThat(auditCount(student.getId())).isZero();
    }

    @Test
    @DisplayName("FR-18 Yönetici kendisini pasifleştirememeli")
    void shouldRejectAdministratorSelfDeactivation() {

        assertThatThrownBy(
                () -> changeStatus(admin, false)
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(auditCount(admin.getId())).isZero();
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "STAFF"}
    )
    @DisplayName("Yetkisiz kullanıcı hesap durumu değiştirememeli")
    void shouldRejectUnauthorizedStatusChange(Role role) {

        AppUser actor = role == Role.STUDENT
                ? student : staff;

        AppUser target = role == Role.STUDENT
                ? staff : student;

        assertThatThrownBy(
                () -> service.changeStatus(
                        actor.getId(),
                        target.getId(),
                        target.getVersion(),
                        new ChangeStatusRequest(false)
                )
        ).isInstanceOf(AccessDeniedException.class);

        assertThat(auditCount(target.getId())).isZero();
    }

    @Test
    @DisplayName("Olmayan hesabın durumu değiştirilememeli")
    void shouldRejectMissingStatusTarget() {

        assertThatThrownBy(
                () -> service.changeStatus(
                        admin.getId(),
                        Long.MAX_VALUE,
                        0L,
                        new ChangeStatusRequest(false)
                )
        ).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("FR-78 Rol değişikliği doğru kaydedilmeli")
    void shouldAuditRoleChange() {

        changeRole(student, Role.STAFF);

        assertAudit(
                student.getId(),
                "USER_ROLE_CHANGED",
                "{\"role\":\"STUDENT\"}",
                "{\"role\":\"STAFF\"}"
        );

        assertThat(auditCount(student.getId())).isEqualTo(1L);
    }

    @Test
    @DisplayName("FR-79 Pasifleştirme doğru kaydedilmeli")
    void shouldAuditDeactivation() {

        changeStatus(student, false);

        assertAudit(
                student.getId(),
                "USER_DEACTIVATED",
                "{\"active\":true}",
                "{\"active\":false}"
        );

        assertThat(auditCount(student.getId())).isEqualTo(1L);
    }

    @Test
    @DisplayName("FR-79 Aktifleştirme doğru kaydedilmeli")
    void shouldAuditActivation() {

        changeStatus(student, false);

        AppUser inactive = reloadUser(student.getId());

        changeStatus(inactive, true);

        assertAudit(
                student.getId(),
                "USER_ACTIVATED",
                "{\"active\":false}",
                "{\"active\":true}"
        );

        assertThat(auditCount(student.getId())).isEqualTo(2L);
    }

    @Test
    @DisplayName("Ardışık değişikliklerin geçmişi korunmalı")
    void shouldPreserveAuditHistory() {

        changeRole(student, Role.STAFF);

        AppUser updated = reloadUser(student.getId());

        changeStatus(updated, false);

        assertThat(auditCount(student.getId()))
                .isEqualTo(2L);

        AppUser result = reloadUser(student.getId());

        assertThat(result.getRole()).isEqualTo(Role.STAFF);
        assertThat(result.isActive()).isFalse();
        assertThat(result.getVersion()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Yeni kullanıcı sürümü sıfır olmalı")
    void shouldInitializeVersionToZero() {

        assertThat(reloadUser(student.getId()).getVersion())
                .isZero();
    }

    @Test
    @DisplayName("BR-88 Eski sürümle rol değiştirilememeli")
    void shouldRejectStaleRoleVersion() {

        long oldVersion = student.getVersion();

        changeRole(student, Role.STAFF);

        entityManager.clear();

        assertThatThrownBy(
                () -> service.changeRole(
                        admin.getId(),
                        student.getId(),
                        oldVersion,
                        new ChangeRoleRequest(Role.STUDENT)
                )
        ).isInstanceOf(StaleUserVersionException.class);

        assertThat(auditCount(student.getId())).isEqualTo(1L);
    }

    @Test
    @DisplayName("BR-88 Eski sürümle durum değiştirilememeli")
    void shouldRejectStaleStatusVersion() {

        long oldVersion = student.getVersion();

        changeStatus(student, false);

        entityManager.clear();

        assertThatThrownBy(
                () -> service.changeStatus(
                        admin.getId(),
                        student.getId(),
                        oldVersion,
                        new ChangeStatusRequest(true)
                )
        ).isInstanceOf(StaleUserVersionException.class);

        assertThat(auditCount(student.getId())).isEqualTo(1L);
    }

    @Test
    @DisplayName("Gelecekteki sürüm kabul edilmemeli")
    void shouldRejectFutureVersion() {

        assertThatThrownBy(
                () -> service.changeRole(
                        admin.getId(),
                        student.getId(),
                        student.getVersion() + 1,
                        new ChangeRoleRequest(Role.STAFF)
                )
        ).isInstanceOf(StaleUserVersionException.class);

        assertThat(auditCount(student.getId())).isZero();
    }

    @Test
    @DisplayName("JPA eski kayıt güncellemesini engellemeli")
    void shouldRejectOptimisticLockConflict() {

        AppUser managed = reloadUser(student.getId());

        long oldVersion = managed.getVersion();

        jdbcTemplate.update(
                """
                UPDATE users
                SET version = version + 1
                WHERE id = ?
                """,
                managed.getId()
        );

        assertThatThrownBy(
                () -> service.changeRole(
                        admin.getId(),
                        managed.getId(),
                        oldVersion,
                        new ChangeRoleRequest(Role.STAFF)
                )
        ).isInstanceOf(OptimisticLockingFailureException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1, -100})
    @DisplayName("Geçersiz yönetici kimliği reddedilmeli")
    void shouldRejectInvalidAdministratorId(Long id) {

        assertThatThrownBy(
                () -> service.changeRole(
                        id,
                        student.getId(),
                        student.getVersion(),
                        new ChangeRoleRequest(Role.STAFF)
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1, -100})
    @DisplayName("Geçersiz hedef kullanıcı kimliği reddedilmeli")
    void shouldRejectInvalidTargetId(Long id) {

        assertThatThrownBy(
                () -> service.changeStatus(
                        admin.getId(),
                        id,
                        0L,
                        new ChangeStatusRequest(false)
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {-1, -100})
    @DisplayName("Geçersiz sürüm numarası reddedilmeli")
    void shouldRejectInvalidVersion(Long version) {

        assertThatThrownBy(
                () -> service.changeRole(
                        admin.getId(),
                        student.getId(),
                        version,
                        new ChangeRoleRequest(Role.STAFF)
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Null rol isteği reddedilmeli")
    void shouldRejectNullRoleRequest() {

        assertThatThrownBy(
                () -> service.changeRole(
                        admin.getId(),
                        student.getId(),
                        student.getVersion(),
                        null
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Null durum isteği reddedilmeli")
    void shouldRejectNullStatusRequest() {

        assertThatThrownBy(
                () -> service.changeStatus(
                        admin.getId(),
                        student.getId(),
                        student.getVersion(),
                        null
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Null rol değeri reddedilmeli")
    void shouldRejectNullRole() {

        assertThatThrownBy(
                () -> changeRole(student, null)
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Null hesap durumu reddedilmeli")
    void shouldRejectNullActiveStatus() {

        assertThatThrownBy(
                () -> service.changeStatus(
                        admin.getId(),
                        student.getId(),
                        student.getVersion(),
                        new ChangeStatusRequest(null)
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }
}