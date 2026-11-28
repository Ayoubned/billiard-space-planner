package fr.billiardplanner.catalogue.domain;

public record PlacementProfile(
        int clearanceFrontMm,
        int clearanceBackMm,
        int clearanceLeftMm,
        int clearanceRightMm
) {
    public PlacementProfile {
        if (clearanceFrontMm < 0) {
            throw new IllegalArgumentException("Front clearance must be non-negative");
        }
        if (clearanceBackMm < 0) {
            throw new IllegalArgumentException("Back clearance must be non-negative");
        }
        if (clearanceLeftMm < 0) {
            throw new IllegalArgumentException("Left clearance must be non-negative");
        }
        if (clearanceRightMm < 0) {
            throw new IllegalArgumentException("Right clearance must be non-negative");
        }
    }
}
