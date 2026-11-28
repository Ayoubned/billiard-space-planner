package fr.billiardplanner.catalogue.application.dto;

public record EquipmentCategoryResponse(
        String code,
        String name,
        int sortOrder
) {}
