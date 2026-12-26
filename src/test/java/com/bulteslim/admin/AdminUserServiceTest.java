package com.bulteslim.admin;

import java.util.List;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;

import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;
import com.bulteslim.user.UserResponse;

@ExtendWith(MockitoExtension.class)
@DisplayName("Yönetici kullanıcı listeleme birim testleri")
class AdminUserServiceTest {

    private static final Long ADMIN_ID = 1L;

    @Mock
    private UserRepository userRepository;

    private AdminUserService adminUserService;

    private AppUser admin;

    private AppUser student;

    private AppUser staff;

    @BeforeEach
    void setUp() {

        adminUserService = new AdminUserService(
                userRepository
        );

        admin = new AppUser(
                "Zeynep",
                "Demir",
                "admin@example.com",
                "admin-hash"
        );

        admin.changeRole(Role.ADMIN);

        student = new AppUser(
                "Ayşe",
                "Yılmaz",
                "student@example.com",
                "student-hash"
        );

        staff = new AppUser(
                "Mehmet",
                "Kaya",
                "staff@example.com",
                "staff-hash"
        );

        staff.changeRole(Role.STAFF);
    }

    private void authorizeAdmin() {

        when(userRepository.findById(ADMIN_ID))
                .thenReturn(Optional.of(admin));
    }

    private PageRequest pageRequest(int page, int size) {

        return PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.ASC, "id")
        );
    }

    private void prepareUsers() {

        authorizeAdmin();

        Page<AppUser> users = new PageImpl<>(
                List.of(admin, student, staff),
                pageRequest(0, 20),
                3
        );

        when(userRepository.findAll(any(Pageable.class)))
                .thenReturn(users);
    }

    @Test
    @DisplayName("FR-14 Yönetici kullanıcıları listeleyebilmeli")
    void shouldListUsersSuccessfully() {

        prepareUsers();

        UserPageResponse result =
                adminUserService.listUsers(ADMIN_ID, 0, 20);

        assertThat(result.content()).hasSize(3);
        assertThat(result.totalElements()).isEqualTo(3);
        assertThat(result.totalPages()).isEqualTo(1);
    }

    @Test
    @DisplayName("Kullanıcı bilgileri doğru eşleştirilmeli")
    void shouldMapUserInformationCorrectly() {

        prepareUsers();

        UserPageResponse result =
                adminUserService.listUsers(ADMIN_ID, 0, 20);

        UserResponse response = result.content().get(1);

        assertThat(response.firstName()).isEqualTo("Ayşe");
        assertThat(response.lastName()).isEqualTo("Yılmaz");
        assertThat(response.email())
                .isEqualTo("student@example.com");
        assertThat(response.role()).isEqualTo(Role.STUDENT);
        assertThat(response.active()).isTrue();
    }

    @Test
    @DisplayName("Tüm kullanıcı rolleri listelenebilmeli")
    void shouldReturnAllRoles() {

        prepareUsers();

        UserPageResponse result =
                adminUserService.listUsers(ADMIN_ID, 0, 20);

        assertThat(result.content())
                .extracting(UserResponse::role)
                .containsExactly(
                        Role.ADMIN,
                        Role.STUDENT,
                        Role.STAFF
                );
    }

    @Test
    @DisplayName("Pasif kullanıcılar listede bulunmalı")
    void shouldIncludeInactiveUsers() {

        student.deactivate();

        prepareUsers();

        UserPageResponse result =
                adminUserService.listUsers(ADMIN_ID, 0, 20);

        assertThat(result.content().get(1).active())
                .isFalse();
    }

    @Test
    @DisplayName("Boş kullanıcı listesi desteklenmeli")
    void shouldReturnEmptyPage() {

        authorizeAdmin();

        Page<AppUser> emptyPage = Page.empty(
                pageRequest(0, 20)
        );

        when(userRepository.findAll(any(Pageable.class)))
                .thenReturn(emptyPage);

        UserPageResponse result =
                adminUserService.listUsers(ADMIN_ID, 0, 20);

        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isZero();
        assertThat(result.totalPages()).isZero();
        assertThat(result.first()).isTrue();
        assertThat(result.last()).isTrue();
    }

    @Test
    @DisplayName("Olmayan yönetici erişememeli")
    void shouldRejectMissingAdministrator() {

        when(userRepository.findById(ADMIN_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(
                () -> adminUserService.listUsers(
                        ADMIN_ID, 0, 20
                )
        ).isInstanceOf(AccessDeniedException.class);

        verify(userRepository, never())
                .findAll(any(Pageable.class));
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "STAFF"}
    )
    @DisplayName("Yönetici olmayan roller erişememeli")
    void shouldRejectUnauthorizedRoles(Role role) {

        admin.changeRole(role);

        authorizeAdmin();

        assertThatThrownBy(
                () -> adminUserService.listUsers(
                        ADMIN_ID, 0, 20
                )
        ).isInstanceOf(AccessDeniedException.class);

        verify(userRepository, never())
                .findAll(any(Pageable.class));
    }

    @Test
    @DisplayName("Pasif yönetici erişememeli")
    void shouldRejectInactiveAdministrator() {

        admin.deactivate();

        authorizeAdmin();

        assertThatThrownBy(
                () -> adminUserService.listUsers(
                        ADMIN_ID, 0, 20
                )
        ).isInstanceOf(AccessDeniedException.class);

        verify(userRepository, never())
                .findAll(any(Pageable.class));
    }

    @Test
    @DisplayName("Yetkisiz erişim doğru hata mesajını üretmeli")
    void shouldReturnCorrectAccessDeniedMessage() {

        admin.changeRole(Role.STUDENT);

        authorizeAdmin();

        assertThatThrownBy(
                () -> adminUserService.listUsers(
                        ADMIN_ID, 0, 20
                )
        )
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage(
                        "Bu işlem için yönetici yetkisi gereklidir."
                );
    }

    @Test
    @DisplayName("Kullanıcılar id alanına göre sıralanmalı")
    void shouldRequestAscendingIdOrder() {

        prepareUsers();

        adminUserService.listUsers(ADMIN_ID, 0, 20);

        verify(userRepository)
                .findAll(pageRequest(0, 20));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 20, 99, 100})
    @DisplayName("Geçerli sayfa boyutu repository'ye iletilmeli")
    void shouldForwardValidPageSizes(int size) {

        authorizeAdmin();

        PageRequest request = pageRequest(0, size);

        when(userRepository.findAll(request))
                .thenReturn(Page.empty(request));

        UserPageResponse result =
                adminUserService.listUsers(ADMIN_ID, 0, size);

        assertThat(result.size()).isEqualTo(size);

        verify(userRepository).findAll(request);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 10, 100})
    @DisplayName("Sayfa numarası doğru iletilmeli")
    void shouldForwardPageNumbers(int page) {

        authorizeAdmin();

        PageRequest request = pageRequest(page, 20);

        when(userRepository.findAll(request))
                .thenReturn(Page.empty(request));

        UserPageResponse result =
                adminUserService.listUsers(ADMIN_ID, page, 20);

        assertThat(result.page()).isEqualTo(page);

        verify(userRepository).findAll(request);
    }

    @Test
    @DisplayName("İlk sayfa bilgileri doğru olmalı")
    void shouldReturnFirstPageInformation() {

        authorizeAdmin();

        Page<AppUser> users = new PageImpl<>(
                List.of(admin, student),
                pageRequest(0, 2),
                5
        );

        when(userRepository.findAll(any(Pageable.class)))
                .thenReturn(users);

        UserPageResponse result =
                adminUserService.listUsers(ADMIN_ID, 0, 2);

        assertThat(result.first()).isTrue();
        assertThat(result.last()).isFalse();
        assertThat(result.totalPages()).isEqualTo(3);
    }

    @Test
    @DisplayName("Orta sayfa bilgileri doğru olmalı")
    void shouldReturnMiddlePageInformation() {

        authorizeAdmin();

        Page<AppUser> users = new PageImpl<>(
                List.of(student, staff),
                pageRequest(1, 2),
                5
        );

        when(userRepository.findAll(any(Pageable.class)))
                .thenReturn(users);

        UserPageResponse result =
                adminUserService.listUsers(ADMIN_ID, 1, 2);

        assertThat(result.first()).isFalse();
        assertThat(result.last()).isFalse();
        assertThat(result.page()).isEqualTo(1);
    }

    @Test
    @DisplayName("Son sayfa bilgileri doğru olmalı")
    void shouldReturnLastPageInformation() {

        authorizeAdmin();

        Page<AppUser> users = new PageImpl<>(
                List.of(staff),
                pageRequest(2, 2),
                5
        );

        when(userRepository.findAll(any(Pageable.class)))
                .thenReturn(users);

        UserPageResponse result =
                adminUserService.listUsers(ADMIN_ID, 2, 2);

        assertThat(result.first()).isFalse();
        assertThat(result.last()).isTrue();
        assertThat(result.content()).hasSize(1);
        assertThat(result.totalPages()).isEqualTo(3);
    }

    @Test
    @DisplayName("Dönen kullanıcı listesi değiştirilememeli")
    void shouldReturnImmutableContent() {

        prepareUsers();

        UserPageResponse result =
                adminUserService.listUsers(ADMIN_ID, 0, 20);

        assertThatThrownBy(
                () -> result.content().clear()
        ).isInstanceOf(
                UnsupportedOperationException.class
        );
    }

    @Test
    @DisplayName("Listeleme sırasında yazma işlemi yapılmamalı")
    void shouldOnlyPerformReadOperations() {

        prepareUsers();

        adminUserService.listUsers(ADMIN_ID, 0, 20);

        verify(userRepository).findById(ADMIN_ID);
        verify(userRepository).findAll(pageRequest(0, 20));

        verifyNoMoreInteractions(userRepository);
    }

    @Test
    @DisplayName("Liste yanıtında parola alanları bulunmamalı")
    void shouldExcludeSensitiveFields() {

        prepareUsers();

        UserPageResponse result =
                adminUserService.listUsers(ADMIN_ID, 0, 20);

        assertThat(result.content())
                .allSatisfy(response ->
                        assertThat(response.toString())
                                .doesNotContain(
                                        "admin-hash",
                                        "student-hash",
                                        "staff-hash",
                                        "passwordHash",
                                        "passwordVersion"
                                )
                );
    }
}