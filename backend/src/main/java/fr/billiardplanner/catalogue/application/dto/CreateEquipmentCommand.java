package fr.billiardplanner.catalogue.application.dto;

public record CreateEquipmentCommand(
        String categoryCode,
        String brand,
        String name,
        int outerLengthMm,
        int outerWidthMm,
        Integer outerHeightMm,
        Integer playingLengthMm,
        Integer playingWidthMm,
        int clearanceFrontMm,
        int clearanceBackMm,
        int clearanceLeftMm,
        int clearanceRightMm
) {}
