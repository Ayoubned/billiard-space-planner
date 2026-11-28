package fr.billiardplanner.catalogue.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateEquipmentRequest(
        @NotBlank(message = "Category code is required")
        String categoryCode,

        @NotBlank(message = "Brand is required")
        @Size(max = 100, message = "Brand cannot exceed 100 characters")
        String brand,

        @NotBlank(message = "Name is required")
        @Size(max = 150, message = "Name cannot exceed 150 characters")
        String name,

        @NotNull(message = "Outer dimensions are required")
        @Valid
        EquipmentOuterDimensionsRequest outer,

        @Valid
        EquipmentPlayingSurfaceRequest playingSurface,

        @NotNull(message = "Clearances are required")
        @Valid
        EquipmentClearancesRequest clearances,

        @NotNull(message = "Version is required")
        Long version
) {}
