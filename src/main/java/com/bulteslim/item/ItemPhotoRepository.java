package com.bulteslim.item;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.Repository;

public interface ItemPhotoRepository
        extends Repository<ItemPhoto, Long> {

    <S extends ItemPhoto> S saveAndFlush(S photo);

    Optional<ItemPhoto> findById(Long id);

    List<ItemPhoto> findByItemIdOrderByPhotoSlotAsc(
            Long itemId
    );

    long countByItemId(Long itemId);

    boolean existsByItemIdAndPhotoSlot(
            Long itemId,
            int photoSlot
    );

    Optional<ItemPhoto> findByFilePath(
            String filePath
    );
        Optional<ItemPhoto> findByIdAndItemId(
            Long id,
            Long itemId
    );
}