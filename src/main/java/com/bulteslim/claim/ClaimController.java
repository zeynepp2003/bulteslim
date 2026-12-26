package com.bulteslim.claim;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bulteslim.user.UserResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class ClaimController {

        private final ClaimService claimService;

    private final ClaimReviewService claimReviewService;

    public ClaimController(
            ClaimService claimService,
            ClaimReviewService claimReviewService
    ) {

        this.claimService = claimService;
        this.claimReviewService = claimReviewService;
    }

    @PostMapping(
            value = "/items/{id}/claims",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ClaimResponse> createClaim(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long itemId,
            @Valid @RequestBody ClaimRequest request
    ) {

        ClaimResponse response = claimService.createClaim(
                currentUser.id(),
                itemId,
                request
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/claims/my")
    public ResponseEntity<ClaimPageResponse> getMyClaims(
            @AuthenticationPrincipal UserResponse currentUser,
            @RequestParam(
                    name = "page",
                    defaultValue = "0"
            ) int page,
            @RequestParam(
                    name = "size",
                    defaultValue = "20"
            ) int size
    ) {

        ClaimPageResponse response =
                claimService.getMyClaims(
                        currentUser.id(),
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/claims")
    public ResponseEntity<ClaimPageResponse> listClaims(
            @AuthenticationPrincipal UserResponse currentUser,
            @RequestParam(
                    name = "status",
                    required = false
            ) ClaimStatus status,
            @RequestParam(
                    name = "page",
                    defaultValue = "0"
            ) int page,
            @RequestParam(
                    name = "size",
                    defaultValue = "20"
            ) int size
    ) {

        ClaimPageResponse response =
                claimService.listClaims(
                        currentUser.id(),
                        status,
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/claims/{id}")
    public ResponseEntity<ClaimResponse> getClaim(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long claimId
    ) {

        ClaimResponse response = claimService.getClaim(
                currentUser.id(),
                claimId
        );

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/claims/{id}/cancel")
    public ResponseEntity<ClaimResponse> cancelClaim(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long claimId,
            @RequestParam("version") Long expectedVersion
    ) {

        ClaimResponse response =
                claimService.cancelClaim(
                        currentUser.id(),
                        claimId,
                        expectedVersion
                );

        return ResponseEntity.ok(response);
    }
        @PatchMapping("/claims/{id}/approve")
    public ResponseEntity<ClaimResponse> approveClaim(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long claimId,
            @RequestParam("version") Long expectedVersion
    ) {

        ClaimResponse response =
                claimReviewService.approveClaim(
                        currentUser.id(),
                        claimId,
                        expectedVersion
                );

        return ResponseEntity.ok(response);
    }

    @PatchMapping(
            value = "/claims/{id}/reject",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ClaimResponse> rejectClaim(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long claimId,
            @RequestParam("version") Long expectedVersion,
            @Valid @RequestBody RejectClaimRequest request
    ) {

        ClaimResponse response =
                claimReviewService.rejectClaim(
                        currentUser.id(),
                        claimId,
                        expectedVersion,
                        request
                );

        return ResponseEntity.ok(response);
    }
}