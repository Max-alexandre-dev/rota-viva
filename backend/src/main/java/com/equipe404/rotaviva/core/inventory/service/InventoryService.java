package com.equipe404.rotaviva.core.inventory.service;

import com.equipe404.rotaviva.core.centers.service.CenterService;
import com.equipe404.rotaviva.core.inventory.dto.StockBalanceResponse;
import com.equipe404.rotaviva.core.inventory.dto.StockMovementHistoryResponse;
import com.equipe404.rotaviva.core.inventory.dto.StockMovementQuery;
import com.equipe404.rotaviva.core.inventory.dto.StockMovementRequest;
import com.equipe404.rotaviva.core.inventory.dto.StockMovementResponse;
import com.equipe404.rotaviva.core.inventory.entity.StockBalance;
import com.equipe404.rotaviva.core.inventory.entity.StockBalanceId;
import com.equipe404.rotaviva.core.inventory.entity.StockMovement;
import com.equipe404.rotaviva.core.inventory.exception.StockConcurrentUpdateException;
import com.equipe404.rotaviva.core.inventory.mapper.InventoryMapper;
import com.equipe404.rotaviva.core.inventory.repository.StockBalanceRepository;
import com.equipe404.rotaviva.core.inventory.repository.StockMovementRepository;
import com.equipe404.rotaviva.core.operations.dto.OperationCommand;
import com.equipe404.rotaviva.core.operations.dto.OperationResult;
import com.equipe404.rotaviva.core.operations.dto.OperationStart;
import com.equipe404.rotaviva.core.operations.enums.OperationAction;
import com.equipe404.rotaviva.core.operations.service.ProcessedOperationService;
import com.equipe404.rotaviva.core.resources.service.ResourceService;
import com.equipe404.rotaviva.infra.pagination.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Dono das regras de saldo: nenhuma outra funcionalidade altera {@code stock_balance} diretamente. */
@Service
@RequiredArgsConstructor
public class InventoryService {

    static final int CREATED = 201;
    static final int DEFAULT_PAGE_SIZE = 20;
    private static final Comparator<StockBalanceId> LOCK_ORDER = Comparator
            .comparing(StockBalanceId::centerId).thenComparing(StockBalanceId::resourceId);
    private static final Sort BALANCE_ORDER = Sort.by("id.centerId", "id.resourceId");

    private final StockBalanceRepository balanceRepository;
    private final StockMovementRepository movementRepository;
    private final InventoryMapper mapper;
    private final CenterService centerService;
    private final ResourceService resourceService;
    private final ProcessedOperationService operations;

    /**
     * Registra entrada ou ajuste. Saldo, movimentação e operação processada são confirmados na mesma transação;
     * a mesma chave com o mesmo comando devolve o resultado original sem novo lançamento.
     */
    @Transactional
    public OperationResult<StockMovementResponse> registerMovement(UUID operationId, Long coordinatorId,
                                                                StockMovementRequest request) {
        centerService.ensureExists(request.centerId());
        resourceService.ensureExists(request.resourceId());

        OperationCommand command = new OperationCommand(OperationAction.STOCK_MOVEMENT, coordinatorId, Map.of(
                "centerId", request.centerId(),
                "resourceId", request.resourceId(),
                "type", request.type(),
                "quantity", request.quantity(),
                "reason", request.reason()));

        StockBalanceId balanceId = new StockBalanceId(request.centerId(), request.resourceId());
        try {
            return applyMovement(operationId, request, command, balanceId);
        } catch (ConcurrencyFailureException exception) {
            throw new StockConcurrentUpdateException(balanceId, exception);
        }
    }

    private OperationResult<StockMovementResponse> applyMovement(UUID operationId, StockMovementRequest request,
                                                                OperationCommand command, StockBalanceId balanceId) {
        // O bloqueio do saldo serializa chamadas concorrentes para o mesmo centro/recurso, inclusive repetições
        // da mesma chave: a segunda só consulta a operação depois que a primeira for confirmada.
        StockBalance balance = lockBalance(balanceId);

        OperationStart<StockMovementResponse> start =
                operations.start(operationId, command, StockMovementResponse.class);
        if (start.isReplay()) {
            return start.replay();
        }

        balance.adjustOnHand(request.quantity());
        StockMovement movement = movementRepository.saveAndFlush(
                new StockMovement(balance.getId(), request.type(), request.quantity(), request.reason(), operationId));

        StockMovementResponse response = mapper.toResponse(movement, balance);
        return operations.complete(start.operation(), movement.getId(), CREATED, response);
    }

    /** Lista saldos, opcionalmente filtrados por centro e/ou recurso. Combinações sem saldo não aparecem. */
    @Transactional(readOnly = true)
    public List<StockBalanceResponse> listBalances(UUID centerId, UUID resourceId) {
        if (centerId != null) {
            centerService.ensureExists(centerId);
        }
        if (resourceId != null) {
            resourceService.ensureExists(resourceId);
        }
        List<StockBalance> balances;
        if (centerId != null && resourceId != null) {
            balances = balanceRepository.findById(new StockBalanceId(centerId, resourceId)).stream().toList();
        } else if (centerId != null) {
            balances = balanceRepository.findAllByIdCenterId(centerId, BALANCE_ORDER);
        } else if (resourceId != null) {
            balances = balanceRepository.findAllByIdResourceId(resourceId, BALANCE_ORDER);
        } else {
            balances = balanceRepository.findAll(BALANCE_ORDER);
        }
        return balances.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<StockMovementHistoryResponse> listMovements(StockMovementQuery query) {
        if (query.centerId() != null) {
            centerService.ensureExists(query.centerId());
        }
        if (query.resourceId() != null) {
            resourceService.ensureExists(query.resourceId());
        }
        if (query.from() != null && query.to() != null && query.from().isAfter(query.to())) {
            throw new IllegalArgumentException("from: deve ser anterior ou igual a to");
        }
        Specification<StockMovement> filter = (root, criteria, builder) -> builder.conjunction();
        if (query.centerId() != null) {
            filter = filter.and((root, criteria, builder) -> builder.equal(root.get("centerId"), query.centerId()));
        }
        if (query.resourceId() != null) {
            filter = filter.and((root, criteria, builder) ->
                    builder.equal(root.get("resourceId"), query.resourceId()));
        }
        if (query.type() != null) {
            filter = filter.and((root, criteria, builder) -> builder.equal(root.get("type"), query.type()));
        }
        if (query.from() != null) {
            filter = filter.and((root, criteria, builder) ->
                    builder.greaterThanOrEqualTo(root.get("createdAt"), query.from()));
        }
        if (query.to() != null) {
            filter = filter.and((root, criteria, builder) ->
                    builder.lessThanOrEqualTo(root.get("createdAt"), query.to()));
        }
        Sort.Direction direction = query.direction() == null ? Sort.Direction.DESC : query.direction();
        PageRequest pageRequest = PageRequest.of(
                query.page() == null ? 0 : query.page(),
                query.size() == null ? DEFAULT_PAGE_SIZE : query.size(),
                Sort.by(new Sort.Order(direction, "createdAt"), new Sort.Order(direction, "id")));

        Page<StockMovement> page = movementRepository.findAll(filter, pageRequest);
        Map<UUID, Long> authors = operations.authors(
                page.getContent().stream().map(StockMovement::getOperationId).toList());
        return PageResponse.of(page,
                movement -> mapper.toHistoryResponse(movement, authors.get(movement.getOperationId())));
    }

    @Transactional
    public void ensureBalance(UUID centerId, UUID resourceId) {
        centerService.ensureExists(centerId);
        resourceService.ensureExists(resourceId);
        balanceRepository.insertIfAbsent(centerId, resourceId);
    }

    @Transactional(readOnly = true)
    public Map<StockBalanceId, StockBalanceResponse> findBalances(Collection<StockBalanceId> ids) {
        return balanceRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(StockBalance::getId, mapper::toResponse));
    }

    @Transactional
    public Map<StockBalanceId, StockBalanceResponse> lockBalances(Collection<StockBalanceId> ids) {
        Map<StockBalanceId, StockBalanceResponse> locked = new LinkedHashMap<>();
        ids.stream().distinct().sorted(LOCK_ORDER)
                .forEach(id -> locked.put(id, mapper.toResponse(lockBalance(id))));
        return locked;
    }

    @Transactional
    public StockBalanceResponse reserve(StockBalanceId id, int quantity) {
        StockBalance balance = lockBalance(id);
        balance.reserve(quantity);
        balanceRepository.flush();
        return mapper.toResponse(balance);
    }

    @Transactional
    public StockBalanceResponse release(StockBalanceId id, int quantity) {
        StockBalance balance = lockBalance(id);
        balance.release(quantity);
        balanceRepository.flush();
        return mapper.toResponse(balance);
    }

    private StockBalance lockBalance(StockBalanceId id) {
        balanceRepository.insertIfAbsent(id.centerId(), id.resourceId());
        return balanceRepository.findForUpdate(id)
                .orElseThrow(() -> new IllegalStateException("Saldo " + id + " não encontrado após criação"));
    }
}
