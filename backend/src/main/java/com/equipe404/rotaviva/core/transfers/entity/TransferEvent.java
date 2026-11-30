package com.equipe404.rotaviva.core.transfers.entity;

import com.equipe404.rotaviva.core.operations.entity.ProcessedOperation;
import com.equipe404.rotaviva.core.transfers.enums.TransferEventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "transfer_events", indexes = {
        @Index(name = "idx_transfer_events_transfer_created", columnList = "transfer_id, created_at"),
        @Index(name = "idx_transfer_events_operation", columnList = "operation_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TransferEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "transfer_id", nullable = false, updatable = false)
    private UUID transferId;

    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transfer_id", insertable = false, updatable = false,
            foreignKey = @ForeignKey(name = "fk_transfer_events_transfer"))
    private Transfer transfer;

    @Getter(AccessLevel.NONE)
    @Column(name = "event_type", nullable = false, length = 30, updatable = false)
    private String eventType;

    @Column(name = "operation_id", nullable = false, updatable = false)
    private UUID operationId;

    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operation_id", insertable = false, updatable = false,
            foreignKey = @ForeignKey(name = "fk_transfer_events_operation"))
    private ProcessedOperation operation;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", updatable = false)
    private Map<String, Object> metadata;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public TransferEvent(UUID transferId, TransferEventType type, UUID operationId, Map<String, Object> metadata) {
        this.transferId = Objects.requireNonNull(transferId, "transferId");
        this.eventType = Objects.requireNonNull(type, "type").name();
        this.operationId = Objects.requireNonNull(operationId, "operationId");
        this.metadata = Map.copyOf(metadata);
    }

    public TransferEventType getEventType() {
        return TransferEventType.valueOf(eventType);
    }
}
