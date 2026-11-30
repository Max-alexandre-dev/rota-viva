package com.equipe404.rotaviva.core.operations.service;

import com.equipe404.rotaviva.core.operations.dto.OperationCommand;
import com.equipe404.rotaviva.core.operations.enums.OperationAction;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessedOperationServiceTest {

    private final ProcessedOperationService service = new ProcessedOperationService(null, new ObjectMapper());
    private final UUID center = UUID.randomUUID();

    @Test
    void hashIgnoresPropertyOrder() {
        Map<String, Object> first = new LinkedHashMap<>();
        first.put("centerId", center);
        first.put("quantity", 10);
        Map<String, Object> second = new LinkedHashMap<>();
        second.put("quantity", 10);
        second.put("centerId", center);

        assertThat(service.hash(command(first))).isEqualTo(service.hash(command(second)))
                .hasSize(64);
    }

    @Test
    void hashChangesWithData() {
        String base = service.hash(command(Map.of("centerId", center, "quantity", 10)));

        assertThat(service.hash(command(Map.of("centerId", center, "quantity", 11)))).isNotEqualTo(base);
        assertThat(service.hash(command(Map.of("centerId", UUID.randomUUID(), "quantity", 10))))
                .isNotEqualTo(base);
    }

    @Test
    void hashChangesWithAuthor() {
        Map<String, Object> data = Map.of("centerId", center, "quantity", 10);

        assertThat(service.hash(new OperationCommand(OperationAction.STOCK_MOVEMENT, 2L, data)))
                .isNotEqualTo(service.hash(command(data)));
    }

    private static OperationCommand command(Map<String, Object> data) {
        return new OperationCommand(OperationAction.STOCK_MOVEMENT, 1L, data);
    }
}
