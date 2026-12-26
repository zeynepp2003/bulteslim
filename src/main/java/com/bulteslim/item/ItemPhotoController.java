package com.bulteslim.item;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import com.bulteslim.storage.InvalidPhotoException;
import com.bulteslim.user.UserResponse;

@RestController
@RequestMapping("/api/items")
public class ItemPhotoController {

    private final ItemPhotoService itemPhotoService;

    public ItemPhotoController(
            ItemPhotoService itemPhotoService
    ) {
        this.itemPhotoService = itemPhotoService;
    }

    @PostMapping(
            value = "/{id}/photo",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ItemPhotoResponse> uploadPhoto(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long itemId,
            MultipartHttpServletRequest request
    ) {

        List<MultipartFile> files = request.getFiles("file");

        if (files.size() != 1
                || request.getMultiFileMap().size() != 1) {

            throw new InvalidPhotoException(
                    "Her istekte yalnızca bir fotoğraf "
                            + "yüklenmelidir."
            );
        }

        ItemPhotoResponse response =
                itemPhotoService.uploadPhoto(
                        currentUser.id(),
                        itemId,
                        files.get(0)
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }
}