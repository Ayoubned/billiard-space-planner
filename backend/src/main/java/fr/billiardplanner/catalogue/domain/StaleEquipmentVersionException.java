package fr.billiardplanner.catalogue.domain;

public class StaleEquipmentVersionException extends RuntimeException {

    public StaleEquipmentVersionException(String message) {
        super(message);
    }
}
