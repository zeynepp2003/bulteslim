package com.bulteslim.delivery;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

import com.bulteslim.claim.Claim;
import com.bulteslim.claim.ClaimRepository;
import com.bulteslim.claim.ClaimReviewService;
import com.bulteslim.item.Item;
import com.bulteslim.user.AppUser;

import jakarta.persistence.EntityManager;

abstract class DeliveryFixture extends ItemReceiptFixture {

    protected static final String DESCRIPTION =
            "Cüzdanın içerisinde bana ait öğrenci kartı vardır.";

    protected static final String NOTES =
            "Öğrencinin kimliği kontrol edilerek teslim edildi.";

    @Autowired
    protected DeliveryRepository deliveryRepository;

    @Autowired
    protected DeliveryService deliveryService;

    @Autowired
    protected ClaimRepository claimRepository;

    @Autowired
    protected ClaimReviewService reviewService;

    @Autowired
    protected EntityManager manager;

    protected AppUser recipient;

    protected Claim approvedClaim;

    protected DeliveryRequest deliveryRequest;

    @BeforeEach
    protected void prepareDeliveryData() {

        recipient = otherStudent;

        receive();

        Claim claim = claimRepository.saveAndFlush(
                new Claim(
                        found.getId(),
                        recipient.getId(),
                        DESCRIPTION
                )
        );

        reviewService.approveClaim(
                staff.getId(),
                claim.getId(),
                claim.getVersion()
        );

        approvedClaim = claimRepository
                .findById(claim.getId())
                .orElseThrow();

        deliveryRequest = new DeliveryRequest(
                true,
                NOTES
        );
    }

    protected DeliveryResponse deliver() {

        return deliveryService.deliver(
                staff.getId(),
                approvedClaim.getId(),
                approvedClaim.getVersion(),
                deliveryRequest
        );
    }

    protected Delivery saveDelivery() {

        return deliveryRepository.saveAndFlush(
                new Delivery(
                        found.getId(),
                        approvedClaim.getId(),
                        recipient.getId(),
                        staff.getId(),
                        NOTES
                )
        );
    }

    protected Item currentItem() {

        return itemRepository
                .findById(found.getId())
                .orElseThrow();
    }

    protected Claim currentClaim() {

        return claimRepository
                .findById(approvedClaim.getId())
                .orElseThrow();
    }

    protected long deliveryCount() {

        return deliveryRepository.countByItemId(
                found.getId()
        );
    }

    protected long auditCount(
            String entityType,
            Long entityId,
            String action
    ) {

        Long count = jdbc.queryForObject(
                """
                SELECT COUNT(*)
                FROM audit_logs
                WHERE entity_type = ?
                    AND entity_id = ?
                    AND action = ?
                """,
                Long.class,
                entityType,
                entityId,
                action
        );

        return count == null ? 0L : count;
    }

    protected void cleanDeliveryData() {

        jdbc.update(
                "DELETE FROM deliveries WHERE item_id = ?",
                found.getId()
        );

        jdbc.update(
                "DELETE FROM claims WHERE item_id = ?",
                found.getId()
        );

        cleanReceiptData();
    }
}