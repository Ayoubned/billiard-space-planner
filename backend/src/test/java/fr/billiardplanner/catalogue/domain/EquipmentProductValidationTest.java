package fr.billiardplanner.catalogue.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EquipmentProductValidationTest {

    private final UUID categoryId = UUID.randomUUID();
    private final Instant now = Instant.now();

    private EquipmentSpecification validSpec() {
        return new EquipmentSpecification(2120, 1205, 830, 1830, 915);
    }

    private PlacementProfile validProfile() {
        return new PlacementProfile(1450, 1450, 1450, 1450);
    }

    @Test
    void shouldTrimBrandAndNameOnCreateCustom() {
        EquipmentProduct product = EquipmentProduct.createCustom(
                categoryId,
                "  Rasson  ",
                "  Custom Apollo  ",
                validSpec(),
                validProfile(),
                now
        );

        assertTrue(product.isCustom());
        assertEquals("Rasson", product.getBrand());
        assertEquals("Custom Apollo", product.getName());
    }

    @Test
    void shouldRejectBlankBrandAndNameAfterTrimming() {
        assertThrows(IllegalArgumentException.class, () -> EquipmentProduct.createCustom(
                categoryId, "   ", "Valid Name", validSpec(), validProfile(), now));

        assertThrows(IllegalArgumentException.class, () -> EquipmentProduct.createCustom(
                categoryId, "Valid Brand", "   ", validSpec(), validProfile(), now));
    }

    @Test
    void shouldRejectBrandOrNameExceedingMaxLength() {
        String tooLongBrand = "A".repeat(101);
        String tooLongName = "B".repeat(151);

        assertThrows(IllegalArgumentException.class, () -> EquipmentProduct.createCustom(
                categoryId, tooLongBrand, "Valid Name", validSpec(), validProfile(), now));

        assertThrows(IllegalArgumentException.class, () -> EquipmentProduct.createCustom(
                categoryId, "Valid Brand", tooLongName, validSpec(), validProfile(), now));
    }

    @Test
    void shouldEnforceOuterDimensionWriteBoundsOnCreateAndUpdate() {
        // Outer length < 300
        assertThrows(IllegalArgumentException.class, () -> EquipmentProduct.createCustom(
                categoryId, "Brand", "Name",
                new EquipmentSpecification(299, 1000, null, null, null), validProfile(), now));

        // Outer length > 6000
        assertThrows(IllegalArgumentException.class, () -> EquipmentProduct.createCustom(
                categoryId, "Brand", "Name",
                new EquipmentSpecification(6001, 1000, null, null, null), validProfile(), now));

        // Outer width < 300
        assertThrows(IllegalArgumentException.class, () -> EquipmentProduct.createCustom(
                categoryId, "Brand", "Name",
                new EquipmentSpecification(1000, 299, null, null, null), validProfile(), now));

        // Outer width > 6000
        assertThrows(IllegalArgumentException.class, () -> EquipmentProduct.createCustom(
                categoryId, "Brand", "Name",
                new EquipmentSpecification(1000, 6001, null, null, null), validProfile(), now));

        // Height > 3000
        assertThrows(IllegalArgumentException.class, () -> EquipmentProduct.createCustom(
                categoryId, "Brand", "Name",
                new EquipmentSpecification(1000, 1000, 3001, null, null), validProfile(), now));
    }

    @Test
    void shouldEnforceClearanceWriteBoundsOnCreate() {
        assertThrows(IllegalArgumentException.class, () -> EquipmentProduct.createCustom(
                categoryId, "Brand", "Name", validSpec(),
                new PlacementProfile(5001, 1000, 1000, 1000), now));

        assertThrows(IllegalArgumentException.class, () -> EquipmentProduct.createCustom(
                categoryId, "Brand", "Name", validSpec(),
                new PlacementProfile(1000, 1000, 1000, 5001), now));
    }

    @Test
    void shouldAllowReconstitutingOutsideWriteBounds() {
        // Reconstitute must NOT enforce the 300..6000 / 1..3000 / 0..5000 write bounds
        assertDoesNotThrow(() -> EquipmentProduct.reconstitute(
                UUID.randomUUID(),
                categoryId,
                false,
                "Brand",
                "Oversized Legacy Item",
                new EquipmentSpecification(250, 250, 3500, null, null),
                new PlacementProfile(6000, 6000, 6000, 6000),
                now,
                now,
                0L
        ));
    }

    @Test
    void shouldRejectUpdateOnSeededItem() {
        EquipmentProduct seeded = EquipmentProduct.createGlobal(
                categoryId, "Rasson", "Apollo", validSpec(), validProfile(), now);

        assertThrows(SeededEquipmentModificationException.class, () -> seeded.update(
                categoryId, "Rasson", "Modified", validSpec(), validProfile(), 0L, now.plusSeconds(5)));
    }
}
