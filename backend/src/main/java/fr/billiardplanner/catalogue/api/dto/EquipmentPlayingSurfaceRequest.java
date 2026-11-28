package fr.billiardplanner.catalogue.api.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;

public record EquipmentPlayingSurfaceRequest(
        @Min(value = 1, message = "Playing length must be positive")
        Integer lengthMm,

        @Min(value = 1, message = "Playing width must be positive")
        Integer widthMm
) {
    @AssertTrue(message = "Both playing surface length and width must be provided together")
    public boolean isValidPair() {
        return (lengthMm == null && widthMm == null) || (lengthMm != null && widthMm != null);
    }
}
