package com.equipe404.rotaviva.core.transfers.service;

import com.equipe404.rotaviva.core.centers.repository.CenterRepository;
import com.equipe404.rotaviva.core.coordinators.repository.CoordinatorRepository;
import com.equipe404.rotaviva.core.inventory.InventoryTestData;
import com.equipe404.rotaviva.core.needs.dto.NeedCreateRequest;
import com.equipe404.rotaviva.core.needs.enums.NeedPriority;
import com.equipe404.rotaviva.core.needs.service.NeedService;
import com.equipe404.rotaviva.core.operations.dto.OperationResult;
import com.equipe404.rotaviva.core.resources.repository.ResourceRepository;
import com.equipe404.rotaviva.core.transfers.dto.TransferCreateRequest;
import com.equipe404.rotaviva.core.transfers.dto.TransferDecisionRequest;
import com.equipe404.rotaviva.core.transfers.dto.TransferResponse;
import com.equipe404.rotaviva.core.transfers.exception.InsufficientOfferableException;
import com.equipe404.rotaviva.core.transfers.exception.InsufficientPlannableDeficitException;
import com.equipe404.rotaviva.core.transfers.exception.InvalidTransferTransitionException;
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
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = "jdbc:postgresql:.*")
class TransferServicePostgresConcurrencyTest {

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
    private TransferService service;
    @Autowired
    private NeedService needService;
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
    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        data = new InventoryTestData(jdbc, centers, resources, coordinators);
        data.clean();
        author = data.coordinator("autor@example.org");
        executor = Executors.newFixedThreadPool(THREADS);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
        data.clean();
    }

    @Test
    void concurrentRepetitionsOfSameKeyCreateOneProposal() throws Exception {
        TransferCreateRequest request = new TransferCreateRequest(data.center("A"), data.center("B"),
                data.resource("Água"), 10, "Concorrência");
        UUID key = UUID.randomUUID();
        CountDownLatch start = new CountDownLatch(1);
        List<Future<OperationResult<TransferResponse>>> futures = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            futures.add(executor.submit(() -> {
                start.await();
                return service.create(key, author, request);
            }));
        }
        start.countDown();

        List<OperationResult<TransferResponse>> results = new ArrayList<>();
        for (Future<OperationResult<TransferResponse>> future : futures) {
            results.add(future.get(30, TimeUnit.SECONDS));
        }

        assertThat(results.stream().map(result -> result.body().id()).distinct()).hasSize(1);
        assertThat(results.stream().filter(result -> !result.replayed())).hasSize(1);
        assertThat(data.count("transfers")).isEqualTo(1);
        assertThat(data.count("processed_operations")).isEqualTo(1);
    }

    @Test
    void competingApprovalsNeverReserveBeyondOriginOfferable() throws Exception {
        UUID water = data.resource("Água");
        UUID origin = data.center("Origem");
        data.setOnHand(origin, water, 100);
        List<UUID> transfers = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            UUID destination = data.center("Destino " + i);
            needService.create(new NeedCreateRequest(destination, water, 1000, 0, NeedPriority.ALTA));
            transfers.add(propose(origin, destination, water, 20));
        }

        List<Throwable> errors = race(i -> service.approve(UUID.randomUUID(), author, transfers.get(i)));

        assertThat(errors.stream().filter(Objects::isNull)).hasSize(5);
        assertThat(errors.stream().filter(Objects::nonNull))
                .allMatch(error -> error instanceof InsufficientOfferableException);
        assertThat(reserved(origin, water)).isEqualTo(100);
        assertThat(approvedCount()).isEqualTo(5);
    }

    @Test
    void competingApprovalsNeverExceedDestinationDeficit() throws Exception {
        UUID water = data.resource("Água");
        UUID destination = data.center("Destino");
        needService.create(new NeedCreateRequest(destination, water, 100, 0, NeedPriority.ALTA));
        List<UUID> transfers = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            UUID origin = data.center("Origem " + i);
            data.setOnHand(origin, water, 100);
            transfers.add(propose(origin, destination, water, 30));
        }

        List<Throwable> errors = race(i -> service.approve(UUID.randomUUID(), author, transfers.get(i)));

        assertThat(errors.stream().filter(Objects::isNull)).hasSize(3);
        assertThat(errors.stream().filter(Objects::nonNull))
                .allMatch(error -> error instanceof InsufficientPlannableDeficitException);
        assertThat(approvedCount()).isEqualTo(3);
        assertThat(jdbc.queryForObject("select coalesce(sum(reserved), 0) from stock_balance", Integer.class))
                .isEqualTo(90);
    }

    @Test
    void concurrentApprovalsWithSameKeyReserveOnce() throws Exception {
        UUID water = data.resource("Água");
        UUID origin = data.center("Origem");
        UUID destination = data.center("Destino");
        data.setOnHand(origin, water, 100);
        needService.create(new NeedCreateRequest(destination, water, 100, 0, NeedPriority.ALTA));
        UUID transfer = propose(origin, destination, water, 40);
        UUID key = UUID.randomUUID();

        List<Throwable> errors = race(i -> service.approve(key, author, transfer));

        assertThat(errors).allMatch(Objects::isNull);
        assertThat(reserved(origin, water)).isEqualTo(40);
        assertThat(jdbc.queryForObject("select count(*) from transfer_events where event_type = 'APROVADA'",
                Integer.class)).isEqualTo(1);
    }

    @Test
    void concurrentCancellationsReleaseReservationOnce() throws Exception {
        UUID water = data.resource("Água");
        UUID origin = data.center("Origem");
        UUID destination = data.center("Destino");
        data.setOnHand(origin, water, 100);
        needService.create(new NeedCreateRequest(destination, water, 100, 0, NeedPriority.ALTA));
        UUID transfer = propose(origin, destination, water, 40);
        service.approve(UUID.randomUUID(), author, transfer);

        List<Throwable> errors = race(i -> service.cancel(UUID.randomUUID(), author, transfer,
                new TransferDecisionRequest("Cancelamento " + i)));

        assertThat(errors.stream().filter(Objects::isNull)).hasSize(1);
        assertThat(errors.stream().filter(Objects::nonNull))
                .allMatch(error -> error instanceof InvalidTransferTransitionException);
        assertThat(reserved(origin, water)).isZero();
    }

    private UUID propose(UUID origin, UUID destination, UUID resource, int quantity) {
        return service.create(UUID.randomUUID(), author,
                new TransferCreateRequest(origin, destination, resource, quantity, "Teste")).body().id();
    }

    private List<Throwable> race(IntFunction<Object> action) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            int index = i;
            futures.add(executor.submit(() -> {
                start.await();
                return action.apply(index);
            }));
        }
        start.countDown();
        List<Throwable> errors = new ArrayList<>();
        for (Future<Object> future : futures) {
            try {
                future.get(30, TimeUnit.SECONDS);
                errors.add(null);
            } catch (ExecutionException exception) {
                errors.add(exception.getCause());
            }
        }
        return errors;
    }

    private int reserved(UUID center, UUID resource) {
        return jdbc.queryForObject("select reserved from stock_balance where center_id = ? and resource_id = ?",
                Integer.class, center, resource);
    }

    private int approvedCount() {
        return jdbc.queryForObject("select count(*) from transfers where status = 'APROVADA'", Integer.class);
    }

    private static String env(String primary, String fallback) {
        String value = System.getenv(primary);
        return value != null ? value : System.getenv(fallback);
    }
}
