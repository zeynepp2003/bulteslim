package com.bulteslim.item;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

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
        @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Item i WHERE i.id = :id")
    Optional<Item> findByIdForUpdate(
            @Param("id") Long id
    );
}