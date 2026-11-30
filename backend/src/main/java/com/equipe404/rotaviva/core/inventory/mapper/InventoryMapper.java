package com.equipe404.rotaviva.core.inventory.mapper;

import com.equipe404.rotaviva.core.inventory.dto.StockBalanceResponse;
import com.equipe404.rotaviva.core.inventory.dto.StockMovementHistoryResponse;
import com.equipe404.rotaviva.core.inventory.dto.StockMovementResponse;
import com.equipe404.rotaviva.core.inventory.entity.StockBalance;
import com.equipe404.rotaviva.core.inventory.entity.StockMovement;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface InventoryMapper {

    @Mapping(target = "centerId", source = "id.centerId")
    @Mapping(target = "resourceId", source = "id.resourceId")
    @Mapping(target = "available", expression = "java(balance.available())")
    StockBalanceResponse toResponse(StockBalance balance);

    @Mapping(target = "id", source = "movement.id")
    @Mapping(target = "centerId", source = "movement.centerId")
    @Mapping(target = "resourceId", source = "movement.resourceId")
    @Mapping(target = "type", source = "movement.type")
    @Mapping(target = "quantityDelta", source = "movement.quantityDelta")
    @Mapping(target = "reason", source = "movement.reason")
    @Mapping(target = "operationId", source = "movement.operationId")
    @Mapping(target = "createdAt", source = "movement.createdAt")
    @Mapping(target = "balance", source = "balance")
    StockMovementResponse toResponse(StockMovement movement, StockBalance balance);

    StockMovementHistoryResponse toHistoryResponse(StockMovement movement, Long coordinatorId);
}
