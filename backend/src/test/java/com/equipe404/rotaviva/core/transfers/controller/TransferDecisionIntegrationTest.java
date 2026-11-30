package com.equipe404.rotaviva.core.transfers.controller;

import com.equipe404.rotaviva.support.AuthenticatedMockMvcConfig;
import com.equipe404.rotaviva.support.TestCoordinators;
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
import java.util.List;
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
class TransferDecisionIntegrationTest {

    private static final String TRANSFERS = "/api/v1/transfers";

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
    private UUID c;
    private UUID water;
    private String needB;

    @BeforeEach
    void setUp() throws Exception {
        data = new InventoryTestData(jdbc, centers, resources, coordinators);
        data.clean();
        a = data.center("Centro A");
        b = data.center("Centro B");
        c = data.center("Centro C");
        water = data.resource("Água");
        data.setOnHand(a, water, 100);
        need(a, 0, 20, "BAIXA");
        needB = need(b, 100, 0, "ALTA");
    }

    @AfterEach
    void tearDown() {
        data.clean();
    }

    @Test
    void approvalReservesOriginWithoutChangingOnHand() throws Exception {
        UUID transfer = propose(a, b, 50);

        approve(UUID.randomUUID(), transfer)
                .andExpect(status().isOk())
                .andExpect(header().string(InventoryController.REPLAYED, "false"))
                .andExpect(jsonPath("$.status").value("APROVADA"));

        balance(a).andExpect(jsonPath("$[0].onHand").value(100))
                .andExpect(jsonPath("$[0].reserved").value(50))
                .andExpect(jsonPath("$[0].available").value(50));
        mockMvc.perform(get("/api/v1/needs/{id}", needB))
                .andExpect(jsonPath("$.indicators.committedIncoming").value(50))
                .andExpect(jsonPath("$.indicators.physicalDeficit").value(100))
                .andExpect(jsonPath("$.indicators.plannableDeficit").value(50));
        assertThat(events(transfer)).containsExactly("CRIADA", "APROVADA");
        assertThat(jdbc.queryForObject("select count(*) from transfer_events e join processed_operations o "
                + "on o.operation_id = e.operation_id where e.transfer_id = ?", Integer.class, transfer))
                .isEqualTo(2);
        assertThat(data.count("stock_movements")).isZero();
    }

    @Test
    void repeatedApprovalKeyReplaysAndNewKeyIsInvalidTransition() throws Exception {
        UUID transfer = propose(a, b, 50);
        UUID key = UUID.randomUUID();
        String first = approve(key, transfer).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String second = approve(key, transfer)
                .andExpect(status().isOk())
                .andExpect(header().string(InventoryController.REPLAYED, "true"))
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(second)).isEqualTo(objectMapper.readTree(first));

        approve(UUID.randomUUID(), transfer)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("está APROVADA e não pode passar para APROVADA")));
        approve(key, propose(a, b, 10)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString(key.toString())));

        balance(a).andExpect(jsonPath("$[0].reserved").value(50));
        assertThat(events(transfer)).containsExactly("CRIADA", "APROVADA");
    }

    @Test
    void approvalBeyondOfferableRollsBack() throws Exception {
        UUID transfer = propose(a, b, 81);
        int operations = data.count("processed_operations");

        approve(UUID.randomUUID(), transfer)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("80 ofertáveis")));

        mockMvc.perform(get(TRANSFERS + "/{id}", transfer)).andExpect(jsonPath("$.status").value("PROPOSTA"));
        balance(a).andExpect(jsonPath("$[0].reserved").value(0));
        assertThat(events(transfer)).containsExactly("CRIADA");
        assertThat(data.count("processed_operations")).isEqualTo(operations);
    }

    @Test
    void approvalRequiresPlannableDeficitAtDestination() throws Exception {
        approve(UUID.randomUUID(), propose(a, c, 10))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("déficit planejável de 0")));

        UUID d = data.center("Centro D");
        data.setOnHand(d, water, 100);
        approve(UUID.randomUUID(), propose(a, b, 60)).andExpect(status().isOk());
        approve(UUID.randomUUID(), propose(d, b, 50))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("déficit planejável de 40")));
        approve(UUID.randomUUID(), propose(d, b, 40)).andExpect(status().isOk());

        balance(d).andExpect(jsonPath("$[0].reserved").value(40));
    }

    @Test
    void rejectionKeepsBalanceAndBlocksApproval() throws Exception {
        UUID transfer = propose(a, b, 50);

        reject(UUID.randomUUID(), transfer, "  Destino recebeu doação  ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJEITADA"));

        balance(a).andExpect(jsonPath("$[0].reserved").value(0));
        assertThat(events(transfer)).containsExactly("CRIADA", "REJEITADA");
        assertThat(jdbc.queryForObject("select cast(metadata as varchar) from transfer_events "
                + "where transfer_id = ? and event_type = 'REJEITADA'", String.class, transfer))
                .contains("Destino recebeu doação");

        approve(UUID.randomUUID(), transfer).andExpect(status().isConflict());
        reject(UUID.randomUUID(), transfer, "de novo").andExpect(status().isConflict());
        cancel(UUID.randomUUID(), transfer, "x").andExpect(status().isConflict());
        reject(UUID.randomUUID(), propose(a, b, 1), " ").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("reason:")));
    }

    @Test
    void cancellationReleasesReservationOnce() throws Exception {
        UUID transfer = propose(a, b, 50);
        cancel(UUID.randomUUID(), transfer, "Ainda proposta")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("está PROPOSTA e não pode passar para CANCELADA")));
        approve(UUID.randomUUID(), transfer).andExpect(status().isOk());
        UUID key = UUID.randomUUID();

        cancel(key, transfer, "Rota interditada")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));
        cancel(key, transfer, "Rota interditada")
                .andExpect(status().isOk())
                .andExpect(header().string(InventoryController.REPLAYED, "true"));
        cancel(UUID.randomUUID(), transfer, "Rota interditada").andExpect(status().isConflict());

        balance(a).andExpect(jsonPath("$[0].reserved").value(0))
                .andExpect(jsonPath("$[0].onHand").value(100));
        mockMvc.perform(get("/api/v1/needs/{id}", needB))
                .andExpect(jsonPath("$.indicators.committedIncoming").value(0));
        assertThat(events(transfer)).containsExactly("CRIADA", "APROVADA", "CANCELADA");
    }

    @Test
    void unknownTransferAndMissingHeader() throws Exception {
        UUID missing = UUID.randomUUID();
        approve(UUID.randomUUID(), missing).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Transferência " + missing + " não encontrada"));
        reject(UUID.randomUUID(), missing, "x").andExpect(status().isNotFound());
        cancel(UUID.randomUUID(), missing, "x").andExpect(status().isNotFound());
        mockMvc.perform(post(TRANSFERS + "/{id}/approve", propose(a, b, 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Idempotency-Key")));
    }

    @Test
    void exposesEventHistoryInOrderWithoutInternalData() throws Exception {
        UUID transfer = propose(a, b, 50);
        UUID approveKey = UUID.randomUUID();
        approve(approveKey, transfer).andExpect(status().isOk());
        cancel(UUID.randomUUID(), transfer, "Rota interditada").andExpect(status().isOk());

        mockMvc.perform(get(TRANSFERS + "/{id}/events", transfer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].type").value("CRIADA"))
                .andExpect(jsonPath("$[0].metadata.quantity").value(50))
                .andExpect(jsonPath("$[1].type").value("APROVADA"))
                .andExpect(jsonPath("$[1].operationId").value(approveKey.toString()))
                .andExpect(jsonPath("$[1].metadata.originOfferableBefore").value(80))
                .andExpect(jsonPath("$[1].metadata.destinationPlannableDeficitBefore").value(100))
                .andExpect(jsonPath("$[1].metadata.originReservedAfter").value(50))
                .andExpect(jsonPath("$[1].coordinatorId").value(testCoordinators.authenticatedId().intValue()))
                .andExpect(jsonPath("$[1].createdAt").exists())
                .andExpect(jsonPath("$[1].requestHash").doesNotExist())
                .andExpect(jsonPath("$[2].type").value("CANCELADA"))
                .andExpect(jsonPath("$[2].metadata.reason").value("Rota interditada"));

        mockMvc.perform(get(TRANSFERS + "/{id}/events", UUID.randomUUID())).andExpect(status().isNotFound());
    }

    private List<String> events(UUID transfer) {
        return jdbc.queryForList("select event_type from transfer_events where transfer_id = ? "
                + "order by created_at, id", String.class, transfer);
    }

    private ResultActions balance(UUID center) throws Exception {
        return mockMvc.perform(get("/api/v1/inventory").param("centerId", center.toString())
                .param("resourceId", water.toString()));
    }

    private ResultActions approve(UUID key, UUID transfer) throws Exception {
        return mockMvc.perform(post(TRANSFERS + "/{id}/approve", transfer)
                .header(InventoryController.IDEMPOTENCY_KEY, key));
    }

    private ResultActions reject(UUID key, UUID transfer, String reason) throws Exception {
        return decision("reject", key, transfer, reason);
    }

    private ResultActions cancel(UUID key, UUID transfer, String reason) throws Exception {
        return decision("cancel", key, transfer, reason);
    }

    private ResultActions decision(String action, UUID key, UUID transfer, String reason) throws Exception {
        return mockMvc.perform(post(TRANSFERS + "/{id}/" + action, transfer)
                .header(InventoryController.IDEMPOTENCY_KEY, key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("reason", reason))));
    }

    private UUID propose(UUID origin, UUID destination, int quantity) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("originCenterId", origin);
        body.put("destinationCenterId", destination);
        body.put("resourceId", water);
        body.put("quantity", quantity);
        body.put("reason", "Teste");
        String json = mockMvc.perform(post(TRANSFERS).contentType(MediaType.APPLICATION_JSON)
                        .header(InventoryController.IDEMPOTENCY_KEY, UUID.randomUUID())
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(json).get("id").asText());
    }

    private String need(UUID center, int target, int minimumReserve, String priority) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("centerId", center);
        body.put("resourceId", water);
        body.put("target", target);
        body.put("minimumReserve", minimumReserve);
        body.put("priority", priority);
        JsonNode json = objectMapper.readTree(mockMvc.perform(post("/api/v1/needs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        return json.get("id").asText();
    }
}
