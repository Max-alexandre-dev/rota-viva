package com.equipe404.rotaviva.core.inventory.controller;

import com.equipe404.rotaviva.support.AuthenticatedMockMvcConfig;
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
import org.springframework.test.web.servlet.ResultActions;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticatedMockMvcConfig.class)
class InventoryControllerIntegrationTest {

    private static final String MOVEMENTS = "/api/v1/stock-movements";
    private static final String INVENTORY = "/api/v1/inventory";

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
    void registersEntryCreatingBalance() throws Exception {
        UUID key = UUID.randomUUID();

        move(key, center, resource, "ENTRADA", 120, "  Doação  ")
                .andExpect(status().isCreated())
                .andExpect(header().string(InventoryController.REPLAYED, "false"))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.centerId").value(center.toString()))
                .andExpect(jsonPath("$.resourceId").value(resource.toString()))
                .andExpect(jsonPath("$.type").value("ENTRADA"))
                .andExpect(jsonPath("$.quantityDelta").value(120))
                .andExpect(jsonPath("$.reason").value("Doação"))
                .andExpect(jsonPath("$.operationId").value(key.toString()))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.balance.onHand").value(120))
                .andExpect(jsonPath("$.balance.reserved").value(0))
                .andExpect(jsonPath("$.balance.available").value(120));

        move(UUID.randomUUID(), center, resource, "AJUSTE", -20, "Recontagem")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantityDelta").value(-20))
                .andExpect(jsonPath("$.balance.onHand").value(100));

        assertThat(data.count("stock_movements")).isEqualTo(2);
        assertThat(data.count("processed_operations")).isEqualTo(2);
    }

    @Test
    void repeatedKeyReturnsOriginalResultWithoutNewMovement() throws Exception {
        UUID key = UUID.randomUUID();
        String first = move(key, center, resource, "ENTRADA", 50, "Doação")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String second = move(key, center, resource, "ENTRADA", 50, " Doação ")
                .andExpect(status().isCreated())
                .andExpect(header().string(InventoryController.REPLAYED, "true"))
                .andReturn().getResponse().getContentAsString();

        assertThat(objectMapper.readTree(second)).isEqualTo(objectMapper.readTree(first));
        assertThat(data.count("stock_movements")).isEqualTo(1);
        balance().andExpect(jsonPath("$[0].onHand").value(50));
    }

    @Test
    void reusedKeyWithDifferentCommandIsConflict() throws Exception {
        UUID key = UUID.randomUUID();
        move(key, center, resource, "ENTRADA", 50, "Doação").andExpect(status().isCreated());
        UUID otherCenter = data.center("Centro B");

        move(key, center, resource, "ENTRADA", 51, "Doação")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString(key.toString())));
        move(key, otherCenter, resource, "ENTRADA", 50, "Doação").andExpect(status().isConflict());

        assertThat(data.count("stock_movements")).isEqualTo(1);
        assertThat(data.count("stock_balance")).isEqualTo(1);
        balance().andExpect(jsonPath("$[0].onHand").value(50));
    }

    @Test
    void rejectedAdjustmentRollsBackAndKeyCanBeRetried() throws Exception {
        move(UUID.randomUUID(), center, resource, "ENTRADA", 10, "Doação").andExpect(status().isCreated());
        UUID key = UUID.randomUUID();

        move(key, center, resource, "AJUSTE", -11, "Perda")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("negativo")));

        assertThat(data.count("stock_movements")).isEqualTo(1);
        assertThat(data.count("processed_operations")).isEqualTo(1);
        balance().andExpect(jsonPath("$[0].onHand").value(10));

        move(key, center, resource, "AJUSTE", -10, "Perda")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance.onHand").value(0));
    }

    @Test
    void adjustmentBelowReservedIsConflict() throws Exception {
        move(UUID.randomUUID(), center, resource, "ENTRADA", 10, "Doação").andExpect(status().isCreated());
        data.setReserved(center, resource, 6);

        move(UUID.randomUUID(), center, resource, "AJUSTE", -5, "Recontagem")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("reservado")));

        balance().andExpect(jsonPath("$[0].onHand").value(10))
                .andExpect(jsonPath("$[0].reserved").value(6))
                .andExpect(jsonPath("$[0].available").value(4));
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        move(UUID.randomUUID(), center, resource, "ENTRADA", 0, "Doação")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("quantity")));
        move(UUID.randomUUID(), center, resource, "AJUSTE", 0, "Recontagem")
                .andExpect(status().isBadRequest());
        move(UUID.randomUUID(), center, resource, "ENTRADA", 1, " ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("reason:")));
        move(UUID.randomUUID(), null, resource, null, null, "x")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("centerId:")));
        move(UUID.randomUUID(), center, resource, "SAIDA", 1, "x")
                .andExpect(status().isBadRequest());

        mockMvc.perform(post(MOVEMENTS).contentType(MediaType.APPLICATION_JSON)
                        .content(body(center, resource, "ENTRADA", 1, "x")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Idempotency-Key")));
        mockMvc.perform(post(MOVEMENTS).contentType(MediaType.APPLICATION_JSON)
                        .header(InventoryController.IDEMPOTENCY_KEY, "not-a-uuid")
                        .content(body(center, resource, "ENTRADA", 1, "x")))
                .andExpect(status().isBadRequest());

        assertThat(data.count("stock_movements")).isZero();
        assertThat(data.count("processed_operations")).isZero();
    }

    @Test
    void unknownReferencesAreNotFound() throws Exception {
        UUID missing = UUID.randomUUID();

        move(UUID.randomUUID(), missing, resource, "ENTRADA", 1, "x")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Centro " + missing + " não encontrado"));
        move(UUID.randomUUID(), center, missing, "ENTRADA", 1, "x")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Recurso " + missing + " não encontrado"));

        mockMvc.perform(get(INVENTORY).param("centerId", missing.toString())).andExpect(status().isNotFound());
        mockMvc.perform(get(INVENTORY).param("resourceId", missing.toString())).andExpect(status().isNotFound());
        mockMvc.perform(get(INVENTORY).param("centerId", "x")).andExpect(status().isBadRequest());
        assertThat(data.count("stock_balance")).isZero();
    }

    @Test
    void listsBalancesWithFilters() throws Exception {
        UUID otherCenter = data.center("Centro B");
        UUID otherResource = data.resource("Arroz");
        move(UUID.randomUUID(), center, resource, "ENTRADA", 1, "x").andExpect(status().isCreated());
        move(UUID.randomUUID(), center, otherResource, "ENTRADA", 2, "x").andExpect(status().isCreated());
        move(UUID.randomUUID(), otherCenter, resource, "ENTRADA", 3, "x").andExpect(status().isCreated());

        mockMvc.perform(get(INVENTORY)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
        mockMvc.perform(get(INVENTORY).param("centerId", center.toString()))
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get(INVENTORY).param("resourceId", resource.toString()))
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get(INVENTORY).param("centerId", otherCenter.toString())
                        .param("resourceId", resource.toString()))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].onHand").value(3));
        mockMvc.perform(get(INVENTORY).param("centerId", otherCenter.toString())
                        .param("resourceId", otherResource.toString()))
                .andExpect(jsonPath("$.length()").value(0));
    }

    private ResultActions balance() throws Exception {
        return mockMvc.perform(get(INVENTORY).param("centerId", center.toString())
                        .param("resourceId", resource.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    private ResultActions move(UUID key, UUID centerId, UUID resourceId, String type,
                               Integer quantity, String reason) throws Exception {
        return mockMvc.perform(post(MOVEMENTS).contentType(MediaType.APPLICATION_JSON)
                .header(InventoryController.IDEMPOTENCY_KEY, key)
                .content(body(centerId, resourceId, type, quantity, reason)));
    }

    private String body(UUID centerId, UUID resourceId, String type, Integer quantity, String reason)
            throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("centerId", centerId);
        body.put("resourceId", resourceId);
        body.put("type", type);
        body.put("quantity", quantity);
        body.put("reason", reason);
        return objectMapper.writeValueAsString(body);
    }
}
