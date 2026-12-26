package com.bulteslim.item;

import java.net.URI;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bulteslim.user.UserResponse;

import jakarta.validation.Valid;
@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;

    private final ItemQueryService itemQueryService;

    public ItemController(
            ItemService itemService,
            ItemQueryService itemQueryService
    ) {
        this.itemService = itemService;
        this.itemQueryService = itemQueryService;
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

    @GetMapping
    public ResponseEntity<ItemPageResponse> listItems(
            @AuthenticationPrincipal UserResponse currentUser,
            @Valid @ModelAttribute ItemFilterRequest filter,
            @RequestParam(
                    name = "page",
                    defaultValue = "0"
            ) int page,
            @RequestParam(
                    name = "size",
                    defaultValue = ""
                            + ItemQueryService.DEFAULT_PAGE_SIZE
            ) int size
    ) {

        ItemPageResponse response = itemQueryService.listItems(
                currentUser.id(),
                filter,
                page,
                size
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/my")
    public ResponseEntity<ItemPageResponse> listMyItems(
            @AuthenticationPrincipal UserResponse currentUser,
            @Valid @ModelAttribute ItemFilterRequest filter,
            @RequestParam(
                    name = "page",
                    defaultValue = "0"
            ) int page,
            @RequestParam(
                    name = "size",
                    defaultValue = ""
                            + ItemQueryService.DEFAULT_PAGE_SIZE
            ) int size
    ) {

        ItemPageResponse response = itemQueryService.listMyItems(
                currentUser.id(),
                filter,
                page,
                size
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemResponse> getItem(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long itemId
    ) {

        ItemResponse response = itemQueryService.getItem(
                currentUser.id(),
                itemId
        );

        return ResponseEntity.ok(response);
    }
        @PutMapping(
            value = "/{id}",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ItemResponse> updateItem(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long itemId,
            @RequestParam("version") Long version,
            @Valid @RequestBody UpdateItemRequest request
    ) {

        ItemResponse response = itemService.updateItem(
                currentUser.id(),
                itemId,
                version,
                request
        );

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeOwnItem(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long itemId,
            @RequestParam("version") Long version
    ) {

        itemService.removeOwnItem(
                currentUser.id(),
                itemId,
                version
        );

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/close")
    public ResponseEntity<ItemResponse> closeItem(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long itemId,
            @RequestParam("version") Long version
    ) {

        ItemResponse response = itemService.closeItem(
                currentUser.id(),
                itemId,
                version
        );

        return ResponseEntity.ok(response);
    }

    @PatchMapping(
            value = "/{id}/remove",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ItemResponse> removeItemByStaff(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long itemId,
            @RequestParam("version") Long version,
            @Valid @RequestBody RemoveItemRequest request
    ) {

        ItemResponse response = itemService.removeItemByStaff(
                currentUser.id(),
                itemId,
                version,
                request
        );

        return ResponseEntity.ok(response);
    }
}