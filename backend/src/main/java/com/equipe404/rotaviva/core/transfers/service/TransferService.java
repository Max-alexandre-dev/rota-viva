package com.equipe404.rotaviva.core.transfers.service;

import com.equipe404.rotaviva.core.centers.service.CenterService;
import com.equipe404.rotaviva.core.inventory.service.InventoryService;
import com.equipe404.rotaviva.core.operations.dto.OperationCommand;
import com.equipe404.rotaviva.core.operations.dto.OperationResult;
import com.equipe404.rotaviva.core.operations.dto.OperationStart;
import com.equipe404.rotaviva.core.operations.enums.OperationAction;
import com.equipe404.rotaviva.core.operations.service.ProcessedOperationService;
import com.equipe404.rotaviva.core.resources.service.ResourceService;
import com.equipe404.rotaviva.core.transfers.dto.TransferCreateRequest;
import com.equipe404.rotaviva.core.transfers.dto.TransferResponse;
import com.equipe404.rotaviva.core.transfers.entity.Transfer;
import com.equipe404.rotaviva.core.transfers.enums.TransferStatus;
import com.equipe404.rotaviva.core.transfers.exception.TransferNotFoundException;
import com.equipe404.rotaviva.core.transfers.mapper.TransferMapper;
import com.equipe404.rotaviva.core.transfers.repository.TransferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransferService {

    static final int CREATED = 201;
    private static final Sort LIST_ORDER = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));

    private final TransferRepository repository;
    private final TransferMapper mapper;
    private final InventoryService inventoryService;
    private final CenterService centerService;
    private final ResourceService resourceService;
    private final ProcessedOperationService operations;

    @Transactional
    public OperationResult<TransferResponse> create(UUID operationId, TransferCreateRequest request) {
        inventoryService.ensureBalance(request.originCenterId(), request.resourceId());
        inventoryService.ensureBalance(request.destinationCenterId(), request.resourceId());

        OperationCommand command = new OperationCommand(OperationAction.TRANSFER_PROPOSAL, Map.of(
                "originCenterId", request.originCenterId(),
                "destinationCenterId", request.destinationCenterId(),
                "resourceId", request.resourceId(),
                "quantity", request.quantity(),
                "reason", request.reason()));
        OperationStart<TransferResponse> start = operations.start(operationId, command, TransferResponse.class);
        if (start.isReplay()) {
            return start.replay();
        }

        Transfer transfer = repository.saveAndFlush(mapper.toEntity(request));
        return operations.complete(start.operation(), transfer.getId(), CREATED, mapper.toResponse(transfer));
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> list(TransferStatus status, UUID centerId, UUID resourceId) {
        if (centerId != null) {
            centerService.ensureExists(centerId);
        }
        if (resourceId != null) {
            resourceService.ensureExists(resourceId);
        }
        Specification<Transfer> filter = (root, query, builder) -> builder.conjunction();
        if (status != null) {
            filter = filter.and((root, query, builder) -> builder.equal(root.get("status"), status));
        }
        if (centerId != null) {
            filter = filter.and((root, query, builder) -> builder.or(
                    builder.equal(root.get("originCenterId"), centerId),
                    builder.equal(root.get("destinationCenterId"), centerId)));
        }
        if (resourceId != null) {
            filter = filter.and((root, query, builder) -> builder.equal(root.get("resourceId"), resourceId));
        }
        return repository.findAll(filter, LIST_ORDER).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TransferResponse get(UUID id) {
        return repository.findById(id).map(mapper::toResponse).orElseThrow(() -> new TransferNotFoundException(id));
    }
}
