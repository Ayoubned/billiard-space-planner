package fr.billiardplanner.catalogue.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record EquipmentPageResult(
        List<EquipmentProductResponse> items,
        long totalElements,
        int totalPages,
        int page,
        int size
) {
    public EquipmentPageResult {
        items = items != null ? List.copyOf(items) : List.of();
    }

    @JsonProperty("equipment")
    public List<EquipmentProductResponse> equipment() {
        return items;
    }
}
