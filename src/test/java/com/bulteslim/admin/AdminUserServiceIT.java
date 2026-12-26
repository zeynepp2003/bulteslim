package com.bulteslim.admin;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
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
import com.bulteslim.user.UserResponse;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
@DisplayName("Yönetici kullanıcı listeleme entegrasyon testleri")
class AdminUserServiceIT {

    private static final String HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    @Autowired
    private AdminUserService adminUserService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private AppUser admin;

    private AppUser student;

    private AppUser staff;

    @BeforeEach
    void setUp() {

        admin = createUser(
                "Zeynep",
                "Demir",
                "admin@example.com",
                Role.ADMIN
        );

        student = createUser(
                "Ayşe",
                "Yılmaz",
                "student@example.com",
                Role.STUDENT
        );

        staff = createUser(
                "Mehmet",
                "Kaya",
                "staff@example.com",
                Role.STAFF
        );

        entityManager.flush();
        entityManager.clear();
    }

    private AppUser createUser(
            String firstName,
            String lastName,
            String email,
            Role role
    ) {

        AppUser user = new AppUser(
                firstName,
                lastName,
                email,
                HASH
        );

        user.changeRole(role);

        return userRepository.saveAndFlush(user);
    }

    private UserPageResponse listUsers(int page, int size) {

        return adminUserService.listUsers(
                admin.getId(),
                page,
                size
        );
    }

    private void createAdditionalUsers(int count) {

        for (int i = 0; i < count; i++) {

            createUser(
                    "Test",
                    "Kullanıcı",
                    "extra" + i + "@example.com",
                    Role.STUDENT
            );
        }

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("FR-14 Yönetici kayıtlı kullanıcıları listeleyebilmeli")
    void shouldListRegisteredUsers() {

        UserPageResponse result = listUsers(0, 20);

        assertThat(result.content()).hasSize(3);
        assertThat(result.totalElements()).isEqualTo(3);
        assertThat(result.totalPages()).isEqualTo(1);
    }

    @Test
    @DisplayName("Tüm roller sonuçlarda bulunmalı")
    void shouldReturnAllUserRoles() {

        UserPageResponse result = listUsers(0, 20);

        assertThat(result.content())
                .extracting(UserResponse::role)
                .containsExactlyInAnyOrder(
                        Role.ADMIN,
                        Role.STUDENT,
                        Role.STAFF
                );
    }

    @Test
    @DisplayName("Kullanıcı bilgileri doğru dönmeli")
    void shouldReturnCorrectUserInformation() {

        UserPageResponse result = listUsers(0, 20);

        UserResponse response = result.content()
                .stream()
                .filter(item -> item.id().equals(student.getId()))
                .findFirst()
                .orElseThrow();

        assertThat(response.firstName()).isEqualTo("Ayşe");
        assertThat(response.lastName()).isEqualTo("Yılmaz");
        assertThat(response.email())
                .isEqualTo("student@example.com");
        assertThat(response.role()).isEqualTo(Role.STUDENT);
        assertThat(response.active()).isTrue();
    }

    @Test
    @DisplayName("Kullanıcılar artan id sırasıyla listelenmeli")
    void shouldSortUsersByAscendingId() {

        UserPageResponse result = listUsers(0, 20);

        assertThat(result.content())
                .extracting(UserResponse::id)
                .containsExactly(
                        admin.getId(),
                        student.getId(),
                        staff.getId()
                );
    }

    @Test
    @DisplayName("Pasif kullanıcılar listelenebilmeli")
    void shouldIncludeInactiveUsers() {

        student.deactivate();

        userRepository.saveAndFlush(student);
        entityManager.clear();

        UserPageResponse result = listUsers(0, 20);

        UserResponse inactiveUser = result.content()
                .stream()
                .filter(item -> item.id().equals(student.getId()))
                .findFirst()
                .orElseThrow();

        assertThat(inactiveUser.active()).isFalse();
        assertThat(result.totalElements()).isEqualTo(3);
    }

    @Test
    @DisplayName("Farklı yönetici hesapları listelenebilmeli")
    void shouldIncludeOtherAdministrators() {

        createUser(
                "Elif",
                "Kaya",
                "secondadmin@example.com",
                Role.ADMIN
        );

        UserPageResponse result = listUsers(0, 20);

        long administratorCount = result.content()
                .stream()
                .filter(item -> item.role() == Role.ADMIN)
                .count();

        assertThat(administratorCount).isEqualTo(2);
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "STAFF"}
    )
    @DisplayName("Yönetici olmayan kullanıcılar listeye erişememeli")
    void shouldRejectNonAdminUsers(Role role) {

        Long userId = role == Role.STUDENT
                ? student.getId()
                : staff.getId();

        assertThatThrownBy(
                () -> adminUserService.listUsers(
                        userId, 0, 20
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Pasif yönetici listeye erişememeli")
    void shouldRejectInactiveAdmin() {

        admin.deactivate();

        userRepository.saveAndFlush(admin);
        entityManager.clear();

        assertThatThrownBy(
                () -> listUsers(0, 20)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Olmayan yönetici erişememeli")
    void shouldRejectMissingAdmin() {

        assertThatThrownBy(
                () -> adminUserService.listUsers(
                        Long.MAX_VALUE, 0, 20
                )
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Yetkisi kaldırılan yönetici erişememeli")
    void shouldRejectDemotedAdministrator() {

        admin.changeRole(Role.STUDENT);

        userRepository.saveAndFlush(admin);
        entityManager.clear();

        assertThatThrownBy(
                () -> listUsers(0, 20)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Yeni yönetici yetkisi verilen kullanıcı erişebilmeli")
    void shouldAllowPromotedAdministrator() {

        staff.changeRole(Role.ADMIN);

        userRepository.saveAndFlush(staff);
        entityManager.clear();

        UserPageResponse result =
                adminUserService.listUsers(
                        staff.getId(), 0, 20
                );

        assertThat(result.totalElements()).isEqualTo(3);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 20, 99, 100})
    @DisplayName("Geçerli sayfa boyutları kabul edilmeli")
    void shouldAcceptValidPageSizes(int size) {

        UserPageResponse result = listUsers(0, size);

        assertThat(result.size()).isEqualTo(size);

        assertThat(result.content())
                .hasSize(Math.min(size, 3));
    }

    @ParameterizedTest
    @ValueSource(ints = {-100, -1, 0, 101, 1000})
    @DisplayName("Geçersiz sayfa boyutları reddedilmeli")
    void shouldRejectInvalidPageSizes(int size) {

        assertThatThrownBy(
                () -> listUsers(0, size)
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -10, -100})
    @DisplayName("Negatif sayfa numaraları reddedilmeli")
    void shouldRejectNegativePageNumbers(int page) {

        assertThatThrownBy(
                () -> listUsers(page, 20)
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -100L})
    @DisplayName("Geçersiz yönetici kimlikleri reddedilmeli")
    void shouldRejectInvalidAdminIds(Long adminId) {

        assertThatThrownBy(
                () -> adminUserService.listUsers(
                        adminId, 0, 20
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("NULL yönetici kimliği reddedilmeli")
    void shouldRejectNullAdminId() {

        assertThatThrownBy(
                () -> adminUserService.listUsers(
                        null, 0, 20
                )
        ).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    @DisplayName("İlk sayfa doğru kayıtları içermeli")
    void shouldReturnFirstPage() {

        UserPageResponse result = listUsers(0, 2);

        assertThat(result.content()).hasSize(2);
        assertThat(result.page()).isZero();
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.first()).isTrue();
        assertThat(result.last()).isFalse();
        assertThat(result.totalPages()).isEqualTo(2);

        assertThat(result.content())
                .extracting(UserResponse::id)
                .containsExactly(
                        admin.getId(),
                        student.getId()
                );
    }

    @Test
    @DisplayName("Son sayfa kalan kayıtları içermeli")
    void shouldReturnLastPage() {

        UserPageResponse result = listUsers(1, 2);

        assertThat(result.page()).isEqualTo(1);
        assertThat(result.content()).hasSize(1);
        assertThat(result.first()).isFalse();
        assertThat(result.last()).isTrue();

        assertThat(result.content().get(0).id())
                .isEqualTo(staff.getId());
    }

    @Test
    @DisplayName("Orta sayfa doğru oluşturulmalı")
    void shouldReturnMiddlePage() {

        createAdditionalUsers(3);

        UserPageResponse result = listUsers(1, 2);

        assertThat(result.content()).hasSize(2);
        assertThat(result.totalElements()).isEqualTo(6);
        assertThat(result.totalPages()).isEqualTo(3);
        assertThat(result.first()).isFalse();
        assertThat(result.last()).isFalse();
    }

    @Test
    @DisplayName("Sayfa sınırı aşıldığında boş liste dönmeli")
    void shouldReturnEmptyPageBeyondLastPage() {

        UserPageResponse result = listUsers(100, 20);

        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isEqualTo(3);
        assertThat(result.page()).isEqualTo(100);
        assertThat(result.last()).isTrue();
    }

    @Test
    @DisplayName("Tek kayıtlık sayfalama desteklenmeli")
    void shouldSupportSingleRecordPages() {

        UserPageResponse result = listUsers(0, 1);

        assertThat(result.content()).hasSize(1);
        assertThat(result.totalPages()).isEqualTo(3);
        assertThat(result.totalElements()).isEqualTo(3);
    }

    @Test
    @DisplayName("Varsayılan boyutla 20 kayıt getirilmeli")
    void shouldReturnTwentyRecordsWithDefaultSize() {

        createAdditionalUsers(20);

        UserPageResponse result = listUsers(
                0,
                AdminUserService.DEFAULT_PAGE_SIZE
        );

        assertThat(result.content()).hasSize(20);
        assertThat(result.totalElements()).isEqualTo(23);
        assertThat(result.totalPages()).isEqualTo(2);
    }

    @Test
    @DisplayName("Maksimum sayfa boyutu uygulanmalı")
    void shouldRespectMaximumPageSize() {

        createAdditionalUsers(98);

        UserPageResponse firstPage = listUsers(0, 100);
        UserPageResponse secondPage = listUsers(1, 100);

        assertThat(firstPage.content()).hasSize(100);
        assertThat(secondPage.content()).hasSize(1);
        assertThat(firstPage.totalElements()).isEqualTo(101);
        assertThat(firstPage.totalPages()).isEqualTo(2);
    }

    @Test
    @DisplayName("Sayfalar arasında kayıt tekrarı olmamalı")
    void shouldNotDuplicateUsersAcrossPages() {

        createAdditionalUsers(5);

        UserPageResponse firstPage = listUsers(0, 4);
        UserPageResponse secondPage = listUsers(1, 4);

        List<Long> firstIds = firstPage.content()
                .stream()
                .map(UserResponse::id)
                .toList();

        List<Long> secondIds = secondPage.content()
                .stream()
                .map(UserResponse::id)
                .toList();

        assertThat(firstIds)
                .doesNotContainAnyElementsOf(secondIds);

        assertThat(firstIds).hasSize(4);
        assertThat(secondIds).hasSize(4);
    }

    @Test
    @DisplayName("Tekrarlanan listeleme aynı sırayı korumalı")
    void shouldReturnConsistentOrdering() {

        createAdditionalUsers(5);

        UserPageResponse first = listUsers(0, 20);

        entityManager.clear();

        UserPageResponse second = listUsers(0, 20);

        assertThat(first.content())
                .containsExactlyElementsOf(second.content());
    }

    @Test
    @DisplayName("Listeleme veritabanındaki kayıt sayısını değiştirmemeli")
    void shouldPreserveDatabaseRecordCount() {

        long countBefore = userRepository.count();

        listUsers(0, 20);

        entityManager.flush();
        entityManager.clear();

        long countAfter = userRepository.count();

        assertThat(countAfter).isEqualTo(countBefore);
    }

    @Test
    @DisplayName("Listeleme kullanıcı bilgilerini değiştirmemeli")
    void shouldPreserveUserInformation() {

        listUsers(0, 20);

        entityManager.flush();
        entityManager.clear();

        AppUser unchanged = userRepository
                .findById(student.getId())
                .orElseThrow();

        assertThat(unchanged.getFirstName()).isEqualTo("Ayşe");
        assertThat(unchanged.getLastName()).isEqualTo("Yılmaz");
        assertThat(unchanged.getRole()).isEqualTo(Role.STUDENT);
        assertThat(unchanged.isActive()).isTrue();
    }

    @Test
    @DisplayName("Liste yanıtında parola özeti bulunmamalı")
    void shouldNotExposePasswordHash() {

        UserPageResponse result = listUsers(0, 20);

        assertThat(result.toString())
                .doesNotContain(HASH)
                .doesNotContain("passwordHash")
                .doesNotContain("passwordVersion");
    }

    @Test
    @DisplayName("Kullanıcı listesi değiştirilememeli")
    void shouldReturnImmutableUserList() {

        UserPageResponse result = listUsers(0, 20);

        assertThatThrownBy(
                () -> result.content().clear()
        ).isInstanceOf(
                UnsupportedOperationException.class
        );
    }
}