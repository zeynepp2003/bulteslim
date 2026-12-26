package com.bulteslim.security;

import java.time.Clock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RevokedTokenCleanupJob {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    RevokedTokenCleanupJob.class
            );

    private final RevokedTokenRepository revokedTokenRepository;

    private final Clock clock;

    public RevokedTokenCleanupJob(
            RevokedTokenRepository revokedTokenRepository,
            Clock clock
    ) {
        this.revokedTokenRepository = revokedTokenRepository;
        this.clock = clock;
    }

    @Scheduled(
            cron = "${app.jwt.cleanup-cron:0 0 * * * *}",
            zone = "UTC"
    )
    public void cleanupExpiredTokens() {

        int deletedCount = revokedTokenRepository
                .deleteExpiredTokens(clock.instant());

        LOGGER.info(
                "Süresi dolmuş {} token iptal kaydı temizlendi.",
                deletedCount
        );
    }
}