package com.equipe404.rotaviva.infra.security;

import com.equipe404.rotaviva.core.centers.repository.CenterRepository;
import com.equipe404.rotaviva.core.coordinators.entity.Coordinator;
import com.equipe404.rotaviva.core.coordinators.repository.CoordinatorRepository;
import com.equipe404.rotaviva.core.inventory.InventoryTestData;
import com.equipe404.rotaviva.core.resources.repository.ResourceRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    private static final String PASSWORD = "senha-forte-123";
    private static final String PROTECTED = "/api/v1/centers";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JwtEncoder encoder;
    @Autowired
    private JwtProperties properties;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private AuthAttemptGuard attempts;
    @Autowired
    private CoordinatorRepository coordinators;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private CenterRepository centers;
    @Autowired
    private ResourceRepository resources;

    private InventoryTestData data;
    private Long anaId;

    @BeforeEach
    void setUp() {
        data = new InventoryTestData(jdbc, centers, resources, coordinators);
        data.clean();
        attempts.clear();
        Coordinator ana = Coordinator.builder().name("Ana").email("ana@example.org").build();
        ana.changePasswordHash(passwordEncoder.encode(PASSWORD));
        anaId = coordinators.saveAndFlush(ana).getId();
    }

    @AfterEach
    void tearDown() {
        data.clean();
        attempts.clear();
    }

    @Test
    void loginIssuesExpiringTokenAcceptedByProtectedRoutes() throws Exception {
        long before = Instant.now().getEpochSecond();
        String token = login(" ANA@example.org ", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.coordinator.id").value(anaId.intValue()))
                .andExpect(jsonPath("$.coordinator.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String accessToken = objectMapper.readTree(token).get("accessToken").asText();

        JsonNode claims = objectMapper.readTree(Base64.getUrlDecoder().decode(accessToken.split("\\.")[1]));
        assertThat(claims.get("sub").asText()).isEqualTo(anaId.toString());
        assertThat(claims.get("iss").asText()).isEqualTo(properties.issuer());
        assertThat(claims.get("exp").asLong() - claims.get("iat").asLong()).isEqualTo(3600);
        assertThat(claims.get("iat").asLong()).isBetween(before - 1, Instant.now().getEpochSecond() + 1);
        assertThat(claims.has("email")).isFalse();

        mockMvc.perform(get(PROTECTED).header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/coordinators/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@example.org"));
    }

    @Test
    void invalidCredentialsGetTheSameGenericAnswer() throws Exception {
        login("ana@example.org", "senha-errada")
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.message").value("E-mail ou senha inválidos"));
        login("ninguem@example.org", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("E-mail ou senha inválidos"));
    }

    @Test
    void coordinatorWithoutPasswordCannotLogIn() throws Exception {
        coordinators.saveAndFlush(Coordinator.builder().name("Sem senha").email("sem@example.org").build());

        login("sem@example.org", PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsInvalidLoginBody() throws Exception {
        mockMvc.perform(post("/api/v1/coordinators/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void protectedRoutesRequireToken() throws Exception {
        mockMvc.perform(get(PROTECTED))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                .andExpect(jsonPath("$.message").value("Autenticação necessária: token ausente, inválido ou expirado"));
        mockMvc.perform(get("/api/v1/coordinators")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/coordinators/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void signUpIsPublicAndIssuesTokenForTheNewCoordinator() throws Exception {
        String body = mockMvc.perform(post("/api/v1/coordinators").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"email\":\" X@example.org \",\"password\":\"senha-forte-123\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.coordinator.email").value("x@example.org"))
                .andReturn().getResponse().getContentAsString();
        Long id = coordinators.findByEmail("x@example.org").orElseThrow().getId();
        String accessToken = objectMapper.readTree(body).get("accessToken").asText();

        JsonNode claims = objectMapper.readTree(Base64.getUrlDecoder().decode(accessToken.split("\\.")[1]));
        assertThat(claims.get("sub").asText()).isEqualTo(id.toString());
        mockMvc.perform(get("/api/v1/coordinators/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.intValue()));
        login("x@example.org", "senha-forte-123").andExpect(status().isOk());
    }

    @Test
    void rejectsMalformedAndUnsignedTokens() throws Exception {
        expectRejected("abc.def.ghi");
        String header = base64("{\"alg\":\"none\"}");
        String payload = base64("{\"sub\":\"" + anaId + "\",\"iss\":\"" + properties.issuer() + "\",\"aud\":[\""
                + properties.audience() + "\"],\"exp\":" + (Instant.now().getEpochSecond() + 600) + "}");
        expectRejected(header + "." + payload + ".");
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        Instant past = Instant.now().minusSeconds(7200);
        expectRejected(token(claims -> claims.issuedAt(past).expiresAt(past.plusSeconds(3600))));
        expectRejected(tokenWithoutExpiration());
    }

    @Test
    void rejectsTokenWithWrongSignatureIssuerAudienceOrSubject() throws Exception {
        NimbusJwtEncoder otherKey = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(
                "outra-chave-secreta-com-mais-de-32-caracteres".getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        expectRejected(encode(otherKey, validClaims().build()));
        expectRejected(token(claims -> claims.issuer("outro-emissor")));
        expectRejected(token(claims -> claims.audience(List.of("outra-api"))));
        expectRejected(token(claims -> claims.subject("999999")));
        expectRejected(token(claims -> claims.subject("ana@example.org")));
        mockMvc.perform(get(PROTECTED).header(HttpHeaders.AUTHORIZATION, "Bearer " + token(claims -> { })))
                .andExpect(status().isOk());
    }

    @Test
    void authorshipComesFromTheToken() throws Exception {
        UUID center = data.center("Centro A");
        UUID resource = data.resource("Água");
        UUID key = UUID.randomUUID();
        String body = objectMapper.writeValueAsString(Map.of("centerId", center, "resourceId", resource,
                "type", "ENTRADA", "quantity", 5, "reason", "Doação", "coordinatorId", 999));

        mockMvc.perform(post("/api/v1/stock-movements").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Idempotency-Key", key.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(claims -> { })))
                .andExpect(status().isCreated());

        Long author = jdbc.queryForObject("select coordinator_id from processed_operations where operation_id = ?",
                Long.class, key);
        assertThat(author).isEqualTo(anaId);
    }

    @Test
    void swaggerIsPublic() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void locksLoginAfterRepeatedFailuresForTheSameEmail() throws Exception {
        for (int i = 0; i < 4; i++) {
            login("ana@example.org", "senha-errada").andExpect(status().isUnauthorized());
        }
        login("ana@example.org", PASSWORD).andExpect(status().isOk());

        for (int i = 0; i < 5; i++) {
            login(" ANA@example.org", "senha-errada").andExpect(status().isUnauthorized());
        }
        login("ana@example.org", PASSWORD)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.message").value(
                        "Muitas tentativas de login sem sucesso. Tente novamente mais tarde."));
        login("ana@example.org", PASSWORD, "10.0.0.2").andExpect(status().isTooManyRequests());
    }

    @Test
    void locksLoginFromAnIpAfterManyFailuresAcrossEmails() throws Exception {
        for (int i = 0; i < 20; i++) {
            login("ninguem" + i + "@example.org", "senha-errada").andExpect(status().isUnauthorized());
        }
        login("ana@example.org", PASSWORD).andExpect(status().isTooManyRequests());
        login("ana@example.org", PASSWORD, "10.0.0.2").andExpect(status().isOk());
    }

    @Test
    void limitsSignUpsPerIp() throws Exception {
        for (int i = 0; i < 10; i++) {
            signUp("novo" + i + "@example.org", "10.0.0.3").andExpect(status().isCreated());
        }
        signUp("novo10@example.org", "10.0.0.3")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER));
        assertThat(coordinators.findByEmail("novo10@example.org")).isEmpty();
        signUp("novo10@example.org", "10.0.0.4").andExpect(status().isCreated());
    }

    private ResultActions signUp(String email, String ip) throws Exception {
        return mockMvc.perform(post("/api/v1/coordinators").contentType(MediaType.APPLICATION_JSON)
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .content(objectMapper.writeValueAsString(Map.of("name", "Novo", "email", email,
                        "password", PASSWORD))));
    }

    private ResultActions login(String email, String password, String ip) throws Exception {
        return mockMvc.perform(post("/api/v1/coordinators/login").contentType(MediaType.APPLICATION_JSON)
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/coordinators/login").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))));
    }

    private void expectRejected(String token) throws Exception {
        mockMvc.perform(get(PROTECTED).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Autenticação necessária: token ausente, inválido ou expirado"));
    }

    private JwtClaimsSet.Builder validClaims() {
        Instant now = Instant.now();
        return JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .audience(List.of(properties.audience()))
                .subject(anaId.toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(600));
    }

    private String token(Consumer<JwtClaimsSet.Builder> customizer) {
        JwtClaimsSet.Builder claims = validClaims();
        customizer.accept(claims);
        return encode(encoder, claims.build());
    }

    private String tokenWithoutExpiration() {
        JwtClaimsSet.Builder claims = validClaims();
        claims.claims(map -> map.remove("exp"));
        return encode(encoder, claims.build());
    }

    private static String encode(JwtEncoder jwtEncoder, JwtClaimsSet claims) {
        return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    private static String base64(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
