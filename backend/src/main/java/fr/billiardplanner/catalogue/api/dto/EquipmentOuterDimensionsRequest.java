package fr.billiardplanner.catalogue.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record EquipmentOuterDimensionsRequest(
        @NotNull(message = "Outer length is required")
        @Min(value = 300, message = "Outer length must be between 300 and 6000 mm")
        @Max(value = 6000, message = "Outer length must be between 300 and 6000 mm")
        Integer lengthMm,

        @NotNull(message = "Outer width is required")
        @Min(value = 300, message = "Outer width must be between 300 and 6000 mm")
        @Max(value = 6000, message = "Outer width must be between 300 and 6000 mm")
        Integer widthMm,

        @Min(value = 1, message = "Outer height must be between 1 and 3000 mm")
        @Max(value = 3000, message = "Outer height must be between 1 and 3000 mm")
        Integer heightMm
) {}
