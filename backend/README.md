# Backend — Rota Viva

API REST do Rota Viva.

## Stack

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 3.5.7 (Web, Validation) |
| Persistência | Spring Data JPA + PostgreSQL (H2 no perfil `test`) |
| Mapeamento | MapStruct + Lombok |
| Documentação | springdoc-openapi (Swagger UI) |
| Build | Maven |

## Documentação da API (Swagger)

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

Os endpoints ficam em `/api/v1`. POSTs que alteram estoque ou transferências exigem o header `Idempotency-Key` (UUID).
