package com.equipe404.rotaviva.core.needs.controller;

import com.equipe404.rotaviva.core.needs.dto.NeedCreateRequest;
import com.equipe404.rotaviva.core.needs.dto.NeedResponse;
import com.equipe404.rotaviva.core.needs.dto.NeedUpdateRequest;
import com.equipe404.rotaviva.core.needs.service.NeedService;
import com.equipe404.rotaviva.infra.exception.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/needs")
@RequiredArgsConstructor
@Tag(name = "Necessidades", description = "Meta, reserva mínima e prioridade por centro/recurso")
public class NeedController {

    private final NeedService service;

    @PostMapping
    @Operation(operationId = "createNeed", summary = "Registra a necessidade de um recurso em um centro",
            description = "Uma necessidade por centro/recurso. Cria o saldo zerado se ainda não existir.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Necessidade criada",
                    headers = @Header(name = "Location", description = "URL da necessidade criada")),
            @ApiResponse(responseCode = "400", description = "Corpo ausente, malformado ou inválido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Centro ou recurso inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Já existe necessidade para o centro/recurso",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<NeedResponse> create(@Valid @RequestBody NeedCreateRequest request) {
        NeedResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(operationId = "listNeeds", summary = "Lista necessidades com indicadores",
            description = "Ordenadas por prioridade (ALTA, MEDIA, BAIXA). Filtros opcionais por centro e recurso.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de necessidades"),
            @ApiResponse(responseCode = "400", description = "Filtro não é um UUID válido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Centro ou recurso do filtro inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public List<NeedResponse> list(
            @Parameter(description = "Filtra pelo centro") @RequestParam(required = false) UUID centerId,
            @Parameter(description = "Filtra pelo recurso") @RequestParam(required = false) UUID resourceId) {
        return service.list(centerId, resourceId);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getNeed", summary = "Consulta uma necessidade por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Necessidade encontrada"),
            @ApiResponse(responseCode = "400", description = "ID não é um UUID válido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Necessidade inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public NeedResponse get(@Parameter(description = "ID da necessidade") @PathVariable UUID id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    @Operation(operationId = "updateNeed", summary = "Atualiza meta, reserva mínima e prioridade",
            description = "Substituição completa dos parâmetros. Centro e recurso não mudam. Alterar a reserva "
                    + "mínima não altera reservas nem transferências já aprovadas: afeta apenas novos compromissos, "
                    + "e belowMinimumReserve indica quando os compromissos existentes já ultrapassam a nova reserva.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Necessidade atualizada"),
            @ApiResponse(responseCode = "400", description = "ID ou corpo inválido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Necessidade inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public NeedResponse update(@Parameter(description = "ID da necessidade") @PathVariable UUID id,
                               @Valid @RequestBody NeedUpdateRequest request) {
        return service.update(id, request);
    }
}
