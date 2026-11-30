package com.equipe404.rotaviva.core.inventory.entity;

import com.equipe404.rotaviva.core.inventory.enums.MovementType;
import com.equipe404.rotaviva.core.operations.entity.ProcessedOperation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Lançamento imutável que explica cada alteração manual do físico. */
@Entity
@Table(name = "stock_movements", indexes = {
        @Index(name = "idx_stock_movements_balance_created", columnList = "center_id, resource_id, created_at"),
        @Index(name = "idx_stock_movements_operation", columnList = "operation_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "center_id", nullable = false, updatable = false)
    private UUID centerId;

    @Column(name = "resource_id", nullable = false, updatable = false)
    private UUID resourceId;

    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns(value = {
            @JoinColumn(name = "center_id", referencedColumnName = "center_id", insertable = false, updatable = false),
            @JoinColumn(name = "resource_id", referencedColumnName = "resource_id", insertable = false, updatable = false)
    }, foreignKey = @ForeignKey(name = "fk_stock_movements_balance"))
    private StockBalance balance;

    @Column(name = "quantity_delta", nullable = false, updatable = false)
    private int quantityDelta;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20, updatable = false)
    private MovementType type;

    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    @Column(name = "reason", nullable = false, updatable = false)
    private String reason;

    @Column(name = "operation_id", nullable = false, updatable = false)
    private UUID operationId;

    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operation_id", insertable = false, updatable = false,
            foreignKey = @ForeignKey(name = "fk_stock_movements_operation"))
    private ProcessedOperation operation;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public StockMovement(StockBalanceId balanceId, MovementType type, int quantityDelta, String reason,
                         UUID operationId) {
        this.centerId = balanceId.centerId();
        this.resourceId = balanceId.resourceId();
        this.type = Objects.requireNonNull(type, "type");
        this.quantityDelta = quantityDelta;
        this.reason = Objects.requireNonNull(reason, "reason");
        this.operationId = Objects.requireNonNull(operationId, "operationId");
    }
}
