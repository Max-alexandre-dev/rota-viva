package com.equipe404.rotaviva.core.needs.mapper;

import com.equipe404.rotaviva.core.needs.dto.NeedCreateRequest;
import com.equipe404.rotaviva.core.needs.dto.NeedIndicators;
import com.equipe404.rotaviva.core.needs.dto.NeedResponse;
import com.equipe404.rotaviva.core.needs.dto.NeedUpdateRequest;
import com.equipe404.rotaviva.core.needs.entity.Need;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface NeedMapper {

    @Mapping(target = "id", source = "need.id")
    NeedResponse toResponse(Need need, NeedIndicators indicators);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "balance", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Need toEntity(NeedCreateRequest request);

    void updateEntity(NeedUpdateRequest request, @MappingTarget Need need);
}
