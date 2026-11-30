package com.equipe404.rotaviva.core.inventory.controller;

import com.equipe404.rotaviva.support.AuthenticatedMockMvcConfig;
import com.equipe404.rotaviva.support.TestCoordinators;
import org.springframework.context.annotation.Import;
import com.equipe404.rotaviva.core.centers.repository.CenterRepository;
import com.equipe404.rotaviva.core.coordinators.repository.CoordinatorRepository;
import com.equipe404.rotaviva.core.inventory.InventoryTestData;
import com.equipe404.rotaviva.core.resources.repository.ResourceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticatedMockMvcConfig.class)
class StockMovementHistoryIntegrationTest {

    private static final String MOVEMENTS = "/api/v1/stock-movements";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private CenterRepository centers;
    @Autowired
    private ResourceRepository resources;
    @Autowired
    private CoordinatorRepository coordinators;
    @Autowired
    private TestCoordinators testCoordinators;

    private InventoryTestData data;
    private UUID a;
    private UUID b;
    private UUID water;
    private UUID rice;

    @BeforeEach
    void setUp() throws Exception {
        data = new InventoryTestData(jdbc, centers, resources, coordinators);
        data.clean();
        a = data.center("Centro A");
        b = data.center("Centro B");
        water = data.resource("Água");
        rice = data.resource("Arroz");
        move(a, water, "ENTRADA", 10, "m1");
        move(a, water, "AJUSTE", -2, "m2");
        move(a, rice, "ENTRADA", 5, "m3");
        move(b, water, "ENTRADA", 7, "m4");
        move(b, water, "ENTRADA", 3, "m5");
    }

    @AfterEach
    void tearDown() {
        data.clean();
    }

    @Test
    void pagesNewestFirstWithAuthorshipAndWithoutInternalData() throws Exception {
        mockMvc.perform(get(MOVEMENTS).param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].reason").value("m5"))
                .andExpect(jsonPath("$.content[1].reason").value("m4"))
                .andExpect(jsonPath("$.content[0].operationId").exists())
                .andExpect(jsonPath("$.content[0].createdAt").exists())
                .andExpect(jsonPath("$.content[0].coordinatorId").value(testCoordinators.authenticatedId().intValue()))
                .andExpect(jsonPath("$.content[0].requestHash").doesNotExist())
                .andExpect(jsonPath("$.content[0].outcome").doesNotExist());

        mockMvc.perform(get(MOVEMENTS).param("size", "2").param("page", "2"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].reason").value("m1"));
        mockMvc.perform(get(MOVEMENTS).param("direction", "ASC"))
                .andExpect(jsonPath("$.content[0].reason").value("m1"))
                .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    void filtersByCenterResourceTypeAndPeriod() throws Exception {
        mockMvc.perform(get(MOVEMENTS).param("centerId", a.toString()).param("resourceId", water.toString()))
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get(MOVEMENTS).param("type", "AJUSTE"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].quantityDelta").value(-2));
        mockMvc.perform(get(MOVEMENTS).param("resourceId", rice.toString()))
                .andExpect(jsonPath("$.totalElements").value(1));

        Instant now = Instant.now();
        mockMvc.perform(get(MOVEMENTS).param("from", now.minusSeconds(3600).toString())
                        .param("to", now.plusSeconds(3600).toString()))
                .andExpect(jsonPath("$.totalElements").value(5));
        mockMvc.perform(get(MOVEMENTS).param("from", now.plusSeconds(3600).toString()))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void rejectsInvalidQuery() throws Exception {
        mockMvc.perform(get(MOVEMENTS).param("size", "101")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("size:")));
        mockMvc.perform(get(MOVEMENTS).param("page", "-1")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("page:")));
        mockMvc.perform(get(MOVEMENTS).param("type", "SAIDA")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("type: valor inválido"));
        mockMvc.perform(get(MOVEMENTS).param("from", "ontem")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("from: valor inválido"));
        mockMvc.perform(get(MOVEMENTS).param("from", "2026-11-30T00:00:00Z").param("to", "2026-11-01T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("from:")));
        mockMvc.perform(get(MOVEMENTS).param("centerId", UUID.randomUUID().toString()))
                .andExpect(status().isNotFound());
    }

    private void move(UUID center, UUID resource, String type, int quantity, String reason) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("centerId", center);
        body.put("resourceId", resource);
        body.put("type", type);
        body.put("quantity", quantity);
        body.put("reason", reason);
        mockMvc.perform(post(MOVEMENTS).contentType(MediaType.APPLICATION_JSON)
                        .header(InventoryController.IDEMPOTENCY_KEY, UUID.randomUUID())
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());
        Thread.sleep(5);
    }
}
