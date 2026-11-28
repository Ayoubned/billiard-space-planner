package fr.billiardplanner.catalogue.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

public record EquipmentProductResponse(
        UUID id,
        EquipmentCategorySummary category,
        String brand,
        String name,
        @JsonProperty("isCustom")
        boolean isCustom,
        EquipmentOuterDimensions outer,
        EquipmentPlayingSurface playingSurface,
        EquipmentClearances clearances,
        Long version
) {}
