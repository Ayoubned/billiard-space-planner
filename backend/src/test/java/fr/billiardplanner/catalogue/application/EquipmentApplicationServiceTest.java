package fr.billiardplanner.catalogue.application;

import fr.billiardplanner.catalogue.application.dto.CreateEquipmentCommand;
import fr.billiardplanner.catalogue.application.dto.EquipmentCategoryResponse;
import fr.billiardplanner.catalogue.application.dto.EquipmentPageResult;
import fr.billiardplanner.catalogue.application.dto.EquipmentProductResponse;
import fr.billiardplanner.catalogue.application.dto.ListEquipmentQuery;
import fr.billiardplanner.catalogue.application.dto.UpdateEquipmentCommand;
import fr.billiardplanner.catalogue.domain.EquipmentCategory;
import fr.billiardplanner.catalogue.domain.EquipmentCategoryRepository;
import fr.billiardplanner.catalogue.domain.EquipmentProduct;
import fr.billiardplanner.catalogue.domain.EquipmentProductPage;
import fr.billiardplanner.catalogue.domain.EquipmentProductRepository;
import fr.billiardplanner.catalogue.domain.EquipmentSearchCriteria;
import fr.billiardplanner.catalogue.domain.EquipmentSortField;
import fr.billiardplanner.catalogue.domain.EquipmentSpecification;
import fr.billiardplanner.catalogue.domain.PlacementProfile;
import fr.billiardplanner.catalogue.domain.SeededEquipmentModificationException;
import fr.billiardplanner.catalogue.domain.SortDirection;
import fr.billiardplanner.catalogue.domain.StaleEquipmentVersionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EquipmentApplicationServiceTest {

    private EquipmentProductRepository productRepository;
    private EquipmentCategoryRepository categoryRepository;
    private EquipmentApplicationService service;

    private EquipmentCategory englishPoolCategory;
    private UUID englishPoolId;

    @BeforeEach
    void setUp() {
        productRepository = mock(EquipmentProductRepository.class);
        categoryRepository = mock(EquipmentCategoryRepository.class);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-11-24T12:00:00Z"), ZoneOffset.UTC);
        service = new EquipmentApplicationService(productRepository, categoryRepository, fixedClock);

        englishPoolId = UUID.randomUUID();
        englishPoolCategory = new EquipmentCategory(
                englishPoolId,
                "ENGLISH_POOL",
                "English Pool",
                3,
                Instant.now(),
                Instant.now()
        );
        when(categoryRepository.findAll()).thenReturn(List.of(englishPoolCategory));
        when(categoryRepository.findByCode("ENGLISH_POOL")).thenReturn(Optional.of(englishPoolCategory));
    }

    @Test
    void shouldReturnCategoriesOrdered() {
        List<EquipmentCategoryResponse> categories = service.getCategories();

        assertEquals(1, categories.size());
        assertEquals("ENGLISH_POOL", categories.getFirst().code());
        assertEquals("English Pool", categories.getFirst().name());
        assertEquals(3, categories.getFirst().sortOrder());
    }

    @Test
    void shouldReturnEmptyPageWhenCategoryCodeIsUnknown() {
        ListEquipmentQuery query = new ListEquipmentQuery(
                "UNKNOWN_CODE",
                null,
                null,
                null,
                null,
                0,
                20,
                EquipmentSortField.NAME,
                SortDirection.ASC
        );

        EquipmentPageResult result = service.list(query);

        assertEquals(0, result.totalElements());
        assertEquals(0, result.totalPages());
        assertTrue(result.items().isEmpty());
        verify(productRepository, never()).search(any());
    }

    @Test
    void shouldSearchWithResolvedCategoryIdAndParameters() {
        EquipmentSpecification spec = new EquipmentSpecification(2120, 1205, 830, 1830, 915);
        PlacementProfile profile = new PlacementProfile(1450, 1450, 1450, 1450);
        EquipmentProduct product = EquipmentProduct.createGlobal(
                englishPoolId,
                "Rasson",
                "Apollo",
                spec,
                profile,
                Instant.now()
        );

        when(productRepository.search(any())).thenReturn(
                new EquipmentProductPage(List.of(product), 1, 1, 0, 20)
        );

        ListEquipmentQuery query = new ListEquipmentQuery(
                "ENGLISH_POOL",
                "apollo",
                false,
                2200,
                1300,
                0,
                20,
                EquipmentSortField.NAME,
                SortDirection.ASC
        );

        EquipmentPageResult result = service.list(query);

        assertEquals(1, result.totalElements());
        assertEquals(1, result.items().size());
        assertEquals("Apollo", result.items().getFirst().name());
        assertEquals("ENGLISH_POOL", result.items().getFirst().category().code());

        ArgumentCaptor<EquipmentSearchCriteria> captor = ArgumentCaptor.forClass(EquipmentSearchCriteria.class);
        verify(productRepository).search(captor.capture());
        EquipmentSearchCriteria criteria = captor.getValue();
        assertEquals(englishPoolId, criteria.categoryId());
        assertEquals("apollo", criteria.search());
        assertFalse(criteria.isCustom());
        assertEquals(2200, criteria.maxLengthMm());
        assertEquals(1300, criteria.maxWidthMm());
    }

    @Test
    void shouldThrowWhenProductNotFoundById() {
        UUID randomId = UUID.randomUUID();
        when(productRepository.findById(randomId)).thenReturn(Optional.empty());

        assertThrows(EquipmentNotFoundException.class, () -> service.getById(randomId));
    }

    @Test
    void shouldReturnProductResponseById() {
        UUID prodId = UUID.randomUUID();
        EquipmentSpecification spec = new EquipmentSpecification(2120, 1205, 830, 1830, 915);
        PlacementProfile profile = new PlacementProfile(1450, 1450, 1450, 1450);
        EquipmentProduct product = EquipmentProduct.reconstitute(
                prodId,
                englishPoolId,
                false,
                "Rasson",
                "Apollo",
                spec,
                profile,
                Instant.now(),
                Instant.now(),
                0L
        );

        when(productRepository.findById(prodId)).thenReturn(Optional.of(product));
        when(categoryRepository.findById(englishPoolId)).thenReturn(Optional.of(englishPoolCategory));

        EquipmentProductResponse response = service.getById(prodId);

        assertEquals(prodId, response.id());
        assertEquals("ENGLISH_POOL", response.category().code());
        assertEquals("Apollo", response.name());
        assertEquals(1830, response.playingSurface().lengthMm());
    }

    @Test
    void shouldCreateCustomProduct() {
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CreateEquipmentCommand command = new CreateEquipmentCommand(
                "ENGLISH_POOL", "  Custom Brand  ", "  Custom Table  ",
                2100, 1200, 820, 1800, 900, 1400, 1400, 1400, 1400);

        EquipmentProductResponse response = service.create(command);

        assertTrue(response.isCustom());
        assertEquals("Custom Brand", response.brand());
        assertEquals("Custom Table", response.name());
        assertEquals("ENGLISH_POOL", response.category().code());
    }

    @Test
    void shouldRejectUpdateOnSeededItemWithForbiddenBeforeStaleOrValidation() {
        UUID prodId = UUID.randomUUID();
        EquipmentProduct seeded = EquipmentProduct.reconstitute(
                prodId, englishPoolId, false, "Rasson", "Apollo",
                new EquipmentSpecification(2120, 1205, 830, 1830, 915),
                new PlacementProfile(1450, 1450, 1450, 1450),
                Instant.now(), Instant.now(), 0L);

        when(productRepository.findById(prodId)).thenReturn(Optional.of(seeded));

        UpdateEquipmentCommand command = new UpdateEquipmentCommand(
                "UNKNOWN_CAT", "Brand", "Name",
                2100, 1200, null, null, null, 1400, 1400, 1400, 1400, 999L);

        assertThrows(SeededEquipmentModificationException.class, () -> service.update(prodId, command));
    }

    @Test
    void shouldThrowStaleBeforeValidationWhenVersionMismatchAndInvalidCategory() {
        UUID prodId = UUID.randomUUID();
        EquipmentProduct custom = EquipmentProduct.reconstitute(
                prodId, englishPoolId, true, "Custom", "Table",
                new EquipmentSpecification(2120, 1205, 830, 1830, 915),
                new PlacementProfile(1450, 1450, 1450, 1450),
                Instant.now(), Instant.now(), 1L);

        when(productRepository.findById(prodId)).thenReturn(Optional.of(custom));
        when(categoryRepository.findByCode("UNKNOWN_CAT")).thenReturn(Optional.empty());

        UpdateEquipmentCommand command = new UpdateEquipmentCommand(
                "UNKNOWN_CAT", "Brand", "Name",
                2100, 1200, null, null, null, 1400, 1400, 1400, 1400, 0L);

        assertThrows(StaleEquipmentVersionException.class, () -> service.update(prodId, command));
    }

    @Test
    void shouldRejectDeleteOnSeededItem() {
        UUID prodId = UUID.randomUUID();
        EquipmentProduct seeded = EquipmentProduct.reconstitute(
                prodId, englishPoolId, false, "Rasson", "Apollo",
                new EquipmentSpecification(2120, 1205, 830, 1830, 915),
                new PlacementProfile(1450, 1450, 1450, 1450),
                Instant.now(), Instant.now(), 0L);

        when(productRepository.findById(prodId)).thenReturn(Optional.of(seeded));

        assertThrows(SeededEquipmentModificationException.class, () -> service.delete(prodId));
        verify(productRepository, never()).deleteById(any());
    }
}
