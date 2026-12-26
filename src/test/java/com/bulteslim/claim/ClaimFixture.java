package com.bulteslim.claim;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import com.bulteslim.delivery.ItemReceiptFixture;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;

import jakarta.persistence.EntityManager;

abstract class ClaimFixture extends ItemReceiptFixture {

    protected static final String DESCRIPTION =
            "Cüzdanın içerisinde bana ait öğrenci kartı vardır.";

    protected static final String REJECTION_REASON =
            "Sahiplik açıklaması yeterli bulunmamıştır.";

    @Autowired
    protected ClaimRepository claimRepository;

    @Autowired
    protected EntityManager manager;

    protected AppUser claimant;

    protected AppUser secondClaimant;

    @BeforeEach
    protected void prepareClaimData() {

        claimant = otherStudent;

        secondClaimant = createUser(Role.STUDENT);

        receive();
    }

    protected Claim saveClaim() {

        return saveClaim(claimant.getId());
    }

    protected Claim saveClaim(Long claimantId) {

        return claimRepository.saveAndFlush(
                new Claim(
                        found.getId(),
                        claimantId,
                        DESCRIPTION
                )
        );
    }

    protected Long insertClaim(
            Long itemId,
            Long claimantId,
            String description
    ) {

        return jdbc.queryForObject(
                """
                INSERT INTO claims(
                    item_id,
                    claimant_id,
                    ownership_description
                )
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                itemId,
                claimantId,
                description
        );
    }

    protected Long insertValidClaim() {

        return insertClaim(
                found.getId(),
                claimant.getId(),
                DESCRIPTION
        );
    }

    protected void approveClaim(Long claimId) {

        jdbc.update(
                """
                UPDATE claims
                SET status = 'APPROVED',
                    reviewed_by = ?,
                    reviewed_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                staff.getId(),
                claimId
        );
    }

    protected void rejectClaim(
            Long claimId,
            String reason
    ) {

        jdbc.update(
                """
                UPDATE claims
                SET status = 'REJECTED',
                    reviewed_by = ?,
                    reviewed_at = CURRENT_TIMESTAMP,
                    rejection_reason = ?
                WHERE id = ?
                """,
                staff.getId(),
                reason,
                claimId
        );
    }

    protected void cancelClaim(Long claimId) {

        jdbc.update(
                """
                UPDATE claims
                SET status = 'CANCELLED',
                    cancelled_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                claimId
        );
    }

    protected String databaseStatus(Long claimId) {

        return jdbc.queryForObject(
                "SELECT status FROM claims WHERE id = ?",
                String.class,
                claimId
        );
    }

    protected void assertDatabaseError(
            Runnable operation,
            String expectedSqlState
    ) {

        DataIntegrityViolationException exception =
                assertThrows(
                        DataIntegrityViolationException.class,
                        operation::run
                );

        assertThat(exception.getMostSpecificCause())
                .isInstanceOf(SQLException.class);

        SQLException sqlException =
                (SQLException) exception.getMostSpecificCause();

        assertThat(sqlException.getSQLState())
                .isEqualTo(expectedSqlState);
    }
}