package com.bulteslim.item;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.Repository;

public interface ItemRepository
        extends Repository<Item, Long>,
        JpaSpecificationExecutor<Item> {

    <S extends Item> S saveAndFlush(S item);

    Optional<Item> findById(Long id);

    Optional<Item> findByItemNumber(String itemNumber);

    Page<Item> findByOwnerId(
            Long ownerId,
            Pageable pageable
    );
}