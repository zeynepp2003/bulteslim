package com.bulteslim.claim;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface ClaimRepository
        extends Repository<Claim, Long> {

    <S extends Claim> S saveAndFlush(S claim);

    Optional<Claim> findById(Long id);

    Page<Claim> findAll(Pageable pageable);

    Page<Claim> findByClaimantId(
            Long claimantId,
            Pageable pageable
    );

    Page<Claim> findByStatus(
            ClaimStatus status,
            Pageable pageable
    );

    List<Claim> findByItemIdAndStatusOrderByIdAsc(
            Long itemId,
            ClaimStatus status
    );

    boolean existsByItemIdAndClaimantIdAndStatusIn(
            Long itemId,
            Long claimantId,
            Collection<ClaimStatus> statuses
    );

    boolean existsByItemIdAndStatus(
            Long itemId,
            ClaimStatus status
    );

    long countByItemId(Long itemId);

    long countByItemIdAndStatus(
            Long itemId,
            ClaimStatus status
    );

    long count();

    @Query("""
            SELECT c.itemId
            FROM Claim c
            WHERE c.id = :id
            """)
    Optional<Long> findItemIdById(
            @Param("id") Long id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c
            FROM Claim c
            WHERE c.id = :id
            """)
    Optional<Claim> findByIdForUpdate(
            @Param("id") Long id
    );
        @Query(
            value = """
                    SELECT c
                    FROM Claim c, Item i
                    WHERE c.itemId = i.id
                        AND c.status =
                            com.bulteslim.claim.ClaimStatus.APPROVED
                        AND i.status =
                            com.bulteslim.item.ItemStatus.RESERVED
                        AND i.itemType =
                            com.bulteslim.item.ItemType.FOUND
                        AND EXISTS (
                            SELECT r.id
                            FROM ItemReceipt r
                            WHERE r.itemId = c.itemId
                        )
                        AND NOT EXISTS (
                            SELECT d.id
                            FROM Delivery d
                            WHERE d.itemId = c.itemId
                        )
                    """,
            countQuery = """
                    SELECT COUNT(c)
                    FROM Claim c, Item i
                    WHERE c.itemId = i.id
                        AND c.status =
                            com.bulteslim.claim.ClaimStatus.APPROVED
                        AND i.status =
                            com.bulteslim.item.ItemStatus.RESERVED
                        AND i.itemType =
                            com.bulteslim.item.ItemType.FOUND
                        AND EXISTS (
                            SELECT r.id
                            FROM ItemReceipt r
                            WHERE r.itemId = c.itemId
                        )
                        AND NOT EXISTS (
                            SELECT d.id
                            FROM Delivery d
                            WHERE d.itemId = c.itemId
                        )
                    """
    )
    Page<Claim> findPendingDeliveries(
            Pageable pageable
    );
}