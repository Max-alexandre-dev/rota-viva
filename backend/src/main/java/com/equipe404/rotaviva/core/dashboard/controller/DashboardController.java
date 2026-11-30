package com.equipe404.rotaviva.core.dashboard.controller;

import com.equipe404.rotaviva.core.dashboard.dto.DashboardSummaryResponse;
import com.equipe404.rotaviva.core.dashboard.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Indicadores consolidados da operação")
public class DashboardController {

    private final DashboardService service;

    @GetMapping("/summary")
    @Operation(operationId = "getDashboardSummary", summary = "Resumo consolidado",
            description = "Contagens de centros, recursos, transferências por status e necessidades, e totais por "
                    + "recurso calculados com as mesmas regras de estoque e necessidades.")
    @ApiResponse(responseCode = "200", description = "Resumo da operação")
    public DashboardSummaryResponse summary() {
        return service.summary();
    }
}
