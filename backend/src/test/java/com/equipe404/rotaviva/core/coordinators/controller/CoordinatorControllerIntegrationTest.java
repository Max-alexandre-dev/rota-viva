package com.equipe404.rotaviva.core.coordinators.controller;

import com.equipe404.rotaviva.support.AuthenticatedMockMvcConfig;
import com.equipe404.rotaviva.support.TestCoordinators;
import com.equipe404.rotaviva.infra.security.AuthAttemptGuard;
import org.springframework.context.annotation.Import;
import com.equipe404.rotaviva.core.coordinators.entity.Coordinator;
import com.equipe404.rotaviva.core.coordinators.repository.CoordinatorRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Usa o perfil configurado no Maven (H2 por padrao); o schema e criado pelo Hibernate (ddl-auto: update). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticatedMockMvcConfig.class)
class CoordinatorControllerIntegrationTest {

    private static final String BASE = "/api/v1/coordinators";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private CoordinatorRepository repository;
    @Autowired
    private AuthAttemptGuard attempts;

    @BeforeEach
    void cleanDatabase() {
        repository.deleteAll();
        attempts.clear();
    }

    @Test
    void createsCoordinatorWithNormalizedEmail() throws Exception {
        create("  Ana Souza ", " Ana@Example.ORG ")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith(BASE + "/" + idOf("ana@example.org"))))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.coordinator.id").value(idOf("ana@example.org")))
                .andExpect(jsonPath("$.coordinator.name").value("Ana Souza"))
                .andExpect(jsonPath("$.coordinator.email").value("ana@example.org"))
                .andExpect(jsonPath("$.coordinator.createdAt", notNullValue()))
                .andExpect(jsonPath("$..password").isEmpty())
                .andExpect(jsonPath("$..passwordHash").isEmpty());

        String hash = repository.findByEmail("ana@example.org").orElseThrow().getPasswordHash();
        org.assertj.core.api.Assertions.assertThat(hash).startsWith("{bcrypt}").doesNotContain("senha-forte-123");
    }

    @Test
    void rejectsMissingOrShortPassword() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body("Ana", "ana@example.org")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("password:")));
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Ana", "ana@example.org", "curta")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("password:")));
    }

    @Test
    void rejectsDuplicateEmailIgnoringCaseAndSpaces() throws Exception {
        create("Ana", "ana@example.org").andExpect(status().isCreated());

        create("Outra Ana", "  ANA@example.org").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Já existe um coordenador com este e-mail"));
    }

    @Test
    void rejectsInvalidBody() throws Exception {
        create("", "not-an-email").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", allOf(containsString("name:"), containsString("email:"))))
                .andExpect(jsonPath("$.code").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist())
                .andExpect(jsonPath("$.timestamp").doesNotExist());

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", notNullValue()));
    }

    @Test
    void getsAndListsCoordinators() throws Exception {
        long anaId = createdId("Ana", "ana@example.org");
        long brunoId = createdId("Bruno", "bruno@example.org");

        mockMvc.perform(get(BASE + "/{id}", anaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@example.org"));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].email").value(TestCoordinators.EMAIL))
                .andExpect(jsonPath("$[1].id").value(anaId))
                .andExpect(jsonPath("$[2].id").value(brunoId));
    }

    @Test
    void returnsNotFoundAndBadRequestForIds() throws Exception {
        mockMvc.perform(get(BASE + "/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Coordenador 999999 não encontrado"));

        mockMvc.perform(put(BASE + "/{id}", 999_999).contentType(MediaType.APPLICATION_JSON)
                        .content(body("Ana", "ana@example.org")))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(BASE + "/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", notNullValue()));
    }

    @Test
    void updatesNameAndEmail() throws Exception {
        long id = createdId("Ana", "ana@example.org");

        update(id, " Ana Lima ", "ANA.LIMA@example.org")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Ana Lima"))
                .andExpect(jsonPath("$.email").value("ana.lima@example.org"));

        // Manter o proprio e-mail nao e conflito.
        update(id, "Ana L.", "ana.lima@example.org").andExpect(status().isOk());
    }

    @Test
    void rejectsUpdateToEmailOfAnotherCoordinator() throws Exception {
        createdId("Ana", "ana@example.org");
        long brunoId = createdId("Bruno", "bruno@example.org");

        update(brunoId, "Bruno", "Ana@Example.org")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Já existe um coordenador com este e-mail"));
    }

    @Test
    void databaseEnforcesUniqueEmail() {
        repository.saveAndFlush(Coordinator.builder().name("Ana").email("ana@example.org").build());

        assertThrows(DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(Coordinator.builder().name("Outra").email("ana@example.org").build()));
    }

    private ResultActions create(String name, String email) throws Exception {
        return mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                .content(createBody(name, email, "senha-forte-123")));
    }

    private ResultActions update(long id, String name, String email) throws Exception {
        return mockMvc.perform(put(BASE + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .content(body(name, email)));
    }

    private long createdId(String name, String email) throws Exception {
        String json = create(name, email).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(json);
        return node.get("coordinator").get("id").asLong();
    }

    private long idOf(String email) {
        return repository.findAll().stream()
                .filter(coordinator -> coordinator.getEmail().equals(email))
                .findFirst().orElseThrow().getId();
    }

    private String createBody(String name, String email, String password) throws Exception {
        return objectMapper.writeValueAsString(java.util.Map.of("name", name, "email", email, "password", password));
    }

    private String body(String name, String email) throws Exception {
        return objectMapper.writeValueAsString(new java.util.LinkedHashMap<>(java.util.Map.of(
                "name", name, "email", email)));
    }
}
