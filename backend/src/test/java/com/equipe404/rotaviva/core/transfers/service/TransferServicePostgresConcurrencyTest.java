package com.equipe404.rotaviva.core.transfers.service;

import com.equipe404.rotaviva.core.centers.repository.CenterRepository;
import com.equipe404.rotaviva.core.coordinators.repository.CoordinatorRepository;
import com.equipe404.rotaviva.core.inventory.InventoryTestData;
import com.equipe404.rotaviva.core.operations.dto.OperationResult;
import com.equipe404.rotaviva.core.resources.repository.ResourceRepository;
import com.equipe404.rotaviva.core.transfers.dto.TransferCreateRequest;
import com.equipe404.rotaviva.core.transfers.dto.TransferResponse;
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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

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
    private JdbcTemplate jdbc;
    @Autowired
    private CenterRepository centers;
    @Autowired
    private ResourceRepository resources;
    @Autowired
    private CoordinatorRepository coordinators;

    private InventoryTestData data;
    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        data = new InventoryTestData(jdbc, centers, resources, coordinators);
        data.clean();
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
                return service.create(key, request);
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

    private static String env(String primary, String fallback) {
        String value = System.getenv(primary);
        return value != null ? value : System.getenv(fallback);
    }
}
