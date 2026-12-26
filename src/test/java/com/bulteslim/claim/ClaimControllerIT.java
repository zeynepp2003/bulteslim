package com.bulteslim.claim;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.auth.TokenService;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;

@AutoConfigureMockMvc
@Transactional
@DisplayName("Teslim talebi REST API entegrasyon testleri")
class ClaimControllerIT extends ClaimFixture {

    private static final String CREATE_URL =
            "/api/items/{id}/claims";

    private static final String CLAIMS_URL =
            "/api/claims";

    private static final String MY_URL =
            "/api/claims/my";

    private static final String DETAIL_URL =
            "/api/claims/{id}";

    private static final String CANCEL_URL =
            "/api/claims/{id}/cancel";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    private String token(AppUser user) {

        return tokenService.generateToken(user)
                .accessToken();
    }

    private String authorization(AppUser user) {

        return "Bearer " + token(user);
    }

    private String body(String description) {

        return """
                {
                    "ownershipDescription": "%s"
                }
                """.formatted(description);
    }

    private ResultActions createRequest(
            AppUser user,
            Long itemId,
            String json
    ) throws Exception {

        return mockMvc.perform(
                post(CREATE_URL, itemId)
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(user)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        );
    }

    private ResultActions cancelRequest(
            AppUser user,
            Long claimId,
            long version
    ) throws Exception {

        return mockMvc.perform(
                patch(CANCEL_URL, claimId)
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(user)
                        )
                        .param(
                                "version",
                                String.valueOf(version)
                        )
        );
    }

    private ResultActions detailRequest(
            AppUser user,
            Long claimId
    ) throws Exception {

        return mockMvc.perform(
                get(DETAIL_URL, claimId)
                        .header(
                                "Authorization",
                                authorization(user)
                        )
        );
    }

    private void assertNoClaims() {

        assertThat(
                claimRepository.countByItemId(found.getId())
        ).isZero();
    }

    @Test
    @DisplayName("FR-45 Geçerli teslim talebi 201 dönmeli")
    void shouldCreateClaim() throws Exception {

        createRequest(
                claimant,
                found.getId(),
                body(DESCRIPTION)
        )
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.itemId")
                        .value(found.getId()))
                .andExpect(jsonPath("$.claimantId")
                        .value(claimant.getId()))
                .andExpect(jsonPath("$.status")
                        .value("PENDING"))
                .andExpect(jsonPath("$.ownershipDescription")
                        .value(DESCRIPTION))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());

        assertThat(
                claimRepository.countByItemId(found.getId())
        ).isEqualTo(1L);
    }

    @Test
    @DisplayName("Talep yanıtında hassas kullanıcı bilgileri olmamalı")
    void shouldHideSensitiveFields() throws Exception {

        createRequest(
                claimant,
                found.getId(),
                body(DESCRIPTION)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.passwordVersion").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.role").doesNotExist());
    }

    @Test
    @DisplayName("Kimlik doğrulaması olmadan talep oluşturulamamalı")
    void shouldRejectAnonymousCreation() throws Exception {

        mockMvc.perform(
                post(CREATE_URL, found.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(DESCRIPTION))
        ).andExpect(status().isUnauthorized());

        assertNoClaims();
    }

    @Test
    @DisplayName("Geçersiz JWT reddedilmeli")
    void shouldRejectInvalidToken() throws Exception {

        mockMvc.perform(
                post(CREATE_URL, found.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer invalid.token.value"
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(DESCRIPTION))
        ).andExpect(status().isUnauthorized());

        assertNoClaims();
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("Öğrenci dışındaki roller talep oluşturamamalı")
    void shouldRejectOtherRoles(Role role) throws Exception {

        AppUser user = createUser(role);

        createRequest(
                user,
                found.getId(),
                body(DESCRIPTION)
        ).andExpect(status().isForbidden());

        assertNoClaims();
    }

    @Test
    @DisplayName("FR-47 Kendi ilanına talep göndermek engellenmeli")
    void shouldRejectOwnItem() throws Exception {

        createRequest(
                student,
                found.getId(),
                body(DESCRIPTION)
        )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code")
                        .value("ACCESS_DENIED"));

        assertNoClaims();
    }

    @Test
    @DisplayName("FR-48 Kayıp ilana talep gönderilememeli")
    void shouldRejectLostItem() throws Exception {

        createRequest(
                claimant,
                lost.getId(),
                body(DESCRIPTION)
        )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CLAIM_STATE"));

        assertThat(
                claimRepository.countByItemId(lost.getId())
        ).isZero();
    }

    @Test
    @DisplayName("Olmayan ilan 404 dönmeli")
    void shouldRejectMissingItem() throws Exception {

        createRequest(
                claimant,
                Long.MAX_VALUE,
                body(DESCRIPTION)
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("ITEM_NOT_FOUND"));
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L})
    @DisplayName("Geçersiz ilan kimliği 400 dönmeli")
    void shouldRejectInvalidItemId(Long id) throws Exception {

        createRequest(
                claimant,
                id,
                body(DESCRIPTION)
        ).andExpect(status().isBadRequest());

        assertNoClaims();
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 21, 999, 1000})
    @DisplayName("Geçerli açıklama uzunlukları kabul edilmeli")
    void shouldAcceptValidLength(int length) throws Exception {

        String description = "a".repeat(length);

        createRequest(
                claimant,
                found.getId(),
                body(description)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownershipDescription")
                        .value(description));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 18, 19, 1001, 1002})
    @DisplayName("Geçersiz açıklama uzunluğu 400 dönmeli")
    void shouldRejectInvalidLength(int length) throws Exception {

        createRequest(
                claimant,
                found.getId(),
                body("a".repeat(length))
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"));

        assertNoClaims();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"ownershipDescription\":null}",
            "{\"ownershipDescription\":\"\"}",
            "{\"ownershipDescription\":\"                    \"}"
    })
    @DisplayName("Boş sahiplik açıklamaları engellenmeli")
    void shouldRejectEmptyDescription(String json) throws Exception {

        createRequest(
                claimant,
                found.getId(),
                json
        ).andExpect(status().isBadRequest());

        assertNoClaims();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{",
            "[",
            "invalid",
            "{\"ownershipDescription\":"
    })
    @DisplayName("Bozuk JSON reddedilmeli")
    void shouldRejectMalformedJson(String json) throws Exception {

        createRequest(
                claimant,
                found.getId(),
                json
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_JSON"));

        assertNoClaims();
    }

    @Test
    @DisplayName("İstek gövdesi olmadan talep oluşturulamamalı")
    void shouldRejectMissingBody() throws Exception {

        mockMvc.perform(
                post(CREATE_URL, found.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(claimant)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
        ).andExpect(status().isBadRequest());

        assertNoClaims();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "text/plain",
            "application/xml",
            "application/octet-stream"
    })
    @DisplayName("Desteklenmeyen içerik türü 415 dönmeli")
    void shouldRejectUnsupportedMediaType(
            String contentType
    ) throws Exception {

        mockMvc.perform(
                post(CREATE_URL, found.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(claimant)
                        )
                        .contentType(contentType)
                        .content(body(DESCRIPTION))
        ).andExpect(status().isUnsupportedMediaType());

        assertNoClaims();
    }

    @Test
    @DisplayName("FR-49 Mükerrer talep 409 dönmeli")
    void shouldRejectDuplicateClaim() throws Exception {

        saveClaim();

        createRequest(
                claimant,
                found.getId(),
                body(DESCRIPTION)
        )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("DUPLICATE_CLAIM"));

        assertThat(
                claimRepository.countByItemId(found.getId())
        ).isEqualTo(1L);
    }

    @Test
    @DisplayName("Farklı öğrenciler aynı ilana talep gönderebilmeli")
    void shouldAllowDifferentClaimants() throws Exception {

        saveClaim();

        createRequest(
                secondClaimant,
                found.getId(),
                body(DESCRIPTION)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.claimantId")
                        .value(secondClaimant.getId()));

        assertThat(
                claimRepository.countByItemId(found.getId())
        ).isEqualTo(2L);
    }

    @Test
    @DisplayName("FR-51 Öğrenci yalnızca kendi taleplerini görebilmeli")
    void shouldListOnlyOwnClaims() throws Exception {

        Claim own = saveClaim();

        saveClaim(secondClaimant.getId());

        mockMvc.perform(
                get(MY_URL)
                        .header(
                                "Authorization",
                                authorization(claimant)
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id")
                        .value(own.getId()))
                .andExpect(jsonPath("$.content[0].claimantId")
                        .value(claimant.getId()))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    @DisplayName("Talebi olmayan öğrenci boş liste almalı")
    void shouldReturnEmptyList() throws Exception {

        mockMvc.perform(
                get(MY_URL)
                        .header(
                                "Authorization",
                                authorization(claimant)
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    @DisplayName("Kimlik doğrulaması olmadan kişisel liste alınamamalı")
    void shouldRejectAnonymousMyClaims() throws Exception {

        mockMvc.perform(get(MY_URL))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("Kişisel talep listesi öğrenciye özel olmalı")
    void shouldProtectMyClaims(Role role) throws Exception {

        AppUser user = createUser(role);

        mockMvc.perform(
                get(MY_URL)
                        .header(
                                "Authorization",
                                authorization(user)
                        )
        ).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 19, 20, 21, 99, 100})
    @DisplayName("Geçerli sayfa boyutları desteklenmeli")
    void shouldAcceptValidPageSize(int size) throws Exception {

        mockMvc.perform(
                get(MY_URL)
                        .header(
                                "Authorization",
                                authorization(claimant)
                        )
                        .param("size", String.valueOf(size))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(size));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "-1", "0", "101", "200", "abc"
    })
    @DisplayName("Geçersiz sayfa boyutu 400 dönmeli")
    void shouldRejectInvalidPageSize(String size) throws Exception {

        mockMvc.perform(
                get(MY_URL)
                        .header(
                                "Authorization",
                                authorization(claimant)
                        )
                        .param("size", size)
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "-100", "abc"})
    @DisplayName("Geçersiz sayfa numarası reddedilmeli")
    void shouldRejectInvalidPage(String page) throws Exception {

        mockMvc.perform(
                get(MY_URL)
                        .header(
                                "Authorization",
                                authorization(claimant)
                        )
                        .param("page", page)
        ).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("FR-53 Görevli teslim taleplerini listeleyebilmeli")
    void shouldListClaimsForStaff() throws Exception {

        saveClaim();

        mockMvc.perform(
                get(CLAIMS_URL)
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20));
    }

    @ParameterizedTest
    @EnumSource(ClaimStatus.class)
    @DisplayName("Görevli geçerli durum filtrelerini kullanabilmeli")
    void shouldAcceptStatusFilter(
            ClaimStatus claimStatus
    ) throws Exception {

        mockMvc.perform(
                get(CLAIMS_URL)
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .param("status", claimStatus.name())
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("Durum filtresi diğer talepleri dışlamalı")
    void shouldFilterPendingClaims() throws Exception {

        Claim rejected = saveClaim();

        rejected.reject(staff.getId(), REJECTION_REASON);

        claimRepository.saveAndFlush(rejected);

        Claim pending = saveClaim();

        mockMvc.perform(
                get(CLAIMS_URL)
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .param("status", "PENDING")
                        .param("size", "100")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id")
                        .value(pending.getId()))
                .andExpect(jsonPath("$.content[0].status")
                        .value("PENDING"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"INVALID", "UNKNOWN", "123"})
    @DisplayName("Geçersiz durum filtresi reddedilmeli")
    void shouldRejectInvalidStatus(String value) throws Exception {

        mockMvc.perform(
                get(CLAIMS_URL)
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .param("status", value)
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "ADMIN"}
    )
    @DisplayName("Görevli listesine yetkisiz erişim engellenmeli")
    void shouldProtectStaffList(Role role) throws Exception {

        AppUser user = createUser(role);

        mockMvc.perform(
                get(CLAIMS_URL)
                        .header(
                                "Authorization",
                                authorization(user)
                        )
        ).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Anonim kullanıcı tüm talepleri görememeli")
    void shouldRejectAnonymousStaffList() throws Exception {

        mockMvc.perform(get(CLAIMS_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Öğrenci kendi talebinin detayını görebilmeli")
    void shouldReadOwnClaim() throws Exception {

        Claim claim = saveClaim();

        detailRequest(claimant, claim.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(claim.getId()))
                .andExpect(jsonPath("$.ownershipDescription")
                        .value(DESCRIPTION));
    }

    @Test
    @DisplayName("FR-54 Görevli talep detayını görebilmeli")
    void shouldReadClaimAsStaff() throws Exception {

        Claim claim = saveClaim();

        detailRequest(staff, claim.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claimantId")
                        .value(claimant.getId()))
                .andExpect(jsonPath("$.ownershipDescription")
                        .value(DESCRIPTION));
    }

    @Test
    @DisplayName("FR-63 Başka öğrencinin talebi gizlenmeli")
    void shouldHideOtherStudentClaim() throws Exception {

        Claim claim = saveClaim();

        detailRequest(secondClaimant, claim.getId())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("CLAIM_NOT_FOUND"))
                .andExpect(jsonPath("$.ownershipDescription")
                        .doesNotExist());
    }

    @Test
    @DisplayName("BR-62 İlan sahibi sahiplik açıklamasını görememeli")
    void shouldHideClaimFromItemOwner() throws Exception {

        Claim claim = saveClaim();

        String response = detailRequest(
                student,
                claim.getId()
        )
                .andExpect(status().isNotFound())
                .andReturn()
                .getResponse()
                .getContentAsString(
                        java.nio.charset.StandardCharsets.UTF_8
                );

        assertThat(response)
                .doesNotContain(DESCRIPTION)
                .doesNotContain("ownershipDescription");
    }

    @Test
    @DisplayName("Yönetici talep detayını görememeli")
    void shouldRejectAdminDetailAccess() throws Exception {

        Claim claim = saveClaim();

        detailRequest(admin, claim.getId())
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Olmayan talep 404 dönmeli")
    void shouldRejectMissingClaim() throws Exception {

        detailRequest(claimant, Long.MAX_VALUE)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("CLAIM_NOT_FOUND"));
    }

    @Test
    @DisplayName("Anonim kullanıcı talep detayını görememeli")
    void shouldRejectAnonymousDetail() throws Exception {

        mockMvc.perform(get(DETAIL_URL, 1L))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("FR-58 Öğrenci ret gerekçesini okuyabilmeli")
    void shouldReadRejectionReason() throws Exception {

        Claim claim = saveClaim();

        claim.reject(staff.getId(), REJECTION_REASON);

        claimRepository.saveAndFlush(claim);

        detailRequest(claimant, claim.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason")
                        .value(REJECTION_REASON));
    }

    @Test
    @DisplayName("FR-52 Öğrenci kendi talebini iptal edebilmeli")
    void shouldCancelClaim() throws Exception {

        Claim claim = saveClaim();

        cancelRequest(
                claimant,
                claim.getId(),
                claim.getVersion()
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.cancelledAt").exists());

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("CANCELLED");
    }

    @Test
    @DisplayName("Başka öğrenci talebi iptal edememeli")
    void shouldRejectOtherStudentCancellation() throws Exception {

        Claim claim = saveClaim();

        cancelRequest(
                secondClaimant,
                claim.getId(),
                claim.getVersion()
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("CLAIM_NOT_FOUND"));

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STAFF", "ADMIN"}
    )
    @DisplayName("Öğrenci dışındaki roller iptal yapamamalı")
    void shouldProtectCancellation(Role role) throws Exception {

        Claim claim = saveClaim();

        AppUser user = createUser(role);

        cancelRequest(user, claim.getId(), 0L)
                .andExpect(status().isForbidden());

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Sürüm parametresi zorunlu olmalı")
    void shouldRequireVersion() throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(CANCEL_URL, claim.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(claimant)
                        )
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("MISSING_PARAMETER"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "-10", "abc"})
    @DisplayName("Geçersiz sürüm reddedilmeli")
    void shouldRejectInvalidVersion(String version) throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(CANCEL_URL, claim.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(claimant)
                        )
                        .param("version", version)
        ).andExpect(status().isBadRequest());

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Eski sürümle iptal 409 dönmeli")
    void shouldRejectStaleVersion() throws Exception {

        Claim claim = saveClaim();

        cancelRequest(claimant, claim.getId(), 0L)
                .andExpect(status().isOk());

        cancelRequest(claimant, claim.getId(), 0L)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("VERSION_CONFLICT"));
    }

    @Test
    @DisplayName("İptal edilen talep yeniden iptal edilememeli")
    void shouldRejectRepeatedCancellation() throws Exception {

        Claim claim = saveClaim();

        cancelRequest(claimant, claim.getId(), 0L)
                .andExpect(status().isOk());

        cancelRequest(claimant, claim.getId(), 1L)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CLAIM_STATE"));
    }

    @Test
    @DisplayName("Olmayan talep iptal edilememeli")
    void shouldRejectMissingCancellation() throws Exception {

        cancelRequest(claimant, Long.MAX_VALUE, 0L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("CLAIM_NOT_FOUND"));
    }

    @Test
    @DisplayName("Anonim kullanıcı iptal işlemi yapamamalı")
    void shouldRejectAnonymousCancellation() throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(CANCEL_URL, claim.getId())
                        .with(csrf())
                        .param("version", "0")
        ).andExpect(status().isUnauthorized());

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Teslim talebi fiziksel olarak silinememeli")
    void shouldRejectPhysicalDeletion() throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                delete(DETAIL_URL, claim.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(claimant)
                        )
        ).andExpect(status().isMethodNotAllowed());

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("PENDING");
    }
}