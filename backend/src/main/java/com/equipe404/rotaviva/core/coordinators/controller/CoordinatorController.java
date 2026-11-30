package com.equipe404.rotaviva.core.coordinators.controller;

import com.equipe404.rotaviva.core.coordinators.dto.CoordinatorAuthResponse;
import com.equipe404.rotaviva.core.coordinators.dto.CoordinatorCreateRequest;
import com.equipe404.rotaviva.core.coordinators.dto.CoordinatorLoginRequest;
import com.equipe404.rotaviva.core.coordinators.dto.CoordinatorRequest;
import com.equipe404.rotaviva.core.coordinators.dto.CoordinatorResponse;
import com.equipe404.rotaviva.core.coordinators.service.CoordinatorAuthService;
import com.equipe404.rotaviva.core.coordinators.service.CoordinatorService;
import com.equipe404.rotaviva.infra.exception.ApiError;
import com.equipe404.rotaviva.infra.security.CurrentCoordinator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/coordinators")
@RequiredArgsConstructor
@Tag(name = "Coordenadores", description = "Cadastro, login e consulta de coordenadores")
public class CoordinatorController {

    private final CoordinatorService service;
    private final CoordinatorAuthService authService;

    @PostMapping
    @SecurityRequirements
    @Operation(operationId = "createCoordinator", summary = "Cadastra um coordenador e emite o access token",
            description = """
                    Rota pública. O e-mail é normalizado (sem espaços nas pontas e em minúsculas) e deve ser único. \
                    A senha é armazenada apenas como hash e nunca é devolvida. \
                    A resposta já traz o JWT do coordenador criado, com validade definida por `JWT_EXPIRATION`. \
                    Cada IP pode fazer um número limitado de cadastros por período (padrão: 10 por hora).""")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Coordenador criado e autenticado",
                    headers = @Header(name = "Location", description = "URL do coordenador criado")),
            @ApiResponse(responseCode = "400", description = "Corpo ausente, malformado ou inválido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "E-mail já cadastrado",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "429", description = "Limite de cadastros atingido; ver `Retry-After`",
                    headers = @Header(name = "Retry-After", description = "Segundos até poder tentar de novo"),
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<CoordinatorAuthResponse> create(@Valid @RequestBody CoordinatorCreateRequest request,
                                                          HttpServletRequest http) {
        CoordinatorAuthResponse created = authService.register(request, http.getRemoteAddr());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.coordinator().id())
                .toUri();
        return ResponseEntity.created(location).cacheControl(CacheControl.noStore()).body(created);
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(operationId = "loginCoordinator", summary = "Autentica um coordenador e emite o access token",
            description = """
                    Rota pública. Devolve um JWT com validade definida por `JWT_EXPIRATION` (padrão 1 hora). \
                    Não há refresh token: ao expirar, as rotas protegidas respondem 401 e é preciso novo login. \
                    Credenciais inválidas recebem sempre a mesma mensagem, sem indicar se o e-mail existe. \
                    Após várias falhas seguidas (padrão: 5 por e-mail ou 20 por IP em 15 minutos), \
                    o login fica bloqueado temporariamente e responde 429, mesmo com a senha correta.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Token emitido"),
            @ApiResponse(responseCode = "400", description = "Corpo ausente, malformado ou inválido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "E-mail ou senha inválidos",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "429", description = "Tentativas demais; ver `Retry-After`",
                    headers = @Header(name = "Retry-After", description = "Segundos até poder tentar de novo"),
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<CoordinatorAuthResponse> login(@Valid @RequestBody CoordinatorLoginRequest request,
                                                         HttpServletRequest http) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(authService.login(request, http.getRemoteAddr()));
    }

    @GetMapping("/me")
    @Operation(operationId = "getAuthenticatedCoordinator", summary = "Consulta o coordenador do token")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coordenador autenticado"),
            @ApiResponse(responseCode = "401", description = "Token ausente, inválido ou expirado",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public CoordinatorResponse me(@CurrentCoordinator Long coordinatorId) {
        return service.get(coordinatorId);
    }

    @GetMapping
    @Operation(operationId = "listCoordinators", summary = "Lista coordenadores ordenados por ID")
    @ApiResponse(responseCode = "200", description = "Lista de coordenadores")
    public List<CoordinatorResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getCoordinator", summary = "Consulta um coordenador por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coordenador encontrado"),
            @ApiResponse(responseCode = "400", description = "ID não numérico",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Coordenador inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public CoordinatorResponse get(@Parameter(description = "ID do coordenador", example = "1")
                                   @PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    @Operation(operationId = "updateCoordinator", summary = "Edita nome e e-mail de um coordenador",
            description = "Substituição completa: os dois campos são obrigatórios. O e-mail não pode pertencer a outro coordenador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Coordenador atualizado"),
            @ApiResponse(responseCode = "400", description = "ID ou corpo inválido",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Coordenador inexistente",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "E-mail de outro coordenador",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public CoordinatorResponse update(@Parameter(description = "ID do coordenador", example = "1")
                                      @PathVariable Long id,
                                      @Valid @RequestBody CoordinatorRequest request) {
        return service.update(id, request);
    }
}
