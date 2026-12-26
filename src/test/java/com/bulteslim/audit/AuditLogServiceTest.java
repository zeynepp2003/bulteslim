package com.bulteslim.audit;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.bulteslim.user.Role;

@ExtendWith(MockitoExtension.class)
@DisplayName("Denetim kayıt servisi birim testleri")
class AuditLogServiceTest {

    private static final Long ACTOR_ID = 1L;

    private static final Long USER_ID = 2L;

    @Mock
    private AuditLogRepository auditLogRepository;

    private AuditLogService auditLogService;

    @BeforeEach
    void setUp() {

        auditLogService = new AuditLogService(
                auditLogRepository
        );
    }

    private AuditLog captureLog() {

        ArgumentCaptor<AuditLog> captor =
                ArgumentCaptor.forClass(AuditLog.class);

        verify(auditLogRepository).save(captor.capture());

        return captor.getValue();
    }

    @Test
    @DisplayName("Kullanıcı kaydı denetim kaydı oluşturmalı")
    void shouldLogUserRegistration() {

        auditLogService.logUserRegistration(USER_ID);

        AuditLog log = captureLog();

        assertThat(log.getAction())
                .isEqualTo(AuditAction.USER_REGISTERED);

        assertThat(log.getEntityType()).isEqualTo("USER");
        assertThat(log.getEntityId()).isEqualTo(USER_ID);
    }

    @Test
    @DisplayName("Kayıt işleminde kullanıcı kimliği saklanmalı")
    void shouldStoreRegistrationActor() {

        auditLogService.logUserRegistration(USER_ID);

        AuditLog log = captureLog();

        assertThat(log.getActorId()).isEqualTo(USER_ID);
    }

    @Test
    @DisplayName("Kullanıcı kaydında eski değer bulunmamalı")
    void shouldHaveNoPreviousRegistrationValue() {

        auditLogService.logUserRegistration(USER_ID);

        AuditLog log = captureLog();

        assertThat(log.getOldValue()).isNull();
    }

    @Test
    @DisplayName("Kayıt işleminde varsayılan rol saklanmalı")
    void shouldStoreDefaultRegistrationRole() {

        auditLogService.logUserRegistration(USER_ID);

        AuditLog log = captureLog();

        assertThat(log.getNewValue())
                .containsEntry("role", "STUDENT");
    }

    @Test
    @DisplayName("Kayıt işleminde aktif hesap bilgisi saklanmalı")
    void shouldStoreActiveRegistrationStatus() {

        auditLogService.logUserRegistration(USER_ID);

        AuditLog log = captureLog();

        assertThat(log.getNewValue())
                .containsEntry("active", true);
    }

    @Test
    @DisplayName("Kullanıcı kaydı açıklaması doğru olmalı")
    void shouldStoreRegistrationDescription() {

        auditLogService.logUserRegistration(USER_ID);

        AuditLog log = captureLog();

        assertThat(log.getDescription())
                .isEqualTo("Kullanıcı kaydı oluşturuldu.");
    }

    @Test
    @DisplayName("Kayıt işleminde yalnızca izin verilen alanlar tutulmalı")
    void shouldOnlyStoreAllowedRegistrationFields() {

        auditLogService.logUserRegistration(USER_ID);

        AuditLog log = captureLog();

        assertThat(log.getNewValue())
                .containsOnlyKeys("role", "active");
    }

    @Test
    @DisplayName("FR-78 Öğrenciden görevliye rol değişimi kaydedilmeli")
    void shouldLogStudentToStaffChange() {

        auditLogService.logRoleChange(
                ACTOR_ID,
                USER_ID,
                Role.STUDENT,
                Role.STAFF
        );

        AuditLog log = captureLog();

        assertThat(log.getAction())
                .isEqualTo(AuditAction.USER_ROLE_CHANGED);

        assertThat(log.getOldValue())
                .containsEntry("role", "STUDENT");

        assertThat(log.getNewValue())
                .containsEntry("role", "STAFF");
    }

    @Test
    @DisplayName("FR-78 Görevliden öğrenciye rol değişimi kaydedilmeli")
    void shouldLogStaffToStudentChange() {

        auditLogService.logRoleChange(
                ACTOR_ID,
                USER_ID,
                Role.STAFF,
                Role.STUDENT
        );

        AuditLog log = captureLog();

        assertThat(log.getOldValue())
                .containsEntry("role", "STAFF");

        assertThat(log.getNewValue())
                .containsEntry("role", "STUDENT");
    }

    @Test
    @DisplayName("Rol değişikliğinde yönetici kimliği saklanmalı")
    void shouldStoreRoleChangeActor() {

        auditLogService.logRoleChange(
                ACTOR_ID,
                USER_ID,
                Role.STUDENT,
                Role.STAFF
        );

        AuditLog log = captureLog();

        assertThat(log.getActorId()).isEqualTo(ACTOR_ID);
        assertThat(log.getEntityId()).isEqualTo(USER_ID);
        assertThat(log.getEntityType()).isEqualTo("USER");
    }

    @Test
    @DisplayName("Rol değişikliği açıklaması doğru olmalı")
    void shouldStoreRoleChangeDescription() {

        auditLogService.logRoleChange(
                ACTOR_ID,
                USER_ID,
                Role.STUDENT,
                Role.STAFF
        );

        AuditLog log = captureLog();

        assertThat(log.getDescription())
                .isEqualTo("Kullanıcı rolü değiştirildi.");
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @DisplayName("Rol değişmediğinde kayıt oluşturulmamalı")
    void shouldNotLogUnchangedRole(Role role) {

        auditLogService.logRoleChange(
                ACTOR_ID,
                USER_ID,
                role,
                role
        );

        verifyNoInteractions(auditLogRepository);
    }

    @Test
    @DisplayName("Rol değişikliğinde yalnızca rol bilgisi tutulmalı")
    void shouldOnlyStoreRoleInformation() {

        auditLogService.logRoleChange(
                ACTOR_ID,
                USER_ID,
                Role.STUDENT,
                Role.STAFF
        );

        AuditLog log = captureLog();

        assertThat(log.getOldValue())
                .containsOnlyKeys("role");

        assertThat(log.getNewValue())
                .containsOnlyKeys("role");
    }

    @Test
    @DisplayName("FR-79 Hesap aktivasyonu kaydedilmeli")
    void shouldLogAccountActivation() {

        auditLogService.logAccountStatusChange(
                ACTOR_ID,
                USER_ID,
                false,
                true
        );

        AuditLog log = captureLog();

        assertThat(log.getAction())
                .isEqualTo(AuditAction.USER_ACTIVATED);

        assertThat(log.getOldValue())
                .containsEntry("active", false);

        assertThat(log.getNewValue())
                .containsEntry("active", true);
    }

    @Test
    @DisplayName("FR-79 Hesap pasifleştirme kaydedilmeli")
    void shouldLogAccountDeactivation() {

        auditLogService.logAccountStatusChange(
                ACTOR_ID,
                USER_ID,
                true,
                false
        );

        AuditLog log = captureLog();

        assertThat(log.getAction())
                .isEqualTo(AuditAction.USER_DEACTIVATED);

        assertThat(log.getOldValue())
                .containsEntry("active", true);

        assertThat(log.getNewValue())
                .containsEntry("active", false);
    }

    @Test
    @DisplayName("Aktivasyon açıklaması doğru olmalı")
    void shouldStoreActivationDescription() {

        auditLogService.logAccountStatusChange(
                ACTOR_ID,
                USER_ID,
                false,
                true
        );

        AuditLog log = captureLog();

        assertThat(log.getDescription())
                .isEqualTo("Kullanıcı hesabı aktifleştirildi.");
    }

    @Test
    @DisplayName("Pasifleştirme açıklaması doğru olmalı")
    void shouldStoreDeactivationDescription() {

        auditLogService.logAccountStatusChange(
                ACTOR_ID,
                USER_ID,
                true,
                false
        );

        AuditLog log = captureLog();

        assertThat(log.getDescription())
                .isEqualTo("Kullanıcı hesabı pasifleştirildi.");
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Hesap durumu değişmediğinde kayıt oluşturulmamalı")
    void shouldNotLogUnchangedStatus(boolean active) {

        auditLogService.logAccountStatusChange(
                ACTOR_ID,
                USER_ID,
                active,
                active
        );

        verifyNoInteractions(auditLogRepository);
    }

    @Test
    @DisplayName("Hesap durumu değişikliğinde aktör kaydedilmeli")
    void shouldStoreAccountStatusActor() {

        auditLogService.logAccountStatusChange(
                ACTOR_ID,
                USER_ID,
                true,
                false
        );

        AuditLog log = captureLog();

        assertThat(log.getActorId()).isEqualTo(ACTOR_ID);
        assertThat(log.getEntityId()).isEqualTo(USER_ID);
        assertThat(log.getEntityType()).isEqualTo("USER");
    }

    @Test
    @DisplayName("Hesap durumunda yalnızca aktiflik bilgisi tutulmalı")
    void shouldOnlyStoreActiveField() {

        auditLogService.logAccountStatusChange(
                ACTOR_ID,
                USER_ID,
                true,
                false
        );

        AuditLog log = captureLog();

        assertThat(log.getOldValue())
                .containsOnlyKeys("active");

        assertThat(log.getNewValue())
                .containsOnlyKeys("active");
    }

    @Test
    @DisplayName("BR-92 Hassas alanlar kaydedilmemeli")
    void shouldExcludeSensitiveRegistrationFields() {

        auditLogService.logUserRegistration(USER_ID);

        AuditLog log = captureLog();

        assertThat(log.getNewValue())
                .doesNotContainKeys(
                        "password",
                        "passwordHash",
                        "passwordVersion",
                        "token",
                        "accessToken",
                        "jwt",
                        "apiKey",
                        "email"
                );
    }

    @Test
    @DisplayName("Bir işlem yalnızca bir denetim kaydı oluşturmalı")
    void shouldSaveRegistrationExactlyOnce() {

        auditLogService.logUserRegistration(USER_ID);

        verify(auditLogRepository)
                .save(any(AuditLog.class));

        verifyNoMoreInteractions(auditLogRepository);
    }

    @Test
    @DisplayName("Kayıt hatası çağıran servise iletilmeli")
    void shouldPropagateRegistrationPersistenceFailure() {

        when(auditLogRepository.save(any(AuditLog.class)))
                .thenThrow(
                        new DataIntegrityViolationException(
                                "Database error"
                        )
                );

        assertThatThrownBy(
                () -> auditLogService.logUserRegistration(USER_ID)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Rol değişikliği kayıt hatası gizlenmemeli")
    void shouldPropagateRoleChangeFailure() {

        when(auditLogRepository.save(any(AuditLog.class)))
                .thenThrow(
                        new DataIntegrityViolationException(
                                "Database error"
                        )
                );

        assertThatThrownBy(
                () -> auditLogService.logRoleChange(
                        ACTOR_ID,
                        USER_ID,
                        Role.STUDENT,
                        Role.STAFF
                )
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Hesap durumu kayıt hatası gizlenmemeli")
    void shouldPropagateStatusChangeFailure() {

        when(auditLogRepository.save(any(AuditLog.class)))
                .thenThrow(
                        new DataIntegrityViolationException(
                                "Database error"
                        )
                );

        assertThatThrownBy(
                () -> auditLogService.logAccountStatusChange(
                        ACTOR_ID,
                        USER_ID,
                        true,
                        false
                )
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Eski değer haritası değiştirilememeli")
    void shouldProtectOldValueFromModification() {

        auditLogService.logRoleChange(
                ACTOR_ID,
                USER_ID,
                Role.STUDENT,
                Role.STAFF
        );

        AuditLog log = captureLog();

        assertThatThrownBy(
                () -> log.getOldValue().put("role", "ADMIN")
        ).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("Yeni değer haritası değiştirilememeli")
    void shouldProtectNewValueFromModification() {

        auditLogService.logUserRegistration(USER_ID);

        AuditLog log = captureLog();

        assertThatThrownBy(
                () -> log.getNewValue().put("role", "ADMIN")
        ).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("Kaynak harita değişikliği eski değeri etkilememeli")
    void shouldCopyOldValueDefensively() {

        Map<String, Object> original = new HashMap<>();

        original.put("role", "STUDENT");

        AuditLog log = new AuditLog(
                ACTOR_ID,
                AuditAction.USER_ROLE_CHANGED,
                "USER",
                USER_ID,
                original,
                Map.of("role", "STAFF"),
                "Rol değiştirildi."
        );

        original.put("role", "ADMIN");

        assertThat(log.getOldValue())
                .containsEntry("role", "STUDENT");
    }

    @Test
    @DisplayName("Kaynak harita değişikliği yeni değeri etkilememeli")
    void shouldCopyNewValueDefensively() {

        Map<String, Object> original = new HashMap<>();

        original.put("active", true);

        AuditLog log = new AuditLog(
                ACTOR_ID,
                AuditAction.USER_ACTIVATED,
                "USER",
                USER_ID,
                null,
                original,
                "Hesap aktifleştirildi."
        );

        original.put("active", false);

        assertThat(log.getNewValue())
                .containsEntry("active", true);
    }

    @Test
    @DisplayName("NULL JSON değerleri desteklenmeli")
    void shouldAllowNullJsonValues() {

        AuditLog log = new AuditLog(
                ACTOR_ID,
                AuditAction.USER_REGISTERED,
                "USER",
                USER_ID,
                null,
                null,
                "Kayıt işlemi."
        );

        assertThat(log.getOldValue()).isNull();
        assertThat(log.getNewValue()).isNull();
    }
}