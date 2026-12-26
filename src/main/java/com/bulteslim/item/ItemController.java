package com.bulteslim.item;

import java.net.URI;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bulteslim.user.UserResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @PostMapping(
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ItemResponse> createItem(
            @AuthenticationPrincipal UserResponse currentUser,
            @Valid @RequestBody ItemRequest request
    ) {

        ItemResponse response = itemService.createItem(
                currentUser.id(),
                request
        );

        URI location = URI.create(
                "/api/items/" + response.id()
        );

        return ResponseEntity.created(location)
                .body(response);
    }
}