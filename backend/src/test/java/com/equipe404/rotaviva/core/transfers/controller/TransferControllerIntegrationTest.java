package com.equipe404.rotaviva.core.transfers.controller;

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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticatedMockMvcConfig.class)
class TransferControllerIntegrationTest {

    private static final String TRANSFERS = "/api/v1/transfers";
    private static final String SUGGESTIONS = "/api/v1/transfer-suggestions";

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
    private UUID a;
    private UUID b;
    private UUID c;
    private UUID d;
    private UUID water;

    @BeforeEach
    void setUp() {
        data = new InventoryTestData(jdbc, centers, resources, coordinators);
        data.clean();
        a = data.center("Centro A");
        b = data.center("Centro B");
        c = data.center("Centro C");
        d = data.center("Centro D");
        water = data.resource("Água");
    }

    @AfterEach
    void tearDown() {
        data.clean();
    }

    @Test
    void createsProposalWithoutChangingStock() throws Exception {
        data.setOnHand(a, water, 500);
        UUID key = UUID.randomUUID();

        JsonNode created = json(create(key, a, b, water, 150, "  Atender B  ")
                .andExpect(status().isCreated())
                .andExpect(header().string(InventoryController.REPLAYED, "false"))
                .andExpect(jsonPath("$.originCenterId").value(a.toString()))
                .andExpect(jsonPath("$.destinationCenterId").value(b.toString()))
                .andExpect(jsonPath("$.resourceId").value(water.toString()))
                .andExpect(jsonPath("$.quantity").value(150))
                .andExpect(jsonPath("$.status").value("PROPOSTA"))
                .andExpect(jsonPath("$.reason").value("Atender B"))
                .andExpect(jsonPath("$.createdAt").exists()));
        String id = created.get("id").asText();

        mockMvc.perform(get(TRANSFERS + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PROPOSTA"));
        mockMvc.perform(get("/api/v1/inventory").param("centerId", a.toString()))
                .andExpect(jsonPath("$[0].onHand").value(500))
                .andExpect(jsonPath("$[0].reserved").value(0));
        assertThat(data.count("stock_movements")).isZero();
    }

    @Test
    void returnsLocationAndReplaysSameKey() throws Exception {
        UUID key = UUID.randomUUID();
        JsonNode first = json(create(key, a, b, water, 10, "x")
                .andExpect(header().string("Location", endsWith(TRANSFERS + "/" +
                        jdbc.queryForObject("select id from transfers", UUID.class)))));

        JsonNode second = json(create(key, a, b, water, 10, "x")
                .andExpect(status().isCreated())
                .andExpect(header().string(InventoryController.REPLAYED, "true")));

        assertThat(second).isEqualTo(first);
        assertThat(data.count("transfers")).isEqualTo(1);

        create(key, a, b, water, 11, "x").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString(key.toString())));
        create(key, a, c, water, 10, "x").andExpect(status().isConflict());
        assertThat(data.count("transfers")).isEqualTo(1);
    }

    @Test
    void rejectsInvalidProposal() throws Exception {
        create(UUID.randomUUID(), a, a, water, 10, "x")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("destinationCenterId:")));
        create(UUID.randomUUID(), a, b, water, 0, "x")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("quantity:")));
        create(UUID.randomUUID(), a, b, null, 1, " ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("resourceId:")))
                .andExpect(jsonPath("$.message", containsString("reason:")));
        mockMvc.perform(post(TRANSFERS).contentType(MediaType.APPLICATION_JSON)
                        .content(body(a, b, water, 1, "x")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Idempotency-Key")));

        UUID missing = UUID.randomUUID();
        create(UUID.randomUUID(), missing, b, water, 1, "x").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Centro " + missing + " não encontrado"));
        create(UUID.randomUUID(), a, b, missing, 1, "x").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Recurso " + missing + " não encontrado"));
        mockMvc.perform(get(TRANSFERS + "/{id}", missing)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Transferência " + missing + " não encontrada"));

        assertThat(data.count("transfers")).isZero();
        assertThat(data.count("processed_operations")).isZero();
    }

    @Test
    void listsWithFilters() throws Exception {
        UUID rice = data.resource("Arroz");
        UUID ab = id(create(UUID.randomUUID(), a, b, water, 1, "x"));
        id(create(UUID.randomUUID(), c, d, water, 2, "x"));
        id(create(UUID.randomUUID(), b, c, rice, 3, "x"));
        data.setTransferStatus(ab, "APROVADA");

        mockMvc.perform(get(TRANSFERS)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3));
        mockMvc.perform(get(TRANSFERS).param("status", "APROVADA"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(ab.toString()));
        mockMvc.perform(get(TRANSFERS).param("centerId", b.toString())).andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get(TRANSFERS).param("resourceId", rice.toString()))
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get(TRANSFERS).param("status", "INEXISTENTE")).andExpect(status().isBadRequest());
        mockMvc.perform(get(TRANSFERS).param("centerId", UUID.randomUUID().toString()))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(TRANSFERS + "/{id}", ab)).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void suggestsByPriorityAndLargestOfferableWithoutWriting() throws Exception {
        data.setOnHand(a, water, 500);
        need(a, 0, 200, "BAIXA");
        data.setOnHand(b, water, 20);
        need(b, 170, 0, "ALTA");
        need(c, 200, 0, "MEDIA");
        data.setOnHand(d, water, 100);
        int balances = data.count("stock_balance");

        String first = suggest(water, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suggestions.length()").value(3))
                .andExpect(jsonPath("$.suggestions[0].originCenterId").value(a.toString()))
                .andExpect(jsonPath("$.suggestions[0].destinationCenterId").value(b.toString()))
                .andExpect(jsonPath("$.suggestions[0].quantity").value(150))
                .andExpect(jsonPath("$.suggestions[0].destinationPriority").value("ALTA"))
                .andExpect(jsonPath("$.suggestions[0].originOfferable").value(300))
                .andExpect(jsonPath("$.suggestions[0].destinationPlannableDeficit").value(150))
                .andExpect(jsonPath("$.suggestions[0].reason",
                        containsString("reserva mínima de 200")))
                .andExpect(jsonPath("$.suggestions[1].originCenterId").value(a.toString()))
                .andExpect(jsonPath("$.suggestions[1].destinationCenterId").value(c.toString()))
                .andExpect(jsonPath("$.suggestions[1].quantity").value(150))
                .andExpect(jsonPath("$.suggestions[2].originCenterId").value(d.toString()))
                .andExpect(jsonPath("$.suggestions[2].destinationCenterId").value(c.toString()))
                .andExpect(jsonPath("$.suggestions[2].quantity").value(50))
                .andReturn().getResponse().getContentAsString();

        String second = suggest(water, null).andReturn().getResponse().getContentAsString();
        assertThat(second).isEqualTo(first);

        suggest(water, 2).andExpect(jsonPath("$.suggestions.length()").value(2));
        suggest(null, null).andExpect(jsonPath("$.suggestions.length()").value(3));

        assertThat(data.count("transfers")).isZero();
        assertThat(data.count("processed_operations")).isZero();
        assertThat(data.count("stock_balance")).isEqualTo(balances);
        mockMvc.perform(get("/api/v1/inventory").param("centerId", a.toString()))
                .andExpect(jsonPath("$[0].onHand").value(500))
                .andExpect(jsonPath("$[0].reserved").value(0));
    }

    @Test
    void approvedTransfersReducePlannableDeficit() throws Exception {
        data.setOnHand(a, water, 500);
        need(a, 0, 200, "BAIXA");
        String needB = need(b, 150, 0, "ALTA");
        UUID approved = id(create(UUID.randomUUID(), a, b, water, 100, "x"));
        id(create(UUID.randomUUID(), a, b, water, 30, "x"));
        data.setTransferStatus(approved, "APROVADA");

        mockMvc.perform(get("/api/v1/needs/{id}", needB))
                .andExpect(jsonPath("$.indicators.committedIncoming").value(100))
                .andExpect(jsonPath("$.indicators.physicalDeficit").value(150))
                .andExpect(jsonPath("$.indicators.plannableDeficit").value(50));

        suggest(water, null)
                .andExpect(jsonPath("$.suggestions.length()").value(1))
                .andExpect(jsonPath("$.suggestions[0].quantity").value(50));
    }

    @Test
    void rejectsInvalidSuggestionParameters() throws Exception {
        suggest(water, 0).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("maxSuggestions:")));
        suggest(water, 101).andExpect(status().isBadRequest());
        suggest(UUID.randomUUID(), null).andExpect(status().isNotFound());
        suggest(water, null).andExpect(status().isOk()).andExpect(jsonPath("$.suggestions.length()").value(0));
    }

    private String need(UUID center, int target, int minimumReserve, String priority) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("centerId", center);
        body.put("resourceId", water);
        body.put("target", target);
        body.put("minimumReserve", minimumReserve);
        body.put("priority", priority);
        return json(mockMvc.perform(post("/api/v1/needs").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())).get("id").asText();
    }

    private ResultActions suggest(UUID resourceId, Integer max) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("resourceId", resourceId);
        body.put("maxSuggestions", max);
        return mockMvc.perform(post(SUGGESTIONS).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private ResultActions create(UUID key, UUID origin, UUID destination, UUID resource, Integer quantity,
                                 String reason) throws Exception {
        return mockMvc.perform(post(TRANSFERS).contentType(MediaType.APPLICATION_JSON)
                .header(InventoryController.IDEMPOTENCY_KEY, key)
                .content(body(origin, destination, resource, quantity, reason)));
    }

    private String body(UUID origin, UUID destination, UUID resource, Integer quantity, String reason)
            throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("originCenterId", origin);
        body.put("destinationCenterId", destination);
        body.put("resourceId", resource);
        body.put("quantity", quantity);
        body.put("reason", reason);
        return objectMapper.writeValueAsString(body);
    }

    private UUID id(ResultActions actions) throws Exception {
        return UUID.fromString(json(actions.andExpect(status().isCreated())).get("id").asText());
    }

    private JsonNode json(ResultActions actions) throws Exception {
        return objectMapper.readTree(actions.andReturn().getResponse().getContentAsString());
    }
}
