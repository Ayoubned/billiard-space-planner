package fr.billiardplanner.catalogue.infrastructure.persistence;

import fr.billiardplanner.catalogue.domain.EquipmentCategory;
import fr.billiardplanner.catalogue.domain.EquipmentCategoryRepository;
import fr.billiardplanner.catalogue.domain.EquipmentProduct;
import fr.billiardplanner.catalogue.domain.EquipmentProductRepository;
import fr.billiardplanner.catalogue.domain.EquipmentSpecification;
import fr.billiardplanner.catalogue.domain.PlacementProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class EquipmentRepositoryIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>(
                    DockerImageName
                            .parse("postgis/postgis:17-3.7")
                            .asCompatibleSubstituteFor("postgres")
            )
                    .withDatabaseName("billiard_test")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private EquipmentCategoryRepository categoryRepository;

    @Autowired
    private EquipmentProductRepository productRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanUpNonSeededProducts() {
        jdbcTemplate.update("""
            DELETE FROM planner.equipment_products
            WHERE id NOT IN (
                '22222222-0000-0000-0000-000000000001',
                '22222222-0000-0000-0000-000000000002',
                '22222222-0000-0000-0000-000000000003',
                '22222222-0000-0000-0000-000000000004',
                '22222222-0000-0000-0000-000000000005',
                '22222222-0000-0000-0000-000000000006',
                '22222222-0000-0000-0000-000000000007'
            )
            """);
    }

    @Test
    void shouldApplyMigrationsAndLoadSeedCategories() {
        List<EquipmentCategory> categories = categoryRepository.findAll();

        assertEquals(5, categories.size());

        List<String> codes = categories.stream().map(EquipmentCategory::getCode).toList();
        assertTrue(codes.containsAll(List.of("AMERICAN_POOL", "CAROM", "ENGLISH_POOL", "SNOOKER", "BABYFOOT")));

        EquipmentCategory americanPool = categoryRepository.findByCode("AMERICAN_POOL").orElseThrow();
        assertEquals(UUID.fromString("11111111-0000-0000-0000-000000000001"), americanPool.getId());
        assertEquals("American Pool", americanPool.getName());
        assertEquals(1, americanPool.getSortOrder());
    }

    @Test
    void shouldLoadSeededProductsWithSpecificationsAndPlacementProfiles() {
        // Assert total seeded products is exactly 7
        Integer totalProducts = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM planner.equipment_products", Integer.class);
        assertEquals(7, totalProducts);

        // Carom (2) and Snooker (4) have no products
        Integer caromProducts = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM planner.equipment_products WHERE category_id = '11111111-0000-0000-0000-000000000002'", Integer.class);
        assertEquals(0, caromProducts);

        Integer snookerProducts = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM planner.equipment_products WHERE category_id = '11111111-0000-0000-0000-000000000004'", Integer.class);
        assertEquals(0, snookerProducts);

        // Product 1: Pool table 7 ft (231 x 132) (null height, populated playing surface)
        UUID p1Id = UUID.fromString("22222222-0000-0000-0000-000000000001");
        EquipmentProduct p1 = productRepository.findById(p1Id).orElseThrow();
        assertEquals("Generic", p1.getBrand());
        assertEquals("Pool table 7 ft (231 x 132)", p1.getName());
        assertFalse(p1.isCustom());
        assertEquals(2310, p1.getSpecification().lengthMm());
        assertEquals(1320, p1.getSpecification().widthMm());
        assertNull(p1.getSpecification().heightMm());
        assertEquals(1980, p1.getSpecification().playingLengthMm());
        assertEquals(990, p1.getSpecification().playingWidthMm());
        assertEquals(1500, p1.getPlacementProfile().clearanceFrontMm());
        assertEquals(1500, p1.getPlacementProfile().clearanceBackMm());
        assertEquals(1500, p1.getPlacementProfile().clearanceLeftMm());
        assertEquals(1500, p1.getPlacementProfile().clearanceRightMm());

        // Product 4: Rasson Apollo
        UUID apolloId = UUID.fromString("22222222-0000-0000-0000-000000000004");
        EquipmentProduct apollo = productRepository.findById(apolloId).orElseThrow();
        assertEquals("Rasson", apollo.getBrand());
        assertEquals("Apollo", apollo.getName());
        assertEquals(2120, apollo.getSpecification().lengthMm());
        assertEquals(1205, apollo.getSpecification().widthMm());
        assertEquals(830, apollo.getSpecification().heightMm());
        assertEquals(1830, apollo.getSpecification().playingLengthMm());
        assertEquals(915, apollo.getSpecification().playingWidthMm());
        assertEquals(1450, apollo.getPlacementProfile().clearanceFrontMm());
        assertEquals(1450, apollo.getPlacementProfile().clearanceLeftMm());

        // Product 7: Bonzini B90 (Babyfoot - null playing surface)
        UUID bonziniId = UUID.fromString("22222222-0000-0000-0000-000000000007");
        EquipmentProduct bonzini = productRepository.findById(bonziniId).orElseThrow();
        assertEquals("Bonzini", bonzini.getBrand());
        assertEquals("B90", bonzini.getName());
        assertEquals(1500, bonzini.getSpecification().lengthMm());
        assertEquals(1000, bonzini.getSpecification().widthMm());
        assertEquals(950, bonzini.getSpecification().heightMm());
        assertNull(bonzini.getSpecification().playingLengthMm());
        assertNull(bonzini.getSpecification().playingWidthMm());
        assertEquals(500, bonzini.getPlacementProfile().clearanceFrontMm());
        assertEquals(500, bonzini.getPlacementProfile().clearanceBackMm());
        assertEquals(800, bonzini.getPlacementProfile().clearanceLeftMm());
        assertEquals(800, bonzini.getPlacementProfile().clearanceRightMm());
    }

    @Test
    void shouldRoundTripSaveAndRetrieveProductWithSpecificationAndProfile() {
        UUID categoryId = UUID.fromString("11111111-0000-0000-0000-000000000001");
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);

        EquipmentSpecification spec = new EquipmentSpecification(2600, 1400, 800, 2300, 1150);
        PlacementProfile profile = new PlacementProfile(1500, 1500, 1450, 1450);

        EquipmentProduct product = EquipmentProduct.createCustom(
                categoryId,
                "Custom Maker",
                "Custom Tournament 8ft",
                spec,
                profile,
                now
        );

        EquipmentProduct saved = productRepository.save(product);

        assertNotNull(saved.getId());
        assertEquals(0L, saved.getVersion());
        assertTrue(saved.isCustom());

        EquipmentProduct retrieved = productRepository.findById(saved.getId()).orElseThrow();
        assertEquals(saved.getId(), retrieved.getId());
        assertEquals("Custom Maker", retrieved.getBrand());
        assertEquals("Custom Tournament 8ft", retrieved.getName());
        assertTrue(retrieved.isCustom());
        assertEquals(0L, retrieved.getVersion());

        assertEquals(2600, retrieved.getSpecification().lengthMm());
        assertEquals(800, retrieved.getSpecification().heightMm());
        assertEquals(2300, retrieved.getSpecification().playingLengthMm());
        assertEquals(1150, retrieved.getSpecification().playingWidthMm());
        assertEquals(1450, retrieved.getPlacementProfile().clearanceLeftMm());
    }

    @Test
    void shouldRoundTripProductWithNullHeightAndNullPlayingSurface() {
        UUID categoryId = UUID.fromString("11111111-0000-0000-0000-000000000005");
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);

        EquipmentSpecification spec = new EquipmentSpecification(1500, 1100, null, null, null);
        PlacementProfile profile = new PlacementProfile(500, 500, 800, 800);

        EquipmentProduct product = EquipmentProduct.createGlobal(
                categoryId,
                "Generic",
                "Foosball Roundtrip Test",
                spec,
                profile,
                now
        );

        EquipmentProduct saved = productRepository.save(product);

        assertNotNull(saved.getId());
        assertNull(saved.getSpecification().heightMm());
        assertNull(saved.getSpecification().playingLengthMm());
        assertNull(saved.getSpecification().playingWidthMm());

        EquipmentProduct retrieved = productRepository.findById(saved.getId()).orElseThrow();
        assertEquals(1500, retrieved.getSpecification().lengthMm());
        assertEquals(1100, retrieved.getSpecification().widthMm());
        assertNull(retrieved.getSpecification().heightMm());
        assertNull(retrieved.getSpecification().playingLengthMm());
        assertNull(retrieved.getSpecification().playingWidthMm());
        assertEquals(500, retrieved.getPlacementProfile().clearanceFrontMm());
        assertEquals(800, retrieved.getPlacementProfile().clearanceLeftMm());
    }

    @Test
    void shouldBumpProductVersionWhenOnlyChildPlacementProfileChanges() {
        UUID categoryId = UUID.fromString("11111111-0000-0000-0000-000000000001");
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);

        EquipmentProduct product = EquipmentProduct.createGlobal(
                categoryId,
                "Version Test Brand",
                "Version Test Table",
                new EquipmentSpecification(2500, 1300, 800, 2200, 1100),
                new PlacementProfile(1400, 1400, 1400, 1400),
                now
        );

        EquipmentProduct saved = productRepository.save(product);
        Long initialVersion = saved.getVersion();
        assertNotNull(initialVersion);

        // Update ONLY clearance in placement profile
        PlacementProfile updatedProfile = new PlacementProfile(1700, 1400, 1400, 1400);
        saved.updatePlacementProfile(updatedProfile, now.plusSeconds(10));

        EquipmentProduct updated = productRepository.save(saved);

        assertTrue(updated.getVersion() > initialVersion,
                "Expected product version to increase after child profile update, was: " + updated.getVersion());
        assertEquals(initialVersion + 1, updated.getVersion());

        EquipmentProduct reloaded = productRepository.findById(saved.getId()).orElseThrow();
        assertEquals(updated.getVersion(), reloaded.getVersion());
        assertEquals(1700, reloaded.getPlacementProfile().clearanceFrontMm());
    }

    @Test
    void shouldFailWhenSavingProductWithStaleVersion() {
        UUID categoryId = UUID.fromString("11111111-0000-0000-0000-000000000001");
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);

        EquipmentProduct product = EquipmentProduct.createGlobal(
                categoryId,
                "Lock Test Brand",
                "Lock Test Table",
                new EquipmentSpecification(2500, 1300, 800, 2200, 1100),
                new PlacementProfile(1400, 1400, 1400, 1400),
                now
        );

        EquipmentProduct initial = productRepository.save(product);
        Long v0 = initial.getVersion();

        // Increment version to v1
        initial.updatePlacementProfile(new PlacementProfile(1500, 1500, 1500, 1500), now.plusSeconds(5));
        EquipmentProduct v1Product = productRepository.save(initial);
        assertEquals(v0 + 1, v1Product.getVersion());

        // Attempt to save with stale version v0
        EquipmentProduct staleInstance = EquipmentProduct.reconstitute(
                v1Product.getId(),
                v1Product.getCategoryId(),
                v1Product.isCustom(),
                "Stale Name Update",
                v1Product.getName(),
                v1Product.getSpecification(),
                v1Product.getPlacementProfile(),
                v1Product.getCreatedAt(),
                now.plusSeconds(10),
                v0
        );

        assertThrows(ObjectOptimisticLockingFailureException.class, () -> productRepository.save(staleInstance));
    }

    // =========================================================================
    // Native SQL DB CHECK Constraint Tests
    // =========================================================================

    @Test
    void shouldRejectBlankBrandOrNameViaDbCheck() {
        UUID catId = UUID.fromString("11111111-0000-0000-0000-000000000001");

        // Blank brand -> violates chk_equipment_products_brand_not_blank
        assertThrows(DataIntegrityViolationException.class, () -> {
            jdbcTemplate.update("""
                INSERT INTO planner.equipment_products (
                    id, category_id, is_custom, brand, name, created_at, updated_at
                ) VALUES (?, ?, FALSE, '   ', 'Valid Name', now(), now())
                """, UUID.randomUUID(), catId);
        });

        // Blank name -> violates chk_equipment_products_name_not_blank
        assertThrows(DataIntegrityViolationException.class, () -> {
            jdbcTemplate.update("""
                INSERT INTO planner.equipment_products (
                    id, category_id, is_custom, brand, name, created_at, updated_at
                ) VALUES (?, ?, FALSE, 'Valid Brand', '   ', now(), now())
                """, UUID.randomUUID(), catId);
        });
    }

    @Test
    void shouldRejectInvalidSpecificationDimensionsViaDbCheck() {
        UUID catId = UUID.fromString("11111111-0000-0000-0000-000000000001");
        UUID prodId1 = UUID.randomUUID();
        UUID prodId2 = UUID.randomUUID();

        jdbcTemplate.update("""
            INSERT INTO planner.equipment_products (
                id, category_id, is_custom, brand, name, created_at, updated_at
            ) VALUES (?, ?, FALSE, 'Brand', 'Spec Test 1', now(), now())
            """, prodId1, catId);

        jdbcTemplate.update("""
            INSERT INTO planner.equipment_products (
                id, category_id, is_custom, brand, name, created_at, updated_at
            ) VALUES (?, ?, FALSE, 'Brand', 'Spec Test 2', now(), now())
            """, prodId2, catId);

        // Zero length -> violates chk_equipment_specifications_dimensions
        assertThrows(DataIntegrityViolationException.class, () -> {
            jdbcTemplate.update("""
                INSERT INTO planner.equipment_specifications (
                    product_id, length_mm, width_mm, height_mm, playing_length_mm, playing_width_mm
                ) VALUES (?, 0, 1400, 800, 2200, 1100)
                """, prodId1);
        });

        // Playing length exceeds total length -> violates chk_equipment_specifications_playing_dimensions
        assertThrows(DataIntegrityViolationException.class, () -> {
            jdbcTemplate.update("""
                INSERT INTO planner.equipment_specifications (
                    product_id, length_mm, width_mm, height_mm, playing_length_mm, playing_width_mm
                ) VALUES (?, 2000, 1400, 800, 2500, 1100)
                """, prodId2);
        });
    }

    @Test
    void shouldRejectExactlyOnePlayingDimensionViaDbCheck() {
        UUID catId = UUID.fromString("11111111-0000-0000-0000-000000000001");
        UUID prodId1 = UUID.randomUUID();
        UUID prodId2 = UUID.randomUUID();

        jdbcTemplate.update("""
            INSERT INTO planner.equipment_products (
                id, category_id, is_custom, brand, name, created_at, updated_at
            ) VALUES (?, ?, FALSE, 'Brand', 'Presence Test 1', now(), now())
            """, prodId1, catId);

        jdbcTemplate.update("""
            INSERT INTO planner.equipment_products (
                id, category_id, is_custom, brand, name, created_at, updated_at
            ) VALUES (?, ?, FALSE, 'Brand', 'Presence Test 2', now(), now())
            """, prodId2, catId);

        // playing_length present, playing_width NULL -> violates chk_equipment_specifications_playing_presence
        assertThrows(DataIntegrityViolationException.class, () -> {
            jdbcTemplate.update("""
                INSERT INTO planner.equipment_specifications (
                    product_id, length_mm, width_mm, height_mm, playing_length_mm, playing_width_mm
                ) VALUES (?, 2000, 1400, 800, 1800, NULL)
                """, prodId1);
        });

        // playing_length NULL, playing_width present -> violates chk_equipment_specifications_playing_presence
        assertThrows(DataIntegrityViolationException.class, () -> {
            jdbcTemplate.update("""
                INSERT INTO planner.equipment_specifications (
                    product_id, length_mm, width_mm, height_mm, playing_length_mm, playing_width_mm
                ) VALUES (?, 2000, 1400, 800, NULL, 900)
                """, prodId2);
        });
    }

    @Test
    void shouldRejectNegativeClearancesViaDbCheck() {
        UUID catId = UUID.fromString("11111111-0000-0000-0000-000000000001");
        UUID prodId = UUID.randomUUID();

        jdbcTemplate.update("""
            INSERT INTO planner.equipment_products (
                id, category_id, is_custom, brand, name, created_at, updated_at
            ) VALUES (?, ?, FALSE, 'Brand', 'Profile Test', now(), now())
            """, prodId, catId);

        // Negative clearance -> violates chk_placement_profiles_clearances
        assertThrows(DataIntegrityViolationException.class, () -> {
            jdbcTemplate.update("""
                INSERT INTO planner.placement_profiles (
                    product_id, clearance_front_mm, clearance_back_mm, clearance_left_mm, clearance_right_mm
                ) VALUES (?, -100, 1400, 1400, 1400)
                """, prodId);
        });
    }
}
