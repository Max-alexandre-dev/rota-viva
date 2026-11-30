package com.equipe404.rotaviva.core.transfers.repository;

import com.equipe404.rotaviva.core.transfers.entity.TransferEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TransferEventRepository extends JpaRepository<TransferEvent, UUID> {

    List<TransferEvent> findAllByTransferIdOrderByCreatedAtAscIdAsc(UUID transferId);
}
