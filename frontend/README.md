# Frontend — Rota Viva

**Stack:** Vue 3, TypeScript, Vite, Pinia, Vue Router, Tailwind CSS.

Consome a API REST do back-end (`/api/v1`) com autenticação JWT.

```bash
npm install
npm run dev
npm run build
```

## Configuração

| Variável | Padrão | Uso |
|---|---|---|
| `VITE_API_BASE_URL` | `npm run dev`: `/api/v1` · build: `https://rotavida-hegwf3b6cshth7hu.chilecentral-01.azurewebsites.net/api/v1` | URL base usada pelo navegador. |
| `VITE_API_PROXY_TARGET` | `https://rotavida-hegwf3b6cshth7hu.chilecentral-01.azurewebsites.net` | Destino do proxy `/api` do Vite em desenvolvimento. Use `http://localhost:8080` para o back-end local. |

Em produção o navegador chama o Azure direto, então o CORS do App Service (portal do Azure → CORS) e `CORS_ALLOWED_ORIGINS` precisam liberar a URL do front-end.

## Estrutura

Organizada por funcionalidade, como o back-end:

```text
src/
├── main.ts
├── App.vue
├── router/                 # rotas e proteção por login
├── layouts/                # AppLayout (menu lateral e topo)
├── modules/
│   ├── auth/               # login, cadastro e sessão (JWT)
│   ├── centers/
│   ├── resources/
│   ├── coordinators/
│   ├── needs/
│   ├── inventory/
│   ├── transfers/
│   └── dashboard/
│       ├── views/          # telas da rota
│       ├── services/       # chamadas à API
│       ├── stores/         # estado Pinia compartilhado (quando necessário)
│       └── types.ts        # tipos das requisições e respostas
└── shared/
    ├── api/                # httpClient, ApiError, token e configuração
    ├── components/         # componentes reutilizáveis
    ├── composables/        # useRequest (carregamento e erro)
    ├── styles/
    └── utils/
```

Regras:

- Views não chamam `fetch`: usam o `service` do módulo.
- Services usam somente `shared/api/httpClient`.
- Um módulo pode importar `types`, `services` e `stores` de outro módulo, nunca suas views.
- Regras de negócio (saldos, déficits, sugestões) ficam no back-end.

## Autenticação

- `POST /coordinators/login` e `POST /coordinators` devolvem o `accessToken`, salvo no `sessionStorage` com a data de expiração.
- O `httpClient` envia `Authorization: Bearer <token>` em toda requisição.
- Rotas sem `meta.public` exigem login. Um `401` com token encerra a sessão e volta para `/login`.

## Erros

O back-end devolve todo erro como `{ "message": "..." }`. O `httpClient` lança `ApiError` com essa mensagem e o status HTTP, e as telas exibem a mensagem com `useRequest` + `ErrorAlert`. Só há texto local quando a API não responde.

## Idempotência

Movimentações de estoque e operações de transferência enviam um `Idempotency-Key` novo a cada envio (`{ idempotent: true }` no `httpClient`).
