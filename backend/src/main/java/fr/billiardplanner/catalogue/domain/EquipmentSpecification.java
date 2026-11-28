package fr.billiardplanner.catalogue.domain;

public record EquipmentSpecification(
        int lengthMm,
        int widthMm,
        Integer heightMm,
        Integer playingLengthMm,
        Integer playingWidthMm
) {
    public EquipmentSpecification {
        if (lengthMm <= 0) {
            throw new IllegalArgumentException("Length must be strictly positive");
        }
        if (widthMm <= 0) {
            throw new IllegalArgumentException("Width must be strictly positive");
        }
        if (heightMm != null && heightMm <= 0) {
            throw new IllegalArgumentException("Height must be strictly positive when specified");
        }
        if (playingLengthMm != null && playingLengthMm <= 0) {
            throw new IllegalArgumentException("Playing length must be strictly positive when specified");
        }
        if (playingWidthMm != null && playingWidthMm <= 0) {
            throw new IllegalArgumentException("Playing width must be strictly positive when specified");
        }
        if ((playingLengthMm == null && playingWidthMm != null) || (playingLengthMm != null && playingWidthMm == null)) {
            throw new IllegalArgumentException("Playing length and width must both be null or both be non-null");
        }
        if (playingLengthMm != null && playingLengthMm > lengthMm) {
            throw new IllegalArgumentException("Playing length cannot exceed total length");
        }
        if (playingWidthMm != null && playingWidthMm > widthMm) {
            throw new IllegalArgumentException("Playing width cannot exceed total width");
        }
    }
}
