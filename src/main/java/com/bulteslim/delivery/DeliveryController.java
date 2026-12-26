package com.bulteslim.delivery;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bulteslim.claim.ClaimPageResponse;
import com.bulteslim.user.UserResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(
            DeliveryService deliveryService
    ) {

        this.deliveryService = deliveryService;
    }

    @PostMapping(
            value = "/claims/{id}/deliver",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<DeliveryResponse> deliver(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long claimId,
            @RequestParam("version") Long expectedVersion,
            @Valid @RequestBody DeliveryRequest request
    ) {

        DeliveryResponse response = deliveryService.deliver(
                currentUser.id(),
                claimId,
                expectedVersion,
                request
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/deliveries/pending")
    public ResponseEntity<ClaimPageResponse> listPendingDeliveries(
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
                deliveryService.listPendingDeliveries(
                        currentUser.id(),
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/deliveries")
    public ResponseEntity<DeliveryPageResponse> listDeliveries(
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

        DeliveryPageResponse response =
                deliveryService.listDeliveries(
                        currentUser.id(),
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/deliveries/my")
    public ResponseEntity<DeliveryPageResponse> getMyDeliveries(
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

        DeliveryPageResponse response =
                deliveryService.getMyDeliveries(
                        currentUser.id(),
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }
}