# Backend — Rota Viva

API REST do Rota Viva.

## Stack

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 3.5.7 (Web, Validation, Security) |
| Persistência | Spring Data JPA + PostgreSQL (H2 no perfil `test`) |
| Mapeamento | MapStruct + Lombok |
| Documentação | springdoc-openapi (Swagger UI) |
| Build | Maven |

## Documentação da API (Swagger)

| Ambiente | Swagger UI | OpenAPI JSON |
|---|---|---|
| Produção (Azure) | https://rotavida-hegwf3b6cshth7hu.chilecentral-01.azurewebsites.net/swagger-ui/index.html | https://rotavida-hegwf3b6cshth7hu.chilecentral-01.azurewebsites.net/v3/api-docs |
| Local | http://localhost:8080/swagger-ui.html | http://localhost:8080/v3/api-docs |

Os endpoints ficam em `/api/v1`. POSTs que alteram estoque ou transferências exigem o header `Idempotency-Key` (UUID).

## Autenticação

O coordenador se cadastra em `POST /api/v1/coordinators` (`name`, `email`, `password`) ou entra em `POST /api/v1/coordinators/login` (`email`, `password`). As duas rotas são públicas e devolvem o token, que deve ser enviado em `Authorization: Bearer <token>` nas demais rotas. Ao expirar o token, a API responde `401` e é preciso entrar de novo. No Swagger UI, use o botão **Authorize**.

| Variável | Obrigatória | Descrição |
|---|---|---|
| `JWT_SECRET` | sim (fora do perfil `test`) | Segredo de assinatura, com pelo menos 32 caracteres. Gere com `openssl rand -base64 48`. |
| `JWT_EXPIRATION` | não | Validade do token (padrão `1h`; ex.: `30m`, `8h`). |
| `JWT_ISSUER` / `JWT_AUDIENCE` | não | Emissor e público do token (padrões `rota-viva-backend` e `rota-viva-api`). |
| `AUTH_LOGIN_MAX_FAILURES_PER_EMAIL` / `AUTH_LOGIN_MAX_FAILURES_PER_IP` | não | Erros de login que bloqueiam o e-mail ou o IP (padrões `5` e `20`). |
| `AUTH_LOGIN_WINDOW` / `AUTH_LOGIN_LOCKOUT` | não | Janela de contagem dos erros e duração do bloqueio (padrões `15m`). |
| `AUTH_REGISTRATION_MAX_PER_IP` / `AUTH_REGISTRATION_WINDOW` | não | Cadastros permitidos por IP no período (padrões `10` e `1h`). |

Não há administrador: qualquer pessoa pode se cadastrar. Ao passar dos limites, login e cadastro respondem `429` com o cabeçalho `Retry-After` (segundos); no login o bloqueio vale mesmo com a senha correta.
