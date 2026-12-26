package com.bulteslim.delivery;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.audit.AuditLogService;
import com.bulteslim.exception.InvalidItemStateException;
import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.item.Item;
import com.bulteslim.item.ItemRepository;
import com.bulteslim.item.ItemStatus;
import com.bulteslim.item.ItemType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Service
@Validated
public class ItemReceiptService {

    private final ItemRepository itemRepository;

    private final ItemReceiptRepository receiptRepository;

    private final AuditLogService auditLogService;

    private final JdbcTemplate jdbcTemplate;

    public ItemReceiptService(
            ItemRepository itemRepository,
            ItemReceiptRepository receiptRepository,
            AuditLogService auditLogService,
            JdbcTemplate jdbcTemplate
    ) {

        this.itemRepository = itemRepository;
        this.receiptRepository = receiptRepository;
        this.auditLogService = auditLogService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public ItemReceiptResponse receiveItem(
            @NotNull @Positive Long staffId,
            @NotNull @Positive Long itemId,
            @NotNull @Valid ItemReceiptRequest request
    ) {

        verifyStaff(staffId);

        Item item = itemRepository
                .findByIdForUpdate(itemId)
                .orElseThrow(ItemNotFoundException::new);

        verifyReceiptConditions(item);

        item.receive();

        Item updatedItem = itemRepository.saveAndFlush(item);

        ItemReceipt receipt = new ItemReceipt(
                itemId,
                staffId,
                request.notes()
        );

        ItemReceipt savedReceipt =
                receiptRepository.saveAndFlush(receipt);

        auditLogService.logItemReceipt(
                staffId,
                itemId
        );

        return ItemReceiptResponse.from(
                savedReceipt,
                updatedItem.getStatus()
        );
    }

    private void verifyStaff(Long staffId) {

        boolean authorized = !jdbcTemplate.queryForList(
                """
                SELECT id
                FROM users
                WHERE id = ?
                    AND is_active = TRUE
                    AND role = 'STAFF'
                FOR SHARE
                """,
                Long.class,
                staffId
        ).isEmpty();

        if (!authorized) {

            throw new AccessDeniedException(
                    "Bu işlem için aktif görevli "
                            + "yetkisi gereklidir."
            );
        }
    }

    private void verifyReceiptConditions(Item item) {

        if (item.getItemType() != ItemType.FOUND) {

            throw new InvalidItemStateException(
                    "Yalnızca bulunan eşyalar "
                            + "teslim alınabilir."
            );
        }

        if (item.getStatus() != ItemStatus.ACTIVE) {

            throw new InvalidItemStateException(
                    "Yalnızca aktif durumdaki eşyalar "
                            + "teslim alınabilir."
            );
        }

        if (receiptRepository.existsByItemId(item.getId())) {

            throw new InvalidItemStateException(
                    "Bu eşya daha önce teslim alınmıştır."
            );
        }
    }
}