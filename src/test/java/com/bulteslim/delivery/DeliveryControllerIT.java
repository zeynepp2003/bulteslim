package com.bulteslim.delivery;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.auth.TokenService;
import com.bulteslim.claim.ClaimStatus;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.user.AppUser;

@AutoConfigureMockMvc
@Transactional
@DisplayName("Fiziksel teslim REST API entegrasyon testleri")
class DeliveryControllerIT extends DeliveryFixture {

    private static final String DELIVER =
            "/api/claims/{id}/deliver";

    private static final String HISTORY =
            "/api/deliveries";

    private static final String PENDING =
            "/api/deliveries/pending";

    private static final String MY =
            "/api/deliveries/my";

    private static final String BODY =
            """
            {
                "identityVerified": true,
                "notes": "Kimlik kontrol edildi."
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    private String authorization(AppUser user) {

        return "Bearer " + tokenService
                .generateToken(user)
                .accessToken();
    }

    private String version() {

        return String.valueOf(
                approvedClaim.getVersion()
        );
    }

    private ResultActions postDelivery(
            AppUser actor,
            Object claimId,
            String expectedVersion,
            String body
    ) throws Exception {

        return mockMvc.perform(
                post(DELIVER, claimId)
                        .header(
                                "Authorization",
                                authorization(actor)
                        )
                        .param("version", expectedVersion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(csrf())
        );
    }

    private ResultActions validPost()
            throws Exception {

        return postDelivery(
                staff,
                approvedClaim.getId(),
                version(),
                BODY
        );
    }

    private ResultActions getPage(
            AppUser actor,
            String url,
            int page,
            int size
    ) throws Exception {

        return mockMvc.perform(
                get(url)
                        .header(
                                "Authorization",
                                authorization(actor)
                        )
                        .param("page", String.valueOf(page))
                        .param("size", String.valueOf(size))
        );
    }

    private void assertNoDelivery() {

        manager.clear();

        assertThat(deliveryCount()).isZero();

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.RESERVED);

        assertThat(currentClaim().getStatus())
                .isEqualTo(ClaimStatus.APPROVED);

        assertThat(auditCount(
                "CLAIM",
                approvedClaim.getId(),
                "CLAIM_COMPLETED"
        )).isZero();
    }

    @Test
    @DisplayName("Görevli fiziksel teslim gerçekleştirebilmeli")
    void shouldDeliverSuccessfully() throws Exception {

        validPost()
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.itemId")
                        .value(found.getId()))
                .andExpect(jsonPath("$.claimId")
                        .value(approvedClaim.getId()))
                .andExpect(jsonPath("$.recipientId")
                        .value(recipient.getId()))
                .andExpect(jsonPath("$.deliveredBy")
                        .value(staff.getId()))
                .andExpect(jsonPath("$.notes")
                        .value("Kimlik kontrol edildi."))
                .andExpect(jsonPath("$.deliveredAt")
                        .isNotEmpty())
                .andExpect(jsonPath("$.createdAt")
                        .isNotEmpty());
    }

    @Test
    @DisplayName("API üzerinden teslim veritabanına kaydedilmeli")
    void shouldPersistDelivery() throws Exception {

        validPost().andExpect(status().isCreated());

        manager.flush();
        manager.clear();

        assertThat(deliveryCount()).isEqualTo(1L);

        Delivery saved = deliveryRepository
                .findByItemId(found.getId())
                .orElseThrow();

        assertThat(saved.getClaimId())
                .isEqualTo(approvedClaim.getId());

        assertThat(saved.getRecipientId())
                .isEqualTo(recipient.getId());

        assertThat(saved.getDeliveredBy())
                .isEqualTo(staff.getId());
    }

    @Test
    @DisplayName("API işlemi ilan ve talep durumlarını güncellemeli")
    void shouldChangeStatuses() throws Exception {

        validPost().andExpect(status().isCreated());

        manager.flush();
        manager.clear();

        assertThat(currentItem().getStatus())
                .isEqualTo(ItemStatus.DELIVERED);

        assertThat(currentClaim().getStatus())
                .isEqualTo(ClaimStatus.COMPLETED);
    }

    @Test
    @DisplayName("API işlemi sürüm alanlarını artırmalı")
    void shouldIncreaseVersions() throws Exception {

        long itemVersion = currentItem().getVersion();

        long claimVersion = currentClaim().getVersion();

        validPost().andExpect(status().isCreated());

        manager.flush();
        manager.clear();

        assertThat(currentItem().getVersion())
                .isEqualTo(itemVersion + 1);

        assertThat(currentClaim().getVersion())
                .isEqualTo(claimVersion + 1);
    }

    @Test
    @DisplayName("API işlemi denetim kayıtlarını oluşturmalı")
    void shouldCreateAuditRecords() throws Exception {

        long before = auditCount(
                "ITEM",
                found.getId(),
                "ITEM_STATUS_CHANGED"
        );

        validPost().andExpect(status().isCreated());

        manager.flush();

        Delivery saved = deliveryRepository
                .findByItemId(found.getId())
                .orElseThrow();

        assertThat(auditCount(
                "DELIVERY",
                saved.getId(),
                "DELIVERY_COMPLETED"
        )).isEqualTo(1L);

        assertThat(auditCount(
                "CLAIM",
                approvedClaim.getId(),
                "CLAIM_COMPLETED"
        )).isEqualTo(1L);

        assertThat(auditCount(
                "ITEM",
                found.getId(),
                "ITEM_STATUS_CHANGED"
        )).isEqualTo(before + 1);
    }

    @Test
    @DisplayName("Başka aktif görevli teslim yapabilmeli")
    void shouldAllowOtherStaff() throws Exception {

        postDelivery(
                otherStaff,
                approvedClaim.getId(),
                version(),
                BODY
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deliveredBy")
                        .value(otherStaff.getId()));
    }

    @Test
    @DisplayName("Teslim cevabı hassas bilgileri içermemeli")
    void shouldProtectDeliveryResponse() throws Exception {

        validPost()
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.passwordHash")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.email")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.ownershipDescription")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.identityVerified")
                        .doesNotHaveJsonPath());
    }

    @Test
    @DisplayName("Kimlik doğrulaması olmayan istek reddedilmeli")
    void shouldRejectAnonymousDelivery() throws Exception {

        mockMvc.perform(
                post(DELIVER, approvedClaim.getId())
                        .param("version", version())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY)
                        .with(csrf())
        ).andExpect(status().isUnauthorized());

        assertNoDelivery();
    }

    @Test
    @DisplayName("Geçersiz JWT ile teslim yapılamamalı")
    void shouldRejectInvalidToken() throws Exception {

        mockMvc.perform(
                post(DELIVER, approvedClaim.getId())
                        .header(
                                "Authorization",
                                "Bearer invalid.jwt.token"
                        )
                        .param("version", version())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY)
                        .with(csrf())
        ).andExpect(status().isUnauthorized());

        assertNoDelivery();
    }

    @Test
    @DisplayName("Öğrenci teslim gerçekleştirememeli")
    void shouldRejectStudent() throws Exception {

        postDelivery(
                student,
                approvedClaim.getId(),
                version(),
                BODY
        ).andExpect(status().isForbidden());

        assertNoDelivery();
    }

    @Test
    @DisplayName("Talep sahibi kendi teslimini onaylayamamalı")
    void shouldRejectRecipient() throws Exception {

        postDelivery(
                recipient,
                approvedClaim.getId(),
                version(),
                BODY
        ).andExpect(status().isForbidden());

        assertNoDelivery();
    }

    @Test
    @DisplayName("Yönetici fiziksel teslim gerçekleştirememeli")
    void shouldRejectAdmin() throws Exception {

        postDelivery(
                admin,
                approvedClaim.getId(),
                version(),
                BODY
        ).andExpect(status().isForbidden());

        assertNoDelivery();
    }

    @Test
    @DisplayName("İstek gövdesi zorunlu olmalı")
    void shouldRejectMissingBody() throws Exception {

        mockMvc.perform(
                post(DELIVER, approvedClaim.getId())
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .param("version", version())
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(csrf())
        ).andExpect(status().isBadRequest());

        assertNoDelivery();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{}",
        "{\"identityVerified\":false}",
        "{\"identityVerified\":null}",
        "{\"notes\":\"Kimlik kontrol edildi.\"}",
        "{\"identityVerified\":false,\"notes\":\"Teslim\"}"
    })
    @DisplayName("Kimlik kontrolü yapılmadan teslim engellenmeli")
    void shouldRejectUnverifiedIdentity(String body)
            throws Exception {

        postDelivery(
                staff,
                approvedClaim.getId(),
                version(),
                body
        ).andExpect(status().isBadRequest());

        assertNoDelivery();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{",
        "}",
        "invalid",
        "[]",
        "null",
        "{\"identityVerified\":}",
        "{\"identityVerified\":true"
    })
    @DisplayName("Geçersiz JSON reddedilmeli")
    void shouldRejectInvalidJson(String body)
            throws Exception {

        postDelivery(
                staff,
                approvedClaim.getId(),
                version(),
                body
        ).andExpect(status().isBadRequest());

        assertNoDelivery();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "text/plain",
        "application/xml",
        "application/octet-stream",
        "application/x-www-form-urlencoded"
    })
    @DisplayName("Desteklenmeyen içerik türleri reddedilmeli")
    void shouldRejectUnsupportedMediaType(String type)
            throws Exception {

        mockMvc.perform(
                post(DELIVER, approvedClaim.getId())
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .param("version", version())
                        .contentType(type)
                        .content("invalid")
                        .with(csrf())
        ).andExpect(status().isUnsupportedMediaType());

        assertNoDelivery();
    }

    @Test
    @DisplayName("Sürüm parametresi zorunlu olmalı")
    void shouldRejectMissingVersion() throws Exception {

        mockMvc.perform(
                post(DELIVER, approvedClaim.getId())
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY)
                        .with(csrf())
        ).andExpect(status().isBadRequest());

        assertNoDelivery();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "-1",
        "-2",
        "abc",
        "1.5",
        "null",
        "9223372036854775808"
    })
    @DisplayName("Geçersiz sürüm parametreleri reddedilmeli")
    void shouldRejectInvalidVersion(String value)
            throws Exception {

        postDelivery(
                staff,
                approvedClaim.getId(),
                value,
                BODY
        ).andExpect(status().isBadRequest());

        assertNoDelivery();
    }

    @Test
    @DisplayName("Eski sürüm HTTP 409 döndürmeli")
    void shouldRejectStaleVersion() throws Exception {

        long current = approvedClaim.getVersion();

        assertThat(current).isPositive();

        postDelivery(
                staff,
                approvedClaim.getId(),
                String.valueOf(current - 1),
                BODY
        )
                .andExpect(status().isConflict())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "VERSION_CONFLICT"
                        )
                ));

        assertNoDelivery();
    }

    @Test
    @DisplayName("Gelecekteki sürüm HTTP 409 döndürmeli")
    void shouldRejectFutureVersion() throws Exception {

        postDelivery(
                staff,
                approvedClaim.getId(),
                String.valueOf(
                        approvedClaim.getVersion() + 1
                ),
                BODY
        ).andExpect(status().isConflict());

        assertNoDelivery();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "0",
        "-1",
        "-100",
        "abc",
        "1.5",
        "null",
        "9223372036854775808"
    })
    @DisplayName("Geçersiz talep kimliği HTTP 400 döndürmeli")
    void shouldRejectInvalidClaimId(String id)
            throws Exception {

        postDelivery(
                staff,
                id,
                version(),
                BODY
        ).andExpect(status().isBadRequest());

        assertNoDelivery();
    }

    @Test
    @DisplayName("Olmayan talep HTTP 404 döndürmeli")
    void shouldRejectMissingClaim() throws Exception {

        postDelivery(
                staff,
                Long.MAX_VALUE,
                "0",
                BODY
        )
                .andExpect(status().isNotFound())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "CLAIM_NOT_FOUND"
                        )
                ));

        assertNoDelivery();
    }

    @Test
    @DisplayName("Aynı talep tekrar teslim edilememeli")
    void shouldRejectRepeatedDelivery() throws Exception {

        validPost().andExpect(status().isCreated());

        manager.flush();
        manager.clear();

        String currentVersion = String.valueOf(
                currentClaim().getVersion()
        );

        postDelivery(
                staff,
                approvedClaim.getId(),
                currentVersion,
                BODY
        )
                .andExpect(status().isConflict())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "INVALID_CLAIM_STATE"
                        )
                ));

        assertThat(deliveryCount()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Mevcut teslim kaydı HTTP 409 döndürmeli")
    void shouldRejectExistingDelivery() throws Exception {

        saveDelivery();

        manager.clear();

        validPost()
                .andExpect(status().isConflict())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "INVALID_ITEM_STATE"
                        )
                ));

        assertThat(deliveryCount()).isEqualTo(1L);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"identityVerified\":true}",
        "{\"identityVerified\":true,\"notes\":null}",
        "{\"identityVerified\":true,\"notes\":\"\"}",
        "{\"identityVerified\":true,\"notes\":\"   \"}"
    })
    @DisplayName("Teslim notu isteğe bağlı olmalı")
    void shouldAllowOptionalNotes(String body)
            throws Exception {

        postDelivery(
                staff,
                approvedClaim.getId(),
                version(),
                body
        ).andExpect(status().isCreated());

        manager.flush();
        manager.clear();

        Delivery saved = deliveryRepository
                .findByItemId(found.getId())
                .orElseThrow();

        assertThat(saved.getNotes()).isNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 499, 500})
    @DisplayName("Geçerli teslim notu sınırları kabul edilmeli")
    void shouldAcceptValidNotesLength(int length)
            throws Exception {

        String notes = "A".repeat(length);

        String body = """
                {
                    "identityVerified": true,
                    "notes": "%s"
                }
                """.formatted(notes);

        postDelivery(
                staff,
                approvedClaim.getId(),
                version(),
                body
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notes").value(notes));
    }

    @ParameterizedTest
    @ValueSource(ints = {501, 502, 1000})
    @DisplayName("Uzun teslim notları reddedilmeli")
    void shouldRejectLongNotes(int length)
            throws Exception {

        String body = """
                {
                    "identityVerified": true,
                    "notes": "%s"
                }
                """.formatted("A".repeat(length));

        postDelivery(
                staff,
                approvedClaim.getId(),
                version(),
                body
        ).andExpect(status().isBadRequest());

        assertNoDelivery();
    }

    @Test
    @DisplayName("Teslim notunun dış boşlukları temizlenmeli")
    void shouldStripNotes() throws Exception {

        String body = """
                {
                    "identityVerified": true,
                    "notes": "   Teslim edildi.   "
                }
                """;

        postDelivery(
                staff,
                approvedClaim.getId(),
                version(),
                body
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notes")
                        .value("Teslim edildi."));
    }

    @Test
    @DisplayName("Türkçe karakterler korunmalı")
    void shouldPreserveTurkishCharacters() throws Exception {

        String body = """
                {
                    "identityVerified": true,
                    "notes": "Öğrenciye çantası teslim edildi."
                }
                """;

        postDelivery(
                staff,
                approvedClaim.getId(),
                version(),
                body
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notes")
                        .value("Öğrenciye çantası teslim edildi."));
    }

    @ParameterizedTest
    @ValueSource(strings = {HISTORY, PENDING, MY})
    @DisplayName("Oturumsuz kullanıcı listelere erişememeli")
    void shouldRejectAnonymousLists(String url)
            throws Exception {

        mockMvc.perform(get(url))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {HISTORY, PENDING, MY})
    @DisplayName("Geçersiz JWT ile listeleme yapılamamalı")
    void shouldRejectInvalidTokenForLists(String url)
            throws Exception {

        mockMvc.perform(
                get(url)
                        .header(
                                "Authorization",
                                "Bearer invalid.jwt.token"
                        )
        ).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {HISTORY, PENDING})
    @DisplayName("Öğrenci görevli listelerine erişememeli")
    void shouldRejectStudentFromStaffLists(String url)
            throws Exception {

        getPage(student, url, 0, 20)
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {HISTORY, PENDING, MY})
    @DisplayName("Yönetici teslim listelerine erişememeli")
    void shouldRejectAdminFromLists(String url)
            throws Exception {

        getPage(admin, url, 0, 20)
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Görevli öğrenci teslim geçmişine erişememeli")
    void shouldRejectStaffFromPersonalList()
            throws Exception {

        getPage(staff, MY, 0, 20)
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {HISTORY, PENDING})
    @DisplayName("Görevli listelerinde varsayılan sayfalama uygulanmalı")
    void shouldApplyDefaultStaffPagination(String url)
            throws Exception {

        mockMvc.perform(
                get(url)
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements")
                        .isNumber())
                .andExpect(jsonPath("$.totalPages")
                        .isNumber())
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").isBoolean());
    }

    @Test
    @DisplayName("Kişisel geçmiş varsayılan sayfalama kullanmalı")
    void shouldApplyDefaultPersonalPagination()
            throws Exception {

        mockMvc.perform(
                get(MY)
                        .header(
                                "Authorization",
                                authorization(recipient)
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements")
                        .value(0));
    }

    @Test
    @DisplayName("Öğrenci kendi teslim kaydını görüntüleyebilmeli")
    void shouldReturnPersonalDelivery() throws Exception {

        DeliveryResponse response = deliver();

        manager.flush();
        manager.clear();

        getPage(recipient, MY, 0, 20)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()")
                        .value(1))
                .andExpect(jsonPath("$.content[0].id")
                        .value(response.id()))
                .andExpect(jsonPath("$.content[0].itemId")
                        .value(found.getId()))
                .andExpect(jsonPath("$.content[0].claimId")
                        .value(approvedClaim.getId()))
                .andExpect(jsonPath("$.content[0].recipientId")
                        .value(recipient.getId()))
                .andExpect(jsonPath("$.totalElements")
                        .value(1))
                .andExpect(jsonPath("$.totalPages")
                        .value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    @DisplayName("Başka öğrencinin teslim bilgileri gizlenmeli")
    void shouldProtectOtherStudentHistory()
            throws Exception {

        deliver();

        manager.flush();
        manager.clear();

        getPage(student, MY, 0, 20)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements")
                        .value(0));
    }

    @Test
    @DisplayName("Alıcı parametresiyle başka geçmişe erişilememeli")
    void shouldIgnoreForgedRecipientParameter()
            throws Exception {

        deliver();

        manager.flush();
        manager.clear();

        mockMvc.perform(
                get(MY)
                        .header(
                                "Authorization",
                                authorization(student)
                        )
                        .param(
                                "recipientId",
                                recipient.getId().toString()
                        )
                        .param(
                                "studentId",
                                recipient.getId().toString()
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements")
                        .value(0));
    }

    @Test
    @DisplayName("Kişisel geçmiş hassas kullanıcı alanlarını içermemeli")
    void shouldProtectPersonalResponse()
            throws Exception {

        deliver();

        getPage(recipient, MY, 0, 20)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].passwordHash")
                        .doesNotHaveJsonPath())
                .andExpect(jsonPath("$.content[0].password")
                        .doesNotHaveJsonPath());
    }

    @Test
    @DisplayName("Görevli teslim geçmişini görüntüleyebilmeli")
    void shouldReturnStaffHistory() throws Exception {

        long before = deliveryRepository.count();

        deliver();

        manager.flush();
        manager.clear();

        getPage(staff, HISTORY, 0, 20)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements")
                        .value(before + 1));
    }

    @Test
    @DisplayName("Teslim sonrasında bekleyen talep sayısı azalmalı")
    void shouldUpdatePendingList() throws Exception {

        long before = deliveryService
                .listPendingDeliveries(
                        staff.getId(),
                        0,
                        20
                ).totalElements();

        assertThat(before).isPositive();

        validPost().andExpect(status().isCreated());

        manager.flush();
        manager.clear();

        getPage(staff, PENDING, 0, 20)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements")
                        .value(before - 1));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 19, 20, 21, 99, 100})
    @DisplayName("Teslim geçmişi geçerli sayfa boyutlarını kabul etmeli")
    void shouldAcceptHistoryPageSize(int size)
            throws Exception {

        getPage(staff, HISTORY, 0, size)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(size))
                .andExpect(jsonPath("$.page").value(0));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 19, 20, 21, 99, 100})
    @DisplayName("Bekleyen teslimler geçerli sayfa boyutlarını kabul etmeli")
    void shouldAcceptPendingPageSize(int size)
            throws Exception {

        getPage(staff, PENDING, 0, size)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(size))
                .andExpect(jsonPath("$.page").value(0));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 19, 20, 21, 99, 100})
    @DisplayName("Kişisel geçmiş geçerli sayfa boyutlarını kabul etmeli")
    void shouldAcceptPersonalPageSize(int size)
            throws Exception {

        getPage(recipient, MY, 0, size)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(size))
                .andExpect(jsonPath("$.page").value(0));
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
    @DisplayName("Geçersiz teslim geçmişi sayfalaması reddedilmeli")
    void shouldRejectInvalidHistoryPagination(
            int page,
            int size
    ) throws Exception {

        getPage(staff, HISTORY, page, size)
                .andExpect(status().isBadRequest());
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
    @DisplayName("Geçersiz bekleyen teslim sayfalaması reddedilmeli")
    void shouldRejectInvalidPendingPagination(
            int page,
            int size
    ) throws Exception {

        getPage(staff, PENDING, page, size)
                .andExpect(status().isBadRequest());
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
    @DisplayName("Geçersiz kişisel geçmiş sayfalaması reddedilmeli")
    void shouldRejectInvalidPersonalPagination(
            int page,
            int size
    ) throws Exception {

        getPage(recipient, MY, page, size)
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "abc",
        "1.5",
        "null",
        "2147483648"
    })
    @DisplayName("Sayısal olmayan sayfa değeri reddedilmeli")
    void shouldRejectMalformedPage(String value)
            throws Exception {

        mockMvc.perform(
                get(HISTORY)
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .param("page", value)
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "abc",
        "1.5",
        "null",
        "2147483648"
    })
    @DisplayName("Sayısal olmayan boyut değeri reddedilmeli")
    void shouldRejectMalformedSize(String value)
            throws Exception {

        mockMvc.perform(
                get(HISTORY)
                        .header(
                                "Authorization",
                                authorization(staff)
                        )
                        .param("size", value)
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 10, 100})
    @DisplayName("Son sayfadan sonraki kişisel geçmiş boş dönmeli")
    void shouldReturnEmptyPageBeyondLast(int page)
            throws Exception {

        deliver();

        getPage(recipient, MY, page, 20)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(page))
                .andExpect(jsonPath("$.totalElements")
                        .value(1))
                .andExpect(jsonPath("$.totalPages")
                        .value(1));
    }
        @Test
    @DisplayName("JWT ve CSRF bulunmayan teslim isteği reddedilmeli")
    void shouldRejectMissingCsrfAndToken()
            throws Exception {

        mockMvc.perform(
                post(DELIVER, approvedClaim.getId())
                        .param("version", version())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY)
        ).andExpect(status().isForbidden());

        assertNoDelivery();
    }

    @Test
    @DisplayName("JWT olmadan geçersiz CSRF reddedilmeli")
    void shouldRejectInvalidCsrfWithoutToken()
            throws Exception {

        mockMvc.perform(
                post(DELIVER, approvedClaim.getId())
                        .param("version", version())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY)
                        .with(csrf().useInvalidToken())
        ).andExpect(status().isForbidden());

        assertNoDelivery();
    }
}