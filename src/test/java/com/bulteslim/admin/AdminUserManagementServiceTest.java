package com.bulteslim.admin;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.exception.StaleUserVersionException;
import com.bulteslim.exception.UserNotFoundException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("Yönetici kullanıcı yönetimi birim testleri")
class AdminUserManagementServiceTest {

    private static final Long ADMIN_ID = 1L;

    private static final Long USER_ID = 2L;

    private static final Long VERSION = 0L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditLogService auditLogService;

    private AdminUserManagementService service;

    private AppUser admin;

    private AppUser user;

    @BeforeEach
    void setUp() {

        service = new AdminUserManagementService(
                userRepository,
                auditLogService
        );

        admin = new AppUser(
                "Zeynep",
                "Demir",
                "admin@example.com",
                "admin-hash"
        );

        admin.changeRole(Role.ADMIN);

        user = new AppUser(
                "Ayşe",
                "Yılmaz",
                "student@example.com",
                "student-hash"
        );

        ReflectionTestUtils.setField(
                admin, "id", ADMIN_ID
        );

        ReflectionTestUtils.setField(
                user, "id", USER_ID
        );
    }

    private void prepareAdmin() {

        when(userRepository.findById(ADMIN_ID))
                .thenReturn(Optional.of(admin));
    }

    private void prepareUsers() {

        prepareAdmin();

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));
    }

    private void prepareSuccessfulUpdate() {

        prepareUsers();

        when(userRepository.saveAndFlush(user))
                .thenReturn(user);
    }

    private AdminUserResponse changeRole(Role role) {

        return service.changeRole(
                ADMIN_ID,
                USER_ID,
                VERSION,
                new ChangeRoleRequest(role)
        );
    }

    private AdminUserResponse changeStatus(boolean active) {

        return service.changeStatus(
                ADMIN_ID,
                USER_ID,
                VERSION,
                new ChangeStatusRequest(active)
        );
    }

    private void verifyNoChanges() {

        verify(userRepository, never())
                .saveAndFlush(any(AppUser.class));

        verifyNoInteractions(auditLogService);
    }

    @Test
    @DisplayName("FR-15 Öğrenci görevli yapılabilmeli")
    void shouldChangeStudentToStaff() {

        prepareSuccessfulUpdate();

        AdminUserResponse result = changeRole(Role.STAFF);

        assertThat(result.role()).isEqualTo(Role.STAFF);
        assertThat(user.getRole()).isEqualTo(Role.STAFF);

        verify(userRepository).saveAndFlush(user);
    }

    @Test
    @DisplayName("FR-15 Görevli öğrenci yapılabilmeli")
    void shouldChangeStaffToStudent() {

        user.changeRole(Role.STAFF);

        prepareSuccessfulUpdate();

        AdminUserResponse result = changeRole(Role.STUDENT);

        assertThat(result.role()).isEqualTo(Role.STUDENT);
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    @DisplayName("FR-78 Rol değişikliği denetim servisine iletilmeli")
    void shouldAuditRoleChange() {

        prepareSuccessfulUpdate();

        changeRole(Role.STAFF);

        verify(auditLogService).logRoleChange(
                ADMIN_ID,
                USER_ID,
                Role.STUDENT,
                Role.STAFF
        );
    }

    @Test
    @DisplayName("Rol değişikliğinde diğer bilgiler korunmalı")
    void shouldPreserveOtherUserFields() {

        prepareSuccessfulUpdate();

        AdminUserResponse result = changeRole(Role.STAFF);

        assertThat(result.id()).isEqualTo(USER_ID);
        assertThat(result.firstName()).isEqualTo("Ayşe");
        assertThat(result.lastName()).isEqualTo("Yılmaz");
        assertThat(result.email())
                .isEqualTo("student@example.com");
        assertThat(result.active()).isTrue();
    }

    @Test
    @DisplayName("Aynı rol tekrar atanırsa kayıt yapılmamalı")
    void shouldIgnoreUnchangedRole() {

        prepareUsers();

        AdminUserResponse result = changeRole(Role.STUDENT);

        assertThat(result.role()).isEqualTo(Role.STUDENT);

        verifyNoChanges();
    }

    @Test
    @DisplayName("BR-16 ADMIN rolü atanamamalı")
    void shouldRejectAdminRoleAssignment() {

        prepareUsers();

        assertThatThrownBy(
                () -> changeRole(Role.ADMIN)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoChanges();
    }

    @Test
    @DisplayName("FR-17 Yönetici kendi rolünü değiştirememeli")
    void shouldRejectOwnRoleChange() {

        prepareAdmin();

        assertThatThrownBy(
                () -> service.changeRole(
                        ADMIN_ID,
                        ADMIN_ID,
                        VERSION,
                        new ChangeRoleRequest(Role.STAFF)
                )
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoChanges();
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "STAFF"}
    )
    @DisplayName("Başka yöneticinin rolü değiştirilememeli")
    void shouldProtectOtherAdminRoles(Role role) {

        user.changeRole(Role.ADMIN);

        prepareUsers();

        assertThatThrownBy(
                () -> changeRole(role)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoChanges();
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "STAFF"}
    )
    @DisplayName("Yetkisiz kullanıcı rol değiştirememeli")
    void shouldRejectUnauthorizedRoleChange(Role role) {

        admin.changeRole(role);

        prepareAdmin();

        assertThatThrownBy(
                () -> changeRole(Role.STAFF)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoChanges();
    }

    @Test
    @DisplayName("Pasif yönetici rol değiştirememeli")
    void shouldRejectInactiveAdminRoleChange() {

        admin.deactivate();

        prepareAdmin();

        assertThatThrownBy(
                () -> changeRole(Role.STAFF)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoChanges();
    }

    @Test
    @DisplayName("Olmayan yönetici rol değiştirememeli")
    void shouldRejectMissingAdministrator() {

        when(userRepository.findById(ADMIN_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> changeRole(Role.STAFF)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoChanges();
    }

    @Test
    @DisplayName("Olmayan kullanıcının rolü değiştirilememeli")
    void shouldRejectMissingRoleTarget() {

        prepareAdmin();

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> changeRole(Role.STAFF)
        ).isInstanceOf(UserNotFoundException.class);

        verifyNoChanges();
    }

    @ParameterizedTest
    @ValueSource(longs = {1L, 2L, 10L, 100L})
    @DisplayName("BR-88 Güncel olmayan rol sürümü reddedilmeli")
    void shouldRejectStaleRoleVersion(long currentVersion) {

        ReflectionTestUtils.setField(
                user, "version", currentVersion
        );

        prepareUsers();

        assertThatThrownBy(
                () -> changeRole(Role.STAFF)
        ).isInstanceOf(StaleUserVersionException.class);

        verifyNoChanges();
    }

    @Test
    @DisplayName("FR-16 Aktif hesap pasifleştirilebilmeli")
    void shouldDeactivateUser() {

        prepareSuccessfulUpdate();

        AdminUserResponse result = changeStatus(false);

        assertThat(result.active()).isFalse();
        assertThat(user.isActive()).isFalse();

        verify(userRepository).saveAndFlush(user);
    }

    @Test
    @DisplayName("FR-16 Pasif hesap aktifleştirilebilmeli")
    void shouldActivateUser() {

        user.deactivate();

        prepareSuccessfulUpdate();

        AdminUserResponse result = changeStatus(true);

        assertThat(result.active()).isTrue();
        assertThat(user.isActive()).isTrue();

        verify(userRepository).saveAndFlush(user);
    }

    @Test
    @DisplayName("FR-79 Pasifleştirme denetim kaydı oluşturmalı")
    void shouldAuditDeactivation() {

        prepareSuccessfulUpdate();

        changeStatus(false);

        verify(auditLogService).logAccountStatusChange(
                ADMIN_ID,
                USER_ID,
                true,
                false
        );
    }

    @Test
    @DisplayName("FR-79 Aktivasyon denetim kaydı oluşturmalı")
    void shouldAuditActivation() {

        user.deactivate();

        prepareSuccessfulUpdate();

        changeStatus(true);

        verify(auditLogService).logAccountStatusChange(
                ADMIN_ID,
                USER_ID,
                false,
                true
        );
    }

    @Test
    @DisplayName("FR-18 Yönetici kendi hesabını kapatamamalı")
    void shouldRejectSelfDeactivation() {

        prepareAdmin();

        assertThatThrownBy(
                () -> service.changeStatus(
                        ADMIN_ID,
                        ADMIN_ID,
                        VERSION,
                        new ChangeStatusRequest(false)
                )
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoChanges();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Değişmeyen hesap durumu kaydedilmemeli")
    void shouldIgnoreUnchangedStatus(boolean active) {

        if (!active) {
            user.deactivate();
        }

        prepareUsers();

        AdminUserResponse result = changeStatus(active);

        assertThat(result.active()).isEqualTo(active);

        verifyNoChanges();
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "STAFF"}
    )
    @DisplayName("Yetkisiz kullanıcı hesap durumunu değiştirememeli")
    void shouldRejectUnauthorizedStatusChange(Role role) {

        admin.changeRole(role);

        prepareAdmin();

        assertThatThrownBy(
                () -> changeStatus(false)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoChanges();
    }

    @Test
    @DisplayName("Pasif yönetici hesap durumunu değiştirememeli")
    void shouldRejectInactiveAdminStatusChange() {

        admin.deactivate();

        prepareAdmin();

        assertThatThrownBy(
                () -> changeStatus(false)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoChanges();
    }

    @Test
    @DisplayName("Olmayan kullanıcının durumu değiştirilememeli")
    void shouldRejectMissingStatusTarget() {

        prepareAdmin();

        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> changeStatus(false)
        ).isInstanceOf(UserNotFoundException.class);

        verifyNoChanges();
    }

    @ParameterizedTest
    @ValueSource(longs = {1L, 2L, 10L, 100L})
    @DisplayName("BR-88 Eski sürümle hesap durumu değiştirilememeli")
    void shouldRejectStaleStatusVersion(long currentVersion) {

        ReflectionTestUtils.setField(
                user, "version", currentVersion
        );

        prepareUsers();

        assertThatThrownBy(
                () -> changeStatus(false)
        ).isInstanceOf(StaleUserVersionException.class);

        verifyNoChanges();
    }

    @Test
    @DisplayName("Rol değişikliği denetim hatasını gizlememeli")
    void shouldPropagateRoleAuditFailure() {

        prepareSuccessfulUpdate();

        doThrow(new IllegalStateException("Audit error"))
                .when(auditLogService)
                .logRoleChange(
                        ADMIN_ID,
                        USER_ID,
                        Role.STUDENT,
                        Role.STAFF
                );

        assertThatThrownBy(
                () -> changeRole(Role.STAFF)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit error");
    }

    @Test
    @DisplayName("Hesap durumu denetim hatasını gizlememeli")
    void shouldPropagateStatusAuditFailure() {

        prepareSuccessfulUpdate();

        doThrow(new IllegalStateException("Audit error"))
                .when(auditLogService)
                .logAccountStatusChange(
                        ADMIN_ID,
                        USER_ID,
                        true,
                        false
                );

        assertThatThrownBy(
                () -> changeStatus(false)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit error");
    }
}