package fr.billiardplanner.catalogue.application;

import java.util.UUID;

public class EquipmentNotFoundException extends RuntimeException {

    public EquipmentNotFoundException(UUID id) {
        super("Equipment not found with id: " + id);
    }
}
