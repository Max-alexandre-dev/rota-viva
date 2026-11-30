package com.equipe404.rotaviva.core.needs.controller;

import com.equipe404.rotaviva.support.AuthenticatedMockMvcConfig;
import org.springframework.context.annotation.Import;
import com.equipe404.rotaviva.core.centers.repository.CenterRepository;
import com.equipe404.rotaviva.core.coordinators.repository.CoordinatorRepository;
import com.equipe404.rotaviva.core.inventory.InventoryTestData;
import com.equipe404.rotaviva.core.inventory.controller.InventoryController;
import com.equipe404.rotaviva.core.resources.repository.ResourceRepository;
import com.fasterxml.jackson.databind.JsonNode;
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
import org.springframework.test.web.servlet.ResultActions;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticatedMockMvcConfig.class)
class NeedControllerIntegrationTest {

    private static final String BASE = "/api/v1/needs";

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
    private UUID center;
    private UUID resource;

    @BeforeEach
    void setUp() {
        data = new InventoryTestData(jdbc, centers, resources, coordinators);
        data.clean();
        center = data.center("Centro A");
        resource = data.resource("Água");
    }

    @AfterEach
    void tearDown() {
        data.clean();
    }

    @Test
    void createsNeedAndZeroBalanceWhenMissing() throws Exception {
        JsonNode created = json(create(center, resource, 300, 50, "ALTA")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.centerId").value(center.toString()))
                .andExpect(jsonPath("$.resourceId").value(resource.toString()))
                .andExpect(jsonPath("$.target").value(300))
                .andExpect(jsonPath("$.minimumReserve").value(50))
                .andExpect(jsonPath("$.priority").value("ALTA"))
                .andExpect(jsonPath("$.updatedAt").exists())
                .andExpect(jsonPath("$.indicators.onHand").value(0))
                .andExpect(jsonPath("$.indicators.reserved").value(0))
                .andExpect(jsonPath("$.indicators.committedIncoming").value(0))
                .andExpect(jsonPath("$.indicators.offerable").value(0))
                .andExpect(jsonPath("$.indicators.physicalDeficit").value(300))
                .andExpect(jsonPath("$.indicators.plannableDeficit").value(300))
                .andExpect(jsonPath("$.indicators.belowMinimumReserve").value(true)));

        mockMvc.perform(get(BASE + "/{id}", created.get("id").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.target").value(300));
        assertThat(data.count("stock_balance")).isEqualTo(1);
    }

    @Test
    void indicatorsFollowCurrentBalance() throws Exception {
        entry(center, 500);
        String id = json(create(center, resource, 0, 200, "BAIXA").andExpect(status().isCreated()))
                .get("id").asText();
        data.setReserved(center, resource, 100);

        mockMvc.perform(get(BASE + "/{id}", id))
                .andExpect(jsonPath("$.indicators.onHand").value(500))
                .andExpect(jsonPath("$.indicators.reserved").value(100))
                .andExpect(jsonPath("$.indicators.offerable").value(200))
                .andExpect(jsonPath("$.indicators.physicalDeficit").value(0))
                .andExpect(jsonPath("$.indicators.belowMinimumReserve").value(false));
    }

    @Test
    void raisingMinimumReserveKeepsExistingReservation() throws Exception {
        entry(center, 100);
        String id = json(create(center, resource, 0, 10, "MEDIA")).get("id").asText();
        data.setReserved(center, resource, 80);

        update(id, 0, 50, "MEDIA")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minimumReserve").value(50))
                .andExpect(jsonPath("$.indicators.reserved").value(80))
                .andExpect(jsonPath("$.indicators.offerable").value(0))
                .andExpect(jsonPath("$.indicators.belowMinimumReserve").value(true));

        mockMvc.perform(get("/api/v1/inventory"))
                .andExpect(jsonPath("$[0].reserved").value(80))
                .andExpect(jsonPath("$[0].onHand").value(100));
    }

    @Test
    void updatesParametersKeepingCenterAndResource() throws Exception {
        JsonNode created = json(create(center, resource, 300, 50, "ALTA"));
        String id = created.get("id").asText();

        update(id, 120, 0, "BAIXA")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.centerId").value(center.toString()))
                .andExpect(jsonPath("$.resourceId").value(resource.toString()))
                .andExpect(jsonPath("$.target").value(120))
                .andExpect(jsonPath("$.minimumReserve").value(0))
                .andExpect(jsonPath("$.priority").value("BAIXA"));

        update(id, -1, 0, "BAIXA").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("target:")));
        update(UUID.randomUUID().toString(), 1, 0, "BAIXA").andExpect(status().isNotFound());
    }

    @Test
    void duplicateCenterResourceIsConflict() throws Exception {
        create(center, resource, 10, 0, "ALTA").andExpect(status().isCreated());

        create(center, resource, 20, 0, "BAIXA")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Já existe necessidade")));
        assertThat(data.count("needs")).isEqualTo(1);
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        create(center, resource, -1, -1, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", allOf(containsString("target:"),
                        containsString("minimumReserve:"), containsString("priority:"))));
        create(null, null, 1, 0, "ALTA")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", allOf(containsString("centerId:"), containsString("resourceId:"))));
        create(center, resource, 1, 0, "URGENTE").andExpect(status().isBadRequest());
        mockMvc.perform(get(BASE + "/not-a-uuid")).andExpect(status().isBadRequest());

        assertThat(data.count("needs")).isZero();
        assertThat(data.count("stock_balance")).isZero();
    }

    @Test
    void unknownReferencesAreNotFound() throws Exception {
        UUID missing = UUID.randomUUID();

        create(missing, resource, 1, 0, "ALTA").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Centro " + missing + " não encontrado"));
        create(center, missing, 1, 0, "ALTA").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Recurso " + missing + " não encontrado"));
        mockMvc.perform(get(BASE + "/{id}", missing)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Necessidade " + missing + " não encontrada"));
        mockMvc.perform(get(BASE).param("centerId", missing.toString())).andExpect(status().isNotFound());
        assertThat(data.count("stock_balance")).isZero();
    }

    @Test
    void listsByPriorityWithFilters() throws Exception {
        UUID otherCenter = data.center("Centro B");
        UUID otherResource = data.resource("Arroz");
        create(center, resource, 1, 0, "BAIXA").andExpect(status().isCreated());
        create(otherCenter, resource, 2, 0, "ALTA").andExpect(status().isCreated());
        create(center, otherResource, 3, 0, "MEDIA").andExpect(status().isCreated());

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].priority").value("ALTA"))
                .andExpect(jsonPath("$[1].priority").value("MEDIA"))
                .andExpect(jsonPath("$[2].priority").value("BAIXA"));
        mockMvc.perform(get(BASE).param("centerId", center.toString()))
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get(BASE).param("resourceId", resource.toString()))
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get(BASE).param("centerId", otherCenter.toString())
                        .param("resourceId", otherResource.toString()))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void doesNotExposeDeletion() throws Exception {
        String id = json(create(center, resource, 1, 0, "ALTA")).get("id").asText();

        mockMvc.perform(delete(BASE + "/{id}", id)).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void returnsLocationHeader() throws Exception {
        create(center, resource, 1, 0, "ALTA")
                .andExpect(header().string("Location", endsWith(BASE + "/" +
                        jdbc.queryForObject("select id from needs", UUID.class))));
    }

    private void entry(UUID centerId, int quantity) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("centerId", centerId);
        body.put("resourceId", resource);
        body.put("type", "ENTRADA");
        body.put("quantity", quantity);
        body.put("reason", "Doação");
        mockMvc.perform(post("/api/v1/stock-movements").contentType(MediaType.APPLICATION_JSON)
                        .header(InventoryController.IDEMPOTENCY_KEY, UUID.randomUUID())
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());
    }

    private ResultActions create(UUID centerId, UUID resourceId, Integer target, Integer minimumReserve,
                                 String priority) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("centerId", centerId);
        body.put("resourceId", resourceId);
        body.put("target", target);
        body.put("minimumReserve", minimumReserve);
        body.put("priority", priority);
        return mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private ResultActions update(String id, Integer target, Integer minimumReserve, String priority)
            throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("target", target);
        body.put("minimumReserve", minimumReserve);
        body.put("priority", priority);
        return mockMvc.perform(put(BASE + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private JsonNode json(ResultActions actions) throws Exception {
        return objectMapper.readTree(actions.andReturn().getResponse().getContentAsString());
    }
}
