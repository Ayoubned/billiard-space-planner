package fr.billiardplanner.catalogue.infrastructure.persistence;

import fr.billiardplanner.catalogue.domain.EquipmentCategory;
import fr.billiardplanner.catalogue.domain.EquipmentProduct;
import fr.billiardplanner.catalogue.domain.EquipmentSpecification;
import fr.billiardplanner.catalogue.domain.PlacementProfile;
import org.springframework.stereotype.Component;

@Component
public class EquipmentMapper {

    public EquipmentCategory toDomain(EquipmentCategoryEntity entity) {
        if (entity == null) {
            return null;
        }
        return new EquipmentCategory(
                entity.getId(),
                entity.getCode(),
                entity.getName(),
                entity.getSortOrder(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public EquipmentCategoryEntity toEntity(EquipmentCategory category) {
        if (category == null) {
            return null;
        }
        return new EquipmentCategoryEntity(
                category.getId(),
                category.getCode(),
                category.getName(),
                category.getSortOrder(),
                category.getCreatedAt(),
                category.getUpdatedAt(),
                null
        );
    }

    public EquipmentSpecification toDomain(EquipmentSpecificationEntity entity) {
        if (entity == null) {
            return null;
        }
        return new EquipmentSpecification(
                entity.getLengthMm(),
                entity.getWidthMm(),
                entity.getHeightMm(),
                entity.getPlayingLengthMm(),
                entity.getPlayingWidthMm()
        );
    }

    public EquipmentSpecificationEntity toEntity(EquipmentSpecification spec, EquipmentProductEntity product) {
        if (spec == null) {
            return null;
        }
        return new EquipmentSpecificationEntity(
                product,
                spec.lengthMm(),
                spec.widthMm(),
                spec.heightMm(),
                spec.playingLengthMm(),
                spec.playingWidthMm()
        );
    }

    public PlacementProfile toDomain(PlacementProfileEntity entity) {
        if (entity == null) {
            return null;
        }
        return new PlacementProfile(
                entity.getClearanceFrontMm(),
                entity.getClearanceBackMm(),
                entity.getClearanceLeftMm(),
                entity.getClearanceRightMm()
        );
    }

    public PlacementProfileEntity toEntity(PlacementProfile profile, EquipmentProductEntity product) {
        if (profile == null) {
            return null;
        }
        return new PlacementProfileEntity(
                product,
                profile.clearanceFrontMm(),
                profile.clearanceBackMm(),
                profile.clearanceLeftMm(),
                profile.clearanceRightMm()
        );
    }

    public EquipmentProduct toDomain(EquipmentProductEntity entity) {
        if (entity == null) {
            return null;
        }
        return EquipmentProduct.reconstitute(
                entity.getId(),
                entity.getCategoryId(),
                entity.isCustom(),
                entity.getBrand(),
                entity.getName(),
                entity.getSpecification() != null ? toDomain(entity.getSpecification()) : null,
                entity.getPlacementProfile() != null ? toDomain(entity.getPlacementProfile()) : null,
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getVersion()
        );
    }

    public EquipmentProductEntity toEntity(EquipmentProduct product) {
        if (product == null) {
            return null;
        }
        EquipmentProductEntity entity = new EquipmentProductEntity(
                product.getId(),
                product.getCategoryId(),
                product.isCustom(),
                product.getBrand(),
                product.getName(),
                product.getCreatedAt(),
                product.getUpdatedAt(),
                product.getVersion()
        );

        if (product.getSpecification() != null) {
            entity.setSpecification(toEntity(product.getSpecification(), entity));
        }

        if (product.getPlacementProfile() != null) {
            entity.setPlacementProfile(toEntity(product.getPlacementProfile(), entity));
        }

        return entity;
    }
}
