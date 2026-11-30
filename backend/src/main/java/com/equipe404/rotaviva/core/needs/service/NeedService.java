package com.equipe404.rotaviva.core.needs.service;

import com.equipe404.rotaviva.core.centers.service.CenterService;
import com.equipe404.rotaviva.core.inventory.dto.StockBalanceResponse;
import com.equipe404.rotaviva.core.inventory.entity.StockBalanceId;
import com.equipe404.rotaviva.core.inventory.service.InventoryService;
import com.equipe404.rotaviva.core.needs.dto.NeedCreateRequest;
import com.equipe404.rotaviva.core.needs.dto.NeedIndicators;
import com.equipe404.rotaviva.core.needs.dto.NeedResponse;
import com.equipe404.rotaviva.core.needs.dto.NeedUpdateRequest;
import com.equipe404.rotaviva.core.needs.entity.Need;
import com.equipe404.rotaviva.core.needs.exception.NeedAlreadyExistsException;
import com.equipe404.rotaviva.core.needs.exception.NeedNotFoundException;
import com.equipe404.rotaviva.core.needs.mapper.NeedMapper;
import com.equipe404.rotaviva.core.needs.repository.NeedRepository;
import com.equipe404.rotaviva.core.resources.service.ResourceService;
import com.equipe404.rotaviva.core.transfers.service.TransferCommitmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NeedService {

    private static final Comparator<Need> LIST_ORDER = Comparator.comparing(Need::getPriority)
            .thenComparing(Need::getCenterId)
            .thenComparing(Need::getResourceId);

    private final NeedRepository repository;
    private final NeedMapper mapper;
    private final NeedCalculator calculator;
    private final InventoryService inventoryService;
    private final CenterService centerService;
    private final ResourceService resourceService;
    private final TransferCommitmentService commitmentService;

    @Transactional
    public NeedResponse create(NeedCreateRequest request) {
        inventoryService.ensureBalance(request.centerId(), request.resourceId());
        if (repository.existsByCenterIdAndResourceId(request.centerId(), request.resourceId())) {
            throw new NeedAlreadyExistsException(request.centerId(), request.resourceId());
        }
        Need need;
        try {
            need = repository.saveAndFlush(mapper.toEntity(request));
        } catch (DataIntegrityViolationException exception) {
            throw new NeedAlreadyExistsException(request.centerId(), request.resourceId());
        }
        return toResponses(List.of(need)).getFirst();
    }

    @Transactional(readOnly = true)
    public List<NeedResponse> list(UUID centerId, UUID resourceId) {
        if (centerId != null) {
            centerService.ensureExists(centerId);
        }
        if (resourceId != null) {
            resourceService.ensureExists(resourceId);
        }
        List<Need> needs;
        if (centerId != null && resourceId != null) {
            needs = repository.findByCenterIdAndResourceId(centerId, resourceId).stream().toList();
        } else if (centerId != null) {
            needs = repository.findAllByCenterId(centerId);
        } else if (resourceId != null) {
            needs = repository.findAllByResourceId(resourceId);
        } else {
            needs = repository.findAll();
        }
        return toResponses(needs.stream().sorted(LIST_ORDER).toList());
    }

    @Transactional(readOnly = true)
    public NeedResponse get(UUID id) {
        return toResponses(List.of(find(id))).getFirst();
    }

    @Transactional
    public NeedResponse update(UUID id, NeedUpdateRequest request) {
        Need need = find(id);
        mapper.updateEntity(request, need);
        return toResponses(List.of(repository.saveAndFlush(need))).getFirst();
    }

    @Transactional
    public int offerable(UUID centerId, UUID resourceId) {
        return indicators(centerId, resourceId).offerable();
    }

    @Transactional
    public int plannableDeficit(UUID centerId, UUID resourceId) {
        return repository.findByCenterIdAndResourceId(centerId, resourceId).isPresent()
                ? indicators(centerId, resourceId).plannableDeficit()
                : 0;
    }

    @Transactional(readOnly = true)
    public Map<StockBalanceId, Integer> offerableByBalance(UUID resourceId) {
        Map<StockBalanceId, Need> needs = (resourceId == null ? repository.findAll()
                : repository.findAllByResourceId(resourceId)).stream()
                .collect(Collectors.toMap(need -> new StockBalanceId(need.getCenterId(), need.getResourceId()),
                        Function.identity()));
        Map<StockBalanceId, Integer> offerable = new HashMap<>();
        for (StockBalanceResponse balance : inventoryService.listBalances(null, resourceId)) {
            StockBalanceId id = new StockBalanceId(balance.centerId(), balance.resourceId());
            Need need = needs.get(id);
            offerable.put(id, calculator.calculate(balance.onHand(), balance.reserved(), 0,
                    need == null ? 0 : need.getTarget(),
                    need == null ? 0 : need.getMinimumReserve()).offerable());
        }
        return offerable;
    }

    private NeedIndicators indicators(UUID centerId, UUID resourceId) {
        StockBalanceId id = new StockBalanceId(centerId, resourceId);
        StockBalanceResponse balance = inventoryService.findBalances(List.of(id)).get(id);
        Need need = repository.findByCenterIdAndResourceId(centerId, resourceId).orElse(null);
        return calculator.calculate(
                balance == null ? 0 : balance.onHand(),
                balance == null ? 0 : balance.reserved(),
                commitmentService.committedIncoming().getOrDefault(id, 0),
                need == null ? 0 : need.getTarget(),
                need == null ? 0 : need.getMinimumReserve());
    }

    private Need find(UUID id) {
        return repository.findById(id).orElseThrow(() -> new NeedNotFoundException(id));
    }

    private List<NeedResponse> toResponses(List<Need> needs) {
        Map<StockBalanceId, StockBalanceResponse> balances = inventoryService.findBalances(
                needs.stream().map(need -> new StockBalanceId(need.getCenterId(), need.getResourceId())).toList());
        Map<StockBalanceId, Integer> incoming = commitmentService.committedIncoming();
        return needs.stream().map(need -> {
            StockBalanceId id = new StockBalanceId(need.getCenterId(), need.getResourceId());
            StockBalanceResponse balance = balances.get(id);
            return mapper.toResponse(need, calculator.calculate(balance.onHand(), balance.reserved(),
                    incoming.getOrDefault(id, 0), need.getTarget(), need.getMinimumReserve()));
        }).toList();
    }
}
