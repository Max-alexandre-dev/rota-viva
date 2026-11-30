package com.equipe404.rotaviva.core.needs.entity;

import com.equipe404.rotaviva.core.inventory.entity.StockBalance;
import com.equipe404.rotaviva.core.needs.enums.NeedPriority;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "needs", uniqueConstraints = @UniqueConstraint(
        name = "uk_needs_center_resource", columnNames = {"center_id", "resource_id"}))
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Need {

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
    }, foreignKey = @ForeignKey(name = "fk_needs_stock_balance"))
    private StockBalance balance;

    @Setter
    @Column(name = "target", nullable = false)
    private int target;

    @Setter
    @Column(name = "minimum_reserve", nullable = false)
    private int minimumReserve;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 10)
    private NeedPriority priority;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
