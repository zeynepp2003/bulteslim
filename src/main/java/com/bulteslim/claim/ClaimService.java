package com.bulteslim.claim;

import java.util.List;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.exception.ClaimNotFoundException;
import com.bulteslim.exception.DuplicateClaimException;
import com.bulteslim.exception.InvalidClaimStateException;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemRepository;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.item.ItemType;
import com.bulteslim.user.Role;

import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

@Service
@Validated
public class ClaimService {

    public static final int DEFAULT_PAGE_SIZE = 20;

    public static final int MAX_PAGE_SIZE = 100;

    private static final List<ClaimStatus> ACTIVE_STATUSES =
            List.of(
                    ClaimStatus.PENDING,
                    ClaimStatus.APPROVED
            );

    private final ClaimRepository claimRepository;

    private final ItemRepository itemRepository;

    private final AuditLogService auditLogService;

    private final JdbcTemplate jdbcTemplate;

    private final EntityManager entityManager;

    public ClaimService(
            ClaimRepository claimRepository,
            ItemRepository itemRepository,
            AuditLogService auditLogService,
            JdbcTemplate jdbcTemplate,
            EntityManager entityManager
    ) {

        this.claimRepository = claimRepository;
        this.itemRepository = itemRepository;
        this.auditLogService = auditLogService;
        this.jdbcTemplate = jdbcTemplate;
        this.entityManager = entityManager;
    }

    @Transactional
    public ClaimResponse createClaim(
            @NotNull @Positive Long studentId,
            @NotNull @Positive Long itemId,
            @NotNull @Valid ClaimRequest request
    ) {

        verifyRole(studentId, Role.STUDENT);

        Item item = itemRepository
                .findByIdForUpdate(itemId)
                .orElseThrow(ItemNotFoundException::new);

        verifyClaimEligibility(item, studentId);

        boolean duplicate = claimRepository
                .existsByItemIdAndClaimantIdAndStatusIn(
                        itemId,
                        studentId,
                        ACTIVE_STATUSES
                );

        if (duplicate) {
            throw new DuplicateClaimException();
        }

        Claim claim = new Claim(
                itemId,
                studentId,
                request.ownershipDescription()
        );

        Claim savedClaim =
                claimRepository.saveAndFlush(claim);

        auditLogService.logClaimCreation(
                studentId,
                savedClaim.getId(),
                itemId
        );

        return ClaimResponse.from(savedClaim);
    }

    @Transactional
    public ClaimResponse cancelClaim(
            @NotNull @Positive Long studentId,
            @NotNull @Positive Long claimId,
            @NotNull @PositiveOrZero Long expectedVersion
    ) {

        verifyRole(studentId, Role.STUDENT);

        Long itemId = claimRepository
                .findItemIdById(claimId)
                .orElseThrow(ClaimNotFoundException::new);

        itemRepository.findByIdForUpdate(itemId)
                .orElseThrow(ItemNotFoundException::new);

        Claim claim = claimRepository
                .findByIdForUpdate(claimId)
                .orElseThrow(ClaimNotFoundException::new);

        verifyOwnership(claim, studentId);

        verifyVersion(claim, expectedVersion);

        if (claim.getStatus() != ClaimStatus.PENDING) {

            throw new InvalidClaimStateException(
                    "Yalnızca bekleyen teslim talepleri "
                            + "iptal edilebilir."
            );
        }

        claim.cancel();

        Claim savedClaim =
                claimRepository.saveAndFlush(claim);

        entityManager.refresh(savedClaim);

        auditLogService.logClaimCancellation(
                studentId,
                claimId
        );

        return ClaimResponse.from(savedClaim);
    }

    @Transactional(readOnly = true)
    public ClaimPageResponse getMyClaims(
            @NotNull @Positive Long studentId,
            @Min(0) int page,
            @Min(1) @Max(MAX_PAGE_SIZE) int size
    ) {

        verifyReadRole(studentId, Role.STUDENT);

        Page<Claim> claims = claimRepository
                .findByClaimantId(
                        studentId,
                        createPageRequest(page, size)
                );

        return ClaimPageResponse.from(
                claims.map(ClaimResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public ClaimPageResponse listClaims(
            @NotNull @Positive Long staffId,
            ClaimStatus status,
            @Min(0) int page,
            @Min(1) @Max(MAX_PAGE_SIZE) int size
    ) {

        verifyReadRole(staffId, Role.STAFF);

        PageRequest pageRequest =
                createPageRequest(page, size);

        Page<Claim> claims;

        if (status == null) {

            claims = claimRepository.findAll(
                    pageRequest
            );

        } else {

            claims = claimRepository.findByStatus(
                    status,
                    pageRequest
            );
        }

        return ClaimPageResponse.from(
                claims.map(ClaimResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public ClaimResponse getClaim(
            @NotNull @Positive Long userId,
            @NotNull @Positive Long claimId
    ) {

        Role role = findActiveRole(userId);

        if (role != Role.STUDENT
                && role != Role.STAFF) {

            throw accessDenied();
        }

        Claim claim = claimRepository
                .findById(claimId)
                .orElseThrow(ClaimNotFoundException::new);

        if (role == Role.STUDENT
                && !claim.getClaimantId().equals(userId)) {

            throw new ClaimNotFoundException();
        }

        return ClaimResponse.from(claim);
    }

    private void verifyClaimEligibility(
            Item item,
            Long studentId
    ) {

        if (item.getItemType() != ItemType.FOUND) {

            throw new InvalidClaimStateException(
                    "Yalnızca bulunan eşya ilanlarına "
                            + "teslim talebi oluşturulabilir."
            );
        }

        if (item.getOwnerId().equals(studentId)) {

            throw new AccessDeniedException(
                    "Kendi ilanınıza teslim talebi "
                            + "oluşturamazsınız."
            );
        }

        if (item.getStatus() != ItemStatus.RECEIVED) {

            throw new InvalidClaimStateException(
                    "Bu ilan teslim talebine açık değildir."
            );
        }
    }

    private void verifyOwnership(
            Claim claim,
            Long studentId
    ) {

        if (!claim.getClaimantId().equals(studentId)) {

            throw new ClaimNotFoundException();
        }
    }

    private void verifyVersion(
            Claim claim,
            Long expectedVersion
    ) {

        if (claim.getVersion() != expectedVersion) {

            throw new OptimisticLockingFailureException(
                    "Teslim talebi başka bir işlem "
                            + "tarafından güncellendi."
            );
        }
    }

    private void verifyRole(
            Long userId,
            Role requiredRole
    ) {

        boolean authorized = !jdbcTemplate.queryForList(
                """
                SELECT id
                FROM users
                WHERE id = ?
                    AND is_active = TRUE
                    AND role = ?
                FOR SHARE
                """,
                Long.class,
                userId,
                requiredRole.name()
        ).isEmpty();

        if (!authorized) {

            throw accessDenied();
        }
    }

    private Role findActiveRole(Long userId) {

        List<String> roles = jdbcTemplate.queryForList(
                """
                SELECT role
                FROM users
                WHERE id = ?
                    AND is_active = TRUE
                """,
                String.class,
                userId
        );

        if (roles.isEmpty()) {

            throw accessDenied();
        }

        return Role.valueOf(roles.get(0));
    }

    private void verifyReadRole(
            Long userId,
            Role requiredRole
    ) {

        if (findActiveRole(userId) != requiredRole) {

            throw accessDenied();
        }
    }

    private PageRequest createPageRequest(
            int page,
            int size
    ) {

        return PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );
    }

    private AccessDeniedException accessDenied() {

        return new AccessDeniedException(
                "Bu işlem için gerekli yetkiye "
                        + "sahip değilsiniz."
        );
    }
}