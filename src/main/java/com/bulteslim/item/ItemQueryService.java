package com.bulteslim.item;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.bulteslim.exception.ItemNotFoundException;
import com.bulteslim.user.AppUser;
import com.bulteslim.user.Role;
import com.bulteslim.user.UserRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Service
@Validated
@Transactional(readOnly = true)
public class ItemQueryService {

    public static final int DEFAULT_PAGE_SIZE = 20;

    public static final int MAX_PAGE_SIZE = 100;

    private final ItemRepository itemRepository;

    private final UserRepository userRepository;

    public ItemQueryService(
            ItemRepository itemRepository,
            UserRepository userRepository
    ) {
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
    }

    public ItemPageResponse listItems(
            @NotNull @Positive Long userId,
            @NotNull @Valid ItemFilterRequest filter,
            @Min(0) int page,
            @Min(1) @Max(MAX_PAGE_SIZE) int size
    ) {

        AppUser user = findActiveUser(userId);

        Specification<Item> specification =
                ItemSpecification.filter(filter);

        if (user.getRole() != Role.STAFF) {

            specification = specification.and(
                    ItemSpecification.studentVisible()
            );
        }

        return findItems(specification, page, size);
    }

    public ItemPageResponse listMyItems(
            @NotNull @Positive Long userId,
            @NotNull @Valid ItemFilterRequest filter,
            @Min(0) int page,
            @Min(1) @Max(MAX_PAGE_SIZE) int size
    ) {

        AppUser user = findActiveUser(userId);

        if (user.getRole() != Role.STUDENT) {

            throw new AccessDeniedException(
                    "Kişisel ilanlar yalnızca öğrencilere açıktır."
            );
        }

        Specification<Item> specification =
                ItemSpecification.ownedBy(userId)
                        .and(ItemSpecification.filter(filter));

        return findItems(specification, page, size);
    }

    public ItemResponse getItem(
            @NotNull @Positive Long userId,
            @NotNull @Positive Long itemId
    ) {

        AppUser user = findActiveUser(userId);

        Item item = itemRepository.findById(itemId)
                .orElseThrow(ItemNotFoundException::new);

        if (!canViewItem(user, item)) {
            throw new ItemNotFoundException();
        }

        return ItemResponse.from(item);
    }

    private boolean canViewItem(AppUser user, Item item) {

        if (user.getRole() == Role.STAFF) {
            return true;
        }

        if (item.getStatus() == ItemStatus.ACTIVE
                || item.getStatus() == ItemStatus.RECEIVED) {
            return true;
        }

        return user.getRole() == Role.STUDENT
                && item.getOwnerId().equals(user.getId());
    }

    private AppUser findActiveUser(Long userId) {

        return userRepository.findById(userId)
                .filter(AppUser::isActive)
                .orElseThrow(() -> new AccessDeniedException(
                        "Aktif kullanıcı hesabı gereklidir."
                ));
    }

    private ItemPageResponse findItems(
            Specification<Item> specification,
            int page,
            int size
    ) {

        PageRequest pageRequest = createPageRequest(
                page,
                size
        );

        Page<Item> items = itemRepository.findAll(
                specification,
                pageRequest
        );

        return ItemPageResponse.from(
                items.map(ItemResponse::from)
        );
    }

    private PageRequest createPageRequest(
            int page,
            int size
    ) {

        Sort sort = Sort.by(
                Sort.Order.desc("createdAt"),
                Sort.Order.desc("id")
        );

        return PageRequest.of(page, size, sort);
    }
}