package com.bulteslim.delivery;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

public interface DeliveryRepository
        extends Repository<Delivery, Long> {

    <S extends Delivery> S saveAndFlush(S delivery);

    Optional<Delivery> findById(Long id);

    Optional<Delivery> findByItemId(Long itemId);

    Optional<Delivery> findByClaimId(Long claimId);

    boolean existsByItemId(Long itemId);

    boolean existsByClaimId(Long claimId);

    Page<Delivery> findAll(Pageable pageable);

    Page<Delivery> findByRecipientId(
            Long recipientId,
            Pageable pageable
    );

    long countByItemId(Long itemId);

    long countByClaimId(Long claimId);

    long countByRecipientId(Long recipientId);

    long count();
}