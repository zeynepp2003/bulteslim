package com.bulteslim.item;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;

public final class ItemSpecification {

    private ItemSpecification() {
        // Yardımcı sınıf.
    }

    public static Specification<Item> filter(
            ItemFilterRequest request
    ) {

        return (root, query, builder) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (request.keyword() != null) {

                String keyword = "%"
                        + escapeKeyword(request.keyword())
                        + "%";

                Expression<String> pattern = normalize(
                        builder,
                        builder.literal(keyword)
                );

                Predicate titleMatch = builder.like(
                        normalize(builder, root.get("title")),
                        pattern,
                        '!'
                );

                Predicate descriptionMatch = builder.like(
                        normalize(builder, root.get("description")),
                        pattern,
                        '!'
                );

                predicates.add(
                        builder.or(titleMatch, descriptionMatch)
                );
            }

            if (request.categoryId() != null) {

                predicates.add(
                        builder.equal(
                                root.get("categoryId"),
                                request.categoryId()
                        )
                );
            }

            if (request.locationId() != null) {

                predicates.add(
                        builder.equal(
                                root.get("locationId"),
                                request.locationId()
                        )
                );
            }

            if (request.startDate() != null) {

                predicates.add(
                        builder.greaterThanOrEqualTo(
                                root.<LocalDate>get("eventDate"),
                                request.startDate()
                        )
                );
            }

            if (request.endDate() != null) {

                predicates.add(
                        builder.lessThanOrEqualTo(
                                root.<LocalDate>get("eventDate"),
                                request.endDate()
                        )
                );
            }

            if (request.itemType() != null) {

                predicates.add(
                        builder.equal(
                                root.get("itemType"),
                                request.itemType()
                        )
                );
            }

            if (request.status() != null) {

                predicates.add(
                        builder.equal(
                                root.get("status"),
                                request.status()
                        )
                );
            }

            return builder.and(
                    predicates.toArray(Predicate[]::new)
            );
        };
    }

    public static Specification<Item> studentVisible() {

        return (root, query, builder) ->
                root.get("status").in(
                        ItemStatus.ACTIVE,
                        ItemStatus.RECEIVED
                );
    }

    public static Specification<Item> ownedBy(Long userId) {

        return (root, query, builder) ->
                builder.equal(
                        root.get("ownerId"),
                        userId
                );
    }

    private static String escapeKeyword(String keyword) {

        return keyword
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    private static Expression<String> normalize(
            CriteriaBuilder builder,
            Expression<String> value
    ) {

        Expression<String> translated = builder.function(
                "translate",
                String.class,
                value,
                builder.literal("İIŞĞÜÖÇ"),
                builder.literal("iışğüöç")
        );

        return builder.lower(translated);
    }
}