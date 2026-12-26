package com.bulteslim.claim;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import static org.mockito.Mockito.clearInvocations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.bulteslim.audit.AuditLogService;

abstract class ClaimTransactionFixture extends ClaimFixture {

    @Autowired
    protected ClaimService claimService;

    @MockitoBean
    protected AuditLogService auditLogService;

    @BeforeEach
    void clearSetupInteractions() {

        clearInvocations(auditLogService);
    }

    protected ClaimRequest request() {

        return new ClaimRequest(DESCRIPTION);
    }

    protected ClaimResponse createClaim() {

        return claimService.createClaim(
                claimant.getId(),
                found.getId(),
                request()
        );
    }

    protected ClaimResponse cancelClaim(
            ClaimResponse claim
    ) {

        return claimService.cancelClaim(
                claimant.getId(),
                claim.id(),
                claim.version()
        );
    }

    protected long claimCount() {

        return claimRepository.countByItemId(
                found.getId()
        );
    }

    @AfterEach
    void cleanClaimTransactionData() {

        jdbc.update(
                """
                DELETE FROM claims
                WHERE item_id IN (?, ?)
                """,
                found.getId(),
                lost.getId()
        );

        jdbc.update(
                "DELETE FROM users WHERE id = ?",
                secondClaimant.getId()
        );

        cleanReceiptData();
    }
}