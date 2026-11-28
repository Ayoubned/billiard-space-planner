package fr.billiardplanner.catalogue.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class EquipmentCategory {

    private final UUID id;
    private final String code;
    private final String name;
    private final int sortOrder;
    private final Instant createdAt;
    private final Instant updatedAt;

    public EquipmentCategory(
            UUID id,
            String code,
            String name,
            int sortOrder,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.code = validateNotBlank(code, "code", 50);
        this.name = validateNotBlank(name, "name", 100);
        this.sortOrder = sortOrder;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }

    public static EquipmentCategory create(
            String code,
            String name,
            int sortOrder,
            Instant now
    ) {
        Objects.requireNonNull(now, "Creation date is required");
        return new EquipmentCategory(
                UUID.randomUUID(),
                code,
                name,
                sortOrder,
                now,
                now
        );
    }

    private static String validateNotBlank(String value, String field, int max) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new IllegalArgumentException(field + " must not exceed " + max + " characters");
        }
        return trimmed;
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
