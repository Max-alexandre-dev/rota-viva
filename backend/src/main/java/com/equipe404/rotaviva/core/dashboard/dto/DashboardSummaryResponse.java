package com.equipe404.rotaviva.core.dashboard.dto;

import com.equipe404.rotaviva.core.transfers.enums.TransferStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

@Schema(description = "Indicadores consolidados da operação")
public record DashboardSummaryResponse(
        @Schema(example = "3")
        long centerCount,
        @Schema(example = "5")
        long resourceCount,
        @Schema(description = "Quantidade de transferências por status, incluindo zeros")
        Map<TransferStatus, Long> transfersByStatus,
        NeedSummary needs,
        @Schema(description = "Totais por recurso, ordenados por ID do recurso")
        List<ResourceTotals> resourceTotals
) {
}
