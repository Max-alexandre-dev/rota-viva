package com.equipe404.rotaviva.core.transfers.mapper;

import com.equipe404.rotaviva.core.transfers.dto.TransferCreateRequest;
import com.equipe404.rotaviva.core.transfers.dto.TransferResponse;
import com.equipe404.rotaviva.core.transfers.entity.Transfer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TransferMapper {

    TransferResponse toResponse(Transfer transfer);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "originBalance", ignore = true)
    @Mapping(target = "destinationBalance", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Transfer toEntity(TransferCreateRequest request);
}
