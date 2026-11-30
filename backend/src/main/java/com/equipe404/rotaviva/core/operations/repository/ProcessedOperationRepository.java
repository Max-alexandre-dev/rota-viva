package com.equipe404.rotaviva.core.operations.repository;

import com.equipe404.rotaviva.core.operations.entity.ProcessedOperation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProcessedOperationRepository extends JpaRepository<ProcessedOperation, UUID> {
}
