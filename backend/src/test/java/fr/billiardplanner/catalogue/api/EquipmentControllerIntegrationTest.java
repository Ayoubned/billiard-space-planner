package fr.billiardplanner.catalogue.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class EquipmentControllerIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>(
                    DockerImageName
                            .parse("postgis/postgis:17-3.7")
                            .asCompatibleSubstituteFor("postgres")
            )
                    .withDatabaseName("billiard_api_test")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
    void shouldListCategoriesOrderedBySortOrder() throws Exception {
        mockMvc.perform(get("/api/v1/equipment/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].code").value("AMERICAN_POOL"))
                .andExpect(jsonPath("$[0].name").value("American Pool"))
                .andExpect(jsonPath("$[0].sortOrder").value(1))
                .andExpect(jsonPath("$[1].code").value("CAROM"))
                .andExpect(jsonPath("$[1].sortOrder").value(2))
                .andExpect(jsonPath("$[2].code").value("ENGLISH_POOL"))
                .andExpect(jsonPath("$[2].sortOrder").value(3))
                .andExpect(jsonPath("$[3].code").value("SNOOKER"))
                .andExpect(jsonPath("$[3].sortOrder").value(4))
                .andExpect(jsonPath("$[4].code").value("BABYFOOT"))
                .andExpect(jsonPath("$[4].sortOrder").value(5));
    }

    @Test
    void shouldListAllEquipmentWithDefaultSortingAndAssertIsCustom() throws Exception {
        mockMvc.perform(get("/api/v1/equipment"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.items", hasSize(7)))
                // Default sort: name ascending ("Apollo", "B90", ...)
                .andExpect(jsonPath("$.items[0].name").value("Apollo"))
                .andExpect(jsonPath("$.items[1].name").value("B90"))
                .andExpect(jsonPath("$.items[2].name").value("Convertible pool table (214 x 120)"))
                // Assert boolean field name isCustom is present in JSON
                .andExpect(jsonPath("$.items[0].isCustom").value(false));
    }

    @Test
    void shouldFilterByCategoryCode() throws Exception {
        // English pool: Apollo and Ironman
        mockMvc.perform(get("/api/v1/equipment").param("categoryCode", "ENGLISH_POOL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[*].name", containsInAnyOrder("Apollo", "Ironman")));

        // Unknown category code -> empty page
        mockMvc.perform(get("/api/v1/equipment").param("categoryCode", "UNKNOWN_CATEGORY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.items", empty()));
    }

    @Test
    void shouldFilterBySearchTermCaseInsensitive() throws Exception {
        // Search by brand "rasson"
        mockMvc.perform(get("/api/v1/equipment").param("search", "rasson"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[*].brand", everyItem(equalTo("Rasson"))));

        // Search by name "Apollo"
        mockMvc.perform(get("/api/v1/equipment").param("search", "Apollo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].name").value("Apollo"));

        // Search by partial text "convertible"
        mockMvc.perform(get("/api/v1/equipment").param("search", "convertible"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].name").value("Convertible pool table (214 x 120)"));
    }

    @Test
    void shouldFilterBySearchWithEscapedWildcards() throws Exception {
        // Wildcard '%' should be escaped and not act as wildcard
        mockMvc.perform(get("/api/v1/equipment").param("search", "150%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        // Actual text matching table
        mockMvc.perform(get("/api/v1/equipment").param("search", "150 x 110"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].name").value("Foosball table 150 x 110"));
    }

    @Test
    void shouldFilterByIsCustom() throws Exception {
        // Seeded products are is_custom = false
        mockMvc.perform(get("/api/v1/equipment").param("isCustom", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/v1/equipment").param("isCustom", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(7));
    }

    @Test
    void shouldFilterByOuterDimensions() throws Exception {
        // Outer length <= 2130 mm: Apollo (2120), Ironman (2120), Foosball (1500), B90 (1500)
        mockMvc.perform(get("/api/v1/equipment").param("maxLengthMm", "2130"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.items[*].outer.lengthMm", everyItem(lessThanOrEqualTo(2130))));

        // Outer width <= 1100 mm: Foosball (1100), B90 (1000)
        mockMvc.perform(get("/api/v1/equipment").param("maxWidthMm", "1100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[*].outer.widthMm", everyItem(lessThanOrEqualTo(1100))));
    }

    @Test
    void shouldPaginateAndSortEquipment() throws Exception {
        mockMvc.perform(get("/api/v1/equipment")
                        .param("page", "0")
                        .param("size", "3")
                        .param("sortBy", "NAME")
                        .param("direction", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(3)))
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(3))
                .andExpect(jsonPath("$.items[0].name").value("Apollo"))
                .andExpect(jsonPath("$.items[1].name").value("B90"))
                .andExpect(jsonPath("$.items[2].name").value("Convertible pool table (214 x 120)"));

        // Sort by brand descending
        mockMvc.perform(get("/api/v1/equipment")
                        .param("sortBy", "BRAND")
                        .param("direction", "DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].brand").value("Rasson"));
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
    void shouldGetEquipmentByIdWithCompleteDetails() throws Exception {
        UUID apolloId = UUID.fromString("22222222-0000-0000-0000-000000000004");

        mockMvc.perform(get("/api/v1/equipment/{id}", apolloId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(apolloId.toString()))
                .andExpect(jsonPath("$.category.code").value("ENGLISH_POOL"))
                .andExpect(jsonPath("$.category.name").value("English Pool"))
                .andExpect(jsonPath("$.brand").value("Rasson"))
                .andExpect(jsonPath("$.name").value("Apollo"))
                .andExpect(jsonPath("$.isCustom").value(false))
                .andExpect(jsonPath("$.outer.lengthMm").value(2120))
                .andExpect(jsonPath("$.outer.widthMm").value(1205))
                .andExpect(jsonPath("$.outer.heightMm").value(830))
                .andExpect(jsonPath("$.playingSurface.lengthMm").value(1830))
                .andExpect(jsonPath("$.playingSurface.widthMm").value(915))
                .andExpect(jsonPath("$.clearances.frontMm").value(1450))
                .andExpect(jsonPath("$.clearances.backMm").value(1450))
                .andExpect(jsonPath("$.clearances.leftMm").value(1450))
                .andExpect(jsonPath("$.clearances.rightMm").value(1450))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void shouldExposeNullPlayingSurfaceForFoosballTable() throws Exception {
        UUID bonziniId = UUID.fromString("22222222-0000-0000-0000-000000000007");

        mockMvc.perform(get("/api/v1/equipment/{id}", bonziniId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bonziniId.toString()))
                .andExpect(jsonPath("$.name").value("B90"))
                .andExpect(jsonPath("$.outer.lengthMm").value(1500))
                .andExpect(jsonPath("$.outer.widthMm").value(1000))
                .andExpect(jsonPath("$.outer.heightMm").value(950))
                .andExpect(jsonPath("$.playingSurface").value(nullValue()))
                .andExpect(jsonPath("$.clearances.frontMm").value(500))
                .andExpect(jsonPath("$.clearances.leftMm").value(800));
    }

    @Test
    void shouldExposeNullHeightWhenHeightIsUnknown() throws Exception {
        UUID pool7ftId = UUID.fromString("22222222-0000-0000-0000-000000000001");

        mockMvc.perform(get("/api/v1/equipment/{id}", pool7ftId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pool7ftId.toString()))
                .andExpect(jsonPath("$.outer.lengthMm").value(2310))
                .andExpect(jsonPath("$.outer.widthMm").value(1320))
                .andExpect(jsonPath("$.outer.heightMm").value(nullValue()))
                .andExpect(jsonPath("$.playingSurface.lengthMm").value(1980))
                .andExpect(jsonPath("$.playingSurface.widthMm").value(990));
    }

    @Test
    void shouldReturn404WhenEquipmentDoesNotExist() throws Exception {
        UUID unknownId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/equipment/{id}", unknownId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value(containsString(unknownId.toString())));
    }

    @Test
    void shouldReturn400ForMalformedUUID() throws Exception {
        mockMvc.perform(get("/api/v1/equipment/not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    // =========================================================================
    // Write Path Integration Tests (POST / PUT / DELETE)
    // =========================================================================

    private String createCustomEquipmentAndReturnJson(String body) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();
        return result.getResponse().getContentAsString();
    }

    @Test
    void shouldCreateCustomEquipmentAndAppearInGetList() throws Exception {
        // Also test that sending "isCustom": false still creates a custom item (isCustom = true)
        String body = """
                {
                    "categoryCode": "CAROM",
                    "brand": "  Chevillotte  ",
                    "name": "  Custom Carom 280  ",
                    "isCustom": false,
                    "outer": { "lengthMm": 2800, "widthMm": 1520, "heightMm": 780 },
                    "playingSurface": { "lengthMm": 2540, "widthMm": 1270 },
                    "clearances": { "frontMm": 1450, "backMm": 1450, "leftMm": 1450, "rightMm": 1450 }
                }
                """;

        MvcResult createdResult = mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/equipment/")))
                .andExpect(jsonPath("$.isCustom").value(true))
                .andExpect(jsonPath("$.brand").value("Chevillotte"))
                .andExpect(jsonPath("$.name").value("Custom Carom 280"))
                .andExpect(jsonPath("$.category.code").value("CAROM"))
                .andExpect(jsonPath("$.outer.lengthMm").value(2800))
                .andExpect(jsonPath("$.playingSurface.lengthMm").value(2540))
                .andExpect(jsonPath("$.version").value(0))
                .andReturn();

        String createdId = objectMapper.readTree(createdResult.getResponse().getContentAsString()).get("id").asText();

        // Appears in GET /api/v1/equipment
        mockMvc.perform(get("/api/v1/equipment")
                        .param("isCustom", "true")
                        .param("categoryCode", "CAROM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(createdId))
                .andExpect(jsonPath("$.items[0].isCustom").value(true));
    }

    @Test
    void shouldCreateCustomEquipmentWithoutOptionalHeightOrPlayingSurface() throws Exception {
        String body = """
                {
                    "categoryCode": "BABYFOOT",
                    "brand": "CustomFoos",
                    "name": "Custom Minimal Foosball",
                    "outer": { "lengthMm": 1500, "widthMm": 1000 },
                    "clearances": { "frontMm": 500, "backMm": 500, "leftMm": 800, "rightMm": 800 }
                }
                """;

        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.outer.heightMm").value(nullValue()))
                .andExpect(jsonPath("$.playingSurface").value(nullValue()));
    }

    @Test
    void shouldRejectInvalidCreateRequestsWith400() throws Exception {
        // Unknown categoryCode
        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "categoryCode": "UNKNOWN_CAT",
                                    "brand": "Brand",
                                    "name": "Name",
                                    "outer": { "lengthMm": 2000, "widthMm": 1000 },
                                    "clearances": { "frontMm": 1000, "backMm": 1000, "leftMm": 1000, "rightMm": 1000 }
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Playing surface with only one field
        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "categoryCode": "AMERICAN_POOL",
                                    "brand": "Brand",
                                    "name": "Name",
                                    "outer": { "lengthMm": 2000, "widthMm": 1000 },
                                    "playingSurface": { "lengthMm": 1800 },
                                    "clearances": { "frontMm": 1000, "backMm": 1000, "leftMm": 1000, "rightMm": 1000 }
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Playing surface larger than outer dimension
        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "categoryCode": "AMERICAN_POOL",
                                    "brand": "Brand",
                                    "name": "Name",
                                    "outer": { "lengthMm": 2000, "widthMm": 1000 },
                                    "playingSurface": { "lengthMm": 2100, "widthMm": 900 },
                                    "clearances": { "frontMm": 1000, "backMm": 1000, "leftMm": 1000, "rightMm": 1000 }
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Malformed and empty JSON
        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void shouldUpdateCustomEquipmentSequentiallyWithReturnedVersionAndBumpOnSpecOrClearanceChange() throws Exception {
        String createJson = createCustomEquipmentAndReturnJson("""
                {
                    "categoryCode": "AMERICAN_POOL",
                    "brand": "CustomMaker",
                    "name": "Custom Table v0",
                    "outer": { "lengthMm": 2300, "widthMm": 1300, "heightMm": 800 },
                    "playingSurface": { "lengthMm": 1980, "widthMm": 990 },
                    "clearances": { "frontMm": 1500, "backMm": 1500, "leftMm": 1500, "rightMm": 1500 }
                }
                """);
        JsonNode created = objectMapper.readTree(createJson);
        String id = created.get("id").asText();
        long v0 = created.get("version").asLong();

        // First PUT: change only clearance -> version bumps from 0 to 1
        String put1Body = """
                {
                    "categoryCode": "AMERICAN_POOL",
                    "brand": "CustomMaker",
                    "name": "Custom Table v0",
                    "outer": { "lengthMm": 2300, "widthMm": 1300, "heightMm": 800 },
                    "playingSurface": { "lengthMm": 1980, "widthMm": 990 },
                    "clearances": { "frontMm": 1600, "backMm": 1500, "leftMm": 1500, "rightMm": 1500 },
                    "version": %d
                }
                """.formatted(v0);

        MvcResult put1Result = mockMvc.perform(put("/api/v1/equipment/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(put1Body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clearances.frontMm").value(1600))
                .andExpect(jsonPath("$.version").value(v0 + 1))
                .andReturn();

        long v1 = objectMapper.readTree(put1Result.getResponse().getContentAsString()).get("version").asLong();

        // Second PUT using returned version v1: change category & spec -> succeeds, version bumps to 2
        String put2Body = """
                {
                    "categoryCode": "SNOOKER",
                    "brand": "CustomMaker Updated",
                    "name": "Custom Snooker",
                    "outer": { "lengthMm": 2500, "widthMm": 1400, "heightMm": 820 },
                    "clearances": { "frontMm": 1600, "backMm": 1500, "leftMm": 1500, "rightMm": 1500 },
                    "version": %d
                }
                """.formatted(v1);

        mockMvc.perform(put("/api/v1/equipment/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(put2Body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category.code").value("SNOOKER"))
                .andExpect(jsonPath("$.brand").value("CustomMaker Updated"))
                .andExpect(jsonPath("$.playingSurface").value(nullValue()))
                .andExpect(jsonPath("$.version").value(v1 + 1));
    }

    @Test
    void shouldReturn409OnTwoSequentialPutsUsingSameOldVersion() throws Exception {
        String createJson = createCustomEquipmentAndReturnJson("""
                {
                    "categoryCode": "AMERICAN_POOL",
                    "brand": "LockTest",
                    "name": "Lock Table",
                    "outer": { "lengthMm": 2300, "widthMm": 1300 },
                    "clearances": { "frontMm": 1500, "backMm": 1500, "leftMm": 1500, "rightMm": 1500 }
                }
                """);
        String id = objectMapper.readTree(createJson).get("id").asText();

        String bodyWithVersion0 = """
                {
                    "categoryCode": "AMERICAN_POOL",
                    "brand": "LockTest",
                    "name": "Lock Table Updated",
                    "outer": { "lengthMm": 2300, "widthMm": 1300 },
                    "clearances": { "frontMm": 1500, "backMm": 1500, "leftMm": 1500, "rightMm": 1500 },
                    "version": 0
                }
                """;

        // First PUT succeeds (0 -> 1)
        mockMvc.perform(put("/api/v1/equipment/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWithVersion0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));

        // Second PUT with the same old version 0 must fail with 409
        mockMvc.perform(put("/api/v1/equipment/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWithVersion0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void shouldEnforceOrderOfChecksOnPut404Then403Then409Then400() throws Exception {
        String createJson = createCustomEquipmentAndReturnJson("""
                {
                    "categoryCode": "AMERICAN_POOL",
                    "brand": "OrderTest",
                    "name": "Order Table",
                    "outer": { "lengthMm": 2300, "widthMm": 1300 },
                    "clearances": { "frontMm": 1500, "backMm": 1500, "leftMm": 1500, "rightMm": 1500 }
                }
                """);
        String customId = objectMapper.readTree(createJson).get("id").asText();
        String seededApolloId = "22222222-0000-0000-0000-000000000004";
        String unknownId = UUID.randomUUID().toString();

        // Advance custom item to version 1
        mockMvc.perform(put("/api/v1/equipment/{id}", customId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "categoryCode": "AMERICAN_POOL",
                                    "brand": "OrderTest",
                                    "name": "Order Table v1",
                                    "outer": { "lengthMm": 2300, "widthMm": 1300 },
                                    "clearances": { "frontMm": 1500, "backMm": 1500, "leftMm": 1500, "rightMm": 1500 },
                                    "version": 0
                                }
                                """))
                .andExpect(status().isOk());

        String staleWithUnknownCategoryBody = """
                {
                    "categoryCode": "UNKNOWN_CATEGORY",
                    "brand": "Brand",
                    "name": "Name",
                    "outer": { "lengthMm": 2300, "widthMm": 1300 },
                    "clearances": { "frontMm": 1500, "backMm": 1500, "leftMm": 1500, "rightMm": 1500 },
                    "version": 0
                }
                """;

        // 1. Unknown ID -> 404 (even with stale version and unknown category)
        mockMvc.perform(put("/api/v1/equipment/{id}", unknownId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(staleWithUnknownCategoryBody))
                .andExpect(status().isNotFound());

        // 2. Seeded ID -> 403 (even with stale version and unknown category)
        mockMvc.perform(put("/api/v1/equipment/{id}", seededApolloId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(staleWithUnknownCategoryBody))
                .andExpect(status().isForbidden());

        // 3. Custom ID with stale version (0) and unknown category -> 409
        mockMvc.perform(put("/api/v1/equipment/{id}", customId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(staleWithUnknownCategoryBody))
                .andExpect(status().isConflict());

        // 4. Custom ID with current version (1) and unknown category -> 400
        String currentWithUnknownCategoryBody = """
                {
                    "categoryCode": "UNKNOWN_CATEGORY",
                    "brand": "Brand",
                    "name": "Name",
                    "outer": { "lengthMm": 2300, "widthMm": 1300 },
                    "clearances": { "frontMm": 1500, "backMm": 1500, "leftMm": 1500, "rightMm": 1500 },
                    "version": 1
                }
                """;
        mockMvc.perform(put("/api/v1/equipment/{id}", customId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(currentWithUnknownCategoryBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldDeleteCustomEquipmentAndProtectSeededEquipment() throws Exception {
        String createJson = createCustomEquipmentAndReturnJson("""
                {
                    "categoryCode": "AMERICAN_POOL",
                    "brand": "DeleteTest",
                    "name": "To Delete",
                    "outer": { "lengthMm": 2300, "widthMm": 1300 },
                    "clearances": { "frontMm": 1500, "backMm": 1500, "leftMm": 1500, "rightMm": 1500 }
                }
                """);
        String customId = objectMapper.readTree(createJson).get("id").asText();

        // Delete custom item -> 204
        mockMvc.perform(delete("/api/v1/equipment/{id}", customId))
                .andExpect(status().isNoContent());

        // Subsequent GET -> 404
        mockMvc.perform(get("/api/v1/equipment/{id}", customId))
                .andExpect(status().isNotFound());

        // Delete unknown ID -> 404
        mockMvc.perform(delete("/api/v1/equipment/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());

        // Delete seeded item -> 403
        mockMvc.perform(delete("/api/v1/equipment/{id}", "22222222-0000-0000-0000-000000000004"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }
}
