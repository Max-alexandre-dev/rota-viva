package com.equipe404.rotaviva.core.transfers.controller;

import com.equipe404.rotaviva.core.inventory.controller.InventoryController;
import com.equipe404.rotaviva.core.operations.dto.OperationResult;
import com.equipe404.rotaviva.core.transfers.dto.TransferCreateRequest;
import com.equipe404.rotaviva.core.transfers.dto.TransferDecisionRequest;
import com.equipe404.rotaviva.core.transfers.dto.TransferEventResponse;
import com.equipe404.rotaviva.core.transfers.dto.TransferResponse;
import com.equipe404.rotaviva.core.transfers.dto.TransferSuggestionRequest;
import com.equipe404.rotaviva.core.transfers.dto.TransferSuggestionResponse;
import com.equipe404.rotaviva.core.transfers.enums.TransferStatus;
import com.equipe404.rotaviva.core.transfers.service.TransferService;
import com.equipe404.rotaviva.core.transfers.service.TransferSuggestionService;
import com.equipe404.rotaviva.infra.exception.ApiError;
import com.equipe404.rotaviva.infra.security.CurrentCoordinator;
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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Transferências", description = "Sugestões e propostas de transferência entre centros")
public class TransferController {

    private static final String IDEMPOTENCY_DESCRIPTION =
            "UUID gerado pelo cliente para cada operação; reenviar o mesmo em novas tentativas";

    private final TransferService service;
    private final TransferSuggestionService suggestionService;

    @PostMapping("/transfer-suggestions")
    @Operation(operationId = "suggestTransfers", summary = "Simula sugestões de transferência",
            description = """
                    Não reserva nem altera estoque. Destinos com déficit planejável positivo são atendidos por \
                    prioridade (ALTA, MEDIA, BAIXA), maior déficit planejável e ID. Origens são centros sem déficit \
                    físico, ordenadas por maior ofertável e ID; o ofertável respeita reservado e reserva mínima. \
                    Centros sem necessidade registrada oferecem físico − reservado. Mesmo estado produz o mesmo \
                    resultado.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sugestões calculadas (lista pode ser vazia)"),
            @ApiResponse(responseCode = "400", description = "Parâmetros inválidos",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Recurso inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public TransferSuggestionResponse suggest(@Valid @RequestBody TransferSuggestionRequest request) {
        return suggestionService.suggest(request);
    }

    @PostMapping("/transfers")
    @Operation(operationId = "createTransfer", summary = "Cria proposta de transferência",
            description = """
                    Registra a proposta com status PROPOSTA, sem reservar nem alterar estoque; a disponibilidade é \
                    verificada na aprovação. Repetir a mesma `Idempotency-Key` com o mesmo conteúdo devolve a \
                    proposta original (`Idempotent-Replayed: true`); com outro conteúdo retorna 409.""")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Proposta criada ou repetição idempotente",
                    headers = {
                            @Header(name = "Location", description = "URL da transferência"),
                            @Header(name = InventoryController.REPLAYED, description = "true quando a resposta é "
                                    + "de uma operação já processada", schema = @Schema(type = "boolean"))
                    }),
            @ApiResponse(responseCode = "400", description = "Corpo inválido, origem igual ao destino ou "
                    + "cabeçalho ausente",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Centro ou recurso inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Chave idempotente reutilizada com outro conteúdo",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<TransferResponse> create(
            @Parameter(in = ParameterIn.HEADER, required = true,
                    description = "UUID gerado pelo cliente para cada operação; reenviar o mesmo em novas tentativas")
            @RequestHeader(InventoryController.IDEMPOTENCY_KEY) UUID idempotencyKey,
            @CurrentCoordinator Long coordinatorId,
            @Valid @RequestBody TransferCreateRequest request) {
        OperationResult<TransferResponse> result = service.create(idempotencyKey, coordinatorId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(result.body().id())
                .toUri();
        return ResponseEntity.status(result.status())
                .location(location)
                .header(InventoryController.REPLAYED, String.valueOf(result.replayed()))
                .body(result.body());
    }

    @PostMapping("/transfers/{id}/approve")
    @Operation(operationId = "approveTransfer", summary = "Aprova a proposta e reserva o saldo da origem",
            description = """
                    Somente propostas PROPOSTA. Dentro da transação, com bloqueio da transferência e dos saldos de \
                    origem e destino, recalcula o ofertável da origem (físico − reservado − reserva mínima) e o \
                    déficit planejável do destino (exige necessidade registrada). Reserva a quantidade na origem \
                    sem baixar o físico e registra o evento APROVADA. Repetir a mesma `Idempotency-Key` devolve o \
                    resultado original.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transferência aprovada ou repetição idempotente",
                    headers = @Header(name = InventoryController.REPLAYED, schema = @Schema(type = "boolean"))),
            @ApiResponse(responseCode = "400", description = "ID inválido ou cabeçalho ausente",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Transferência inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Status não permite aprovação, ofertável ou déficit "
                    + "planejável insuficiente, chave reutilizada ou conflito concorrente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<TransferResponse> approve(
            @Parameter(in = ParameterIn.HEADER, required = true, description = IDEMPOTENCY_DESCRIPTION)
            @RequestHeader(InventoryController.IDEMPOTENCY_KEY) UUID idempotencyKey,
            @CurrentCoordinator Long coordinatorId,
            @Parameter(description = "ID da transferência") @PathVariable UUID id) {
        return respond(service.approve(idempotencyKey, coordinatorId, id));
    }

    @PostMapping("/transfers/{id}/reject")
    @Operation(operationId = "rejectTransfer", summary = "Rejeita a proposta",
            description = "Somente propostas PROPOSTA. Não altera saldo; registra o evento REJEITADA com o motivo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transferência rejeitada ou repetição idempotente",
                    headers = @Header(name = InventoryController.REPLAYED, schema = @Schema(type = "boolean"))),
            @ApiResponse(responseCode = "400", description = "ID, corpo ou cabeçalho inválido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Transferência inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Status não permite rejeição ou chave reutilizada",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<TransferResponse> reject(
            @Parameter(in = ParameterIn.HEADER, required = true, description = IDEMPOTENCY_DESCRIPTION)
            @RequestHeader(InventoryController.IDEMPOTENCY_KEY) UUID idempotencyKey,
            @Parameter(description = "ID da transferência") @PathVariable UUID id,
            @Valid @RequestBody TransferDecisionRequest request,
            @CurrentCoordinator Long coordinatorId) {
        return respond(service.reject(idempotencyKey, coordinatorId, id, request));
    }

    @PostMapping("/transfers/{id}/cancel")
    @Operation(operationId = "cancelTransfer", summary = "Cancela a transferência aprovada e libera a reserva",
            description = "Somente transferências APROVADA. Libera a reserva da origem uma única vez e registra o "
                    + "evento CANCELADA com o motivo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transferência cancelada ou repetição idempotente",
                    headers = @Header(name = InventoryController.REPLAYED, schema = @Schema(type = "boolean"))),
            @ApiResponse(responseCode = "400", description = "ID, corpo ou cabeçalho inválido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Transferência inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Status não permite cancelamento, chave reutilizada "
                    + "ou conflito concorrente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<TransferResponse> cancel(
            @Parameter(in = ParameterIn.HEADER, required = true, description = IDEMPOTENCY_DESCRIPTION)
            @RequestHeader(InventoryController.IDEMPOTENCY_KEY) UUID idempotencyKey,
            @Parameter(description = "ID da transferência") @PathVariable UUID id,
            @Valid @RequestBody TransferDecisionRequest request,
            @CurrentCoordinator Long coordinatorId) {
        return respond(service.cancel(idempotencyKey, coordinatorId, id, request));
    }

    @GetMapping("/transfers/{id}/events")
    @Operation(operationId = "listTransferEvents", summary = "Consulta o histórico de eventos da transferência",
            description = "Eventos em ordem cronológica, com autoria (nula até a autenticação) e dados do evento.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Eventos da transferência"),
            @ApiResponse(responseCode = "400", description = "ID não é um UUID válido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Transferência inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public List<TransferEventResponse> events(@Parameter(description = "ID da transferência") @PathVariable UUID id) {
        return service.events(id);
    }

    @GetMapping("/transfers")
    @Operation(operationId = "listTransfers", summary = "Lista transferências",
            description = "Mais recentes primeiro. centerId filtra transferências com o centro como origem ou destino.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de transferências"),
            @ApiResponse(responseCode = "400", description = "Filtro inválido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Centro ou recurso do filtro inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public List<TransferResponse> list(
            @Parameter(description = "Filtra pelo status") @RequestParam(required = false) TransferStatus status,
            @Parameter(description = "Filtra por origem ou destino") @RequestParam(required = false) UUID centerId,
            @Parameter(description = "Filtra pelo recurso") @RequestParam(required = false) UUID resourceId) {
        return service.list(status, centerId, resourceId);
    }

    @GetMapping("/transfers/{id}")
    @Operation(operationId = "getTransfer", summary = "Consulta uma transferência por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transferência encontrada"),
            @ApiResponse(responseCode = "400", description = "ID não é um UUID válido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Transferência inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public TransferResponse get(@Parameter(description = "ID da transferência") @PathVariable UUID id) {
        return service.get(id);
    }

    private static ResponseEntity<TransferResponse> respond(OperationResult<TransferResponse> result) {
        return ResponseEntity.status(result.status())
                .header(InventoryController.REPLAYED, String.valueOf(result.replayed()))
                .body(result.body());
    }
}
