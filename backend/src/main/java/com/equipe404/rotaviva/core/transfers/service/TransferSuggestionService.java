package com.equipe404.rotaviva.core.transfers.service;

import com.equipe404.rotaviva.core.inventory.dto.StockBalanceResponse;
import com.equipe404.rotaviva.core.inventory.entity.StockBalanceId;
import com.equipe404.rotaviva.core.inventory.service.InventoryService;
import com.equipe404.rotaviva.core.needs.dto.NeedResponse;
import com.equipe404.rotaviva.core.needs.service.NeedService;
import com.equipe404.rotaviva.core.transfers.dto.TransferSuggestion;
import com.equipe404.rotaviva.core.transfers.dto.TransferSuggestionRequest;
import com.equipe404.rotaviva.core.transfers.dto.TransferSuggestionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransferSuggestionService {

    static final int DEFAULT_MAX_SUGGESTIONS = 10;

    private static final Comparator<NeedResponse> DESTINATION_ORDER = Comparator
            .comparing(NeedResponse::priority)
            .thenComparing(need -> need.indicators().plannableDeficit(), Comparator.reverseOrder())
            .thenComparing(NeedResponse::centerId)
            .thenComparing(NeedResponse::resourceId);

    private static final Comparator<Origin> ORIGIN_ORDER = Comparator
            .comparingInt(Origin::remaining).reversed()
            .thenComparing(Origin::centerId);

    private final NeedService needService;
    private final InventoryService inventoryService;

    @Transactional(readOnly = true)
    public TransferSuggestionResponse suggest(TransferSuggestionRequest request) {
        int max = request.maxSuggestions() == null ? DEFAULT_MAX_SUGGESTIONS : request.maxSuggestions();
        List<NeedResponse> needs = needService.list(null, request.resourceId());
        Map<StockBalanceId, NeedResponse> needByBalance = needs.stream().collect(Collectors.toMap(
                need -> new StockBalanceId(need.centerId(), need.resourceId()), Function.identity()));

        Map<UUID, List<Origin>> originsByResource = new HashMap<>();
        for (StockBalanceResponse balance : inventoryService.listBalances(null, request.resourceId())) {
            NeedResponse need = needByBalance.get(new StockBalanceId(balance.centerId(), balance.resourceId()));
            Origin origin = toOrigin(balance, need);
            if (origin != null) {
                originsByResource.computeIfAbsent(balance.resourceId(), key -> new ArrayList<>()).add(origin);
            }
        }

        List<NeedResponse> destinations = needs.stream()
                .filter(need -> need.indicators().plannableDeficit() > 0)
                .sorted(DESTINATION_ORDER)
                .toList();

        List<TransferSuggestion> suggestions = new ArrayList<>();
        for (NeedResponse destination : destinations) {
            List<Origin> origins = originsByResource.getOrDefault(destination.resourceId(), List.of());
            int deficit = destination.indicators().plannableDeficit();
            while (deficit > 0 && suggestions.size() < max) {
                Origin origin = origins.stream().filter(candidate -> candidate.remaining > 0)
                        .min(ORIGIN_ORDER).orElse(null);
                if (origin == null) {
                    break;
                }
                int quantity = Math.min(deficit, origin.remaining);
                suggestions.add(new TransferSuggestion(origin.centerId, destination.centerId(),
                        destination.resourceId(), quantity, destination.priority(), origin.remaining, deficit,
                        reason(origin, destination, deficit)));
                origin.remaining -= quantity;
                deficit -= quantity;
            }
            if (suggestions.size() >= max) {
                break;
            }
        }
        return new TransferSuggestionResponse(List.copyOf(suggestions));
    }

    private static Origin toOrigin(StockBalanceResponse balance, NeedResponse need) {
        if (need == null) {
            int offerable = Math.max(0, balance.available());
            return offerable > 0 ? new Origin(balance.centerId(), 0, offerable) : null;
        }
        if (need.indicators().physicalDeficit() > 0 || need.indicators().offerable() <= 0) {
            return null;
        }
        return new Origin(balance.centerId(), need.minimumReserve(), need.indicators().offerable());
    }

    private static String reason(Origin origin, NeedResponse destination, int deficit) {
        return "Origem preserva reserva mínima de " + origin.minimumReserve + " (ofertável " + origin.remaining
                + "); destino com prioridade " + destination.priority() + " e déficit planejável de " + deficit;
    }

    private static final class Origin {
        private final UUID centerId;
        private final int minimumReserve;
        private int remaining;

        private Origin(UUID centerId, int minimumReserve, int remaining) {
            this.centerId = centerId;
            this.minimumReserve = minimumReserve;
            this.remaining = remaining;
        }

        UUID centerId() {
            return centerId;
        }

        int remaining() {
            return remaining;
        }
    }
}
