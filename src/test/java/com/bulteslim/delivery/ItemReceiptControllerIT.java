package com.bulteslim.delivery;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;

import com.bulteslim.auth.TokenService;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;

import jakarta.persistence.EntityManager;

@AutoConfigureMockMvc
@Transactional
@DisplayName("FR-65 Teslim alma REST API entegrasyon testleri")
class ItemReceiptControllerIT extends ItemReceiptFixture {

    private static final String URL =
            "/api/items/{id}/receive";

    private static final String BODY =
            """
            {
                "notes": "Eşya teslim alındı."
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private EntityManager manager;

    private String token(AppUser user) {

        return tokenService.generateToken(user)
                .accessToken();
    }

    private ResultActions receiveRequest(
            AppUser actor,
            Long itemId,
            String body
    ) throws Exception {

        return mockMvc.perform(
                post(URL, itemId)
                        .header(
                                "Authorization",
                                "Bearer " + token(actor)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(csrf())
        );
    }

    private void assertNoReceipt() {

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isZero();

        assertThat(receiptAuditCount(found.getId()))
                .isZero();
    }

    @Test
    @DisplayName("FR-65 Görevli eşyayı teslim alabilmeli")
    void shouldReceiveItemSuccessfully() throws Exception {

        receiveRequest(staff, found.getId(), BODY)
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.itemId")
                        .value(found.getId()))
                .andExpect(jsonPath("$.receivedBy")
                        .value(staff.getId()))
                .andExpect(jsonPath("$.receivedAt")
                        .isNotEmpty())
                .andExpect(jsonPath("$.createdAt")
                        .isNotEmpty())
                .andExpect(jsonPath("$.status")
                        .value("RECEIVED"))
                .andExpect(jsonPath("$.notes")
                        .value("Eşya teslim alındı."));
    }

    @Test
    @DisplayName("API işlemi veritabanına yansımalı")
    void shouldPersistReceiptFromApi() throws Exception {

        receiveRequest(staff, found.getId(), BODY)
                .andExpect(status().isCreated());

        manager.flush();
        manager.clear();

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isEqualTo(1);

        assertThat(
                itemRepository.findById(found.getId())
                        .orElseThrow()
                        .getStatus()
        ).isEqualTo(ItemStatus.RECEIVED);
    }

    @Test
    @DisplayName("API işlemi denetim kaydı oluşturmalı")
    void shouldCreateAuditFromApi() throws Exception {

        receiveRequest(staff, found.getId(), BODY)
                .andExpect(status().isCreated());

        manager.flush();

        assertThat(receiptAuditCount(found.getId()))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("İstek gövdesi olmadan teslim alınabilmeli")
    void shouldAllowMissingBody() throws Exception {

        mockMvc.perform(
                post(URL, found.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token(staff)
                        )
                        .with(csrf())
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status")
                        .value("RECEIVED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{}",
        "{\"notes\":null}",
        "{\"notes\":\"\"}",
        "{\"notes\":\"   \"}"
    })
    @DisplayName("İsteğe bağlı not alanı desteklenmeli")
    void shouldAllowOptionalNotes(String body)
            throws Exception {

        receiveRequest(staff, found.getId(), body)
                .andExpect(status().isCreated());

        ItemReceipt saved = receiptRepository
                .findByItemId(found.getId())
                .orElseThrow();

        assertThat(saved.getNotes()).isNull();
    }

    @Test
    @DisplayName("Not alanının kenar boşlukları temizlenmeli")
    void shouldTrimNotes() throws Exception {

        receiveRequest(
                staff,
                found.getId(),
                "{\"notes\":\"  Eşya alındı.  \"}"
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notes")
                        .value("Eşya alındı."));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 499, 500})
    @DisplayName("Geçerli not uzunlukları API üzerinden kabul edilmeli")
    void shouldAcceptValidNoteLengths(int length)
            throws Exception {

        String notes = "A".repeat(length);

        String body = "{\"notes\":\"" + notes + "\"}";

        receiveRequest(staff, found.getId(), body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.notes").value(notes));
    }

    @ParameterizedTest
    @ValueSource(ints = {501, 502, 1000})
    @DisplayName("Geçersiz not uzunlukları 400 dönmeli")
    void shouldRejectOversizedNotes(int length)
            throws Exception {

        String body = "{\"notes\":\""
                + "A".repeat(length)
                + "\"}";

        receiveRequest(staff, found.getId(), body)
                .andExpect(status().isBadRequest());

        assertNoReceipt();
    }

    @Test
    @DisplayName("Kimlik doğrulaması olmayan istek 401 dönmeli")
    void shouldRejectAnonymousRequest() throws Exception {

        mockMvc.perform(
                post(URL, found.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY)
                        .with(csrf())
        ).andExpect(status().isUnauthorized());

        assertNoReceipt();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "invalid-token",
        "abc.def.ghi",
        "fake.jwt.token",
        "123456"
    })
    @DisplayName("Geçersiz JWT reddedilmeli")
    void shouldRejectInvalidToken(String invalidToken)
            throws Exception {

        mockMvc.perform(
                post(URL, found.getId())
                        .header(
                                "Authorization",
                                "Bearer " + invalidToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY)
                        .with(csrf())
        ).andExpect(status().isUnauthorized());

        assertNoReceipt();
    }

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"STUDENT", "ADMIN"}
    )
    @DisplayName("BR-48 Yetkisiz roller 403 dönmeli")
    void shouldRejectUnauthorizedRoles(Role role)
            throws Exception {

        AppUser actor = role == Role.ADMIN
                ? admin
                : student;

        receiveRequest(actor, found.getId(), BODY)
                .andExpect(status().isForbidden());

        assertNoReceipt();
    }

    @Test
    @DisplayName("Başka öğrenci teslim alamamalı")
    void shouldRejectOtherStudent() throws Exception {

        receiveRequest(otherStudent, found.getId(), BODY)
                .andExpect(status().isForbidden());

        assertNoReceipt();
    }

    @Test
    @DisplayName("Pasif görevlinin eski tokenı reddedilmeli")
    void shouldRejectInactiveStaffToken() throws Exception {

        String accessToken = token(staff);

        staff.deactivate();

        userRepository.saveAndFlush(staff);

        mockMvc.perform(
                post(URL, found.getId())
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY)
                        .with(csrf())
        ).andExpect(status().isUnauthorized());

        assertNoReceipt();
    }

    @Test
    @DisplayName("BR-49 Kayıp eşya teslim alma işlemi 409 dönmeli")
    void shouldRejectLostItem() throws Exception {

        receiveRequest(staff, lost.getId(), BODY)
                .andExpect(status().isConflict());

        assertThat(
                receiptRepository.countByItemId(lost.getId())
        ).isZero();
    }

    @Test
    @DisplayName("Olmayan ilan 404 dönmeli")
    void shouldRejectMissingItem() throws Exception {

        receiveRequest(staff, Long.MAX_VALUE, BODY)
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("BR-52 Mükerrer teslim alma 409 dönmeli")
    void shouldRejectDuplicateReceipt() throws Exception {

        receiveRequest(staff, found.getId(), BODY)
                .andExpect(status().isCreated());

        receiveRequest(staff, found.getId(), BODY)
                .andExpect(status().isConflict());

        assertThat(
                receiptRepository.countByItemId(found.getId())
        ).isEqualTo(1);
    }

    @Test
    @DisplayName("İkinci görevli aynı eşyayı teslim alamamalı")
    void shouldRejectSecondStaffReceipt() throws Exception {

        receiveRequest(staff, found.getId(), BODY)
                .andExpect(status().isCreated());

        receiveRequest(otherStaff, found.getId(), BODY)
                .andExpect(status().isConflict());

        ItemReceipt saved = receiptRepository
                .findByItemId(found.getId())
                .orElseThrow();

        assertThat(saved.getReceivedBy())
                .isEqualTo(staff.getId());
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            names = {
                "RECEIVED",
                "RESERVED",
                "DELIVERED"
            }
    )
    @DisplayName("Aktif olmayan eşya teslim alınamamalı")
    void shouldRejectInvalidItemStatus(ItemStatus itemStatus)
            throws Exception {

        jdbc.update(
                "UPDATE items SET status = ? WHERE id = ?",
                itemStatus.name(),
                found.getId()
        );

        manager.clear();

        receiveRequest(staff, found.getId(), BODY)
                .andExpect(status().isConflict());

        assertNoReceipt();
    }

    @Test
    @DisplayName("Kaldırılmış eşya teslim alınamamalı")
    void shouldRejectRemovedItem() throws Exception {

        found.removeByOwner();

        itemRepository.saveAndFlush(found);

        receiveRequest(staff, found.getId(), BODY)
                .andExpect(status().isConflict());

        assertNoReceipt();
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L, Long.MIN_VALUE})
    @DisplayName("Geçersiz ilan kimliği 400 dönmeli")
    void shouldRejectInvalidItemId(Long itemId)
            throws Exception {

        receiveRequest(staff, itemId, BODY)
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "abc",
        "1.5",
        "null",
        "999999999999999999999999"
    })
    @DisplayName("Sayısal olmayan ilan kimliği reddedilmeli")
    void shouldRejectMalformedItemId(String itemId)
            throws Exception {

        mockMvc.perform(
                post(URL, itemId)
                        .header(
                                "Authorization",
                                "Bearer " + token(staff)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY)
                        .with(csrf())
        ).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{",
        "{invalid}",
        "{\"notes\":",
        "[1,2,3]"
    })
    @DisplayName("Bozuk JSON gövdesi reddedilmeli")
    void shouldRejectMalformedJson(String body)
            throws Exception {

        receiveRequest(staff, found.getId(), body)
                .andExpect(status().isBadRequest());

        assertNoReceipt();
    }

    @Test
    @DisplayName("Desteklenmeyen içerik türü 415 dönmeli")
    void shouldRejectUnsupportedContentType()
            throws Exception {

        mockMvc.perform(
                post(URL, found.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token(staff)
                        )
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("Eşya teslim alındı.")
                        .with(csrf())
        ).andExpect(status().isUnsupportedMediaType());

        assertNoReceipt();
    }

    @Test
    @DisplayName("GET yöntemiyle teslim alma yapılamamalı")
    void shouldRejectGetMethod() throws Exception {

        mockMvc.perform(
                get(URL, found.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token(staff)
                        )
        ).andExpect(status().isMethodNotAllowed());

        assertNoReceipt();
    }

    @Test
    @DisplayName("API yanıtında hassas bilgiler bulunmamalı")
    void shouldHideSensitiveInformation() throws Exception {

        receiveRequest(staff, found.getId(), BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password")
                        .doesNotExist())
                .andExpect(jsonPath("$.passwordHash")
                        .doesNotExist())
                .andExpect(jsonPath("$.accessToken")
                        .doesNotExist())
                .andExpect(jsonPath("$.email")
                        .doesNotExist());
    }
}