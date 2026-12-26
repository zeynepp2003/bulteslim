package com.bulteslim.item;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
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

    private final ItemPhotoQueryService photoQueryService;

    public ItemPhotoController(
            ItemPhotoService itemPhotoService,
            ItemPhotoQueryService photoQueryService
    ) {
        this.itemPhotoService = itemPhotoService;
        this.photoQueryService = photoQueryService;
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

    @GetMapping("/{id}/photos")
    public ResponseEntity<List<ItemPhotoResponse>> listPhotos(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long itemId
    ) {

        List<ItemPhotoResponse> photos =
                photoQueryService.listPhotos(
                        currentUser.id(),
                        itemId
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(photos);
    }

    @GetMapping("/{id}/photos/{photoId}")
    public ResponseEntity<byte[]> getPhoto(
            @AuthenticationPrincipal UserResponse currentUser,
            @PathVariable("id") Long itemId,
            @PathVariable("photoId") Long photoId
    ) {

        ItemPhotoContent photo = photoQueryService.getPhoto(
                currentUser.id(),
                itemId,
                photoId
        );

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(
                                photo.contentType()
                        )
                )
                .contentLength(photo.size())
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline"
                )
                .header(
                        "X-Content-Type-Options",
                        "nosniff"
                )
                .body(photo.content());
    }
}