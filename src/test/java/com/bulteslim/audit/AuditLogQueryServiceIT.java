package com.bulteslim.audit;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.TestcontainersConfiguration;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Denetim kayıtları sorgulama entegrasyon testleri")
class AuditLogQueryServiceIT {

    @Autowired
    private AuditLogQueryService service;

    @Autowired
    private AuditLogService audit;

    @Autowired
    private AuditLogRepository logs;

    @Autowired
    private UserRepository users;

    @Autowired
    private EntityManager manager;

    private AppUser admin;

    private AppUser student;

    private AppUser staff;

    @BeforeEach
    void setUp() {

        admin = createUser(Role.ADMIN);

        student = createUser(Role.STUDENT);

        staff = createUser(Role.STAFF);

        audit.logUserRegistration(student.getId());

        audit.logRoleChange(
                admin.getId(),
                student.getId(),
                Role.STUDENT,
                Role.STAFF
        );

        audit.logAccountStatusChange(
                admin.getId(),
                student.getId(),
                true,
                false
        );

        manager.flush();

        manager.clear();
    }

    private AppUser createUser(Role role) {

        AppUser user = new AppUser(
                "Zeynep",
                "Demir",
                UUID.randomUUID() + "@example.com",
                "test-password-hash"
        );

        user.changeRole(role);

        return users.saveAndFlush(user);
    }

    private AuditLogPageResponse list(Long userId) {

        return service.listLogs(
                userId,
                null,
                null,
                null,
                null,
                0,
                20
        );
    }

    @Test
    @DisplayName("Yönetici tüm denetim kayıtlarını görebilmeli")
    void shouldListAllLogs() {

        long before = logs.count();

        AuditLogPageResponse result = list(admin.getId());

        assertThat(result.totalElements()).isEqualTo(before);

        assertThat(result.content()).isNotEmpty();

        assertThat(result.content().size())
                .isLessThanOrEqualTo(20);

        assertThat(result.page()).isZero();

        assertThat(result.size()).isEqualTo(20);

        assertThat(result.first()).isTrue();
    }

    @Test
    @DisplayName("Listeleme denetim kayıtlarını değiştirmemeli")
    void shouldNotModifyLogs() {

        long before = logs.count();

        list(admin.getId());

        list(admin.getId());

        manager.flush();

        assertThat(logs.count()).isEqualTo(before);
    }

    @Test
    @DisplayName("Öğrenci denetim kayıtlarını görememeli")
    void shouldRejectStudent() {

        assertThatThrownBy(
                () -> list(student.getId())
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Görevli denetim kayıtlarını görememeli")
    void shouldRejectStaff() {

        assertThatThrownBy(
                () -> list(staff.getId())
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Pasif yönetici denetim kayıtlarını görememeli")
    void shouldRejectInactiveAdmin() {

        admin.deactivate();

        users.saveAndFlush(admin);

        manager.clear();

        assertThatThrownBy(
                () -> list(admin.getId())
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Olmayan kullanıcı erişememeli")
    void shouldRejectMissingUser() {

        assertThatThrownBy(
                () -> list(Long.MAX_VALUE)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L, -100L, Long.MIN_VALUE})
    @DisplayName("Geçersiz yönetici kimliği reddedilmeli")
    void shouldRejectInvalidAdministrator(Long id) {

        assertThatThrownBy(
                () -> list(id)
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("İşlemi gerçekleştiren kullanıcı filtrelenebilmeli")
    void shouldFilterByActor() {

        AuditLogPageResponse result = service.listLogs(
                admin.getId(),
                admin.getId(),
                null,
                null,
                null,
                0,
                20
        );

        assertThat(result.totalElements()).isEqualTo(2L);

        assertThat(result.content())
                .allSatisfy(log ->
                        assertThat(log.actorId())
                                .isEqualTo(admin.getId())
                );
    }

    @Test
    @DisplayName("İşlem türüne göre filtreleme yapılabilmeli")
    void shouldFilterByAction() {

        AuditLogPageResponse result = service.listLogs(
                admin.getId(),
                admin.getId(),
                AuditAction.USER_ROLE_CHANGED,
                null,
                null,
                0,
                20
        );

        assertThat(result.content()).hasSize(1);

        AuditLogResponse log = result.content().get(0);

        assertThat(log.action())
                .isEqualTo(AuditAction.USER_ROLE_CHANGED);

        assertThat(log.oldValue())
                .containsEntry("role", "STUDENT");

        assertThat(log.newValue())
                .containsEntry("role", "STAFF");

        assertThat(log.createdAt()).isNotNull();
    }

    @Test
    @DisplayName("Kayıt türü ve kimliği birlikte filtrelenebilmeli")
    void shouldFilterByEntity() {

        AuditLogPageResponse result = service.listLogs(
                admin.getId(),
                null,
                null,
                "USER",
                student.getId(),
                0,
                20
        );

        assertThat(result.totalElements()).isEqualTo(3L);

        assertThat(result.content())
                .allSatisfy(log -> {

                    assertThat(log.entityType())
                            .isEqualTo("USER");

                    assertThat(log.entityId())
                            .isEqualTo(student.getId());
                });
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "USER",
        "user",
        "User",
        "uSeR"
    })
    @DisplayName("Kayıt türü harf duyarsız filtrelenebilmeli")
    void shouldIgnoreEntityTypeCase(String type) {

        AuditLogPageResponse result = service.listLogs(
                admin.getId(),
                null,
                null,
                type,
                student.getId(),
                0,
                20
        );

        assertThat(result.totalElements()).isEqualTo(3L);
    }

    @Test
    @DisplayName("Tüm aktif filtreler birlikte uygulanmalı")
    void shouldApplyAllFilters() {

        AuditLogPageResponse result = service.listLogs(
                admin.getId(),
                admin.getId(),
                AuditAction.USER_DEACTIVATED,
                "USER",
                student.getId(),
                0,
                20
        );

        assertThat(result.content()).hasSize(1);

        AuditLogResponse log = result.content().get(0);

        assertThat(log.actorId()).isEqualTo(admin.getId());

        assertThat(log.entityId()).isEqualTo(student.getId());

        assertThat(log.action())
                .isEqualTo(AuditAction.USER_DEACTIVATED);

        assertThat(log.oldValue())
                .containsEntry("active", true);

        assertThat(log.newValue())
                .containsEntry("active", false);
    }

    @Test
    @DisplayName("Birbiriyle uyuşmayan filtreler boş sonuç döndürmeli")
    void shouldReturnEmptyForConflictingFilters() {

        AuditLogPageResponse result = service.listLogs(
                admin.getId(),
                admin.getId(),
                AuditAction.USER_REGISTERED,
                "USER",
                student.getId(),
                0,
                20
        );

        assertThat(result.content()).isEmpty();

        assertThat(result.totalElements()).isZero();

        assertThat(result.totalPages()).isZero();
    }

    @Test
    @DisplayName("Olmayan kullanıcı filtresi boş sonuç döndürmeli")
    void shouldReturnEmptyForUnknownActor() {

        AuditLogPageResponse result = service.listLogs(
                admin.getId(),
                Long.MAX_VALUE,
                null,
                null,
                null,
                0,
                20
        );

        assertThat(result.content()).isEmpty();

        assertThat(result.totalElements()).isZero();
    }

    @Test
    @DisplayName("Denetim kayıtları yeniden eskiye sıralanmalı")
    void shouldSortLogsDescending() {

        AuditLogPageResponse result = service.listLogs(
                admin.getId(),
                null,
                null,
                "USER",
                student.getId(),
                0,
                20
        );

        assertThat(result.content()).hasSize(3);

        assertThat(result.content())
                .extracting(AuditLogResponse::action)
                .containsExactly(
                        AuditAction.USER_DEACTIVATED,
                        AuditAction.USER_ROLE_CHANGED,
                        AuditAction.USER_REGISTERED
                );
    }

    @Test
    @DisplayName("Sayfalar arasında kayıt tekrarlanmamalı")
    void shouldPaginateWithoutDuplicates() {

        AuditLogPageResponse first = service.listLogs(
                admin.getId(),
                null,
                null,
                "USER",
                student.getId(),
                0,
                2
        );

        AuditLogPageResponse second = service.listLogs(
                admin.getId(),
                null,
                null,
                "USER",
                student.getId(),
                1,
                2
        );

        assertThat(first.content()).hasSize(2);

        assertThat(second.content()).hasSize(1);

        assertThat(first.totalPages()).isEqualTo(2);

        assertThat(first.first()).isTrue();

        assertThat(first.last()).isFalse();

        assertThat(second.first()).isFalse();

        assertThat(second.last()).isTrue();

        assertThat(first.content())
                .extracting(AuditLogResponse::id)
                .doesNotContain(second.content().get(0).id());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 19, 20, 21, 99, 100})
    @DisplayName("Geçerli sayfa boyutları kabul edilmeli")
    void shouldAcceptPageSize(int size) {

        AuditLogPageResponse response = service.listLogs(
                admin.getId(),
                null,
                null,
                "USER",
                student.getId(),
                0,
                size
        );

        assertThat(response.size()).isEqualTo(size);

        assertThat(response.totalElements()).isEqualTo(3L);

        assertThat(response.content().size())
                .isEqualTo(Math.min(size, 3));
    }

    @ParameterizedTest
    @CsvSource({
        "-1,20",
        "-2,20",
        "0,0",
        "0,-1",
        "0,101",
        "0,102",
        "0,1000"
    })
    @DisplayName("Geçersiz sayfalama reddedilmeli")
    void shouldRejectInvalidPagination(
            int page,
            int size
    ) {

        assertThatThrownBy(
                () -> service.listLogs(
                        admin.getId(),
                        null,
                        null,
                        null,
                        null,
                        page,
                        size
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -100L})
    @DisplayName("Geçersiz işlem yapan kullanıcı kimliği reddedilmeli")
    void shouldRejectInvalidActor(Long id) {

        assertThatThrownBy(
                () -> service.listLogs(
                        admin.getId(),
                        id,
                        null,
                        null,
                        null,
                        0,
                        20
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -100L})
    @DisplayName("Geçersiz kayıt kimliği reddedilmeli")
    void shouldRejectInvalidEntityId(Long id) {

        assertThatThrownBy(
                () -> service.listLogs(
                        admin.getId(),
                        null,
                        null,
                        null,
                        id,
                        0,
                        20
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        " ",
        "UNKNOWN",
        "ADMIN",
        "INVALID",
        "USERS",
        "123",
        "USER ",
        " ITEM"
    })
    @DisplayName("Geçersiz kayıt türleri reddedilmeli")
    void shouldRejectInvalidEntityType(String type) {

        assertThatThrownBy(
                () -> service.listLogs(
                        admin.getId(),
                        null,
                        null,
                        type,
                        null,
                        0,
                        20
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }
}