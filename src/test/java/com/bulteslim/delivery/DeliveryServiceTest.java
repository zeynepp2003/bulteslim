package com.bulteslim.delivery;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InOrder;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.claim.Claim;
import com.bulteslim.claim.ClaimRepository;
import com.bulteslim.claim.ClaimStatus;
import com.bulteslim.exception.ClaimNotFoundException;
import com.bulteslim.exception.InvalidClaimStateException;
import com.bulteslim.exception.InvalidItemStateException;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemRepository;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.item.ItemType;

@DisplayName("Fiziksel teslim servis birim testleri")
class DeliveryServiceTest {

    private static final Long STAFF = 1L;

    private static final Long ITEM = 2L;

    private static final Long CLAIM = 3L;

    private static final Long RECIPIENT = 4L;

    private static final Long DELIVERY = 5L;

    private static final Long VERSION = 2L;

    private DeliveryRepository deliveries;

    private ClaimRepository claims;

    private ItemRepository items;

    private ItemReceiptRepository receipts;

    private AuditLogService audit;

    private JdbcTemplate jdbc;

    private DeliveryService service;

    private Claim claim;

    private Item item;

    private Delivery saved;

    private DeliveryRequest request;

    @BeforeEach
    void setUp() {

        deliveries = mock(DeliveryRepository.class);
        claims = mock(ClaimRepository.class);
        items = mock(ItemRepository.class);
        receipts = mock(ItemReceiptRepository.class);
        audit = mock(AuditLogService.class);
        jdbc = mock(JdbcTemplate.class);

        service = new DeliveryService(
                deliveries,
                claims,
                items,
                receipts,
                audit,
                jdbc
        );

        claim = mock(Claim.class);
        item = mock(Item.class);
        saved = mock(Delivery.class);

        request = new DeliveryRequest(
                true,
                "Kimlik kontrol edildi."
        );
    }

    private void prepareValidDelivery() {

        when(jdbc.queryForList(
                anyString(),
                eq(Long.class),
                eq(STAFF)
        )).thenReturn(List.of(STAFF));

        when(jdbc.queryForList(
                anyString(),
                eq(Long.class),
                eq(RECIPIENT)
        )).thenReturn(List.of(RECIPIENT));

        when(claims.findItemIdById(CLAIM))
                .thenReturn(Optional.of(ITEM));

        when(items.findByIdForUpdate(ITEM))
                .thenReturn(Optional.of(item));

        when(claims.findByIdForUpdate(CLAIM))
                .thenReturn(Optional.of(claim));

        when(claim.getId()).thenReturn(CLAIM);

        when(claim.getItemId()).thenReturn(ITEM);

        when(claim.getClaimantId()).thenReturn(RECIPIENT);

        when(claim.getStatus())
                .thenReturn(ClaimStatus.APPROVED);

        when(claim.getVersion()).thenReturn(2L);

        when(item.getId()).thenReturn(ITEM);

        when(item.getItemType()).thenReturn(ItemType.FOUND);

        when(item.getStatus()).thenReturn(ItemStatus.RESERVED);

        when(receipts.existsByItemId(ITEM))
                .thenReturn(true);

        when(deliveries.existsByItemId(ITEM))
                .thenReturn(false);

        when(deliveries.existsByClaimId(CLAIM))
                .thenReturn(false);

        when(saved.getId()).thenReturn(DELIVERY);
        when(saved.getItemId()).thenReturn(ITEM);
        when(saved.getClaimId()).thenReturn(CLAIM);
        when(saved.getRecipientId()).thenReturn(RECIPIENT);
        when(saved.getDeliveredBy()).thenReturn(STAFF);
        when(saved.getNotes()).thenReturn(request.notes());

        when(deliveries.saveAndFlush(any(Delivery.class)))
                .thenReturn(saved);
    }

    private DeliveryResponse deliver() {

        return service.deliver(
                STAFF,
                CLAIM,
                VERSION,
                request
        );
    }

    private void verifyNoChanges() {

        verify(deliveries, never())
                .saveAndFlush(any(Delivery.class));

        verify(claims, never())
                .saveAndFlush(any(Claim.class));

        verify(items, never())
                .saveAndFlush(any(Item.class));

        verify(claim, never()).complete();

        verify(item, never()).deliver();

        verifyNoInteractions(audit);
    }

    @Test
    @DisplayName("Geçerli fiziksel teslim başarılı olmalı")
    void shouldDeliverSuccessfully() {

        prepareValidDelivery();

        DeliveryResponse response = deliver();

        assertThat(response.id()).isEqualTo(DELIVERY);

        assertThat(response.itemId()).isEqualTo(ITEM);

        assertThat(response.claimId()).isEqualTo(CLAIM);

        assertThat(response.recipientId())
                .isEqualTo(RECIPIENT);

        assertThat(response.deliveredBy())
                .isEqualTo(STAFF);

        assertThat(response.notes())
                .isEqualTo(request.notes());

        verify(claim).complete();

        verify(item).deliver();

        verify(claims).saveAndFlush(claim);

        verify(items).saveAndFlush(item);
    }

    @Test
    @DisplayName("Teslim kaydı doğru bilgilerle oluşturulmalı")
    void shouldPersistCorrectDelivery() {

        prepareValidDelivery();

        deliver();

        ArgumentCaptor<Delivery> captor =
                ArgumentCaptor.forClass(Delivery.class);

        verify(deliveries).saveAndFlush(captor.capture());

        Delivery actual = captor.getValue();

        assertThat(actual.getItemId()).isEqualTo(ITEM);

        assertThat(actual.getClaimId()).isEqualTo(CLAIM);

        assertThat(actual.getRecipientId())
                .isEqualTo(RECIPIENT);

        assertThat(actual.getDeliveredBy())
                .isEqualTo(STAFF);

        assertThat(actual.getNotes())
                .isEqualTo(request.notes());
    }

    @Test
    @DisplayName("Üç denetim kaydı doğru kimliklerle oluşturulmalı")
    void shouldCreateAuditRecords() {

        prepareValidDelivery();

        deliver();

        verify(audit).logClaimCompletion(
                STAFF,
                CLAIM
        );

        verify(audit).logItemDelivery(
                STAFF,
                ITEM
        );

        verify(audit).logDeliveryCompletion(
                STAFF,
                DELIVERY,
                ITEM,
                CLAIM,
                RECIPIENT
        );
    }

    @Test
    @DisplayName("Önce ilan ardından talep kilitlenmeli")
    void shouldLockItemBeforeClaim() {

        prepareValidDelivery();

        deliver();

        InOrder order = inOrder(items, claims);

        order.verify(claims).findItemIdById(CLAIM);

        order.verify(items).findByIdForUpdate(ITEM);

        order.verify(claims).findByIdForUpdate(CLAIM);
    }

    @Test
    @DisplayName("Teslim kaydı durum değişikliklerinden önce saklanmalı")
    void shouldPersistBeforeChangingStatuses() {

        prepareValidDelivery();

        deliver();

        InOrder order = inOrder(
                deliveries,
                claim,
                claims,
                item,
                items,
                audit
        );

        order.verify(deliveries)
                .saveAndFlush(any(Delivery.class));

        order.verify(claim).complete();

        order.verify(claims).saveAndFlush(claim);

        order.verify(item).deliver();

        order.verify(items).saveAndFlush(item);

        order.verify(audit).logClaimCompletion(
                STAFF,
                CLAIM
        );

        order.verify(audit).logItemDelivery(
                STAFF,
                ITEM
        );

        order.verify(audit).logDeliveryCompletion(
                STAFF,
                DELIVERY,
                ITEM,
                CLAIM,
                RECIPIENT
        );
    }

    @Test
    @DisplayName("Yetkisiz kullanıcı teslim gerçekleştirememeli")
    void shouldRejectUnauthorizedUser() {

        when(jdbc.queryForList(
                anyString(),
                eq(Long.class),
                eq(STAFF)
        )).thenReturn(List.of());

        assertThatThrownBy(this::deliver)
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(
                claims,
                items,
                deliveries,
                receipts,
                audit
        );
    }

    @Test
    @DisplayName("Bulunamayan talep reddedilmeli")
    void shouldRejectMissingClaim() {

        prepareValidDelivery();

        when(claims.findItemIdById(CLAIM))
                .thenReturn(Optional.empty());

        assertThatThrownBy(this::deliver)
                .isInstanceOf(ClaimNotFoundException.class);

        verify(items, never()).findByIdForUpdate(ITEM);

        verifyNoChanges();
    }

    @Test
    @DisplayName("Bulunamayan ilan reddedilmeli")
    void shouldRejectMissingItem() {

        prepareValidDelivery();

        when(items.findByIdForUpdate(ITEM))
                .thenReturn(Optional.empty());

        assertThatThrownBy(this::deliver)
                .isInstanceOf(ItemNotFoundException.class);

        verify(claims, never()).findByIdForUpdate(CLAIM);

        verifyNoChanges();
    }

    @Test
    @DisplayName("Kilitleme sırasında kaybolan talep reddedilmeli")
    void shouldRejectMissingLockedClaim() {

        prepareValidDelivery();

        when(claims.findByIdForUpdate(CLAIM))
                .thenReturn(Optional.empty());

        assertThatThrownBy(this::deliver)
                .isInstanceOf(ClaimNotFoundException.class);

        verifyNoChanges();
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, 1L, 3L, 100L, Long.MAX_VALUE})
    @DisplayName("Uyuşmayan talep sürümü reddedilmeli")
    void shouldRejectVersionMismatch(Long version) {

        prepareValidDelivery();

        assertThatThrownBy(
                () -> service.deliver(
                        STAFF,
                        CLAIM,
                        version,
                        request
                )
        ).isInstanceOf(
                OptimisticLockingFailureException.class
        );

        verifyNoChanges();
    }

    @ParameterizedTest
    @EnumSource(
            value = ClaimStatus.class,
            mode = EnumSource.Mode.EXCLUDE,
            names = "APPROVED"
    )
    @DisplayName("Onaylanmamış talepler teslim edilememeli")
    void shouldRejectInvalidClaimStatus(
            ClaimStatus status
    ) {

        prepareValidDelivery();

        when(claim.getStatus()).thenReturn(status);

        assertThatThrownBy(this::deliver)
                .isInstanceOf(InvalidClaimStateException.class);

        verifyNoChanges();
    }

    @Test
    @DisplayName("Başka ilana ait talep reddedilmeli")
    void shouldRejectMismatchedClaim() {

        prepareValidDelivery();

        when(claim.getItemId()).thenReturn(999L);

        assertThatThrownBy(this::deliver)
                .isInstanceOf(InvalidClaimStateException.class);

        verifyNoChanges();
    }

    @Test
    @DisplayName("Kayıp eşya ilanı teslim edilememeli")
    void shouldRejectLostItem() {

        prepareValidDelivery();

        when(item.getItemType()).thenReturn(ItemType.LOST);

        assertThatThrownBy(this::deliver)
                .isInstanceOf(InvalidItemStateException.class);

        verifyNoChanges();
    }

    @ParameterizedTest
    @EnumSource(
            value = ItemStatus.class,
            mode = EnumSource.Mode.EXCLUDE,
            names = "RESERVED"
    )
    @DisplayName("Rezerve edilmemiş ilan teslim edilememeli")
    void shouldRejectInvalidItemStatus(ItemStatus status) {

        prepareValidDelivery();

        when(item.getStatus()).thenReturn(status);

        assertThatThrownBy(this::deliver)
                .isInstanceOf(InvalidItemStateException.class);

        verifyNoChanges();
    }

    @Test
    @DisplayName("Teslim alma kaydı olmayan eşya reddedilmeli")
    void shouldRejectMissingReceipt() {

        prepareValidDelivery();

        when(receipts.existsByItemId(ITEM))
                .thenReturn(false);

        assertThatThrownBy(this::deliver)
                .isInstanceOf(InvalidItemStateException.class)
                .hasMessageContaining("teslim alma kaydı");

        verifyNoChanges();
    }

    @Test
    @DisplayName("Aynı ilan ikinci kez teslim edilememeli")
    void shouldRejectDuplicateItemDelivery() {

        prepareValidDelivery();

        when(deliveries.existsByItemId(ITEM))
                .thenReturn(true);

        assertThatThrownBy(this::deliver)
                .isInstanceOf(InvalidItemStateException.class)
                .hasMessageContaining("daha önce");

        verifyNoChanges();
    }

    @Test
    @DisplayName("Aynı talep ikinci kez teslim edilememeli")
    void shouldRejectDuplicateClaimDelivery() {

        prepareValidDelivery();

        when(deliveries.existsByClaimId(CLAIM))
                .thenReturn(true);

        assertThatThrownBy(this::deliver)
                .isInstanceOf(InvalidItemStateException.class)
                .hasMessageContaining("daha önce");

        verifyNoChanges();
    }

    @Test
    @DisplayName("Aktif öğrenci olmayan alıcı reddedilmeli")
    void shouldRejectInvalidRecipient() {

        prepareValidDelivery();

        when(jdbc.queryForList(
                anyString(),
                eq(Long.class),
                eq(RECIPIENT)
        )).thenReturn(List.of());

        assertThatThrownBy(this::deliver)
                .isInstanceOf(InvalidClaimStateException.class)
                .hasMessageContaining("aktif bir öğrenci");

        verifyNoChanges();
    }

    @Test
    @DisplayName("Teslim kaydı hatasında işlemler durmalı")
    void shouldStopWhenDeliverySaveFails() {

        prepareValidDelivery();

        when(deliveries.saveAndFlush(any(Delivery.class)))
                .thenThrow(
                        new IllegalStateException(
                                "Teslim kaydı hatası"
                        )
                );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Teslim kaydı hatası");

        verify(claim, never()).complete();

        verify(item, never()).deliver();

        verifyNoInteractions(audit);
    }

    @Test
    @DisplayName("Talep güncelleme hatasında ilan değişmemeli")
    void shouldStopWhenClaimSaveFails() {

        prepareValidDelivery();

        when(claims.saveAndFlush(claim))
                .thenThrow(
                        new IllegalStateException(
                                "Talep güncelleme hatası"
                        )
                );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Talep güncelleme hatası");

        verify(item, never()).deliver();

        verifyNoInteractions(audit);
    }

    @Test
    @DisplayName("İlan güncelleme hatasında denetim başlamamalı")
    void shouldStopWhenItemSaveFails() {

        prepareValidDelivery();

        when(items.saveAndFlush(item))
                .thenThrow(
                        new IllegalStateException(
                                "İlan güncelleme hatası"
                        )
                );

        assertThatThrownBy(this::deliver)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("İlan güncelleme hatası");

        verifyNoInteractions(audit);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
        "",
        " ",
        "    ",
        "\t",
        "\n",
        "\r\n",
        " \t\n "
    })
    @DisplayName("Boş teslim notları null olmalı")
    void shouldNormalizeBlankNotes(String notes) {

        DeliveryRequest actual =
                new DeliveryRequest(true, notes);

        assertThat(actual.notes()).isNull();

        assertThat(actual.identityVerified()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "  Teslim edildi  ",
        "\tTeslim edildi\t",
        "\nTeslim edildi\n",
        " Teslim edildi",
        "Teslim edildi "
    })
    @DisplayName("Teslim notunun dış boşlukları temizlenmeli")
    void shouldStripNotes(String notes) {

        DeliveryRequest actual =
                new DeliveryRequest(true, notes);

        assertThat(actual.notes())
                .isEqualTo("Teslim edildi");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "STUDENT"})
    @DisplayName("Görevli olmayanlar teslim listesini görememeli")
    void shouldRejectUnauthorizedDeliveryList(String role) {

        when(jdbc.queryForList(
                anyString(),
                eq(String.class),
                eq(STAFF)
        )).thenReturn(List.of(role));

        assertThatThrownBy(
                () -> service.listDeliveries(STAFF, 0, 20)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(deliveries);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "STUDENT"})
    @DisplayName("Yetkisiz kullanıcı bekleyen teslimleri görememeli")
    void shouldRejectUnauthorizedPendingList(String role) {

        when(jdbc.queryForList(
                anyString(),
                eq(String.class),
                eq(STAFF)
        )).thenReturn(List.of(role));

        assertThatThrownBy(
                () -> service.listPendingDeliveries(
                        STAFF,
                        0,
                        20
                )
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(claims);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "STAFF"})
    @DisplayName("Öğrenci olmayanlar kişisel teslim listesini açamamalı")
    void shouldRejectUnauthorizedPersonalList(String role) {

        when(jdbc.queryForList(
                anyString(),
                eq(String.class),
                eq(RECIPIENT)
        )).thenReturn(List.of(role));

        assertThatThrownBy(
                () -> service.getMyDeliveries(
                        RECIPIENT,
                        0,
                        20
                )
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(deliveries);
    }

    @Test
    @DisplayName("Aktif kullanıcı bulunamazsa listeleme reddedilmeli")
    void shouldRejectMissingReadUser() {

        when(jdbc.queryForList(
                anyString(),
                eq(String.class),
                eq(STAFF)
        )).thenReturn(List.of());

        assertThatThrownBy(
                () -> service.listDeliveries(STAFF, 0, 20)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(deliveries);
    }

    @Test
    @DisplayName("Teslim geçmişi tarih ve kimliğe göre sıralanmalı")
    void shouldSortDeliveryHistory() {

        when(jdbc.queryForList(
                anyString(),
                eq(String.class),
                eq(STAFF)
        )).thenReturn(List.of("STAFF"));

        PageRequest expected = PageRequest.of(
                1,
                20,
                Sort.by(
                        Sort.Order.desc("deliveredAt"),
                        Sort.Order.desc("id")
                )
        );

        when(deliveries.findAll(any(Pageable.class)))
                .thenReturn(Page.empty(expected));

        service.listDeliveries(STAFF, 1, 20);

        verify(deliveries).findAll(expected);
    }

    @Test
    @DisplayName("Bekleyen teslimler onay tarihine göre sıralanmalı")
    void shouldSortPendingDeliveries() {

        when(jdbc.queryForList(
                anyString(),
                eq(String.class),
                eq(STAFF)
        )).thenReturn(List.of("STAFF"));

        PageRequest expected = PageRequest.of(
                0,
                20,
                Sort.by(
                        Sort.Order.desc("reviewedAt"),
                        Sort.Order.desc("id")
                )
        );

        when(claims.findPendingDeliveries(
                any(Pageable.class)
        )).thenReturn(Page.empty(expected));

        service.listPendingDeliveries(STAFF, 0, 20);

        verify(claims).findPendingDeliveries(expected);
    }

    @Test
    @DisplayName("Kişisel sorgu yalnızca alıcı kimliğiyle yapılmalı")
    void shouldFilterPersonalHistoryByRecipient() {

        when(jdbc.queryForList(
                anyString(),
                eq(String.class),
                eq(RECIPIENT)
        )).thenReturn(List.of("STUDENT"));

        PageRequest expected = PageRequest.of(
                0,
                20,
                Sort.by(
                        Sort.Order.desc("deliveredAt"),
                        Sort.Order.desc("id")
                )
        );

        when(deliveries.findByRecipientId(
                eq(RECIPIENT),
                any(Pageable.class)
        )).thenReturn(Page.empty(expected));

        DeliveryPageResponse response =
                service.getMyDeliveries(
                        RECIPIENT,
                        0,
                        20
                );

        verify(deliveries).findByRecipientId(
                RECIPIENT,
                expected
        );

        verify(deliveries, never())
                .findAll(any(Pageable.class));

        assertThat(response.content()).isEmpty();

        assertThat(response.totalElements()).isZero();
    }

    @Test
    @DisplayName("Sayfa içerikleri dışarıdan değiştirilememeli")
    void shouldProtectPageContent() {

        DeliveryPageResponse response =
                new DeliveryPageResponse(
                        List.of(),
                        0,
                        20,
                        0L,
                        0,
                        true,
                        true
                );

        assertThatThrownBy(
                () -> response.content().clear()
        ).isInstanceOf(UnsupportedOperationException.class);
    }
}