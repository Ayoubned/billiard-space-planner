package fr.billiardplanner.catalogue.application.dto;

import fr.billiardplanner.catalogue.domain.EquipmentSortField;
import fr.billiardplanner.catalogue.domain.SortDirection;

public record ListEquipmentQuery(
        String categoryCode,
        String search,
        Boolean isCustom,
        Integer maxLengthMm,
        Integer maxWidthMm,
        Integer page,
        Integer size,
        EquipmentSortField sortBy,
        SortDirection direction
) {}
