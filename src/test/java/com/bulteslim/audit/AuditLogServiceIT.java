package com.bulteslim.audit;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Denetim kayıt servisi entegrasyon testleri")
class AuditLogServiceIT {

    private static final String HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private AppUser admin;

    private AppUser student;

    @BeforeEach
    void setUp() {

        admin = new AppUser(
                "Zeynep",
                "Demir",
                "auditadmin@example.com",
                HASH
        );

        admin.changeRole(Role.ADMIN);

        admin = userRepository.saveAndFlush(admin);

        student = new AppUser(
                "Ayşe",
                "Yılmaz",
                "auditstudent@example.com",
                HASH
        );

        student = userRepository.saveAndFlush(student);

        entityManager.flush();
        entityManager.clear();
    }

    private PageRequest pageRequest() {

        return PageRequest.of(
                0,
                20,
                Sort.by(
                        Sort.Direction.DESC,
                        "id"
                )
        );
    }

    private AuditLog latestLog() {

        entityManager.flush();
        entityManager.clear();

        return auditLogRepository
                .findAll(pageRequest())
                .getContent()
                .get(0);
    }

    private void logRegistration() {

        auditLogService.logUserRegistration(
                student.getId()
        );
    }

    private void logRoleChange() {

        auditLogService.logRoleChange(
                admin.getId(),
                student.getId(),
                Role.STUDENT,
                Role.STAFF
        );
    }

    private void logActivation() {

        auditLogService.logAccountStatusChange(
                admin.getId(),
                student.getId(),
                false,
                true
        );
    }

    private void logDeactivation() {

        auditLogService.logAccountStatusChange(
                admin.getId(),
                student.getId(),
                true,
                false
        );
    }

    @Test
    @DisplayName("Kullanıcı kaydı PostgreSQL'e kaydedilmeli")
    void shouldPersistRegistrationLog() {

        long before = auditLogRepository.count();

        logRegistration();

        assertThat(auditLogRepository.count())
                .isEqualTo(before + 1);
    }

    @Test
    @DisplayName("Kayıt işlem türü doğru saklanmalı")
    void shouldStoreRegistrationAction() {

        logRegistration();

        AuditLog log = latestLog();

        assertThat(log.getAction())
                .isEqualTo(AuditAction.USER_REGISTERED);
    }

    @Test
    @DisplayName("FR-82 İşlemi gerçekleştiren kullanıcı saklanmalı")
    void shouldStoreRegistrationActor() {

        logRegistration();

        AuditLog log = latestLog();

        assertThat(log.getActorId())
                .isEqualTo(student.getId());

        assertThat(log.getEntityId())
                .isEqualTo(student.getId());

        assertThat(log.getEntityType())
                .isEqualTo("USER");
    }

    @Test
    @DisplayName("Denetim kaydı kimliği otomatik oluşturulmalı")
    void shouldGenerateAuditLogId() {

        logRegistration();

        AuditLog log = latestLog();

        assertThat(log.getId()).isNotNull();
        assertThat(log.getId()).isPositive();
    }

    @Test
    @DisplayName("FR-82 İşlem zamanı veritabanından okunabilmeli")
    void shouldReadGeneratedCreationTime() {

        logRegistration();

        AuditLog log = latestLog();

        assertThat(log.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Yeni kayıtta eski JSON değeri NULL olmalı")
    void shouldStoreNullOldRegistrationValue() {

        logRegistration();

        AuditLog log = latestLog();

        assertThat(log.getOldValue()).isNull();
    }

    @Test
    @DisplayName("Kullanıcı kayıt bilgileri JSONB olarak saklanmalı")
    void shouldPersistRegistrationJson() {

        logRegistration();

        AuditLog log = latestLog();

        assertThat(log.getNewValue())
                .containsEntry("role", "STUDENT")
                .containsEntry("active", true)
                .containsOnlyKeys("role", "active");
    }

    @Test
    @DisplayName("Kayıt açıklaması doğru saklanmalı")
    void shouldPersistRegistrationDescription() {

        logRegistration();

        AuditLog log = latestLog();

        assertThat(log.getDescription())
                .isEqualTo("Kullanıcı kaydı oluşturuldu.");
    }

    @Test
    @DisplayName("FR-78 Rol değişikliği kaydedilmeli")
    void shouldPersistRoleChange() {

        logRoleChange();

        AuditLog log = latestLog();

        assertThat(log.getAction())
                .isEqualTo(AuditAction.USER_ROLE_CHANGED);

        assertThat(log.getActorId())
                .isEqualTo(admin.getId());

        assertThat(log.getEntityId())
                .isEqualTo(student.getId());
    }

    @Test
    @DisplayName("Rol değişikliğinin eski ve yeni değerleri korunmalı")
    void shouldPersistRoleChangeValues() {

        logRoleChange();

        AuditLog log = latestLog();

        assertThat(log.getOldValue())
                .containsOnlyKeys("role")
                .containsEntry("role", "STUDENT");

        assertThat(log.getNewValue())
                .containsOnlyKeys("role")
                .containsEntry("role", "STAFF");
    }

    @Test
    @DisplayName("Görevliden öğrenciye rol değişimi saklanmalı")
    void shouldPersistStaffToStudentChange() {

        auditLogService.logRoleChange(
                admin.getId(),
                student.getId(),
                Role.STAFF,
                Role.STUDENT
        );

        AuditLog log = latestLog();

        assertThat(log.getOldValue())
                .containsEntry("role", "STAFF");

        assertThat(log.getNewValue())
                .containsEntry("role", "STUDENT");
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @DisplayName("Aynı rol tekrar verildiğinde kayıt oluşmamalı")
    void shouldNotPersistUnchangedRole(Role role) {

        long before = auditLogRepository.count();

        auditLogService.logRoleChange(
                admin.getId(),
                student.getId(),
                role,
                role
        );

        assertThat(auditLogRepository.count())
                .isEqualTo(before);
    }

    @Test
    @DisplayName("FR-79 Hesap aktivasyonu kaydedilmeli")
    void shouldPersistAccountActivation() {

        logActivation();

        AuditLog log = latestLog();

        assertThat(log.getAction())
                .isEqualTo(AuditAction.USER_ACTIVATED);

        assertThat(log.getOldValue())
                .containsEntry("active", false);

        assertThat(log.getNewValue())
                .containsEntry("active", true);
    }

    @Test
    @DisplayName("FR-79 Hesap pasifleştirme kaydedilmeli")
    void shouldPersistAccountDeactivation() {

        logDeactivation();

        AuditLog log = latestLog();

        assertThat(log.getAction())
                .isEqualTo(AuditAction.USER_DEACTIVATED);

        assertThat(log.getOldValue())
                .containsEntry("active", true);

        assertThat(log.getNewValue())
                .containsEntry("active", false);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Değişmeyen hesap durumu kaydedilmemeli")
    void shouldNotPersistUnchangedStatus(boolean status) {

        long before = auditLogRepository.count();

        auditLogService.logAccountStatusChange(
                admin.getId(),
                student.getId(),
                status,
                status
        );

        assertThat(auditLogRepository.count())
                .isEqualTo(before);
    }

    @Test
    @DisplayName("Birden fazla işlem ayrı kayıt oluşturmalı")
    void shouldPersistMultipleActions() {

        long before = auditLogRepository.count();

        logRegistration();
        logRoleChange();
        logDeactivation();
        logActivation();

        assertThat(auditLogRepository.count())
                .isEqualTo(before + 4);
    }

    @Test
    @DisplayName("Denetim kayıtları kimlikle bulunabilmeli")
    void shouldFindAuditLogById() {

        logRegistration();

        Long id = latestLog().getId();

        entityManager.clear();

        AuditLog found = auditLogRepository
                .findById(id)
                .orElseThrow();

        assertThat(found.getId()).isEqualTo(id);

        assertThat(found.getAction())
                .isEqualTo(AuditAction.USER_REGISTERED);
    }

    @Test
    @DisplayName("Olmayan kayıt boş sonuç dönmeli")
    void shouldReturnEmptyForMissingLog() {

        assertThat(
                auditLogRepository.findById(Long.MAX_VALUE)
        ).isEmpty();
    }

    @Test
    @DisplayName("İşlemi gerçekleştiren kullanıcıya göre filtrelenmeli")
    void shouldFindLogsByActor() {

        logRegistration();
        logRoleChange();
        logDeactivation();

        Page<AuditLog> result =
                auditLogRepository.findByActorId(
                        admin.getId(),
                        pageRequest()
                );

        assertThat(result.getContent()).hasSize(2);

        assertThat(result.getContent())
                .extracting(AuditLog::getActorId)
                .containsOnly(admin.getId());
    }

    @Test
    @DisplayName("İşlem türüne göre filtreleme yapılabilmeli")
    void shouldFindLogsByAction() {

        logRegistration();
        logRoleChange();
        logActivation();

        Page<AuditLog> result =
                auditLogRepository.findByAction(
                        AuditAction.USER_ROLE_CHANGED,
                        pageRequest()
                );

        assertThat(result.getContent()).hasSize(1);

        assertThat(result.getContent().get(0).getAction())
                .isEqualTo(AuditAction.USER_ROLE_CHANGED);
    }

    @Test
    @DisplayName("Kayıt türü ve kimliğine göre filtrelenmeli")
    void shouldFindLogsByEntity() {

        logRegistration();
        logRoleChange();
        logActivation();

        Page<AuditLog> result =
                auditLogRepository.findByEntityTypeAndEntityId(
                        "USER",
                        student.getId(),
                        pageRequest()
                );

        assertThat(result.getContent()).hasSize(3);

        assertThat(result.getContent())
                .extracting(AuditLog::getEntityId)
                .containsOnly(student.getId());
    }

    @Test
    @DisplayName("İşlem türüne göre kayıt sayısı doğru olmalı")
    void shouldCountLogsByAction() {

        logRegistration();
        logRoleChange();

        long count = auditLogRepository.countByAction(
                AuditAction.USER_REGISTERED
        );

        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("Aktöre göre kayıt sayısı doğru olmalı")
    void shouldCountLogsByActor() {

        logRegistration();
        logRoleChange();
        logActivation();

        long count = auditLogRepository.countByActorId(
                admin.getId()
        );

        assertThat(count).isEqualTo(2);
    }

    @Test
    @DisplayName("İlgili kullanıcıya ait kayıt sayısı doğru olmalı")
    void shouldCountLogsByEntity() {

        logRegistration();
        logActivation();
        logDeactivation();

        long count = auditLogRepository
                .countByEntityTypeAndEntityId(
                        "USER",
                        student.getId()
                );

        assertThat(count).isEqualTo(3);
    }

    @Test
    @DisplayName("Denetim kayıtlarında sayfalama çalışmalı")
    void shouldSupportPagination() {

        logRegistration();
        logRoleChange();
        logActivation();
        logDeactivation();

        Page<AuditLog> result = auditLogRepository.findAll(
                PageRequest.of(0, 2)
        );

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(4);
        assertThat(result.getTotalPages()).isEqualTo(2);
        assertThat(result.isFirst()).isTrue();
        assertThat(result.isLast()).isFalse();
    }

    @Test
    @DisplayName("Denetim kayıtları azalan id sırasıyla getirilmeli")
    void shouldReturnLogsInDescendingOrder() {

        logRegistration();
        logRoleChange();
        logDeactivation();

        List<AuditLog> logs = auditLogRepository
                .findAll(pageRequest())
                .getContent();

        assertThat(logs)
                .extracting(AuditLog::getAction)
                .containsExactly(
                        AuditAction.USER_DEACTIVATED,
                        AuditAction.USER_ROLE_CHANGED,
                        AuditAction.USER_REGISTERED
                );
    }

    @Test
    @DisplayName("BR-92 JSONB verilerinde hassas alanlar bulunmamalı")
    void shouldExcludeSensitiveDataFromDatabase() {

        logRegistration();
        logRoleChange();
        logActivation();

        List<String> values = jdbcTemplate.queryForList(
                """
                SELECT
                    COALESCE(old_value::text, '') ||
                    COALESCE(new_value::text, '') ||
                    COALESCE(description, '')
                FROM audit_logs
                WHERE entity_type = 'USER'
                AND entity_id = ?
                """,
                String.class,
                student.getId()
        );

        assertThat(values).hasSize(3);

        assertThat(values).allSatisfy(value ->
                assertThat(value)
                        .doesNotContain(HASH)
                        .doesNotContain("password")
                        .doesNotContain("passwordHash")
                        .doesNotContain("passwordVersion")
                        .doesNotContain("accessToken")
                        .doesNotContain("apiKey")
                        .doesNotContain("auditstudent@example.com")
        );
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -100L})
    @DisplayName("Geçersiz kayıt kullanıcı kimliği reddedilmeli")
    void shouldRejectInvalidRegistrationId(Long userId) {

        assertThatThrownBy(
                () -> auditLogService.logUserRegistration(userId)
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("NULL kayıt kullanıcı kimliği reddedilmeli")
    void shouldRejectNullRegistrationId() {

        assertThatThrownBy(
                () -> auditLogService.logUserRegistration(null)
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -100L})
    @DisplayName("Geçersiz aktör kimliği reddedilmeli")
    void shouldRejectInvalidRoleChangeActor(Long actorId) {

        assertThatThrownBy(
                () -> auditLogService.logRoleChange(
                        actorId,
                        student.getId(),
                        Role.STUDENT,
                        Role.STAFF
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("NULL aktör kimliği reddedilmeli")
    void shouldRejectNullActor() {

        assertThatThrownBy(
                () -> auditLogService.logRoleChange(
                        null,
                        student.getId(),
                        Role.STUDENT,
                        Role.STAFF
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("NULL önceki rol reddedilmeli")
    void shouldRejectNullPreviousRole() {

        assertThatThrownBy(
                () -> auditLogService.logRoleChange(
                        admin.getId(),
                        student.getId(),
                        null,
                        Role.STAFF
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("NULL yeni rol reddedilmeli")
    void shouldRejectNullNewRole() {

        assertThatThrownBy(
                () -> auditLogService.logRoleChange(
                        admin.getId(),
                        student.getId(),
                        Role.STUDENT,
                        null
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -100L})
    @DisplayName("Geçersiz hedef kullanıcı kimliği reddedilmeli")
    void shouldRejectInvalidTargetUser(Long userId) {

        assertThatThrownBy(
                () -> auditLogService.logAccountStatusChange(
                        admin.getId(),
                        userId,
                        true,
                        false
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("Transaction olmadan kayıt oluşturulamamalı")
    void shouldRequireActiveTransaction() {

        Long userId = student.getId();

        TestTransaction.flagForRollback();
        TestTransaction.end();

        assertThatThrownBy(
                () -> auditLogService.logUserRegistration(userId)
        ).isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    @DisplayName("Rol değişikliği aktif transaction gerektirmeli")
    void shouldRequireTransactionForRoleChange() {

        Long actorId = admin.getId();
        Long userId = student.getId();

        TestTransaction.flagForRollback();
        TestTransaction.end();

        assertThatThrownBy(
                () -> auditLogService.logRoleChange(
                        actorId,
                        userId,
                        Role.STUDENT,
                        Role.STAFF
                )
        ).isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    @DisplayName("Hesap durumu aktif transaction gerektirmeli")
    void shouldRequireTransactionForStatusChange() {

        Long actorId = admin.getId();
        Long userId = student.getId();

        TestTransaction.flagForRollback();
        TestTransaction.end();

        assertThatThrownBy(
                () -> auditLogService.logAccountStatusChange(
                        actorId,
                        userId,
                        true,
                        false
                )
        ).isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    @DisplayName("Rollback denetim kaydını geri almalı")
    void shouldRollbackAuditLog() {

        logRegistration();

        Long logId = latestLog().getId();

        TestTransaction.flagForRollback();
        TestTransaction.end();

        assertThat(auditLogRepository.findById(logId))
                .isEmpty();
    }

    @Test
    @DisplayName("Kullanıcı ve denetim kaydı birlikte geri alınmalı")
    void shouldRollbackUserAndAuditLogTogether() {

        Long userId = student.getId();

        logRegistration();

        Long logId = latestLog().getId();

        TestTransaction.flagForRollback();
        TestTransaction.end();

        assertThat(userRepository.findById(userId))
                .isEmpty();

        assertThat(auditLogRepository.findById(logId))
                .isEmpty();
    }
}