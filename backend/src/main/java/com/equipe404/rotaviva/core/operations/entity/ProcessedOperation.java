package com.equipe404.rotaviva.core.operations.entity;

import com.equipe404.rotaviva.core.coordinators.entity.Coordinator;
import com.equipe404.rotaviva.core.operations.enums.OperationAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Registro de uma escrita crítica já confirmada. A chave primária é a chave idempotente enviada pelo cliente,
 * o que garante no banco que a mesma operação não seja aplicada duas vezes.
 */
@Entity
@Table(name = "processed_operations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProcessedOperation implements Persistable<UUID> {

    @Id
    @Column(name = "operation_id", nullable = false, updatable = false)
    private UUID operationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 40, updatable = false)
    private OperationAction actionType;

    /** Referência lógica à entidade criada pela operação, sem FK. */
    @Column(name = "entity_id")
    private UUID entityId;

    /** Autor da operação. Nulo até a autenticação JWT (etapa 11) fornecer a identidade. */
    @Column(name = "coordinator_id", updatable = false)
    private Long coordinatorId;

    /** Mapeado somente para gerar a FK; a escrita usa {@link #coordinatorId}. */
    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coordinator_id", insertable = false, updatable = false,
            foreignKey = @ForeignKey(name = "fk_processed_operations_coordinator"))
    private Coordinator coordinator;

    @Column(name = "request_hash", nullable = false, length = 64, updatable = false)
    private String requestHash;

    @Column(name = "response_status")
    private Integer responseStatus;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "outcome")
    private Map<String, Object> outcome;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Transient
    @Getter(AccessLevel.NONE)
    private boolean isNew = true;

    public ProcessedOperation(UUID operationId, OperationAction actionType, String requestHash) {
        this.operationId = Objects.requireNonNull(operationId, "operationId");
        this.actionType = Objects.requireNonNull(actionType, "actionType");
        this.requestHash = Objects.requireNonNull(requestHash, "requestHash");
    }

    /** Registra o resultado confirmado, devolvido sem reprocessamento quando a mesma chave for repetida. */
    public void complete(UUID entityId, int responseStatus, Map<String, Object> outcome) {
        if (this.outcome != null) {
            throw new IllegalStateException("Operação " + operationId + " já concluída");
        }
        this.entityId = entityId;
        this.responseStatus = responseStatus;
        this.outcome = Map.copyOf(outcome);
    }

    public boolean matches(OperationAction action, String hash) {
        return actionType == action && requestHash.equals(hash);
    }

    @Override
    public UUID getId() {
        return operationId;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        isNew = false;
    }
}
