package com.equipe404.rotaviva.core.operations.service;

import com.equipe404.rotaviva.core.operations.dto.OperationCommand;
import com.equipe404.rotaviva.core.operations.dto.OperationResult;
import com.equipe404.rotaviva.core.operations.entity.ProcessedOperation;
import com.equipe404.rotaviva.core.operations.exception.OperationKeyReusedException;
import com.equipe404.rotaviva.core.operations.repository.ProcessedOperationRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class ProcessedOperationService {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ProcessedOperationRepository repository;
    private final ObjectMapper objectMapper;
    private final ObjectMapper canonicalMapper;

    public ProcessedOperationService(ProcessedOperationRepository repository,
                                     ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.canonicalMapper = JsonMapper.builder()
                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .build();
    }

    @Transactional(propagation = Propagation.MANDATORY, readOnly = true)
    public <T> Optional<OperationResult<T>> findReplay(UUID operationId, OperationCommand command, Class<T> type) {
        return repository.findById(operationId).map(operation -> {
            if (!operation.matches(command.action(), hash(command))) {
                throw new OperationKeyReusedException(operationId);
            }
            T body = objectMapper.convertValue(operation.getOutcome(), type);
            return new OperationResult<>(body, operation.getResponseStatus(), true);
        });
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public ProcessedOperation register(UUID operationId, OperationCommand command) {
        try {
            return repository.saveAndFlush(new ProcessedOperation(
                    operationId, command.action(), hash(command)));
        } catch (DataIntegrityViolationException exception) {
            throw new OperationKeyReusedException(operationId);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public <T> OperationResult<T> complete(ProcessedOperation operation, UUID entityId, int status, T body) {
        operation.complete(entityId, status, objectMapper.convertValue(body, MAP_TYPE));
        return new OperationResult<>(body, status, false);
    }

    String hash(OperationCommand command) {
        Map<String, Object> canonical = new TreeMap<>();
        canonical.put("action", command.action().name());
        canonical.put("data", new TreeMap<>(command.data()));
        try {
            byte[] json = canonicalMapper.writeValueAsBytes(canonical);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(json));
        } catch (JsonProcessingException | NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Falha ao calcular o hash do comando", exception);
        }
    }
}
