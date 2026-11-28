package fr.billiardplanner.catalogue.infrastructure.persistence;

import fr.billiardplanner.catalogue.domain.EquipmentSpecification;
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
@Table(name = "equipment_specifications", schema = "planner")
public class EquipmentSpecificationEntity {

    @Id
    @Column(name = "product_id")
    private UUID productId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "product_id")
    private EquipmentProductEntity product;

    @Column(name = "length_mm", nullable = false)
    private int lengthMm;

    @Column(name = "width_mm", nullable = false)
    private int widthMm;

    @Column(name = "height_mm")
    private Integer heightMm;

    @Column(name = "playing_length_mm")
    private Integer playingLengthMm;

    @Column(name = "playing_width_mm")
    private Integer playingWidthMm;

    protected EquipmentSpecificationEntity() {
        // Required by JPA
    }

    public EquipmentSpecificationEntity(
            EquipmentProductEntity product,
            int lengthMm,
            int widthMm,
            Integer heightMm,
            Integer playingLengthMm,
            Integer playingWidthMm
    ) {
        this.product = product;
        this.productId = product != null ? product.getId() : null;
        this.lengthMm = lengthMm;
        this.widthMm = widthMm;
        this.heightMm = heightMm;
        this.playingLengthMm = playingLengthMm;
        this.playingWidthMm = playingWidthMm;
    }

    public void updateFrom(EquipmentSpecification spec) {
        this.lengthMm = spec.lengthMm();
        this.widthMm = spec.widthMm();
        this.heightMm = spec.heightMm();
        this.playingLengthMm = spec.playingLengthMm();
        this.playingWidthMm = spec.playingWidthMm();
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

    public int getLengthMm() {
        return lengthMm;
    }

    public int getWidthMm() {
        return widthMm;
    }

    public Integer getHeightMm() {
        return heightMm;
    }

    public Integer getPlayingLengthMm() {
        return playingLengthMm;
    }

    public Integer getPlayingWidthMm() {
        return playingWidthMm;
    }
}
