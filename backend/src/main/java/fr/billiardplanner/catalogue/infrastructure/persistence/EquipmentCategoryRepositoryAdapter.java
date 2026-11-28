package fr.billiardplanner.catalogue.infrastructure.persistence;

import fr.billiardplanner.catalogue.domain.EquipmentCategory;
import fr.billiardplanner.catalogue.domain.EquipmentCategoryRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional
public class EquipmentCategoryRepositoryAdapter implements EquipmentCategoryRepository {

    private final EquipmentCategoryJpaRepository jpaRepository;
    private final EquipmentMapper mapper;

    public EquipmentCategoryRepositoryAdapter(
            EquipmentCategoryJpaRepository jpaRepository,
            EquipmentMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EquipmentCategory> findAll() {
        return jpaRepository.findAllByOrderBySortOrderAsc()
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EquipmentCategory> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EquipmentCategory> findByCode(String code) {
        return jpaRepository.findByCode(code).map(mapper::toDomain);
    }
}
