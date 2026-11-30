package com.equipe404.rotaviva.core.transfers.repository;

import com.equipe404.rotaviva.core.transfers.dto.IncomingCommitment;
import com.equipe404.rotaviva.core.transfers.dto.TransferStatusCount;
import com.equipe404.rotaviva.core.transfers.entity.Transfer;
import com.equipe404.rotaviva.core.transfers.enums.TransferStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransferRepository extends JpaRepository<Transfer, UUID>, JpaSpecificationExecutor<Transfer> {

    @Query("""
            select new com.equipe404.rotaviva.core.transfers.dto.TransferStatusCount(t.status, count(t))
            from Transfer t
            group by t.status
            """)
    List<TransferStatusCount> countByStatus();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Transfer t where t.id = :id")
    Optional<Transfer> findForUpdate(@Param("id") UUID id);

    @Query("""
            select new com.equipe404.rotaviva.core.transfers.dto.IncomingCommitment(
                t.destinationCenterId, t.resourceId, sum(t.quantity))
            from Transfer t
            where t.status = :status
            group by t.destinationCenterId, t.resourceId
            """)
    List<IncomingCommitment> sumIncomingByStatus(@Param("status") TransferStatus status);
}
