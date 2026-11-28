package fr.billiardplanner.catalogue.api;

import fr.billiardplanner.catalogue.application.EquipmentApplicationService;
import fr.billiardplanner.catalogue.application.EquipmentNotFoundException;
import fr.billiardplanner.catalogue.application.dto.*;
import fr.billiardplanner.catalogue.domain.SeededEquipmentModificationException;
import fr.billiardplanner.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EquipmentController.class)
@Import(GlobalExceptionHandler.class)
class EquipmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EquipmentApplicationService equipmentService;

    @Test
    void shouldReturnCategories() throws Exception {
        when(equipmentService.getCategories()).thenReturn(List.of(
                new EquipmentCategoryResponse("AMERICAN_POOL", "American Pool", 1),
                new EquipmentCategoryResponse("CAROM", "French Billiard / Carom", 2),
                new EquipmentCategoryResponse("ENGLISH_POOL", "English Pool", 3),
                new EquipmentCategoryResponse("SNOOKER", "Snooker", 4),
                new EquipmentCategoryResponse("BABYFOOT", "Babyfoot", 5)
        ));

        mockMvc.perform(get("/api/v1/equipment/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].code").value("AMERICAN_POOL"))
                .andExpect(jsonPath("$[0].sortOrder").value(1));
    }

    @Test
    void shouldReturnEquipmentPageAndAssertIsCustomFieldName() throws Exception {
        UUID prodId = UUID.randomUUID();
        EquipmentProductResponse product = new EquipmentProductResponse(
                prodId,
                new EquipmentCategorySummary("ENGLISH_POOL", "English Pool"),
                "Rasson",
                "Apollo",
                false,
                new EquipmentOuterDimensions(2120, 1205, 830),
                new EquipmentPlayingSurface(1830, 915),
                new EquipmentClearances(1450, 1450, 1450, 1450),
                0L
        );

        when(equipmentService.list(any())).thenReturn(
                new EquipmentPageResult(List.of(product), 1, 1, 0, 20)
        );

        mockMvc.perform(get("/api/v1/equipment"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].name").value("Apollo"))
                .andExpect(jsonPath("$.items[0].isCustom").value(false));
    }

    @Test
    void shouldRejectInvalidPaginationParameters() throws Exception {
        mockMvc.perform(get("/api/v1/equipment").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/v1/equipment").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void shouldGetProductByIdWithNullPlayingSurfaceForBabyfoot() throws Exception {
        UUID prodId = UUID.randomUUID();
        EquipmentProductResponse product = new EquipmentProductResponse(
                prodId,
                new EquipmentCategorySummary("BABYFOOT", "Babyfoot"),
                "Bonzini",
                "B90",
                false,
                new EquipmentOuterDimensions(1500, 1000, 950),
                null, // null playing surface
                new EquipmentClearances(500, 500, 800, 800),
                0L
        );

        when(equipmentService.getById(prodId)).thenReturn(product);

        mockMvc.perform(get("/api/v1/equipment/{id}", prodId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(prodId.toString()))
                .andExpect(jsonPath("$.name").value("B90"))
                .andExpect(jsonPath("$.outer.lengthMm").value(1500))
                .andExpect(jsonPath("$.outer.widthMm").value(1000))
                .andExpect(jsonPath("$.outer.heightMm").value(950))
                .andExpect(jsonPath("$.playingSurface").value(nullValue()))
                .andExpect(jsonPath("$.clearances.frontMm").value(500))
                .andExpect(jsonPath("$.clearances.leftMm").value(800));
    }

    @Test
    void shouldGetProductByIdWithNullHeight() throws Exception {
        UUID prodId = UUID.randomUUID();
        EquipmentProductResponse product = new EquipmentProductResponse(
                prodId,
                new EquipmentCategorySummary("AMERICAN_POOL", "American Pool"),
                "Generic",
                "Pool table 7 ft (231 x 132)",
                false,
                new EquipmentOuterDimensions(2310, 1320, null),
                new EquipmentPlayingSurface(1980, 990),
                new EquipmentClearances(1500, 1500, 1500, 1500),
                0L
        );

        when(equipmentService.getById(prodId)).thenReturn(product);

        mockMvc.perform(get("/api/v1/equipment/{id}", prodId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(prodId.toString()))
                .andExpect(jsonPath("$.outer.lengthMm").value(2310))
                .andExpect(jsonPath("$.outer.widthMm").value(1320))
                .andExpect(jsonPath("$.outer.heightMm").value(nullValue()))
                .andExpect(jsonPath("$.playingSurface.lengthMm").value(1980))
                .andExpect(jsonPath("$.playingSurface.widthMm").value(990));
    }

    @Test
    void shouldReturn404WhenProductNotFound() throws Exception {
        UUID randomId = UUID.randomUUID();
        when(equipmentService.getById(randomId)).thenThrow(new EquipmentNotFoundException(randomId));

        mockMvc.perform(get("/api/v1/equipment/{id}", randomId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value(containsString(randomId.toString())));
    }

    @Test
    void shouldReturn400ForMalformedUUID() throws Exception {
        mockMvc.perform(get("/api/v1/equipment/not-a-valid-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldCreateCustomEquipmentAndReturn201WithLocation() throws Exception {
        UUID createdId = UUID.randomUUID();
        EquipmentProductResponse response = new EquipmentProductResponse(
                createdId,
                new EquipmentCategorySummary("AMERICAN_POOL", "American Pool"),
                "CustomMaker",
                "My Custom Table",
                true,
                new EquipmentOuterDimensions(2400, 1350, 820),
                new EquipmentPlayingSurface(2100, 1050),
                new EquipmentClearances(1500, 1500, 1400, 1400),
                0L
        );
        when(equipmentService.create(any())).thenReturn(response);

        String body = """
                {
                    "categoryCode": "AMERICAN_POOL",
                    "brand": "CustomMaker",
                    "name": "My Custom Table",
                    "outer": { "lengthMm": 2400, "widthMm": 1350, "heightMm": 820 },
                    "playingSurface": { "lengthMm": 2100, "widthMm": 1050 },
                    "clearances": { "frontMm": 1500, "backMm": 1500, "leftMm": 1400, "rightMm": 1400 }
                }
                """;

        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/equipment/" + createdId))
                .andExpect(jsonPath("$.id").value(createdId.toString()))
                .andExpect(jsonPath("$.isCustom").value(true));
    }

    @Test
    void shouldReturn400WithFieldErrorsOnInvalidCreateRequest() throws Exception {
        String body = """
                {
                    "categoryCode": "AMERICAN_POOL",
                    "brand": "  ",
                    "name": "Table",
                    "outer": { "lengthMm": 200, "widthMm": 1350 },
                    "playingSurface": { "lengthMm": 1800 },
                    "clearances": { "frontMm": -1, "backMm": 1500, "leftMm": 1400, "rightMm": 1400 }
                }
                """;

        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.brand").exists())
                .andExpect(jsonPath("$.errors['outer.lengthMm']").exists())
                .andExpect(jsonPath("$.errors['clearances.frontMm']").exists());
    }

    @Test
    void shouldReturn400ForMalformedOrEmptyJsonBody() throws Exception {
        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ bad json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void shouldReturn403WhenUpdatingSeededItem() throws Exception {
        UUID seededId = UUID.randomUUID();
        when(equipmentService.update(eq(seededId), any()))
                .thenThrow(new SeededEquipmentModificationException("Seeded equipment cannot be modified"));

        String body = """
                {
                    "categoryCode": "ENGLISH_POOL",
                    "brand": "Rasson",
                    "name": "Apollo",
                    "outer": { "lengthMm": 2120, "widthMm": 1205, "heightMm": 830 },
                    "clearances": { "frontMm": 1450, "backMm": 1450, "leftMm": 1450, "rightMm": 1450 },
                    "version": 0
                }
                """;

        mockMvc.perform(put("/api/v1/equipment/{id}", seededId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value("Seeded equipment cannot be modified"));
    }

    @Test
    void shouldReturn409OnStaleVersionUpdate() throws Exception {
        UUID id = UUID.randomUUID();
        when(equipmentService.update(eq(id), any()))
                .thenThrow(new ObjectOptimisticLockingFailureException("Equipment", id));

        String body = """
                {
                    "categoryCode": "ENGLISH_POOL",
                    "brand": "Custom",
                    "name": "Table",
                    "outer": { "lengthMm": 2120, "widthMm": 1205 },
                    "clearances": { "frontMm": 1450, "backMm": 1450, "leftMm": 1450, "rightMm": 1450 },
                    "version": 0
                }
                """;

        mockMvc.perform(put("/api/v1/equipment/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void shouldReturn204OnDeleteCustomItem() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/equipment/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturn403WhenDeletingSeededItem() throws Exception {
        UUID seededId = UUID.randomUUID();
        doThrow(new SeededEquipmentModificationException("Seeded equipment cannot be deleted"))
                .when(equipmentService).delete(seededId);

        mockMvc.perform(delete("/api/v1/equipment/{id}", seededId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }
}
