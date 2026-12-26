package com.bulteslim.delivery;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

@Transactional
@DisplayName("Fiziksel teslim repository entegrasyon testleri")
class DeliveryRepositoryIT extends DeliveryFixture {

    private PageRequest page(int number, int size) {

        return PageRequest.of(
                number,
                size,
                Sort.by(
                        Sort.Order.desc("deliveredAt"),
                        Sort.Order.desc("id")
                )
        );
    }

    @Test
    @DisplayName("Teslim kaydı oluşturulup yeniden okunabilmeli")
    void shouldSaveAndReloadDelivery() {

        Delivery saved = saveDelivery();

        assertThat(saved.getId()).isPositive();

        assertThat(saved.getDeliveredAt()).isNotNull();

        assertThat(saved.getCreatedAt()).isNotNull();

        manager.clear();

        Delivery actual = deliveryRepository
                .findById(saved.getId())
                .orElseThrow();

        assertThat(actual.getId())
                .isEqualTo(saved.getId());

        assertThat(actual.getItemId())
                .isEqualTo(found.getId());

        assertThat(actual.getClaimId())
                .isEqualTo(approvedClaim.getId());

        assertThat(actual.getRecipientId())
                .isEqualTo(recipient.getId());

        assertThat(actual.getDeliveredBy())
                .isEqualTo(staff.getId());

        assertThat(actual.getNotes())
                .isEqualTo(NOTES);

        assertThat(actual.getDeliveredAt())
                .isEqualTo(saved.getDeliveredAt());

        assertThat(actual.getCreatedAt())
                .isEqualTo(saved.getCreatedAt());
    }

    @Test
    @DisplayName("İlan kimliği ile teslim bulunabilmeli")
    void shouldFindByItemId() {

        Delivery saved = saveDelivery();

        manager.clear();

        Delivery actual = deliveryRepository
                .findByItemId(found.getId())
                .orElseThrow();

        assertThat(actual.getId())
                .isEqualTo(saved.getId());

        assertThat(actual.getClaimId())
                .isEqualTo(approvedClaim.getId());
    }

    @Test
    @DisplayName("Talep kimliği ile teslim bulunabilmeli")
    void shouldFindByClaimId() {

        Delivery saved = saveDelivery();

        manager.clear();

        Delivery actual = deliveryRepository
                .findByClaimId(approvedClaim.getId())
                .orElseThrow();

        assertThat(actual.getId())
                .isEqualTo(saved.getId());

        assertThat(actual.getItemId())
                .isEqualTo(found.getId());
    }

    @Test
    @DisplayName("Teslim öncesinde kayıt bulunmamalı")
    void shouldNotFindBeforeDelivery() {

        assertThat(deliveryRepository.findByItemId(
                found.getId()
        )).isEmpty();

        assertThat(deliveryRepository.findByClaimId(
                approvedClaim.getId()
        )).isEmpty();

        assertThat(deliveryRepository.existsByItemId(
                found.getId()
        )).isFalse();

        assertThat(deliveryRepository.existsByClaimId(
                approvedClaim.getId()
        )).isFalse();
    }

    @Test
    @DisplayName("Teslim sonrasında kayıt mevcut olmalı")
    void shouldExistAfterDelivery() {

        saveDelivery();

        manager.clear();

        assertThat(deliveryRepository.existsByItemId(
                found.getId()
        )).isTrue();

        assertThat(deliveryRepository.existsByClaimId(
                approvedClaim.getId()
        )).isTrue();
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L, 999999999L})
    @DisplayName("Olmayan teslim kimliği boş sonuç döndürmeli")
    void shouldReturnEmptyForMissingDelivery(Long id) {

        saveDelivery();

        assertThat(deliveryRepository.findById(id))
                .isEmpty();
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L, 999999999L})
    @DisplayName("Olmayan ilan için teslim bulunmamalı")
    void shouldReturnEmptyForMissingItem(Long id) {

        saveDelivery();

        assertThat(deliveryRepository.findByItemId(id))
                .isEmpty();

        assertThat(deliveryRepository.existsByItemId(id))
                .isFalse();

        assertThat(deliveryRepository.countByItemId(id))
                .isZero();
    }

    @ParameterizedTest
    @ValueSource(longs = {-1L, 0L, 999999999L})
    @DisplayName("Olmayan talep için teslim bulunmamalı")
    void shouldReturnEmptyForMissingClaim(Long id) {

        saveDelivery();

        assertThat(deliveryRepository.findByClaimId(id))
                .isEmpty();

        assertThat(deliveryRepository.existsByClaimId(id))
                .isFalse();

        assertThat(deliveryRepository.countByClaimId(id))
                .isZero();
    }

    @Test
    @DisplayName("Teslim sayıları başlangıçta sıfır olmalı")
    void shouldHaveZeroInitialCounts() {

        assertThat(deliveryCount()).isZero();

        assertThat(deliveryRepository.countByClaimId(
                approvedClaim.getId()
        )).isZero();

        assertThat(deliveryRepository.countByRecipientId(
                recipient.getId()
        )).isZero();
    }

    @Test
    @DisplayName("Teslim sonrasında kayıt sayıları artmalı")
    void shouldIncreaseCountsAfterDelivery() {

        long before = deliveryRepository.count();

        saveDelivery();

        manager.clear();

        assertThat(deliveryRepository.count())
                .isEqualTo(before + 1);

        assertThat(deliveryCount()).isEqualTo(1L);

        assertThat(deliveryRepository.countByClaimId(
                approvedClaim.getId()
        )).isEqualTo(1L);

        assertThat(deliveryRepository.countByRecipientId(
                recipient.getId()
        )).isEqualTo(1L);
    }

    @Test
    @DisplayName("Başka ilanın teslim sayısı değişmemeli")
    void shouldNotAffectOtherItem() {

        saveDelivery();

        assertThat(deliveryRepository.countByItemId(
                lost.getId()
        )).isZero();

        assertThat(deliveryRepository.findByItemId(
                lost.getId()
        )).isEmpty();
    }

    @Test
    @DisplayName("Alıcının teslim geçmişi listelenebilmeli")
    void shouldFindRecipientHistory() {

        Delivery saved = saveDelivery();

        manager.clear();

        Page<Delivery> result =
                deliveryRepository.findByRecipientId(
                        recipient.getId(),
                        page(0, 20)
                );

        assertThat(result.getTotalElements()).isEqualTo(1L);

        assertThat(result.getTotalPages()).isEqualTo(1);

        assertThat(result.getContent()).hasSize(1);

        assertThat(result.getContent().get(0).getId())
                .isEqualTo(saved.getId());

        assertThat(result.isFirst()).isTrue();

        assertThat(result.isLast()).isTrue();

        assertThat(result.hasNext()).isFalse();
    }

    @Test
    @DisplayName("İlan sahibinin geçmişine teslim eklenmemeli")
    void shouldExcludeItemOwnerFromRecipientHistory() {

        saveDelivery();

        Page<Delivery> result =
                deliveryRepository.findByRecipientId(
                        student.getId(),
                        page(0, 20)
                );

        assertThat(result.getContent()).isEmpty();

        assertThat(result.getTotalElements()).isZero();

        assertThat(deliveryRepository.countByRecipientId(
                student.getId()
        )).isZero();
    }

    @Test
    @DisplayName("Görevli alıcı geçmişinde görünmemeli")
    void shouldExcludeStaffFromRecipientHistory() {

        saveDelivery();

        Page<Delivery> result =
                deliveryRepository.findByRecipientId(
                        staff.getId(),
                        page(0, 20)
                );

        assertThat(result.getContent()).isEmpty();

        assertThat(result.getTotalElements()).isZero();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 19, 20, 21, 99, 100})
    @DisplayName("Alıcı geçmişi sayfa boyutuna uymalı")
    void shouldRespectRecipientPageSize(int size) {

        saveDelivery();

        Page<Delivery> result =
                deliveryRepository.findByRecipientId(
                        recipient.getId(),
                        page(0, size)
                );

        assertThat(result.getSize()).isEqualTo(size);

        assertThat(result.getNumber()).isZero();

        assertThat(result.getNumberOfElements())
                .isEqualTo(1);

        assertThat(result.getTotalElements())
                .isEqualTo(1L);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 10, 100})
    @DisplayName("Son sayfadan sonraki sorgu boş dönmeli")
    void shouldReturnEmptyPageBeyondLast(int number) {

        saveDelivery();

        Page<Delivery> result =
                deliveryRepository.findByRecipientId(
                        recipient.getId(),
                        page(number, 20)
                );

        assertThat(result.getContent()).isEmpty();

        assertThat(result.getNumber()).isEqualTo(number);

        assertThat(result.getTotalElements()).isEqualTo(1L);

        assertThat(result.getTotalPages()).isEqualTo(1);
    }

    @Test
    @DisplayName("Tüm teslim kayıtları sayfalanabilmeli")
    void shouldFindAllDeliveries() {

        long before = deliveryRepository.count();

        saveDelivery();

        manager.clear();

        Page<Delivery> result =
                deliveryRepository.findAll(page(0, 20));

        assertThat(result.getTotalElements())
                .isEqualTo(before + 1);

        assertThat(result.getContent()).isNotEmpty();

        assertThat(result.getContent().size())
                .isLessThanOrEqualTo(20);

        assertThat(result.getNumber()).isZero();

        assertThat(result.getSize()).isEqualTo(20);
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
    @DisplayName("Boş teslim notları null olarak saklanmalı")
    void shouldNormalizeBlankNotes(String notes) {

        Delivery delivery = new Delivery(
                found.getId(),
                approvedClaim.getId(),
                recipient.getId(),
                staff.getId(),
                notes
        );

        assertThat(delivery.getNotes()).isNull();

        Delivery saved =
                deliveryRepository.saveAndFlush(delivery);

        manager.clear();

        Delivery actual = deliveryRepository
                .findById(saved.getId())
                .orElseThrow();

        assertThat(actual.getNotes()).isNull();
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

        Delivery delivery = new Delivery(
                found.getId(),
                approvedClaim.getId(),
                recipient.getId(),
                staff.getId(),
                notes
        );

        Delivery saved =
                deliveryRepository.saveAndFlush(delivery);

        manager.clear();

        Delivery actual = deliveryRepository
                .findById(saved.getId())
                .orElseThrow();

        assertThat(actual.getNotes())
                .isEqualTo("Teslim edildi");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 499, 500})
    @DisplayName("Geçerli not uzunlukları korunmalı")
    void shouldPreserveNotesLength(int length) {

        String notes = "A".repeat(length);

        Delivery delivery = new Delivery(
                found.getId(),
                approvedClaim.getId(),
                recipient.getId(),
                staff.getId(),
                notes
        );

        Delivery saved =
                deliveryRepository.saveAndFlush(delivery);

        manager.clear();

        Delivery actual = deliveryRepository
                .findById(saved.getId())
                .orElseThrow();

        assertThat(actual.getNotes()).isEqualTo(notes);

        assertThat(actual.getNotes()).hasSize(length);
    }

    @Test
    @DisplayName("Türkçe karakterler korunmalı")
    void shouldPreserveTurkishCharacters() {

        String notes =
                "Öğrenci kimliği doğrulandı. Çanta teslim edildi.";

        Delivery delivery = new Delivery(
                found.getId(),
                approvedClaim.getId(),
                recipient.getId(),
                staff.getId(),
                notes
        );

        Delivery saved =
                deliveryRepository.saveAndFlush(delivery);

        manager.clear();

        Delivery actual = deliveryRepository
                .findById(saved.getId())
                .orElseThrow();

        assertThat(actual.getNotes()).isEqualTo(notes);
    }
}