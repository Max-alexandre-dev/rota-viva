package com.equipe404.rotaviva.core.inventory.controller;

import com.equipe404.rotaviva.core.inventory.dto.StockBalanceResponse;
import com.equipe404.rotaviva.core.inventory.dto.StockMovementHistoryResponse;
import com.equipe404.rotaviva.core.inventory.dto.StockMovementQuery;
import com.equipe404.rotaviva.core.inventory.dto.StockMovementRequest;
import com.equipe404.rotaviva.core.inventory.dto.StockMovementResponse;
import com.equipe404.rotaviva.core.inventory.service.InventoryService;
import com.equipe404.rotaviva.core.operations.dto.OperationResult;
import com.equipe404.rotaviva.infra.exception.ApiError;
import com.equipe404.rotaviva.infra.security.CurrentCoordinator;
import com.equipe404.rotaviva.infra.pagination.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Estoque", description = "Saldos por centro/recurso e movimentações manuais")
public class InventoryController {

    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String REPLAYED = "Idempotent-Replayed";

    private final InventoryService service;

    @GetMapping("/inventory")
    @Operation(operationId = "listInventory", summary = "Consulta saldos físico, reservado e disponível",
            description = "Filtros opcionais por centro e recurso. Combinações sem movimentação não possuem saldo "
                    + "e não aparecem na lista. Disponível = físico − reservado (sem descontar a reserva mínima).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Saldos ordenados por centro e recurso"),
            @ApiResponse(responseCode = "400", description = "Filtro não é um UUID válido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Centro ou recurso do filtro inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public List<StockBalanceResponse> listInventory(
            @Parameter(description = "Filtra pelo centro") @RequestParam(required = false) UUID centerId,
            @Parameter(description = "Filtra pelo recurso") @RequestParam(required = false) UUID resourceId) {
        return service.listBalances(centerId, resourceId);
    }

    @GetMapping("/stock-movements")
    @Operation(operationId = "listStockMovements", summary = "Consulta o histórico de movimentações",
            description = "Filtros opcionais por centro, recurso, tipo e período; ordenado pela data de registro "
                    + "(padrão DESC) e paginado (padrão 20 itens).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de movimentações"),
            @ApiResponse(responseCode = "400", description = "Filtro, período ou paginação inválidos",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Centro ou recurso do filtro inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public PageResponse<StockMovementHistoryResponse> listStockMovements(
            @Valid @ParameterObject StockMovementQuery query) {
        return service.listMovements(query);
    }

    @PostMapping("/stock-movements")
    @Operation(operationId = "createStockMovement", summary = "Registra entrada ou ajuste de estoque",
            description = """
                    Altera o físico do saldo centro/recurso (criado zerado na primeira movimentação) e registra a \
                    movimentação na mesma transação. Não altera o reservado.

                    Idempotência: repetir a mesma `Idempotency-Key` com o mesmo comando devolve o resultado \
                    original (cabeçalho `Idempotent-Replayed: true`) sem novo lançamento. Reutilizar a chave com \
                    outro conteúdo ou alvo retorna 409. Tentativas recusadas não ficam registradas e a \
                    chave pode ser reenviada.

                    Ajustes que deixariam o físico negativo ou abaixo do reservado retornam 409.""")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Movimentação registrada ou repetição idempotente",
                    headers = @Header(name = REPLAYED, description = "true quando a resposta é de uma operação já "
                            + "processada", schema = @Schema(type = "boolean"))),
            @ApiResponse(responseCode = "400", description = "Corpo, cabeçalho ausente ou quantidade inválida",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Centro ou recurso inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Chave idempotente reutilizada com outro conteúdo, "
                    + "estoque insuficiente, físico abaixo do reservado ou conflito concorrente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<StockMovementResponse> createStockMovement(
            @Parameter(in = ParameterIn.HEADER, required = true,
                    description = "UUID gerado pelo cliente para cada operação; reenviar o mesmo em novas tentativas")
            @RequestHeader(IDEMPOTENCY_KEY) UUID idempotencyKey,
            @CurrentCoordinator Long coordinatorId,
            @Valid @RequestBody StockMovementRequest request) {
        OperationResult<StockMovementResponse> result =
                service.registerMovement(idempotencyKey, coordinatorId, request);
        return ResponseEntity.status(result.status())
                .header(REPLAYED, String.valueOf(result.replayed()))
                .body(result.body());
    }
}
