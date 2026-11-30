package com.equipe404.rotaviva.core.dashboard.service;

import com.equipe404.rotaviva.core.centers.service.CenterService;
import com.equipe404.rotaviva.core.dashboard.dto.DashboardSummaryResponse;
import com.equipe404.rotaviva.core.dashboard.dto.NeedSummary;
import com.equipe404.rotaviva.core.dashboard.dto.ResourceTotals;
import com.equipe404.rotaviva.core.inventory.dto.StockBalanceResponse;
import com.equipe404.rotaviva.core.inventory.entity.StockBalanceId;
import com.equipe404.rotaviva.core.inventory.service.InventoryService;
import com.equipe404.rotaviva.core.needs.dto.NeedIndicators;
import com.equipe404.rotaviva.core.needs.dto.NeedResponse;
import com.equipe404.rotaviva.core.needs.service.NeedService;
import com.equipe404.rotaviva.core.resources.service.ResourceService;
import com.equipe404.rotaviva.core.transfers.service.TransferCommitmentService;
import com.equipe404.rotaviva.core.transfers.service.TransferService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final CenterService centerService;
    private final ResourceService resourceService;
    private final InventoryService inventoryService;
    private final NeedService needService;
    private final TransferService transferService;
    private final TransferCommitmentService commitmentService;

    @Transactional(readOnly = true)
    public DashboardSummaryResponse summary() {
        List<NeedResponse> needs = needService.list(null, null);
        Map<StockBalanceId, Integer> offerable = needService.offerableByBalance(null);
        Map<UUID, Totals> totals = new TreeMap<>();

        for (StockBalanceResponse balance : inventoryService.listBalances(null, null)) {
            Totals resource = totals.computeIfAbsent(balance.resourceId(), id -> new Totals());
            resource.onHand += balance.onHand();
            resource.reserved += balance.reserved();
            resource.offerable += offerable.getOrDefault(
                    new StockBalanceId(balance.centerId(), balance.resourceId()), 0);
        }
        commitmentService.committedIncoming().forEach((id, quantity) ->
                totals.computeIfAbsent(id.resourceId(), key -> new Totals()).committedIncoming += quantity);

        long withDeficit = 0;
        long belowReserve = 0;
        for (NeedResponse need : needs) {
            NeedIndicators indicators = need.indicators();
            Totals resource = totals.computeIfAbsent(need.resourceId(), id -> new Totals());
            resource.physicalDeficit += indicators.physicalDeficit();
            resource.plannableDeficit += indicators.plannableDeficit();
            withDeficit += indicators.plannableDeficit() > 0 ? 1 : 0;
            belowReserve += indicators.belowMinimumReserve() ? 1 : 0;
        }

        List<ResourceTotals> resourceTotals = totals.entrySet().stream()
                .map(entry -> entry.getValue().toResponse(entry.getKey()))
                .toList();
        return new DashboardSummaryResponse(centerService.count(), resourceService.count(),
                transferService.countByStatus(), new NeedSummary(needs.size(), withDeficit, belowReserve),
                resourceTotals);
    }

    private static final class Totals {
        private long onHand;
        private long reserved;
        private long offerable;
        private long committedIncoming;
        private long physicalDeficit;
        private long plannableDeficit;

        ResourceTotals toResponse(UUID resourceId) {
            return new ResourceTotals(resourceId, onHand, reserved, onHand - reserved, offerable,
                    committedIncoming, physicalDeficit, plannableDeficit);
        }
    }
}
