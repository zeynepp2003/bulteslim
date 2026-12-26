package com.bulteslim.delivery;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bulteslim.user.UserResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/items")
public class ItemReceiptController {

    private final ItemReceiptService receiptService;

    public ItemReceiptController(
            ItemReceiptService receiptService
    ) {
        this.receiptService = receiptService;
    }

    @PostMapping("/{id}/receive")
    public ResponseEntity<ItemReceiptResponse> receiveItem(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long itemId,
            @Valid @RequestBody(required = false)
            ItemReceiptRequest request
    ) {

        ItemReceiptRequest receiptRequest =
                request == null
                        ? new ItemReceiptRequest(null)
                        : request;

        ItemReceiptResponse response =
                receiptService.receiveItem(
                        currentUser.id(),
                        itemId,
                        receiptRequest
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }
}