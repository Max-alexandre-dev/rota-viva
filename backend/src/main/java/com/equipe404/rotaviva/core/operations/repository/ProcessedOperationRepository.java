package com.equipe404.rotaviva.core.operations.repository;

import com.equipe404.rotaviva.core.operations.entity.ProcessedOperation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ProcessedOperationRepository extends JpaRepository<ProcessedOperation, UUID> {

    @Modifying
    @Query(value = """
            insert into processed_operations (operation_id, action_type, coordinator_id, request_hash, created_at)
            values (:operationId, :actionType, :coordinatorId, :requestHash, current_timestamp)
            on conflict do nothing
            """, nativeQuery = true)
    int insertIfAbsent(@Param("operationId") UUID operationId,
                       @Param("actionType") String actionType,
                       @Param("coordinatorId") Long coordinatorId,
                       @Param("requestHash") String requestHash);
}
