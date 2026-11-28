package fr.billiardplanner.catalogue.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EquipmentCategoryJpaRepository extends JpaRepository<EquipmentCategoryEntity, UUID> {

    List<EquipmentCategoryEntity> findAllByOrderBySortOrderAsc();

    Optional<EquipmentCategoryEntity> findByCode(String code);
}
