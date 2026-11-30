package com.equipe404.rotaviva.core.transfers.entity;

import com.equipe404.rotaviva.core.inventory.entity.StockBalance;
import com.equipe404.rotaviva.core.transfers.enums.TransferStatus;
import com.equipe404.rotaviva.core.transfers.exception.InvalidTransferTransitionException;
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
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transfers", indexes = {
        @Index(name = "idx_transfers_status", columnList = "status"),
        @Index(name = "idx_transfers_destination_resource", columnList = "destination_center_id, resource_id"),
        @Index(name = "idx_transfers_origin_resource", columnList = "origin_center_id, resource_id")
})
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Transfer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "origin_center_id", nullable = false, updatable = false)
    private UUID originCenterId;

    @Column(name = "destination_center_id", nullable = false, updatable = false)
    private UUID destinationCenterId;

    @Column(name = "resource_id", nullable = false, updatable = false)
    private UUID resourceId;

    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns(value = {
            @JoinColumn(name = "origin_center_id", referencedColumnName = "center_id",
                    insertable = false, updatable = false),
            @JoinColumn(name = "resource_id", referencedColumnName = "resource_id",
                    insertable = false, updatable = false)
    }, foreignKey = @ForeignKey(name = "fk_transfers_origin_balance"))
    private StockBalance originBalance;

    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns(value = {
            @JoinColumn(name = "destination_center_id", referencedColumnName = "center_id",
                    insertable = false, updatable = false),
            @JoinColumn(name = "resource_id", referencedColumnName = "resource_id",
                    insertable = false, updatable = false)
    }, foreignKey = @ForeignKey(name = "fk_transfers_destination_balance"))
    private StockBalance destinationBalance;

    @Column(name = "quantity", nullable = false, updatable = false)
    private int quantity;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TransferStatus status = TransferStatus.PROPOSTA;

    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    @Column(name = "reason", nullable = false, updatable = false)
    private String reason;

    @Version
    @Column(name = "version", nullable = false)
    private int version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public void checkTransition(TransferStatus target) {
        boolean allowed = switch (target) {
            case APROVADA, REJEITADA -> status == TransferStatus.PROPOSTA;
            case CANCELADA -> status == TransferStatus.APROVADA;
            case PROPOSTA -> false;
        };
        if (!allowed) {
            throw new InvalidTransferTransitionException(id, status, target);
        }
    }

    public void transitionTo(TransferStatus target) {
        checkTransition(target);
        status = target;
    }
}
