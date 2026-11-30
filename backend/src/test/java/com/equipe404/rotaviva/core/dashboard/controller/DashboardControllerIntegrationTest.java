package com.equipe404.rotaviva.core.dashboard.controller;

import com.equipe404.rotaviva.support.AuthenticatedMockMvcConfig;
import org.springframework.context.annotation.Import;
import com.equipe404.rotaviva.core.centers.repository.CenterRepository;
import com.equipe404.rotaviva.core.coordinators.repository.CoordinatorRepository;
import com.equipe404.rotaviva.core.inventory.InventoryTestData;
import com.equipe404.rotaviva.core.inventory.controller.InventoryController;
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

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticatedMockMvcConfig.class)
class DashboardControllerIntegrationTest {

    private static final String SUMMARY = "/api/v1/dashboard/summary";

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

    private InventoryTestData data;

    @BeforeEach
    void setUp() {
        data = new InventoryTestData(jdbc, centers, resources, coordinators);
        data.clean();
    }

    @AfterEach
    void tearDown() {
        data.clean();
    }

    @Test
    void summarizesEmptyOperation() throws Exception {
        mockMvc.perform(get(SUMMARY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.centerCount").value(0))
                .andExpect(jsonPath("$.resourceCount").value(0))
                .andExpect(jsonPath("$.transfersByStatus.PROPOSTA").value(0))
                .andExpect(jsonPath("$.transfersByStatus.CANCELADA").value(0))
                .andExpect(jsonPath("$.needs.total").value(0))
                .andExpect(jsonPath("$.resourceTotals.length()").value(0));
    }

    @Test
    void consolidatesStockNeedsAndTransfers() throws Exception {
        UUID a = data.center("Centro A");
        UUID b = data.center("Centro B");
        UUID c = data.center("Centro C");
        UUID water = data.resource("Água");
        data.resource("Arroz");
        data.setOnHand(a, water, 500);
        need(a, water, 0, 200, "BAIXA");
        data.setOnHand(b, water, 20);
        need(b, water, 170, 0, "ALTA");
        need(c, water, 200, 0, "MEDIA");
        UUID approved = propose(a, b, water, 100);
        approve(approved);
        propose(a, c, water, 10);

        mockMvc.perform(get(SUMMARY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.centerCount").value(3))
                .andExpect(jsonPath("$.resourceCount").value(2))
                .andExpect(jsonPath("$.transfersByStatus.PROPOSTA").value(1))
                .andExpect(jsonPath("$.transfersByStatus.APROVADA").value(1))
                .andExpect(jsonPath("$.transfersByStatus.REJEITADA").value(0))
                .andExpect(jsonPath("$.needs.total").value(3))
                .andExpect(jsonPath("$.needs.withPlannableDeficit").value(2))
                .andExpect(jsonPath("$.needs.belowMinimumReserve").value(0))
                .andExpect(jsonPath("$.resourceTotals.length()").value(1))
                .andExpect(jsonPath("$.resourceTotals[0].resourceId").value(water.toString()))
                .andExpect(jsonPath("$.resourceTotals[0].onHand").value(520))
                .andExpect(jsonPath("$.resourceTotals[0].reserved").value(100))
                .andExpect(jsonPath("$.resourceTotals[0].available").value(420))
                .andExpect(jsonPath("$.resourceTotals[0].offerable").value(220))
                .andExpect(jsonPath("$.resourceTotals[0].committedIncoming").value(100))
                .andExpect(jsonPath("$.resourceTotals[0].physicalDeficit").value(350))
                .andExpect(jsonPath("$.resourceTotals[0].plannableDeficit").value(250));
    }

    private void approve(UUID transfer) throws Exception {
        mockMvc.perform(post("/api/v1/transfers/{id}/approve", transfer)
                        .header(InventoryController.IDEMPOTENCY_KEY, UUID.randomUUID()))
                .andExpect(status().isOk());
    }

    private UUID propose(UUID origin, UUID destination, UUID resource, int quantity) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("originCenterId", origin);
        body.put("destinationCenterId", destination);
        body.put("resourceId", resource);
        body.put("quantity", quantity);
        body.put("reason", "Teste");
        String json = mockMvc.perform(post("/api/v1/transfers").contentType(MediaType.APPLICATION_JSON)
                        .header(InventoryController.IDEMPOTENCY_KEY, UUID.randomUUID())
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(json).get("id").asText());
    }

    private void need(UUID center, UUID resource, int target, int minimumReserve, String priority)
            throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("centerId", center);
        body.put("resourceId", resource);
        body.put("target", target);
        body.put("minimumReserve", minimumReserve);
        body.put("priority", priority);
        mockMvc.perform(post("/api/v1/needs").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());
    }
}
