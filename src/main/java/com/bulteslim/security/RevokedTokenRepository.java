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
        @Modifying
    @Transactional
    @Query(value = """
            INSERT INTO revoked_tokens
                (token_id, user_id, revoked_at, expires_at)
            VALUES
                (:tokenId, :userId, :revokedAt, :expiresAt)
            ON CONFLICT (token_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("tokenId") String tokenId,
            @Param("userId") Long userId,
            @Param("revokedAt") Instant revokedAt,
            @Param("expiresAt") Instant expiresAt
    );
}