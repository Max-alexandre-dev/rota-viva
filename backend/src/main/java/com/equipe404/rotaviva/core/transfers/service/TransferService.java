package com.equipe404.rotaviva.core.transfers.service;

import com.equipe404.rotaviva.core.centers.service.CenterService;
import com.equipe404.rotaviva.core.inventory.dto.StockBalanceResponse;
import com.equipe404.rotaviva.core.inventory.entity.StockBalanceId;
import com.equipe404.rotaviva.core.inventory.service.InventoryService;
import com.equipe404.rotaviva.core.needs.service.NeedService;
import com.equipe404.rotaviva.core.operations.dto.OperationCommand;
import com.equipe404.rotaviva.core.operations.dto.OperationResult;
import com.equipe404.rotaviva.core.operations.dto.OperationStart;
import com.equipe404.rotaviva.core.operations.enums.OperationAction;
import com.equipe404.rotaviva.core.operations.service.ProcessedOperationService;
import com.equipe404.rotaviva.core.resources.service.ResourceService;
import com.equipe404.rotaviva.core.transfers.dto.TransferCreateRequest;
import com.equipe404.rotaviva.core.transfers.dto.TransferDecisionRequest;
import com.equipe404.rotaviva.core.transfers.dto.TransferEventResponse;
import com.equipe404.rotaviva.core.transfers.dto.TransferResponse;
import com.equipe404.rotaviva.core.transfers.entity.Transfer;
import com.equipe404.rotaviva.core.transfers.entity.TransferEvent;
import com.equipe404.rotaviva.core.transfers.enums.TransferEventType;
import com.equipe404.rotaviva.core.transfers.enums.TransferStatus;
import com.equipe404.rotaviva.core.transfers.exception.InsufficientOfferableException;
import com.equipe404.rotaviva.core.transfers.exception.InsufficientPlannableDeficitException;
import com.equipe404.rotaviva.core.transfers.exception.TransferConcurrentUpdateException;
import com.equipe404.rotaviva.core.transfers.exception.TransferNotFoundException;
import com.equipe404.rotaviva.core.transfers.mapper.TransferMapper;
import com.equipe404.rotaviva.core.transfers.repository.TransferEventRepository;
import com.equipe404.rotaviva.core.transfers.repository.TransferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class TransferService {

    static final int CREATED = 201;
    static final int OK = 200;
    private static final Sort LIST_ORDER = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));

    private final TransferRepository repository;
    private final TransferEventRepository eventRepository;
    private final NeedService needService;
    private final TransferMapper mapper;
    private final InventoryService inventoryService;
    private final CenterService centerService;
    private final ResourceService resourceService;
    private final ProcessedOperationService operations;

    @Transactional
    public OperationResult<TransferResponse> create(UUID operationId, Long coordinatorId,
                                                   TransferCreateRequest request) {
        inventoryService.ensureBalance(request.originCenterId(), request.resourceId());
        inventoryService.ensureBalance(request.destinationCenterId(), request.resourceId());

        OperationCommand command = new OperationCommand(OperationAction.TRANSFER_PROPOSAL, coordinatorId, Map.of(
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
        recordEvent(transfer, TransferEventType.CRIADA, operationId, Map.of("quantity", transfer.getQuantity()));
        return operations.complete(start.operation(), transfer.getId(), CREATED, mapper.toResponse(transfer));
    }

    @Transactional
    public OperationResult<TransferResponse> approve(UUID operationId, Long coordinatorId, UUID transferId) {
        OperationCommand command = new OperationCommand(OperationAction.TRANSFER_APPROVAL, coordinatorId,
                Map.of("transferId", transferId));
        return decide(operationId, transferId, command, () -> {
            Transfer transfer = lockTransfer(transferId);
            transfer.checkTransition(TransferStatus.APROVADA);
            StockBalanceId origin = new StockBalanceId(transfer.getOriginCenterId(), transfer.getResourceId());
            StockBalanceId destination =
                    new StockBalanceId(transfer.getDestinationCenterId(), transfer.getResourceId());
            inventoryService.lockBalances(List.of(origin, destination));

            int offerable = needService.offerable(origin.centerId(), origin.resourceId());
            if (transfer.getQuantity() > offerable) {
                throw new InsufficientOfferableException(offerable, transfer.getQuantity());
            }
            int deficit = needService.plannableDeficit(destination.centerId(), destination.resourceId());
            if (transfer.getQuantity() > deficit) {
                throw new InsufficientPlannableDeficitException(deficit, transfer.getQuantity());
            }

            StockBalanceResponse originAfter = inventoryService.reserve(origin, transfer.getQuantity());
            transfer.transitionTo(TransferStatus.APROVADA);
            return new Decision(transfer, TransferEventType.APROVADA, Map.of(
                    "quantity", transfer.getQuantity(),
                    "originOfferableBefore", offerable,
                    "destinationPlannableDeficitBefore", deficit,
                    "originReservedAfter", originAfter.reserved()));
        });
    }

    @Transactional
    public OperationResult<TransferResponse> reject(UUID operationId, Long coordinatorId, UUID transferId,
                                                    TransferDecisionRequest request) {
        OperationCommand command = new OperationCommand(OperationAction.TRANSFER_REJECTION, coordinatorId,
                Map.of("transferId", transferId, "reason", request.reason()));
        return decide(operationId, transferId, command, () -> {
            Transfer transfer = lockTransfer(transferId);
            transfer.transitionTo(TransferStatus.REJEITADA);
            return new Decision(transfer, TransferEventType.REJEITADA, Map.of("reason", request.reason()));
        });
    }

    @Transactional
    public OperationResult<TransferResponse> cancel(UUID operationId, Long coordinatorId, UUID transferId,
                                                    TransferDecisionRequest request) {
        OperationCommand command = new OperationCommand(OperationAction.TRANSFER_CANCELLATION, coordinatorId,
                Map.of("transferId", transferId, "reason", request.reason()));
        return decide(operationId, transferId, command, () -> {
            Transfer transfer = lockTransfer(transferId);
            transfer.checkTransition(TransferStatus.CANCELADA);
            StockBalanceId origin = new StockBalanceId(transfer.getOriginCenterId(), transfer.getResourceId());
            StockBalanceResponse originAfter = inventoryService.release(origin, transfer.getQuantity());
            transfer.transitionTo(TransferStatus.CANCELADA);
            return new Decision(transfer, TransferEventType.CANCELADA, Map.of(
                    "reason", request.reason(),
                    "quantityReleased", transfer.getQuantity(),
                    "originReservedAfter", originAfter.reserved()));
        });
    }

    @Transactional(readOnly = true)
    public List<TransferEventResponse> events(UUID transferId) {
        if (!repository.existsById(transferId)) {
            throw new TransferNotFoundException(transferId);
        }
        List<TransferEvent> events = eventRepository.findAllByTransferIdOrderByCreatedAtAscIdAsc(transferId);
        Map<UUID, Long> authors = operations.authors(events.stream().map(TransferEvent::getOperationId).toList());
        return events.stream().map(event -> new TransferEventResponse(event.getId(), event.getEventType(),
                event.getOperationId(), authors.get(event.getOperationId()), event.getMetadata(),
                event.getCreatedAt())).toList();
    }

    @Transactional(readOnly = true)
    public Map<TransferStatus, Long> countByStatus() {
        Map<TransferStatus, Long> counts = new EnumMap<>(TransferStatus.class);
        for (TransferStatus status : TransferStatus.values()) {
            counts.put(status, 0L);
        }
        repository.countByStatus().forEach(count -> counts.put(count.status(), count.count()));
        return counts;
    }

    private OperationResult<TransferResponse> decide(UUID operationId, UUID transferId, OperationCommand command,
                                                     Supplier<Decision> action) {
        try {
            OperationStart<TransferResponse> start = operations.start(operationId, command, TransferResponse.class);
            if (start.isReplay()) {
                return start.replay();
            }
            Decision decision = action.get();
            Transfer transfer = repository.saveAndFlush(decision.transfer());
            recordEvent(transfer, decision.type(), operationId, decision.metadata());
            return operations.complete(start.operation(), transfer.getId(), OK, mapper.toResponse(transfer));
        } catch (ConcurrencyFailureException exception) {
            throw new TransferConcurrentUpdateException(transferId, exception);
        }
    }

    private Transfer lockTransfer(UUID id) {
        return repository.findForUpdate(id).orElseThrow(() -> new TransferNotFoundException(id));
    }

    private void recordEvent(Transfer transfer, TransferEventType type, UUID operationId,
                             Map<String, Object> metadata) {
        eventRepository.saveAndFlush(new TransferEvent(transfer.getId(), type, operationId, metadata));
    }

    private record Decision(Transfer transfer, TransferEventType type, Map<String, Object> metadata) {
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
