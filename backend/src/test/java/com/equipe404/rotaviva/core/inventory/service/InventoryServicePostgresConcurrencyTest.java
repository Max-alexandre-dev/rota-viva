package com.equipe404.rotaviva.core.inventory.service;

import com.equipe404.rotaviva.core.centers.repository.CenterRepository;
import com.equipe404.rotaviva.core.coordinators.repository.CoordinatorRepository;
import com.equipe404.rotaviva.core.inventory.InventoryTestData;
import com.equipe404.rotaviva.core.inventory.dto.StockBalanceResponse;
import com.equipe404.rotaviva.core.inventory.dto.StockMovementRequest;
import com.equipe404.rotaviva.core.inventory.dto.StockMovementResponse;
import com.equipe404.rotaviva.core.inventory.enums.MovementType;
import com.equipe404.rotaviva.core.inventory.exception.InsufficientStockException;
import com.equipe404.rotaviva.core.operations.dto.OperationResult;
import com.equipe404.rotaviva.core.operations.exception.OperationKeyReusedException;
import com.equipe404.rotaviva.core.resources.repository.ResourceRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Concorrência, idempotência e rollback com PostgreSQL real (H2 não reproduz bloqueios de linha do mesmo modo).
 *
 * <p>Executado apenas quando {@code TEST_DB_URL} aponta para um banco PostgreSQL isolado, por exemplo
 * {@code TEST_DB_URL=jdbc:postgresql://postgres:5432/rota_viva_test}. O schema é recriado e apagado pelo teste:
 * nunca apontar para um banco com dados reais. Usuário e senha vêm de {@code TEST_DB_USERNAME} /
 * {@code TEST_DB_PASSWORD}, ou de {@code DB_USERNAME} / {@code DB_PASSWORD}.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = "jdbc:postgresql:.*")
class InventoryServicePostgresConcurrencyTest {

    private static final int THREADS = 12;

    @DynamicPropertySource
    static void postgres(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("TEST_DB_URL"));
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.datasource.username", () -> env("TEST_DB_USERNAME", "DB_USERNAME"));
        registry.add("spring.datasource.password", () -> env("TEST_DB_PASSWORD", "DB_PASSWORD"));
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> THREADS + 2);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }

    @Autowired
    private InventoryService service;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private CenterRepository centers;
    @Autowired
    private ResourceRepository resources;
    @Autowired
    private CoordinatorRepository coordinators;

    private InventoryTestData data;
    private Long author;
    private UUID center;
    private UUID resource;
    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        data = new InventoryTestData(jdbc, centers, resources, coordinators);
        data.clean();
        author = data.coordinator("autor@example.org");
        center = data.center("Centro A");
        resource = data.resource("Água");
        executor = Executors.newFixedThreadPool(THREADS);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
        data.clean();
    }

    @Test
    void concurrentEntriesOnNewBalanceAreAllApplied() throws Exception {
        List<Outcome> outcomes = race(i -> request(center, MovementType.ENTRADA, 5), i -> UUID.randomUUID());

        assertThat(outcomes).allMatch(Outcome::succeeded);
        assertThat(balance().onHand()).isEqualTo(THREADS * 5);
        assertThat(data.count("stock_balance")).isEqualTo(1);
        assertThat(data.count("stock_movements")).isEqualTo(THREADS);
        assertThat(data.count("processed_operations")).isEqualTo(THREADS);
    }

    @Test
    void concurrentRepetitionsOfSameKeyApplyOnce() throws Exception {
        UUID key = UUID.randomUUID();

        List<Outcome> outcomes = race(i -> request(center, MovementType.ENTRADA, 7), i -> key);

        assertThat(outcomes).allMatch(Outcome::succeeded);
        assertThat(outcomes.stream().map(o -> o.result().body().id()).distinct()).hasSize(1);
        assertThat(outcomes.stream().filter(o -> !o.result().replayed())).hasSize(1);
        assertThat(balance().onHand()).isEqualTo(7);
        assertThat(data.count("stock_movements")).isEqualTo(1);
        assertThat(data.count("processed_operations")).isEqualTo(1);
    }

    @Test
    void sameKeyForDifferentTargetsConcurrentlyIsConflict() throws Exception {
        UUID key = UUID.randomUUID();
        List<UUID> targets = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            targets.add(data.center("Centro " + i));
        }

        List<Outcome> outcomes = race(i -> request(targets.get(i), MovementType.ENTRADA, 1), i -> key);

        assertThat(outcomes.stream().filter(Outcome::succeeded)).hasSize(1);
        assertThat(outcomes.stream().filter(o -> !o.succeeded()))
                .allMatch(o -> o.error() instanceof OperationKeyReusedException);
        assertThat(data.count("stock_movements")).isEqualTo(1);
        assertThat(data.count("processed_operations")).isEqualTo(1);
    }

    @Test
    void concurrentAdjustmentsNeverMakeStockNegativeAndFailuresRollBack() throws Exception {
        service.registerMovement(UUID.randomUUID(), author, request(center, MovementType.ENTRADA, 10));

        List<Outcome> outcomes = race(i -> request(center, MovementType.AJUSTE, -3), i -> UUID.randomUUID());

        assertThat(outcomes.stream().filter(Outcome::succeeded)).hasSize(3);
        assertThat(outcomes.stream().filter(o -> !o.succeeded()))
                .allMatch(o -> o.error() instanceof InsufficientStockException);
        assertThat(balance().onHand()).isEqualTo(1);
        assertThat(data.count("stock_movements")).isEqualTo(4);
        assertThat(data.count("processed_operations")).isEqualTo(4);
    }

    private StockBalanceResponse balance() {
        return service.listBalances(center, resource).getFirst();
    }

    private StockMovementRequest request(UUID centerId, MovementType type, int quantity) {
        return new StockMovementRequest(centerId, resource, type, quantity, "Teste de concorrência");
    }

    private List<Outcome> race(java.util.function.IntFunction<StockMovementRequest> requests,
                               java.util.function.IntFunction<UUID> keys) throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<OperationResult<StockMovementResponse>>> futures = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            StockMovementRequest request = requests.apply(i);
            UUID key = keys.apply(i);
            Callable<OperationResult<StockMovementResponse>> call = () -> {
                start.await();
                return service.registerMovement(key, author, request);
            };
            futures.add(executor.submit(call));
        }
        start.countDown();
        List<Outcome> outcomes = new ArrayList<>();
        for (Future<OperationResult<StockMovementResponse>> future : futures) {
            try {
                outcomes.add(new Outcome(future.get(30, TimeUnit.SECONDS), null));
            } catch (ExecutionException exception) {
                outcomes.add(new Outcome(null, exception.getCause()));
            } catch (java.util.concurrent.TimeoutException exception) {
                throw new AssertionError("Operação concorrente não terminou", exception);
            }
        }
        return outcomes;
    }

    private static String env(String primary, String fallback) {
        String value = System.getenv(primary);
        return value != null ? value : System.getenv(fallback);
    }

    private record Outcome(OperationResult<StockMovementResponse> result, Throwable error) {
        boolean succeeded() {
            return error == null;
        }
    }
}
