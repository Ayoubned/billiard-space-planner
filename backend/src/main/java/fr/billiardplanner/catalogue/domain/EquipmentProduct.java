package fr.billiardplanner.catalogue.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class EquipmentProduct {

    private static final int MIN_OUTER_DIMENSION_MM = 300;
    private static final int MAX_OUTER_DIMENSION_MM = 6000;
    private static final int MIN_HEIGHT_MM = 1;
    private static final int MAX_HEIGHT_MM = 3000;
    private static final int MIN_CLEARANCE_MM = 0;
    private static final int MAX_CLEARANCE_MM = 5000;

    private final UUID id;
    private UUID categoryId;
    private final boolean isCustom;
    private String brand;
    private String name;
    private EquipmentSpecification specification;
    private PlacementProfile placementProfile;
    private final Instant createdAt;
    private Instant updatedAt;
    private Long version;

    private EquipmentProduct(
            UUID id,
            UUID categoryId,
            boolean isCustom,
            String brand,
            String name,
            EquipmentSpecification specification,
            PlacementProfile placementProfile,
            Instant createdAt,
            Instant updatedAt,
            Long version
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.categoryId = Objects.requireNonNull(categoryId, "categoryId must not be null");
        this.isCustom = isCustom;
        this.brand = validateNotBlank(brand, "brand", 100);
        this.name = validateNotBlank(name, "name", 150);
        this.specification = Objects.requireNonNull(specification, "specification must not be null");
        this.placementProfile = Objects.requireNonNull(placementProfile, "placementProfile must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        this.version = version;
    }

    public static EquipmentProduct createGlobal(
            UUID categoryId,
            String brand,
            String name,
            EquipmentSpecification specification,
            PlacementProfile placementProfile,
            Instant now
    ) {
        Objects.requireNonNull(now, "Creation timestamp is required");
        return new EquipmentProduct(
                UUID.randomUUID(),
                categoryId,
                false,
                brand,
                name,
                specification,
                placementProfile,
                now,
                now,
                null
        );
    }

    public static EquipmentProduct createCustom(
            UUID categoryId,
            String brand,
            String name,
            EquipmentSpecification specification,
            PlacementProfile placementProfile,
            Instant now
    ) {
        Objects.requireNonNull(now, "Creation timestamp is required");
        validateWriteBounds(specification, placementProfile);
        return new EquipmentProduct(
                UUID.randomUUID(),
                categoryId,
                true,
                brand,
                name,
                specification,
                placementProfile,
                now,
                now,
                null
        );
    }

    public static EquipmentProduct reconstitute(
            UUID id,
            UUID categoryId,
            boolean isCustom,
            String brand,
            String name,
            EquipmentSpecification specification,
            PlacementProfile placementProfile,
            Instant createdAt,
            Instant updatedAt,
            Long version
    ) {
        return new EquipmentProduct(
                id,
                categoryId,
                isCustom,
                brand,
                name,
                specification,
                placementProfile,
                createdAt,
                updatedAt,
                version
        );
    }

    public void update(
            UUID categoryId,
            String brand,
            String name,
            EquipmentSpecification specification,
            PlacementProfile placementProfile,
            Long expectedVersion,
            Instant now
    ) {
        if (!this.isCustom) {
            throw new SeededEquipmentModificationException("Seeded equipment cannot be modified");
        }
        validateUpdateTimestamp(now);
        Objects.requireNonNull(categoryId, "categoryId must not be null");
        String validatedBrand = validateNotBlank(brand, "brand", 100);
        String validatedName = validateNotBlank(name, "name", 150);
        Objects.requireNonNull(specification, "specification must not be null");
        Objects.requireNonNull(placementProfile, "placementProfile must not be null");
        Objects.requireNonNull(expectedVersion, "version must not be null");
        validateWriteBounds(specification, placementProfile);

        this.categoryId = categoryId;
        this.brand = validatedBrand;
        this.name = validatedName;
        this.specification = specification;
        this.placementProfile = placementProfile;
        this.version = expectedVersion;
        this.updatedAt = now;
    }

    public void updateDetails(
            String brand,
            String name,
            Instant now
    ) {
        validateUpdateTimestamp(now);
        this.brand = validateNotBlank(brand, "brand", 100);
        this.name = validateNotBlank(name, "name", 150);
        this.updatedAt = now;
    }

    public void updateSpecification(EquipmentSpecification specification, Instant now) {
        validateUpdateTimestamp(now);
        this.specification = Objects.requireNonNull(specification, "specification must not be null");
        this.updatedAt = now;
    }

    public void updatePlacementProfile(PlacementProfile placementProfile, Instant now) {
        validateUpdateTimestamp(now);
        this.placementProfile = Objects.requireNonNull(placementProfile, "placementProfile must not be null");
        this.updatedAt = now;
    }

    public static void validateWriteBounds(EquipmentSpecification spec, PlacementProfile profile) {
        Objects.requireNonNull(spec, "specification must not be null");
        Objects.requireNonNull(profile, "placementProfile must not be null");

        if (spec.lengthMm() < MIN_OUTER_DIMENSION_MM || spec.lengthMm() > MAX_OUTER_DIMENSION_MM) {
            throw new IllegalArgumentException(
                    "Outer length must be between " + MIN_OUTER_DIMENSION_MM + " and " + MAX_OUTER_DIMENSION_MM + " mm");
        }
        if (spec.widthMm() < MIN_OUTER_DIMENSION_MM || spec.widthMm() > MAX_OUTER_DIMENSION_MM) {
            throw new IllegalArgumentException(
                    "Outer width must be between " + MIN_OUTER_DIMENSION_MM + " and " + MAX_OUTER_DIMENSION_MM + " mm");
        }
        if (spec.heightMm() != null && (spec.heightMm() < MIN_HEIGHT_MM || spec.heightMm() > MAX_HEIGHT_MM)) {
            throw new IllegalArgumentException(
                    "Outer height must be between " + MIN_HEIGHT_MM + " and " + MAX_HEIGHT_MM + " mm");
        }
        validateClearanceRange(profile.clearanceFrontMm(), "Front");
        validateClearanceRange(profile.clearanceBackMm(), "Back");
        validateClearanceRange(profile.clearanceLeftMm(), "Left");
        validateClearanceRange(profile.clearanceRightMm(), "Right");
    }

    private static void validateClearanceRange(int value, String side) {
        if (value < MIN_CLEARANCE_MM || value > MAX_CLEARANCE_MM) {
            throw new IllegalArgumentException(
                    side + " clearance must be between " + MIN_CLEARANCE_MM + " and " + MAX_CLEARANCE_MM + " mm");
        }
    }

    private void validateUpdateTimestamp(Instant now) {
        if (now == null || now.isBefore(this.updatedAt)) {
            throw new IllegalArgumentException("Update timestamp must be valid and not precede updatedAt");
        }
    }

    private static String validateNotBlank(String value, String field, int max) {
        if (value == null) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        if (trimmed.length() > max) {
            throw new IllegalArgumentException(field + " must not exceed " + max + " characters");
        }
        return trimmed;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public boolean isCustom() {
        return isCustom;
    }

    public String getBrand() {
        return brand;
    }

    public String getName() {
        return name;
    }

    public EquipmentSpecification getSpecification() {
        return specification;
    }

    public PlacementProfile getPlacementProfile() {
        return placementProfile;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}
