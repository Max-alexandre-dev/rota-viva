package com.equipe404.rotaviva.core.transfers.service;

import com.equipe404.rotaviva.core.inventory.entity.StockBalanceId;
import com.equipe404.rotaviva.core.transfers.enums.TransferStatus;
import com.equipe404.rotaviva.core.transfers.repository.TransferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransferCommitmentService {

    private final TransferRepository repository;

    @Transactional(readOnly = true)
    public Map<StockBalanceId, Integer> committedIncoming() {
        return repository.sumIncomingByStatus(TransferStatus.APROVADA).stream().collect(Collectors.toMap(
                commitment -> new StockBalanceId(commitment.destinationCenterId(), commitment.resourceId()),
                commitment -> Math.toIntExact(commitment.quantity())));
    }
}
