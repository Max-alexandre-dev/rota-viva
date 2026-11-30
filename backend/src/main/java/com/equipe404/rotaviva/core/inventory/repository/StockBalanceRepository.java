package com.equipe404.rotaviva.core.inventory.repository;

import com.equipe404.rotaviva.core.inventory.entity.StockBalance;
import com.equipe404.rotaviva.core.inventory.entity.StockBalanceId;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StockBalanceRepository extends JpaRepository<StockBalance, StockBalanceId> {

    /**
     * Cria o saldo zerado se ainda não existir. Chamadas concorrentes não falham: a segunda inserção é ignorada
     * pela chave primária composta.
     */
    @Modifying
    @Query(value = """
            insert into stock_balance (center_id, resource_id, on_hand, reserved, version)
            values (:centerId, :resourceId, 0, 0, 0)
            on conflict do nothing
            """, nativeQuery = true)
    int insertIfAbsent(@Param("centerId") UUID centerId, @Param("resourceId") UUID resourceId);

    /** Carrega o saldo com bloqueio de linha até o fim da transação. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from StockBalance b where b.id = :id")
    Optional<StockBalance> findForUpdate(@Param("id") StockBalanceId id);

    List<StockBalance> findAllByIdCenterId(UUID centerId, Sort sort);

    List<StockBalance> findAllByIdResourceId(UUID resourceId, Sort sort);
}
