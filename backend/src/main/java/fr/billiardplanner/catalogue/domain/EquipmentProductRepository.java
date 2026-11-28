package fr.billiardplanner.catalogue.domain;

import java.util.Optional;
import java.util.UUID;

public interface EquipmentProductRepository {

    EquipmentProduct save(EquipmentProduct product);

    Optional<EquipmentProduct> findById(UUID id);

    void deleteById(UUID id);

    EquipmentProductPage search(EquipmentSearchCriteria criteria);
}
