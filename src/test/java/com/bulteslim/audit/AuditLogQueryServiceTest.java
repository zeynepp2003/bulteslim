package com.bulteslim.audit;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;

import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

@DisplayName("Denetim kayıtları sorgulama birim testleri")
class AuditLogQueryServiceTest {

    private AuditLogRepository logs;

    private UserRepository users;

    private AuditLogQueryService service;

    private AppUser admin;

    @BeforeEach
    void setUp() {

        logs = mock(AuditLogRepository.class);

        users = mock(UserRepository.class);

        admin = mock(AppUser.class);

        service = new AuditLogQueryService(
                logs,
                users
        );

        when(users.findById(1L))
                .thenReturn(Optional.of(admin));

        when(admin.isActive()).thenReturn(true);

        when(admin.getRole()).thenReturn(Role.ADMIN);
    }

    private PageRequest page(int number, int size) {

        return PageRequest.of(
                number,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );
    }

    private void prepareEmptyPage() {

        when(logs.search(
                nullable(Long.class),
                nullable(AuditAction.class),
                nullable(String.class),
                nullable(Long.class),
                any(Pageable.class)
        )).thenAnswer(invocation -> {

            Pageable pageable = invocation.getArgument(4);

            return Page.<AuditLog>empty(pageable);
        });
    }

    private AuditLogPageResponse list() {

        return service.listLogs(
                1L,
                null,
                null,
                null,
                null,
                0,
                20
        );
    }

    @Test
    @DisplayName("Aktif yönetici kayıtları listeleyebilmeli")
    void shouldListLogs() {

        prepareEmptyPage();

        AuditLogPageResponse result = list();

        assertThat(result.content()).isEmpty();

        assertThat(result.totalElements()).isZero();

        assertThat(result.totalPages()).isZero();

        assertThat(result.page()).isZero();

        assertThat(result.size()).isEqualTo(20);

        verify(users).findById(1L);

        verify(logs).search(
                null,
                null,
                null,
                null,
                page(0, 20)
        );
    }

    @Test
    @DisplayName("Bulunamayan yönetici reddedilmeli")
    void shouldRejectMissingAdministrator() {

        when(users.findById(1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(this::list)
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(logs);
    }

    @Test
    @DisplayName("Pasif yönetici reddedilmeli")
    void shouldRejectInactiveAdministrator() {

        when(admin.isActive()).thenReturn(false);

        assertThatThrownBy(this::list)
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(logs);
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            mode = EnumSource.Mode.EXCLUDE,
            names = "ADMIN"
    )
    @DisplayName("Yönetici dışındaki roller reddedilmeli")
    void shouldRejectOtherRoles(Role role) {

        when(admin.getRole()).thenReturn(role);

        assertThatThrownBy(this::list)
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(logs);
    }

    @ParameterizedTest
    @EnumSource(AuditAction.class)
    @DisplayName("Tüm denetim işlemleri filtrelenebilmeli")
    void shouldFilterByAction(AuditAction action) {

        prepareEmptyPage();

        service.listLogs(
                1L,
                null,
                action,
                null,
                null,
                0,
                20
        );

        verify(logs).search(
                null,
                action,
                null,
                null,
                page(0, 20)
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "user",
        "item",
        "claim",
        "delivery",
        "User",
        "Item",
        "Claim",
        "Delivery",
        "USER",
        "ITEM",
        "CLAIM",
        "DELIVERY"
    })
    @DisplayName("Kayıt türü büyük harfe dönüştürülmeli")
    void shouldNormalizeEntityType(String type) {

        prepareEmptyPage();

        service.listLogs(
                1L,
                null,
                null,
                type,
                null,
                0,
                20
        );

        verify(logs).search(
                null,
                null,
                type.toUpperCase(java.util.Locale.ROOT),
                null,
                page(0, 20)
        );
    }

    @Test
    @DisplayName("Bütün filtreler birlikte kullanılabilmeli")
    void shouldCombineFilters() {

        prepareEmptyPage();

        service.listLogs(
                1L,
                15L,
                AuditAction.ITEM_CREATED,
                "item",
                25L,
                2,
                50
        );

        verify(logs).search(
                15L,
                AuditAction.ITEM_CREATED,
                "ITEM",
                25L,
                page(2, 50)
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 19, 20, 21, 99, 100})
    @DisplayName("Geçerli sayfa boyutları korunmalı")
    void shouldPreservePageSize(int size) {

        prepareEmptyPage();

        AuditLogPageResponse response =
                service.listLogs(
                        1L,
                        null,
                        null,
                        null,
                        null,
                        0,
                        size
                );

        assertThat(response.size()).isEqualTo(size);

        verify(logs).search(
                null,
                null,
                null,
                null,
                page(0, size)
        );
    }

    @Test
    @DisplayName("Denetim kaydı DTO alanlarına doğru aktarılmalı")
    void shouldMapAuditLog() {

        AuditLog log = mock(AuditLog.class);

        when(log.getId()).thenReturn(10L);

        when(log.getActorId()).thenReturn(1L);

        when(log.getAction())
                .thenReturn(AuditAction.USER_ROLE_CHANGED);

        when(log.getEntityType()).thenReturn("USER");

        when(log.getEntityId()).thenReturn(5L);

        when(log.getOldValue())
                .thenReturn(Map.of("role", "STUDENT"));

        when(log.getNewValue())
                .thenReturn(Map.of("role", "STAFF"));

        when(log.getDescription())
                .thenReturn("Kullanıcı rolü değiştirildi.");

        when(log.getCreatedAt())
                .thenReturn(java.time.Instant.EPOCH);

        when(logs.search(
                null,
                null,
                null,
                null,
                page(0, 20)
        )).thenReturn(
                new PageImpl<>(
                        List.of(log),
                        page(0, 20),
                        1
                )
        );

        AuditLogPageResponse result = list();

        assertThat(result.content()).hasSize(1);

        AuditLogResponse response = result.content().get(0);

        assertThat(response.id()).isEqualTo(10L);

        assertThat(response.actorId()).isEqualTo(1L);

        assertThat(response.action())
                .isEqualTo(AuditAction.USER_ROLE_CHANGED);

        assertThat(response.entityType()).isEqualTo("USER");

        assertThat(response.entityId()).isEqualTo(5L);

        assertThat(response.oldValue())
                .containsEntry("role", "STUDENT");

        assertThat(response.newValue())
                .containsEntry("role", "STAFF");

        assertThat(response.description())
                .isEqualTo("Kullanıcı rolü değiştirildi.");

        assertThat(response.createdAt())
                .isEqualTo(java.time.Instant.EPOCH);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "password",
        "passwordHash",
        "password_hash",
        "rawPassword",
        "accessToken",
        "refreshToken",
        "jwt",
        "token",
        "apiKey",
        "api_key",
        "secret",
        "ownershipDescription",
        "ownership_description",
        "email",
        "reason",
        "notes"
    })
    @DisplayName("Hassas alanlar DTO haritalarından çıkarılmalı")
    void shouldExcludeSensitiveFields(String field) {

        Map<String, Object> values = Map.of(
                field, "gizli-deger",
                "status", "ACTIVE"
        );

        AuditLogResponse response = new AuditLogResponse(
                1L,
                2L,
                AuditAction.ITEM_UPDATED,
                "ITEM",
                3L,
                values,
                values,
                "İlan güncellendi.",
                java.time.Instant.EPOCH
        );

        assertThat(response.oldValue())
                .doesNotContainKey(field)
                .containsEntry("status", "ACTIVE");

        assertThat(response.newValue())
                .doesNotContainKey(field)
                .containsEntry("status", "ACTIVE");
    }

    @Test
    @DisplayName("İç içe nesneler denetim cevabında gösterilmemeli")
    void shouldExcludeNestedObjects() {

        Map<String, Object> values = Map.of(
                "status", Map.of("password", "secret"),
                "role", List.of("secret"),
                "active", true
        );

        AuditLogResponse response = new AuditLogResponse(
                1L,
                2L,
                AuditAction.USER_ACTIVATED,
                "USER",
                3L,
                values,
                values,
                null,
                java.time.Instant.EPOCH
        );

        assertThat(response.oldValue())
                .containsOnlyKeys("active");

        assertThat(response.newValue())
                .containsOnlyKeys("active");
    }

    @Test
    @DisplayName("Boş eski ve yeni değerler korunmalı")
    void shouldPreserveNullValues() {

        AuditLogResponse response = new AuditLogResponse(
                1L,
                null,
                AuditAction.USER_REGISTERED,
                "USER",
                3L,
                null,
                null,
                null,
                java.time.Instant.EPOCH
        );

        assertThat(response.actorId()).isNull();

        assertThat(response.oldValue()).isNull();

        assertThat(response.newValue()).isNull();
    }

    @Test
    @DisplayName("Denetim değerleri dışarıdan değiştirilememeli")
    void shouldProtectAuditValues() {

        AuditLogResponse response = new AuditLogResponse(
                1L,
                2L,
                AuditAction.USER_ROLE_CHANGED,
                "USER",
                3L,
                Map.of("role", "STUDENT"),
                Map.of("role", "STAFF"),
                null,
                java.time.Instant.EPOCH
        );

        assertThatThrownBy(
                () -> response.oldValue().clear()
        ).isInstanceOf(UnsupportedOperationException.class);

        assertThatThrownBy(
                () -> response.newValue().clear()
        ).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("Sayfa içeriği değiştirilememeli")
    void shouldProtectPageContent() {

        prepareEmptyPage();

        AuditLogPageResponse result = list();

        assertThatThrownBy(
                () -> result.content().clear()
        ).isInstanceOf(UnsupportedOperationException.class);
    }
}