package fr.billiardplanner.catalogue.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record EquipmentClearancesRequest(
        @NotNull(message = "Front clearance is required")
        @Min(value = 0, message = "Front clearance must be between 0 and 5000 mm")
        @Max(value = 5000, message = "Front clearance must be between 0 and 5000 mm")
        Integer frontMm,

        @NotNull(message = "Back clearance is required")
        @Min(value = 0, message = "Back clearance must be between 0 and 5000 mm")
        @Max(value = 5000, message = "Back clearance must be between 0 and 5000 mm")
        Integer backMm,

        @NotNull(message = "Left clearance is required")
        @Min(value = 0, message = "Left clearance must be between 0 and 5000 mm")
        @Max(value = 5000, message = "Left clearance must be between 0 and 5000 mm")
        Integer leftMm,

        @NotNull(message = "Right clearance is required")
        @Min(value = 0, message = "Right clearance must be between 0 and 5000 mm")
        @Max(value = 5000, message = "Right clearance must be between 0 and 5000 mm")
        Integer rightMm
) {}
