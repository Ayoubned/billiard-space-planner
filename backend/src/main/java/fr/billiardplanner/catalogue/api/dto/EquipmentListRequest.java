package fr.billiardplanner.catalogue.api.dto;

import fr.billiardplanner.catalogue.domain.EquipmentSortField;
import fr.billiardplanner.catalogue.domain.SortDirection;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record EquipmentListRequest(
        String categoryCode,
        String search,
        Boolean isCustom,
        @Min(value = 1, message = "maxLengthMm must be positive")
        Integer maxLengthMm,
        @Min(value = 1, message = "maxWidthMm must be positive")
        Integer maxWidthMm,
        @Min(value = 0, message = "Page cannot be negative")
        Integer page,
        @Min(value = 1, message = "Page size must be between 1 and 100")
        @Max(value = 100, message = "Page size must be between 1 and 100")
        Integer size,
        EquipmentSortField sortBy,
        SortDirection direction
) {}
