package fr.billiardplanner.catalogue.infrastructure.persistence;

import fr.billiardplanner.catalogue.domain.PlacementProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "placement_profiles", schema = "planner")
public class PlacementProfileEntity {

    @Id
    @Column(name = "product_id")
    private UUID productId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "product_id")
    private EquipmentProductEntity product;

    @Column(name = "clearance_front_mm", nullable = false)
    private int clearanceFrontMm;

    @Column(name = "clearance_back_mm", nullable = false)
    private int clearanceBackMm;

    @Column(name = "clearance_left_mm", nullable = false)
    private int clearanceLeftMm;

    @Column(name = "clearance_right_mm", nullable = false)
    private int clearanceRightMm;

    protected PlacementProfileEntity() {
        // Required by JPA
    }

    public PlacementProfileEntity(
            EquipmentProductEntity product,
            int clearanceFrontMm,
            int clearanceBackMm,
            int clearanceLeftMm,
            int clearanceRightMm
    ) {
        this.product = product;
        this.productId = product != null ? product.getId() : null;
        this.clearanceFrontMm = clearanceFrontMm;
        this.clearanceBackMm = clearanceBackMm;
        this.clearanceLeftMm = clearanceLeftMm;
        this.clearanceRightMm = clearanceRightMm;
    }

    public void updateFrom(PlacementProfile profile) {
        this.clearanceFrontMm = profile.clearanceFrontMm();
        this.clearanceBackMm = profile.clearanceBackMm();
        this.clearanceLeftMm = profile.clearanceLeftMm();
        this.clearanceRightMm = profile.clearanceRightMm();
    }

    public UUID getProductId() {
        return productId;
    }

    public EquipmentProductEntity getProduct() {
        return product;
    }

    public void setProduct(EquipmentProductEntity product) {
        this.product = product;
        this.productId = product != null ? product.getId() : null;
    }

    public int getClearanceFrontMm() {
        return clearanceFrontMm;
    }

    public int getClearanceBackMm() {
        return clearanceBackMm;
    }

    public int getClearanceLeftMm() {
        return clearanceLeftMm;
    }

    public int getClearanceRightMm() {
        return clearanceRightMm;
    }
}
