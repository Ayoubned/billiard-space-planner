package fr.billiardplanner.catalogue.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface EquipmentProductJpaRepository
        extends JpaRepository<EquipmentProductEntity, UUID>,
                JpaSpecificationExecutor<EquipmentProductEntity> {
}
