package fr.billiardplanner.catalogue.infrastructure.persistence;

import fr.billiardplanner.catalogue.domain.EquipmentProduct;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "equipment_products", schema = "planner")
public class EquipmentProductEntity {

    @Id
    private UUID id;

    @Column(name = "category_id", nullable = false)
    private UUID categoryId;

    @Column(name = "is_custom", nullable = false)
    private boolean isCustom;

    @Column(nullable = false, length = 100)
    private String brand;

    @Column(nullable = false, length = 150)
    private String name;

    @OneToOne(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private EquipmentSpecificationEntity specification;

    @OneToOne(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private PlacementProfileEntity placementProfile;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    protected EquipmentProductEntity() {
        // Required by JPA
    }

    public EquipmentProductEntity(
            UUID id,
            UUID categoryId,
            boolean isCustom,
            String brand,
            String name,
            Instant createdAt,
            Instant updatedAt,
            Long version
    ) {
        this.id = id;
        this.categoryId = categoryId;
        this.isCustom = isCustom;
        this.brand = brand;
        this.name = name;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.version = version;
    }

    public void updateFrom(EquipmentProduct product, EquipmentMapper mapper) {
        this.categoryId = product.getCategoryId();
        this.brand = product.getBrand();
        this.name = product.getName();

        Instant newUpdatedAt = product.getUpdatedAt();
        if (newUpdatedAt != null && newUpdatedAt.equals(this.updatedAt)) {
            newUpdatedAt = Instant.now();
        }
        this.updatedAt = newUpdatedAt != null ? newUpdatedAt : Instant.now();

        if (this.specification == null) {
            setSpecification(mapper.toEntity(product.getSpecification(), this));
        } else {
            this.specification.updateFrom(product.getSpecification());
        }

        if (this.placementProfile == null) {
            setPlacementProfile(mapper.toEntity(product.getPlacementProfile(), this));
        } else {
            this.placementProfile.updateFrom(product.getPlacementProfile());
        }
    }

    public void setSpecification(EquipmentSpecificationEntity specification) {
        this.specification = specification;
        if (specification != null) {
            specification.setProduct(this);
        }
    }

    public void setPlacementProfile(PlacementProfileEntity placementProfile) {
        this.placementProfile = placementProfile;
        if (placementProfile != null) {
            placementProfile.setProduct(this);
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public boolean isCustom() {
        return isCustom;
    }

    public String getBrand() {
        return brand;
    }

    public String getName() {
        return name;
    }

    public EquipmentSpecificationEntity getSpecification() {
        return specification;
    }

    public PlacementProfileEntity getPlacementProfile() {
        return placementProfile;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}
