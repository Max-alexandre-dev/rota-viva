package com.equipe404.rotaviva.core.operations.entity;

import com.equipe404.rotaviva.core.coordinators.entity.Coordinator;
import com.equipe404.rotaviva.core.operations.enums.OperationAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "processed_operations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProcessedOperation {

    @Id
    @Column(name = "operation_id", nullable = false, updatable = false)
    private UUID operationId;

    @Column(name = "action_type", nullable = false, length = 40, updatable = false)
    private String actionType;

    @Column(name = "entity_id")
    private UUID entityId;

    @Column(name = "coordinator_id", nullable = false, updatable = false)
    private Long coordinatorId;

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

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public void complete(UUID entityId, int responseStatus, Map<String, Object> outcome) {
        if (this.outcome != null) {
            throw new IllegalStateException("Operação " + operationId + " já concluída");
        }
        this.entityId = entityId;
        this.responseStatus = responseStatus;
        this.outcome = Map.copyOf(outcome);
    }

    public boolean matches(OperationAction action, String hash) {
        return action.name().equals(actionType) && requestHash.equals(hash);
    }
}
