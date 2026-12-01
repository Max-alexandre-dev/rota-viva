# Telas do MVP — 30/11/2026

## Rotas e comportamento

- `/centros`: listagem e prévia desabilitada do cadastro de centros.
- `/recursos`: listagem e prévia desabilitada do cadastro de tipos de recursos.
- `/coordenadores`: listagem e prévia desabilitada do cadastro de coordenadores.
- `/necessidades`: consulta funcional somente leitura do cenário sintético compartilhado com o Dashboard, com busca por centro/recurso/prioridade e filtro de prioridade. Sem API real de necessidades e sem edição de metas.
- Menu lateral simplificado para Dashboard, Centros de apoio, Recursos e estoques, Necessidades, Transferências e Coordenadores. `/voluntarios` foi desativada; não há rota `/missoes`.
- Links adicionados ao menu existente. `/estoques` foi preservada como módulo separado.
- Dashboard e tela de transferências preservados. O serviço de transferências apenas passou a importar a URL central de `src/services/api.ts`.
- As três telas distinguem consulta indisponível de uma consulta bem-sucedida sem registros. Não exibem contagens inventadas, dados de seed ou UUIDs.
- Busca e cadastro desabilitados com explicação visível. Não há ações de edição ou exclusão porque não há contrato implementado.
- O botão **Verificar conexão** consulta somente o health check real, com carregamento, sucesso, erro e possibilidade de tentar novamente. Sucesso de conexão não habilita cadastros.
- Pinia compartilha o diagnóstico de conexão entre as três telas; nenhum cadastro é armazenado localmente.

## Contratos encontrados no checkout

Fonte implementada: `backend/src/main/java/com/equipe404/rotaviva/`.

| Método | Endpoint real | Contrato |
| --- | --- | --- |
| GET | `/api/health` | `HealthController`: `{ status: string, service: string }`, atualmente `ok` e `rota-viva-backend` |
| GET | `/api/transfers` | `TransferListResponse`: `storageMode`, `transfers: TransferResponse[]` |
| GET | `/api/transfers/{id}` | `TransferResponse` |
| POST | `/api/transfers` | `TransferCreateRequest` → `TransferResponse` (201) |
| POST | `/api/transfers/{id}/approve` | `TransferResponse` |
| POST | `/api/transfers/{id}/reject` | `TransferResponse` |

Os POSTs de transferências exigem `Idempotency-Key` (UUID). Os DTOs existentes continuam tipados em `src/services/transfers.ts`:

- `TransferCreateRequest`: `originCenterId`, `destinationCenterId`, `resourceId`, `quantity`, `reason`.
- `TransferResponse`: os campos anteriores, `id`, `status`, `storageMode`.
- `ApiErrorResponse`: `code`, `message`, `details`, `storageMode`.

`docs/api-contract.md` está explicitamente marcado como **proposta, não implementado**. Seus `/api/centers` e `/api/resources` não têm controllers ou DTOs neste checkout. A proposta de PATCH em `docs/especificacao-mvp-proposta.md` também não é contrato executável. Coordenadores não têm rota REST documentada ou implementada.

`backend/docs/modelagem-dados.md` descreve nome/região de centros, nome/unidade/peso estimado de recursos e nome/e-mail de coordenadores. Essas informações orientam apenas a prévia visual dos formulários em `src/components/catalogs.ts`; **não são DTOs**. Não foram presumidos campos como endereço, status, telefone, associação com centro ou permissões.

## Pendências de integração

1. Publicar controllers e DTOs reais de consulta/cadastro para os três módulos, incluindo formato da listagem (array, envelope ou paginação), validações e erros.
2. Confirmar nomes, tipos, obrigatoriedade e limites dos campos; a modelagem SQL não define payload REST.
3. Criar os services tipados para esses DTOs, usando `apiBaseUrl`, e substituir os estados indisponíveis por consultas reais. Não usar os tipos de `domain/types.ts` como DTOs: pertencem ao cenário sintético do dashboard.
4. Habilitar busca/filtros conforme os dados reais; distinguir carregamento, resposta vazia e falha da listagem. Habilitar cadastro com feedback de sucesso somente após confirmação do servidor.
5. Habilitar edição/exclusão somente quando os contratos existirem; confirmar exclusão antes de enviar a operação. Não há operações destrutivas nas novas telas.

## Execução

`VITE_API_BASE_URL` é centralizada em `src/services/api.ts`, com padrão `/api`. O proxy Vite existente continua apontando para `http://localhost:8080`. Não foi alterado.

Validações realizadas em `frontend/`:

- `npm.cmd run build`: aprovado (checagem TypeScript e build Vite).
- `npm.cmd run test:domain`: aprovado, 5 testes.
- `node tests/catalogs.smoke.mjs`: renderização das telas, menu e rotas preservadas, redirecionamento das rotas de voluntários/missões e respostas válidas/inválidas do health check. As respostas simuladas existem somente neste teste explícito.
- `git diff --check`: aprovado.

O ambiente PowerShell bloqueou `npm.ps1`; os scripts foram executados com `npm.cmd`. A verificação das telas usa renderização Vue no Node e histórico em memória. Não houve validação visual em navegador nem teste contra backend em execução.

## Arquivos da entrega

Criados:

- `src/views/CentersView.vue`, `src/views/ResourcesView.vue`, `src/views/CoordinatorsView.vue`.
- `src/components/CatalogScreen.vue`, `src/components/catalogs.ts`, `src/catalog.css`.
- `src/services/api.ts`, `src/services/health.ts`, `src/stores/connection.ts`.
- `tests/catalogs.smoke.mjs`, `INTEGRACAO.md`.
- `src/views/NeedsView.vue`.

Alterados: `src/router.ts`, `src/App.vue`, `src/services/transfers.ts`, `tests/catalogs.smoke.mjs`, `INTEGRACAO.md`.

Nenhum arquivo de backend, Docker, migrations ou configuração PostgreSQL foi alterado. Nenhum pull, reset, push ou commit foi executado.
