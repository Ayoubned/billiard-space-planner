package fr.billiardplanner.catalogue.application;

import fr.billiardplanner.catalogue.application.dto.EquipmentProductResponse;
import fr.billiardplanner.catalogue.domain.EquipmentCategory;
import fr.billiardplanner.catalogue.domain.EquipmentProduct;
import fr.billiardplanner.catalogue.domain.EquipmentSpecification;
import fr.billiardplanner.catalogue.domain.PlacementProfile;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EquipmentDtoMapperTest {

    @Test
    void shouldMapCompleteProductWithPlayingSurfaceAndClearances() {
        UUID categoryId = UUID.randomUUID();
        EquipmentCategory category = new EquipmentCategory(
                categoryId,
                "ENGLISH_POOL",
                "English Pool",
                3,
                Instant.now(),
                Instant.now()
        );

        EquipmentSpecification spec = new EquipmentSpecification(2120, 1205, 830, 1830, 915);
        PlacementProfile profile = new PlacementProfile(1450, 1450, 1450, 1450);

        EquipmentProduct product = EquipmentProduct.createGlobal(
                categoryId,
                "Rasson",
                "Apollo",
                spec,
                profile,
                Instant.now()
        );

        EquipmentProductResponse response = EquipmentApplicationService.toResponse(product, category);

        assertEquals(product.getId(), response.id());
        assertEquals("ENGLISH_POOL", response.category().code());
        assertEquals("English Pool", response.category().name());
        assertEquals("Rasson", response.brand());
        assertEquals("Apollo", response.name());
        assertFalse(response.isCustom());

        assertEquals(2120, response.outer().lengthMm());
        assertEquals(1205, response.outer().widthMm());
        assertEquals(830, response.outer().heightMm());

        assertNotNull(response.playingSurface());
        assertEquals(1830, response.playingSurface().lengthMm());
        assertEquals(915, response.playingSurface().widthMm());

        assertEquals(1450, response.clearances().frontMm());
        assertEquals(1450, response.clearances().backMm());
        assertEquals(1450, response.clearances().leftMm());
        assertEquals(1450, response.clearances().rightMm());
    }

    @Test
    void shouldMapProductWithNullPlayingSurfaceAsNullObject() {
        UUID categoryId = UUID.randomUUID();
        EquipmentCategory category = new EquipmentCategory(
                categoryId,
                "BABYFOOT",
                "Babyfoot",
                5,
                Instant.now(),
                Instant.now()
        );

        EquipmentSpecification spec = new EquipmentSpecification(1500, 1000, 950, null, null);
        PlacementProfile profile = new PlacementProfile(500, 500, 800, 800);

        EquipmentProduct product = EquipmentProduct.createGlobal(
                categoryId,
                "Bonzini",
                "B90",
                spec,
                profile,
                Instant.now()
        );

        EquipmentProductResponse response = EquipmentApplicationService.toResponse(product, category);

        assertNull(response.playingSurface(), "playingSurface must be null when table has no playing surface");
        assertEquals(1500, response.outer().lengthMm());
        assertEquals(1000, response.outer().widthMm());
        assertEquals(950, response.outer().heightMm());
        assertEquals(500, response.clearances().frontMm());
        assertEquals(800, response.clearances().leftMm());
    }

    @Test
    void shouldMapProductWithNullHeightAndExposeNullHeightInOuterDimensions() {
        UUID categoryId = UUID.randomUUID();
        EquipmentCategory category = new EquipmentCategory(
                categoryId,
                "AMERICAN_POOL",
                "American Pool",
                1,
                Instant.now(),
                Instant.now()
        );

        EquipmentSpecification spec = new EquipmentSpecification(2310, 1320, null, 1980, 990);
        PlacementProfile profile = new PlacementProfile(1500, 1500, 1500, 1500);

        EquipmentProduct product = EquipmentProduct.createGlobal(
                categoryId,
                "Generic",
                "Pool table 7 ft (231 x 132)",
                spec,
                profile,
                Instant.now()
        );

        EquipmentProductResponse response = EquipmentApplicationService.toResponse(product, category);

        assertNull(response.outer().heightMm(), "heightMm must be null when unknown");
        assertEquals(2310, response.outer().lengthMm());
        assertEquals(1320, response.outer().widthMm());
        assertNotNull(response.playingSurface());
        assertEquals(1980, response.playingSurface().lengthMm());
        assertEquals(990, response.playingSurface().widthMm());
    }

    @Test
    void shouldFallbackGracefullyWhenCategoryIsNull() {
        EquipmentSpecification spec = new EquipmentSpecification(2140, 1200, 860, 1900, 990);
        PlacementProfile profile = new PlacementProfile(1500, 1500, 1500, 1500);

        EquipmentProduct product = EquipmentProduct.createCustom(
                UUID.randomUUID(),
                "Generic",
                "Convertible pool table",
                spec,
                profile,
                Instant.now()
        );

        EquipmentProductResponse response = EquipmentApplicationService.toResponse(product, null);

        assertTrue(response.isCustom());
        assertEquals("UNKNOWN", response.category().code());
        assertEquals("Unknown", response.category().name());
    }
}
