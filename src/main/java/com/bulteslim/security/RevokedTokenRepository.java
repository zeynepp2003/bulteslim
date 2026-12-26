package com.bulteslim.security;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface RevokedTokenRepository
        extends JpaRepository<RevokedToken, Long> {

    boolean existsByTokenId(String tokenId);

    Optional<RevokedToken> findByTokenId(String tokenId);

    long countByUserId(Long userId);

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Transactional
    @Query("""
            DELETE FROM RevokedToken r
            WHERE r.expiresAt <= :currentTime
            """)
    int deleteExpiredTokens(
            @Param("currentTime") Instant currentTime
    );
}