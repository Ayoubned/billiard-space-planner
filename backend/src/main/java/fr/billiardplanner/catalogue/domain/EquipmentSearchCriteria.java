package fr.billiardplanner.catalogue.domain;

import java.util.UUID;

public record EquipmentSearchCriteria(
        UUID categoryId,
        String search,
        Boolean isCustom,
        Integer maxLengthMm,
        Integer maxWidthMm,
        int page,
        int size,
        EquipmentSortField sortBy,
        SortDirection direction
) {
    public EquipmentSearchCriteria {
        if (page < 0) {
            throw new IllegalArgumentException("Page cannot be negative");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Page size must be between 1 and 100");
        }
        if (search != null) {
            search = search.trim();
            if (search.isBlank()) {
                search = null;
            }
        }
        if (sortBy == null) {
            sortBy = EquipmentSortField.NAME;
        }
        if (direction == null) {
            direction = SortDirection.ASC;
        }
    }
}
