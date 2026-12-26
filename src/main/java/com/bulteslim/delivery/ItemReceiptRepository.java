package com.bulteslim.delivery;

import java.util.Optional;

import org.springframework.data.repository.Repository;

public interface ItemReceiptRepository
        extends Repository<ItemReceipt, Long> {

    <S extends ItemReceipt> S saveAndFlush(S receipt);

    Optional<ItemReceipt> findById(Long id);

    Optional<ItemReceipt> findByItemId(Long itemId);

    boolean existsByItemId(Long itemId);

    long countByItemId(Long itemId);

    long count();
}