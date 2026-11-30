# Etapas de implementação do back-end

## Como seguir o roteiro

Executar as etapas na ordem das dependências, entregando uma funcionalidade completa por vez. Inspecionar e reaproveitar o código existente; este roteiro não indica que todas as etapas estão ausentes ou concluídas.

Seguir [arquitetura](clean-architecture.md), [modelagem](modelagem-dados.md), [SOLID](solid.md) e [anotações e dependências](anotacoes-dependencias.md). Registrar o resultado e as pendências de cada etapa antes de avançar para funcionalidades que dependam dela.

Os CRUDs abaixo são uma sequência proposta de implementação. Confirmar regras de edição, exclusão e acesso ainda não definidas antes de implementar as operações dependentes. Não criar exclusão genérica para todas as tabelas.

## Passo a passo comum de cada CRUD

1. Definir operações necessárias, campos aceitos, permissões, validações e respostas HTTP.
2. Criar ou ajustar a entidade em `core/<funcionalidade>/entity`, conforme a modelagem, declarando colunas, unicidade e índices nas anotações; o Hibernate gera o schema.
3. Criar o repositório em `repository`; usar métodos derivados simples ou JPQL quando o nome ficar extenso.
4. Criar DTOs de entrada e saída em `dto`, preferindo records e Bean Validation.
5. Criar as conversões em `mapper`, sem acesso ao banco ou regras de negócio.
6. Implementar o serviço concreto em `service`, com injeção por construtor, validações de negócio e transações necessárias.
7. Definir exceções específicas em `exception` e integrá-las ao tratamento global.
8. Implementar o controller em `controller`, usando o contrato versionado e delegando ao serviço.
9. Documentar operações e respostas no Swagger.
10. Testar sucesso, entrada inválida, registro inexistente, conflito e acesso indevido, conforme a operação.

Criar somente as pastas utilizadas. Enums ficam em `enums`; não criar interface de serviço nem classe `Impl` por padrão.

## Etapa 1 — Fundação e persistência

1. Inspecionar dependências, configurações, testes e endpoints existentes.
2. Organizar gradualmente os pacotes em `core/` e `infra/`, preservando comportamento e testes.
3. Configurar PostgreSQL por variáveis de ambiente e habilitar a persistência hoje desativada.
4. Gerar o schema pelo Hibernate (`spring.jpa.hibernate.ddl-auto: update`) a partir das entidades; adicionar cada entidade quando necessária à etapa correspondente. O projeto não usa migrations.
5. Definir constraints, índices e estratégia de concorrência para as operações previstas.
6. Configurar erros HTTP padronizados e as dependências necessárias, sem adicionar bibliotecas apenas por antecipação.

**Resultado esperado:** aplicação inicia com banco, o schema é gerado a partir das entidades e as falhas de configuração são identificáveis sem expor segredos.

## Etapa 2 — Swagger e contrato versionado

1. Seguir [swagger-api.md](swagger-api.md) para instalar e configurar springdoc.
2. Definir metadados do contrato na versão `1.0.0`.
3. Adotar `/api/v1` nos endpoints de negócio, coordenando a migração das rotas existentes com seus consumidores.
4. Verificar Swagger UI e JSON OpenAPI com os endpoints realmente disponíveis.

**Resultado esperado:** documentação acessível no ambiente de desenvolvimento, com versão, schemas e respostas corretos. Atualizá-la em todas as etapas seguintes.

## Etapa 3 — Cadastro de coordenadores

1. Definir quem pode cadastrar, consultar e editar coordenadores; cadastro público não é pressuposto.
2. Aplicar o passo a passo comum em `core/coordinators`.
3. Mapear `id` como `Long` com geração identity, nome, e-mail único e data de criação.
4. Implementar criação, listagem, consulta por ID e edição conforme o contrato definido.
5. Definir normalização do e-mail e garantir unicidade também no banco.
6. Não excluir coordenadores vinculados a operações históricas. Definir a política de remoção antes de expor essa operação; inativação exige campo e regra ainda não presentes na modelagem.

**Resultado esperado:** dados válidos e persistidos, duplicidade tratada como conflito e histórico preservado.

**Situação:** implementada em `core/coordinators`, com endpoints em `/api/v1/coordinators` (criação, listagem, consulta e edição por `PUT`). O e-mail é normalizado com `strip` e minúsculas. A tabela é gerada pelo Hibernate. Pendências: permissões de acesso (etapa 11; endpoints ainda abertos), documentação Swagger (etapa 2) e política de remoção (nenhuma exclusão exposta).

## Etapa 4 — CRUD de centros

1. Aplicar o passo a passo comum em `core/centers`.
2. Mapear UUID, nome, região e data de criação.
3. Implementar criação, listagem, consulta por ID e edição.
4. Definir quais campos podem mudar quando houver operações vinculadas.
5. Bloquear exclusão de centros referenciados por saldos, necessidades ou transferências; implementar remoção de registros sem vínculos apenas se a política permitir.

**Resultado esperado:** centros disponíveis para estoque e necessidades, sem perda de integridade referencial. Não adicionar status de inativação sem atualizar o contrato e a modelagem.

## Etapa 5 — CRUD de recursos

1. Aplicar o passo a passo comum em `core/resources`.
2. Mapear UUID, nome, unidade e peso estimado por unidade; usar `BigDecimal` para o peso.
3. Implementar criação, listagem, consulta por ID e edição.
4. Definir validações de unidade e peso e a política de alteração de unidade quando já houver estoque.
5. Bloquear exclusão de recursos vinculados a registros operacionais; não apagar histórico em cascata.

**Resultado esperado:** catálogo consistente para estoque, necessidades e transferências.

## Etapa 6 — Estoque e movimentações

**Depende de:** centros e recursos. Até a etapa 11, a autoria das operações usa um identificador provisório, substituído pela identidade autenticada.

1. Mapear `stock_balance` com chave composta de centro/recurso e `stock_movements` em `core/inventory`.
2. Implementar a persistência de `processed_operations` para idempotência, com identificação do autor, hash do comando e resultado. Definir sua responsabilidade compartilhada sem criar CRUD público dessa tabela.
3. Definir como criar o saldo inicial de cada combinação centro/recurso, inclusive em chamadas concorrentes.
4. Implementar consulta de saldo físico, reservado e disponibilidade.
5. Implementar entrada e ajuste com quantidade, motivo e identificador idempotente.
6. Persistir saldo, movimentação e operação processada na mesma transação.
7. Definir o tratamento de contagem física abaixo da reserva antes de permitir esse ajuste; a política ainda exige alinhamento.
8. Testar rollback, repetição, reutilização divergente da chave e concorrência com PostgreSQL.

**Resultado esperado:** saldo rastreável e sem lançamentos duplicados. Não oferecer edição direta do saldo nem exclusão de movimentações como CRUD comum.

**Situação:** implementada em `core/inventory` e `core/operations`, com `GET /api/v1/inventory` (filtros opcionais `centerId` e `resourceId`; disponível = físico − reservado) e `POST /api/v1/stock-movements` (contrato `1.3.0`).

- Movimentação: `ENTRADA` exige quantidade positiva; `AJUSTE` soma uma diferença diferente de zero. Motivo obrigatório. O reservado não é alterado.
- Saldo inicial: criado zerado na primeira movimentação com `insert ... on conflict do nothing`, seguido de bloqueio de linha (`PESSIMISTIC_WRITE`); o saldo também tem `@Version`.
- Idempotência: cabeçalho obrigatório `Idempotency-Key` (UUID), gerado pelo front-end ao iniciar a ação e reenviado em novas tentativas, é a PK de `processed_operations`. O hash SHA-256 cobre ação e dados em JSON com chaves ordenadas. Repetição idêntica devolve o resultado guardado com `Idempotent-Replayed: true`; conteúdo ou alvo diferente retorna `409`. Somente operações bem-sucedidas são registradas: uma tentativa recusada é desfeita e a chave pode ser reenviada.
- `ProcessedOperationService` é compartilhado (propagação `MANDATORY`, sem endpoints) e será reutilizado pelas transferências.
- Autoria: `processed_operations.coordinator_id` fica nulo até a etapa 11. Com o JWT, preencher com a identidade autenticada, incluí-la no hash do comando e tornar a coluna obrigatória.
- Contagem abaixo do reservado (P03): recusada com `409` até a política ser definida. Físico negativo também retorna `409`.
- Testes: unidade da entidade e do hash, API em H2 e `InventoryServicePostgresConcurrencyTest` (concorrência na criação do saldo, mesma chave em paralelo, chave reutilizada para alvos diferentes e ajustes concorrentes com rollback). Este último só roda com `TEST_DB_URL` apontando para um PostgreSQL isolado, pois recria o schema, por exemplo `TEST_DB_URL=jdbc:postgresql://postgres:5432/rota_viva_test mvn test`.

Pendências: política P03, retenção de `processed_operations`, permissões (etapa 11), consulta de movimentações (etapa 10) e reserva mínima na disponibilidade ofertável (etapa 7).

## Etapa 7 — Necessidades e reserva mínima

**Depende de:** saldo existente para centro/recurso.

1. Aplicar o passo a passo comum em `core/needs`.
2. Mapear meta, reserva mínima, prioridade e data de atualização.
3. Garantir unicidade por centro/recurso e validar quantidades não negativas.
4. Implementar registro, consulta e atualização dos parâmetros.
5. Definir o efeito de alterações da reserva mínima sobre compromissos existentes, sem invalidá-los silenciosamente.
6. Centralizar os cálculos de ofertável, déficit físico e déficit planejável.
7. Definir a política de remoção antes de expor exclusão de necessidades.

**Resultado esperado:** cálculos reproduzíveis, com déficit físico separado de quantidades já comprometidas para o destino.

**Situação:** implementada em `core/needs`, com endpoints em `/api/v1/needs` (criação, listagem com filtros `centerId`/`resourceId` ordenada por prioridade, consulta e edição por `PUT`; contrato `1.4.0`).

- Prioridade: enum `ALTA`, `MEDIA`, `BAIXA`.
- Unicidade: `uk_needs_center_resource`; duplicidade retorna `409`, inclusive em criação concorrente.
- Saldo: a necessidade tem FK composta para `stock_balance`. Ao criar, o saldo zerado é criado se não existir, por `InventoryService.ensureBalance`.
- Centro e recurso não mudam na edição; meta, reserva mínima e prioridade são substituídas.
- Reserva mínima: alterá-la não modifica `reserved` nem transferências aprovadas; vale apenas para novos compromissos. O indicador `belowMinimumReserve` mostra quando os compromissos existentes já deixam físico − reservado abaixo da nova reserva, sem invalidá-los.
- Cálculos centralizados em `NeedCalculator` e devolvidos em `indicators`: `offerable`, `physicalDeficit`, `plannableDeficit` e `belowMinimumReserve`.
- Remoção: nenhuma exclusão exposta.

Pendências: `committedIncoming` é sempre 0 até as transferências aprovadas existirem (etapas 8 e 9); permissões (etapa 11).

## Etapa 8 — Sugestões e propostas de transferência

**Depende de:** estoque, necessidades, centros e recursos.

1. Implementar sugestões com critérios determinísticos e justificativa, respeitando prioridades e limites definidos no contrato.
2. Garantir que simular sugestões não altere estoque nem reserve quantidades.
3. Mapear transferência e enum de estados em `core/transfers`, conforme a modelagem vigente.
4. Implementar criação da proposta com origem diferente do destino, recurso válido e quantidade positiva.
5. Implementar listagem e consulta por ID.
6. Preservar idempotência nas escritas críticas e os comportamentos válidos da API demonstrativa existente.

**Resultado esperado:** propostas explicáveis e persistidas, sem alteração antecipada de saldo.

**Situação:** implementada em `core/transfers` (contrato `1.5.0`).

- `POST /api/v1/transfer-suggestions` (`resourceId` opcional, `maxSuggestions` de 1 a 100, padrão 10): simulação sem escrita.
  - Destinos: necessidades com déficit planejável positivo, por prioridade, maior déficit planejável e ID.
  - Origens: centros sem déficit físico, por maior ofertável e ID (P04). Centros sem necessidade registrada oferecem físico − reservado.
  - Cada sugestão traz `originOfferable`, `destinationPlannableDeficit`, `destinationPriority` e justificativa textual.
  - Propostas pendentes não são descontadas; a aprovação revalida.
- `POST /api/v1/transfers`: cria proposta `PROPOSTA` com `Idempotency-Key` obrigatória.
  - Origem diferente do destino (`@DifferentCenters`), quantidade positiva e motivo obrigatório.
  - Garante os saldos de origem e destino (FKs compostas para `stock_balance`), sem alterar físico ou reservado.
- `GET /api/v1/transfers` (filtros `status`, `centerId` como origem ou destino e `resourceId`) e `GET /api/v1/transfers/{id}`.
- `TransferCommitmentService` soma as transferências `APROVADA` por destino/recurso e alimenta `committedIncoming` das necessidades.
- Idempotência: `ProcessedOperationService.start` reserva a chave com `insert ... on conflict do nothing`. Chamadas simultâneas com a mesma chave aguardam a primeira e recebem o resultado como repetição. `action_type` passou a ser texto, sem constraint de check, para aceitar novas ações com `ddl-auto: update`.

Pendências: aprovação, rejeição e cancelamento (etapa 9); permissões (etapa 11).

## Etapa 9 — Aprovação, rejeição e cancelamento

1. Mapear eventos de transferência e integrá-los às operações processadas.
2. Aprovar somente propostas válidas, recalculando disponibilidade e déficit planejável dentro da transação.
3. Proteger a disputa pelo saldo da origem e pelo déficit do destino contra concorrência.
4. Reservar saldo e persistir estado, evento e resultado idempotente atomicamente, sem baixar o estoque físico.
5. Rejeitar propostas sem alterar saldo e registrar o evento correspondente.
6. Cancelar transferências aprovadas conforme o estado permitido, liberando a reserva uma única vez.
7. Testar transições inválidas, repetição, concorrência e falhas parciais.

**Resultado esperado:** estados e reservas consistentes. Não expor alteração livre de status ou exclusão de transferências como CRUD comum.

**Situação:** implementada em `core/transfers` (contrato `1.6.0`), com `POST /api/v1/transfers/{id}/approve`, `/reject` e `/cancel`, todos com `Idempotency-Key` obrigatória; rejeição e cancelamento exigem `reason`.

- Transições, em `Transfer.transitionTo`: `PROPOSTA → APROVADA | REJEITADA` e `APROVADA → CANCELADA`. Outras retornam `409`.
- Eventos em `transfer_events` (`CRIADA`, `APROVADA`, `REJEITADA`, `CANCELADA`), cada um com FK para a operação processada e `metadata` em `jsonb`. `event_type` é texto, sem constraint de check.
- Aprovação, em uma transação:
  1. Bloqueia a transferência e depois os saldos de origem e destino, em ordem estável (centro, recurso).
  2. Recalcula o ofertável da origem e o déficit planejável do destino (`NeedService`/`NeedCalculator`). Destino sem necessidade tem déficit 0.
  3. Reserva na origem (`StockBalance.reserve`) sem alterar o físico.
  4. Grava status, evento e resultado idempotente juntos.
  O bloqueio do saldo de destino serializa aprovações de origens diferentes para o mesmo déficit.
- Rejeição: não altera saldo.
- Cancelamento: libera a reserva (`StockBalance.release`) uma única vez, garantido pelo bloqueio da transferência e pela transição.
- Falhas de concorrência viram `409` com mensagem da transferência.
- Testes em PostgreSQL: disputa pelo ofertável da origem, disputa pelo déficit do destino, aprovação repetida com a mesma chave e cancelamentos simultâneos.

Pendências: retirada e recebimento (fora do escopo atual); permissões (etapa 11); consulta do histórico de eventos (etapa 10).

## Etapa 10 — Histórico e consultas operacionais

1. Disponibilizar histórico de eventos por transferência e movimentações por centro/recurso, respeitando permissões.
2. Retornar autoria, datas e dados relevantes sem expor detalhes internos ou conteúdo sensível das operações processadas.
3. Implementar filtros, ordenação e paginação conforme o contrato de consulta.
4. Consolidar indicadores necessários ao dashboard reutilizando as regras existentes.

**Resultado esperado:** rastreabilidade e consultas coerentes com a operação, sem duplicar fórmulas nos controllers.

**Situação:** implementada (contrato `1.7.0`).

- `GET /api/v1/stock-movements`: histórico paginado (`PageResponse`: `content`, `page`, `size`, `totalElements`, `totalPages`).
  - Filtros `centerId`, `resourceId`, `type`, `from` e `to` (ISO-8601, inclusivos).
  - Ordenação por data de registro com `direction` `ASC` ou `DESC` (padrão `DESC`); `page` padrão 0 e `size` de 1 a 100 (padrão 20).
- `GET /api/v1/transfers/{id}/events`: eventos em ordem cronológica com tipo, operação, autoria e `metadata`.
- Autoria: `coordinatorId` vem de `processed_operations` por `ProcessedOperationService.authors` e é nulo até a etapa 11. `request_hash`, `outcome` e `response_status` não são expostos.
- `GET /api/v1/dashboard/summary` (`core/dashboard`): contagem de centros e recursos, transferências por status (com zeros), contagens de necessidades (com déficit planejável e abaixo da reserva mínima) e totais por recurso (físico, reservado, disponível, ofertável, entradas comprometidas, déficit físico e planejável).
- Cálculos reaproveitados: o ofertável por saldo foi centralizado em `NeedService.offerableByBalance`, usado também pelas sugestões; os déficits vêm de `NeedCalculator`.
- Erros de conversão em parâmetros de consulta retornam `campo: valor inválido`, sem detalhes internos.

Pendências: permissões nas consultas (etapa 11). `GET /api/v1/transfers` continua lista simples para não quebrar o contrato; paginar exige alinhamento com o front-end. O ofertável total do dashboard soma todos os centros, inclusive destinos com déficit físico.

## Etapa 11 — Autenticação e autorização JWT

1. Definir autenticação local ou provedor externo conforme [autenticacao-jwt.md](autenticacao-jwt.md).
2. Ajustar a modelagem e as entidades para credenciais ou vínculo externo, somente conforme a opção escolhida.
3. Definir como coordenadores entram no sistema (decidido: cadastro público com limite de tentativas).
4. Configurar Spring Security, validação de assinatura, emissor, público e expiração do JWT.
5. Implementar login e emissão somente se a autenticação for local; não criar emissão própria para substituir o provedor escolhido.
6. Proteger endpoints e definir as permissões de cada ação, obtendo a autoria da identidade autenticada.
7. Testar `401`, `403`, token inválido e acesso autorizado; documentar Bearer no Swagger.

**Resultado esperado:** endpoints protegidos e identidade confiável para registrar operações. Proteger todos os endpoints criados nas etapas anteriores antes de publicá-los. Renovação e recuperação de senha entram apenas se incluídas no escopo.

**Situação:** implementada com autenticação local (contrato `1.8.0`). A autenticação fica no módulo de coordenadores: cadastro e login devolvem o token.

- `POST /api/v1/coordinators` (público): cadastra o coordenador (`name`, `email`, `password`) e responde `201` com `Location` e o mesmo corpo do login, já com o token. Resposta com `Cache-Control: no-store`.
- `POST /api/v1/coordinators/login` (público): recebe `email` e `password` e devolve `accessToken`, `tokenType` (`Bearer`), `expiresIn` (segundos), `expiresAt` e o coordenador. Resposta com `Cache-Control: no-store`.
  - Credenciais inválidas, e-mail inexistente ou coordenador sem senha: `401` com a mesma mensagem genérica. A senha é comparada mesmo quando o e-mail não existe, para não revelar contas pelo tempo de resposta.
- `GET /api/v1/coordinators/me`: coordenador do token.
- Token: JWT HS256 assinado com `JWT_SECRET` (mínimo de 32 caracteres; a aplicação não sobe sem ele). Claims `sub` (ID do coordenador em texto), `iss`, `aud`, `iat`, `nbf`, `exp` e `jti`, sem e-mail ou outros dados pessoais.
  - Validade: `JWT_EXPIRATION` (padrão `1h`). Tolerância de relógio de 30 s.
  - Sem refresh token: ao expirar, as rotas protegidas respondem `401` e o front-end deve voltar ao login.
  - Validação: assinatura HS256, `exp` obrigatório, `nbf`, emissor (`JWT_ISSUER`, padrão `rota-viva-backend`), público (`JWT_AUDIENCE`, padrão `rota-viva-api`) e `sub` de coordenador existente.
- Senhas: hash BCrypt via `DelegatingPasswordEncoder` (prefixo `{bcrypt}`), coluna `coordinators.password_hash`. Senha de 8 a 72 caracteres. A senha nunca é devolvida.
- Sem administrador nem provisionamento: qualquer pessoa se cadastra em `POST /api/v1/coordinators`.
- Limite de tentativas (`AuthAttemptGuard`, em memória):
  - Login: 5 erros por e-mail ou 20 por IP em 15 min bloqueiam o login por 15 min, mesmo com senha correta. Um login bem-sucedido zera o contador do e-mail.
  - Cadastro: 10 por IP por hora (toda tentativa com corpo válido conta, inclusive e-mail repetido).
  - Resposta `429` com `Retry-After` (segundos) e `ApiError`. Configurável por `AUTH_LOGIN_*` e `AUTH_REGISTRATION_*`.
- Cadastro de coordenadores: `POST /api/v1/coordinators` é público e exige `password`. A edição (`PUT`) exige token e não altera senha.
- Autorização: todas as rotas exigem token, exceto cadastro e login de coordenador, Swagger (`/swagger-ui/**`, `/v3/api-docs/**`), `/error` e o console H2 quando habilitado. Qualquer coordenador autenticado executa qualquer ação; não há perfis.
- Autoria: os controllers obtêm o coordenador com `@CurrentCoordinator` (claim `sub`) e o repassam aos serviços. `processed_operations.coordinator_id` é preenchido e obrigatório nas entidades, e o autor entra no hash do comando: a mesma `Idempotency-Key` usada por outro coordenador retorna `409`. Campos `coordinatorId` enviados no corpo são ignorados.
- Erros da cadeia de segurança: `401` com `WWW-Authenticate: Bearer` e `ApiError` (`SecurityErrorHandler`); `403` preparado para futuras regras.
- API sem sessão (`STATELESS`) e sem CSRF, pois o token vai apenas no cabeçalho `Authorization`, sem cookies. O front-end deve guardar o token em memória.
- Swagger: esquema `bearerAuth` aplicado a todas as operações, exceto cadastro e login.
- Testes: `SecurityIntegrationTest` com tokens assinados reais (cadastro com token, login, mensagem genérica, ausência de token, token malformado e `alg: none`, expirado, sem `exp`, assinatura, emissor, público e sujeito inválidos, autoria vinda do token, bloqueio por e-mail, por IP e de cadastros); `AttemptLimiterTest` cobre janela e bloqueio. Os demais testes de API autenticam com `AuthenticatedMockMvcConfig`.

Pendências:

- Limite de tentativas em memória: não é compartilhado entre instâncias e zera ao reiniciar. Com várias instâncias, migrar para Redis ou banco.
- IP real atrás de proxy: o limite usa `getRemoteAddr()`. Atrás de proxy reverso, configurar `server.forward-headers-strategy` para não contar todos os clientes como um só IP.
- O bloqueio por e-mail permite que alguém trave temporariamente o login de outra pessoa errando a senha dela.
- Troca e recuperação de senha.
- Revogação de tokens (logout no servidor).
- Perfis ou permissões por centro, caso sejam definidos.
- Rotação de `JWT_SECRET`: trocar o segredo invalida todos os tokens ativos.
- Bancos já existentes: o `ddl-auto: update` adiciona `password_hash`, mas não torna `processed_operations.coordinator_id` `NOT NULL`. Registros anteriores continuam com autor nulo. Aplicar a restrição manualmente quando o histórico permitir.
- O front-end ainda precisa das telas de cadastro e login, do envio do cabeçalho `Authorization` e do tratamento de `401`.

O roteiro termina no escopo atual da modelagem. Voluntários, missões, retirada, recebimento e operação offline exigem etapas próprias e ampliação explícita do escopo.
