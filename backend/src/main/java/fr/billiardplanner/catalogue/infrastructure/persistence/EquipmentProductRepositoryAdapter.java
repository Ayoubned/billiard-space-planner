package fr.billiardplanner.catalogue.infrastructure.persistence;

import fr.billiardplanner.catalogue.domain.EquipmentProduct;
import fr.billiardplanner.catalogue.domain.EquipmentProductPage;
import fr.billiardplanner.catalogue.domain.EquipmentProductRepository;
import fr.billiardplanner.catalogue.domain.EquipmentSearchCriteria;
import fr.billiardplanner.catalogue.domain.SortDirection;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional
public class EquipmentProductRepositoryAdapter implements EquipmentProductRepository {

    private final EquipmentProductJpaRepository jpaRepository;
    private final EquipmentMapper mapper;

    @PersistenceContext
    private EntityManager entityManager;

    public EquipmentProductRepositoryAdapter(
            EquipmentProductJpaRepository jpaRepository,
            EquipmentMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public EquipmentProduct save(EquipmentProduct product) {
        EquipmentProductEntity entity = mapper.toEntity(product);
        if (product.getVersion() != null) {
            EquipmentProductEntity managed = entityManager.find(EquipmentProductEntity.class, product.getId());
            if (managed != null) {
                entityManager.detach(managed);
            }
        }
        EquipmentProductEntity saved = jpaRepository.saveAndFlush(entity);
        return mapper.toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EquipmentProduct> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public EquipmentProductPage search(EquipmentSearchCriteria criteria) {
        Specification<EquipmentProductEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (criteria.categoryId() != null) {
                predicates.add(cb.equal(root.get("categoryId"), criteria.categoryId()));
            }

            if (criteria.isCustom() != null) {
                predicates.add(cb.equal(root.get("isCustom"), criteria.isCustom()));
            }

            if (criteria.search() != null) {
                String escaped = "%" + criteria.search()
                        .replace("\\", "\\\\")
                        .replace("%", "\\%")
                        .replace("_", "\\_")
                        .toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), escaped, '\\'),
                        cb.like(cb.lower(root.get("brand")), escaped, '\\')
                ));
            }

            if (criteria.maxLengthMm() != null || criteria.maxWidthMm() != null) {
                Join<EquipmentProductEntity, EquipmentSpecificationEntity> specJoin =
                        root.join("specification", JoinType.LEFT);
                if (criteria.maxLengthMm() != null) {
                    predicates.add(cb.lessThanOrEqualTo(specJoin.get("lengthMm"), criteria.maxLengthMm()));
                }
                if (criteria.maxWidthMm() != null) {
                    predicates.add(cb.lessThanOrEqualTo(specJoin.get("widthMm"), criteria.maxWidthMm()));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        String sortProperty = switch (criteria.sortBy()) {
            case NAME -> "name";
            case BRAND -> "brand";
            case CREATED_AT -> "createdAt";
            case UPDATED_AT -> "updatedAt";
        };

        Sort.Direction dir = criteria.direction() == SortDirection.DESC ? Sort.Direction.DESC : Sort.Direction.ASC;
        Sort sort = Sort.by(dir, sortProperty).and(Sort.by(Sort.Direction.ASC, "id"));
        PageRequest pageRequest = PageRequest.of(criteria.page(), criteria.size(), sort);

        Page<EquipmentProductEntity> page = jpaRepository.findAll(spec, pageRequest);

        return new EquipmentProductPage(
                page.getContent().stream().map(mapper::toDomain).toList(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.getNumber(),
                page.getSize()
        );
    }
}
