package fr.billiardplanner.catalogue.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EquipmentCategoryRepository {

    List<EquipmentCategory> findAll();

    Optional<EquipmentCategory> findById(UUID id);

    Optional<EquipmentCategory> findByCode(String code);
}
