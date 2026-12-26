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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.auth.TokenService;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;

@AutoConfigureMockMvc
@Transactional
@DisplayName("Teslim talebi değerlendirme REST API testleri")
class ClaimReviewControllerIT extends ClaimFixture {

    private static final String APPROVE_URL =
            "/api/claims/{id}/approve";

    private static final String REJECT_URL =
            "/api/claims/{id}/reject";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    private String authorization(AppUser user) {

        return "Bearer " + tokenService
                .generateToken(user)
                .accessToken();
    }

    private String body(String reason) {

        return """
                {
                    "reason": "%s"
                }
                """.formatted(reason);
    }

    private ResultActions approveRequest(
            AppUser user,
            Long claimId,
            long version
    ) throws Exception {

        return mockMvc.perform(
                patch(APPROVE_URL, claimId)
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

    private ResultActions rejectRequest(
            AppUser user,
            Long claimId,
            long version,
            String json
    ) throws Exception {

        return mockMvc.perform(
                patch(REJECT_URL, claimId)
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(user)
                        )
                        .param(
                                "version",
                                String.valueOf(version)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        );
    }

    private ItemStatus itemStatus() {

        manager.clear();

        return itemRepository
                .findById(found.getId())
                .orElseThrow()
                .getStatus();
    }

    private void assertPending(Long claimId) {

        assertThat(databaseStatus(claimId))
                .isEqualTo("PENDING");

        assertThat(itemStatus())
                .isEqualTo(ItemStatus.RECEIVED);
    }

    @Test
    @DisplayName("FR-55 Görevli talebi onaylayabilmeli")
    void shouldApproveClaim() throws Exception {

        Claim claim = saveClaim();

        approveRequest(
                staff,
                claim.getId(),
                claim.getVersion()
        )
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id")
                        .value(claim.getId()))
                .andExpect(jsonPath("$.itemId")
                        .value(found.getId()))
                .andExpect(jsonPath("$.claimantId")
                        .value(claimant.getId()))
                .andExpect(jsonPath("$.status")
                        .value("APPROVED"))
                .andExpect(jsonPath("$.reviewedBy")
                        .value(staff.getId()))
                .andExpect(jsonPath("$.reviewedAt").exists())
                .andExpect(jsonPath("$.version").value(1));

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("APPROVED");

        assertThat(itemStatus())
                .isEqualTo(ItemStatus.RESERVED);
    }

    @Test
    @DisplayName("FR-56 Görevli talebi reddedebilmeli")
    void shouldRejectClaim() throws Exception {

        Claim claim = saveClaim();

        rejectRequest(
                staff,
                claim.getId(),
                claim.getVersion(),
                body(REJECTION_REASON)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason")
                        .value(REJECTION_REASON))
                .andExpect(jsonPath("$.reviewedBy")
                        .value(staff.getId()))
                .andExpect(jsonPath("$.reviewedAt").exists())
                .andExpect(jsonPath("$.version").value(1));

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("REJECTED");

        assertThat(itemStatus())
                .isEqualTo(ItemStatus.RECEIVED);
    }

    @Test
    @DisplayName("FR-60 Onay diğer talepleri otomatik reddetmeli")
    void shouldAutomaticallyRejectOtherClaims()
            throws Exception {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        approveRequest(staff, first.getId(), 0L)
                .andExpect(status().isOk());

        manager.clear();

        Claim rejected = claimRepository
                .findById(second.getId())
                .orElseThrow();

        assertThat(rejected.getStatus())
                .isEqualTo(ClaimStatus.REJECTED);

        assertThat(rejected.getRejectionReason())
                .isEqualTo(
                        ClaimReviewService.OTHER_CLAIM_APPROVED_REASON
                );

        assertThat(rejected.getReviewedBy())
                .isEqualTo(staff.getId());

        assertThat(rejected.getReviewedAt()).isNotNull();

        assertThat(rejected.getVersion()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Manuel ret diğer bekleyen talepleri etkilememeli")
    void shouldPreserveOtherPendingClaims()
            throws Exception {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        rejectRequest(
                staff,
                first.getId(),
                0L,
                body(REJECTION_REASON)
        ).andExpect(status().isOk());

        assertThat(databaseStatus(second.getId()))
                .isEqualTo("PENDING");

        assertThat(itemStatus())
                .isEqualTo(ItemStatus.RECEIVED);
    }

    @Test
    @DisplayName("Onay yanıtında hassas kullanıcı bilgileri bulunmamalı")
    void shouldProtectSensitiveFields() throws Exception {

        Claim claim = saveClaim();

        approveRequest(staff, claim.getId(), 0L)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.passwordVersion").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andExpect(jsonPath("$.role").doesNotExist());
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "ADMIN"}
    )
    @DisplayName("BR-63 Yetkisiz roller onay yapamamalı")
    void shouldRejectUnauthorizedApproval(Role role)
            throws Exception {

        Claim claim = saveClaim();

        AppUser user = createUser(role);

        approveRequest(user, claim.getId(), 0L)
                .andExpect(status().isForbidden());

        assertPending(claim.getId());
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "ADMIN"}
    )
    @DisplayName("Yetkisiz roller ret işlemi yapamamalı")
    void shouldRejectUnauthorizedRejection(Role role)
            throws Exception {

        Claim claim = saveClaim();

        AppUser user = createUser(role);

        rejectRequest(
                user,
                claim.getId(),
                0L,
                body(REJECTION_REASON)
        ).andExpect(status().isForbidden());

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("Talep sahibi kendi talebini onaylayamamalı")
    void shouldPreventSelfApproval() throws Exception {

        Claim claim = saveClaim();

        approveRequest(claimant, claim.getId(), 0L)
                .andExpect(status().isForbidden());

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("İlan sahibi teslim talebini onaylayamamalı")
    void shouldPreventItemOwnerApproval() throws Exception {

        Claim claim = saveClaim();

        approveRequest(student, claim.getId(), 0L)
                .andExpect(status().isForbidden());

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("Kimlik doğrulaması olmadan onay yapılamamalı")
    void shouldRejectAnonymousApproval() throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(APPROVE_URL, claim.getId())
                        .with(csrf())
                        .param("version", "0")
        ).andExpect(status().isUnauthorized());

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("Kimlik doğrulaması olmadan ret yapılamamalı")
    void shouldRejectAnonymousRejection() throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(REJECT_URL, claim.getId())
                        .with(csrf())
                        .param("version", "0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(REJECTION_REASON))
        ).andExpect(status().isUnauthorized());

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("Geçersiz JWT ile onay yapılamamalı")
    void shouldRejectInvalidApprovalToken() throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(APPROVE_URL, claim.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer invalid.token.value"
                        )
                        .param("version", "0")
        ).andExpect(status().isUnauthorized());

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("Geçersiz JWT ile ret yapılamamalı")
    void shouldRejectInvalidRejectionToken() throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(REJECT_URL, claim.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                "Bearer invalid.token.value"
                        )
                        .param("version", "0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(REJECTION_REASON))
        ).andExpect(status().isUnauthorized());

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("Pasifleştirilen görevlinin eski JWT'si reddedilmeli")
    void shouldRejectDeactivatedStaffToken()
            throws Exception {

        Claim claim = saveClaim();

        String jwt = authorization(staff);

        staff.deactivate();

        userRepository.saveAndFlush(staff);

        manager.clear();

        mockMvc.perform(
                patch(APPROVE_URL, claim.getId())
                        .with(csrf())
                        .header("Authorization", jwt)
                        .param("version", "0")
        ).andExpect(status().isUnauthorized());

        assertPending(claim.getId());
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "ADMIN"}
    )
    @DisplayName("Görevli yetkisini kaybeden kullanıcı onay yapamamalı")
    void shouldRejectPreviousStaffRole(Role role)
            throws Exception {

        Claim claim = saveClaim();

        String jwt = authorization(staff);

        staff.changeRole(role);

        userRepository.saveAndFlush(staff);

        manager.clear();

        int responseStatus = mockMvc.perform(
                patch(APPROVE_URL, claim.getId())
                        .with(csrf())
                        .header("Authorization", jwt)
                        .param("version", "0")
        )
                .andReturn()
                .getResponse()
                .getStatus();

        assertThat(responseStatus).isIn(401, 403);

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("Olmayan talep onaylanırken 404 dönmeli")
    void shouldRejectMissingApproval() throws Exception {

        approveRequest(staff, Long.MAX_VALUE, 0L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("CLAIM_NOT_FOUND"));
    }

    @Test
    @DisplayName("Olmayan talep reddedilirken 404 dönmeli")
    void shouldRejectMissingRejection() throws Exception {

        rejectRequest(
                staff,
                Long.MAX_VALUE,
                0L,
                body(REJECTION_REASON)
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("CLAIM_NOT_FOUND"));
    }

    @ParameterizedTest
    @ValueSource(longs = {-100L, -1L, 0L})
    @DisplayName("Geçersiz talep kimliğiyle onay engellenmeli")
    void shouldRejectInvalidApprovalId(Long id)
            throws Exception {

        approveRequest(staff, id, 0L)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"));
    }

    @ParameterizedTest
    @ValueSource(longs = {-100L, -1L, 0L})
    @DisplayName("Geçersiz talep kimliğiyle ret engellenmeli")
    void shouldRejectInvalidRejectionId(Long id)
            throws Exception {

        rejectRequest(
                staff,
                id,
                0L,
                body(REJECTION_REASON)
        ).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Onay için sürüm zorunlu olmalı")
    void shouldRequireApprovalVersion() throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(APPROVE_URL, claim.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("MISSING_PARAMETER"));

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("Ret için sürüm zorunlu olmalı")
    void shouldRequireRejectionVersion() throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(REJECT_URL, claim.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(REJECTION_REASON))
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("MISSING_PARAMETER"));

        assertPending(claim.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "-10", "abc", "1.5"})
    @DisplayName("Geçersiz sürümle onay yapılamamalı")
    void shouldRejectInvalidApprovalVersion(String version)
            throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(APPROVE_URL, claim.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .param("version", version)
        ).andExpect(status().isBadRequest());

        assertPending(claim.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "-10", "abc", "1.5"})
    @DisplayName("Geçersiz sürümle ret yapılamamalı")
    void shouldRejectInvalidRejectionVersion(String version)
            throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(REJECT_URL, claim.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .param("version", version)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(REJECTION_REASON))
        ).andExpect(status().isBadRequest());

        assertPending(claim.getId());
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 11, 100, 499, 500})
    @DisplayName("BR-70 Geçerli ret gerekçeleri kabul edilmeli")
    void shouldAcceptValidReason(int length) throws Exception {

        Claim claim = saveClaim();

        String reason = "a".repeat(length);

        rejectRequest(
                staff,
                claim.getId(),
                0L,
                body(reason)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason")
                        .value(reason));

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("REJECTED");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 8, 9, 501, 502})
    @DisplayName("BR-70 Geçersiz ret gerekçesi reddedilmeli")
    void shouldRejectInvalidReasonLength(int length)
            throws Exception {

        Claim claim = saveClaim();

        rejectRequest(
                staff,
                claim.getId(),
                0L,
                body("a".repeat(length))
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"));

        assertPending(claim.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"reason\":null}",
            "{\"reason\":\"\"}",
            "{\"reason\":\"               \"}"
    })
    @DisplayName("FR-57 Ret gerekçesi zorunlu olmalı")
    void shouldRejectBlankReason(String json)
            throws Exception {

        Claim claim = saveClaim();

        rejectRequest(
                staff,
                claim.getId(),
                0L,
                json
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("VALIDATION_ERROR"));

        assertPending(claim.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{",
            "[",
            "invalid",
            "{\"reason\":"
    })
    @DisplayName("Bozuk JSON reddedilmeli")
    void shouldRejectMalformedJson(String json)
            throws Exception {

        Claim claim = saveClaim();

        rejectRequest(
                staff,
                claim.getId(),
                0L,
                json
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_JSON"));

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("Ret işlemi için istek gövdesi zorunlu olmalı")
    void shouldRequireRejectionBody() throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(REJECT_URL, claim.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .param("version", "0")
                        .contentType(MediaType.APPLICATION_JSON)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_JSON"));

        assertPending(claim.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "text/plain",
            "application/xml",
            "application/octet-stream"
    })
    @DisplayName("Desteklenmeyen içerik türleri reddedilmeli")
    void shouldRejectUnsupportedMediaType(String type)
            throws Exception {

        Claim claim = saveClaim();

        mockMvc.perform(
                patch(REJECT_URL, claim.getId())
                        .with(csrf())
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .param("version", "0")
                        .contentType(type)
                        .content(body(REJECTION_REASON))
        ).andExpect(status().isUnsupportedMediaType());

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("Ret gerekçesinin dış boşlukları temizlenmeli")
    void shouldTrimRejectionReason() throws Exception {

        Claim claim = saveClaim();

        rejectRequest(
                staff,
                claim.getId(),
                0L,
                body("  " + REJECTION_REASON + "  ")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rejectionReason")
                        .value(REJECTION_REASON));
    }

    @Test
    @DisplayName("Eski sürümle onay 409 dönmeli")
    void shouldRejectStaleApproval() throws Exception {

        Claim claim = saveClaim();

        rejectRequest(
                staff,
                claim.getId(),
                0L,
                body(REJECTION_REASON)
        ).andExpect(status().isOk());

        approveRequest(staff, claim.getId(), 0L)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("VERSION_CONFLICT"));

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("REJECTED");
    }

    @Test
    @DisplayName("Eski sürümle ret 409 dönmeli")
    void shouldRejectStaleRejection() throws Exception {

        Claim claim = saveClaim();

        approveRequest(staff, claim.getId(), 0L)
                .andExpect(status().isOk());

        rejectRequest(
                staff,
                claim.getId(),
                0L,
                body(REJECTION_REASON)
        )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("VERSION_CONFLICT"));

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("APPROVED");

        assertThat(itemStatus())
                .isEqualTo(ItemStatus.RESERVED);
    }

    @Test
    @DisplayName("BR-74 Onaylanmış talep tekrar onaylanamamalı")
    void shouldRejectRepeatedApproval() throws Exception {

        Claim claim = saveClaim();

        approveRequest(staff, claim.getId(), 0L)
                .andExpect(status().isOk());

        approveRequest(staff, claim.getId(), 1L)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CLAIM_STATE"));
    }

    @Test
    @DisplayName("Reddedilmiş talep tekrar reddedilememeli")
    void shouldRejectRepeatedRejection() throws Exception {

        Claim claim = saveClaim();

        rejectRequest(
                staff,
                claim.getId(),
                0L,
                body(REJECTION_REASON)
        ).andExpect(status().isOk());

        rejectRequest(
                staff,
                claim.getId(),
                1L,
                body(REJECTION_REASON)
        )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CLAIM_STATE"));
    }

    @Test
    @DisplayName("İptal edilen talep onaylanamamalı")
    void shouldRejectCancelledClaim() throws Exception {

        Claim claim = saveClaim();

        claim.cancel();

        claimRepository.saveAndFlush(claim);

        approveRequest(
                staff,
                claim.getId(),
                claim.getVersion()
        )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CLAIM_STATE"));

        assertThat(databaseStatus(claim.getId()))
                .isEqualTo("CANCELLED");
    }

    @Test
    @DisplayName("FR-67 Teslim alma kaydı olmadan onay engellenmeli")
    void shouldRequirePhysicalReceipt() throws Exception {

        Claim claim = saveClaim();

        jdbc.update(
                "DELETE FROM item_receipts WHERE item_id = ?",
                found.getId()
        );

        approveRequest(staff, claim.getId(), 0L)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CLAIM_STATE"));

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("Pasif öğrencinin talebi onaylanamamalı")
    void shouldRejectInactiveClaimant() throws Exception {

        Claim claim = saveClaim();

        claimant.deactivate();

        userRepository.saveAndFlush(claimant);

        approveRequest(staff, claim.getId(), 0L)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CLAIM_STATE"));

        assertPending(claim.getId());
    }

    @Test
    @DisplayName("FR-59 Aynı eşya için ikinci onay engellenmeli")
    void shouldPreventSecondApproval() throws Exception {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        approveRequest(staff, first.getId(), 0L)
                .andExpect(status().isOk());

        approveRequest(staff, second.getId(), 1L)
                .andExpect(status().isConflict());

        assertThat(
                claimRepository.countByItemIdAndStatus(
                        found.getId(),
                        ClaimStatus.APPROVED
                )
        ).isEqualTo(1L);

        assertThat(databaseStatus(second.getId()))
                .isEqualTo("REJECTED");
    }

    @Test
    @DisplayName("FR-58 Öğrenci otomatik ret gerekçesini görebilmeli")
    void shouldExposeAutomaticRejectionReason()
            throws Exception {

        Claim first = saveClaim();

        Claim second = saveClaim(secondClaimant.getId());

        approveRequest(staff, first.getId(), 0L)
                .andExpect(status().isOk());

        mockMvc.perform(
                get("/api/claims/{id}", second.getId())
                        .header(
                                "Authorization",
                                authorization(secondClaimant)
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason")
                        .value(
                                ClaimReviewService
                                        .OTHER_CLAIM_APPROVED_REASON
                        ));
    }

    @Test
    @DisplayName("Onay sonrası başka öğrencinin talebi gizli kalmalı")
    void shouldPreservePrivacyAfterApproval()
            throws Exception {

        Claim claim = saveClaim();

        approveRequest(staff, claim.getId(), 0L)
                .andExpect(status().isOk());

        mockMvc.perform(
                get("/api/claims/{id}", claim.getId())
                        .header(
                                "Authorization",
                                authorization(secondClaimant)
                        )
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.ownershipDescription")
                        .doesNotExist());
    }

    @Test
    @DisplayName("Onay işlemi başka bir görevli tarafından yapılabilmeli")
    void shouldRecordActualReviewer() throws Exception {

        Claim claim = saveClaim();

        approveRequest(otherStaff, claim.getId(), 0L)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewedBy")
                        .value(otherStaff.getId()));

        Long actorId = jdbc.queryForObject(
                """
                SELECT actor_id
                FROM audit_logs
                WHERE entity_type = 'CLAIM'
                    AND entity_id = ?
                    AND action = 'CLAIM_APPROVED'
                """,
                Long.class,
                claim.getId()
        );

        assertThat(actorId).isEqualTo(otherStaff.getId());
    }
}