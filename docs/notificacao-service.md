# notificacao-service

Microsserviço do **Integrante 2**. Guarda as **unidades** e as **notificações de infração** e
atende os requisitos RF-A02, RF-A03, RF-A04 e RF-P02. Também fornece as rotas internas
que o `contestacao-service` usa para validar e encerrar notificações.

## Trecho para o Documento de Arquitetura

> **notificacao-service** (Spring Boot 3.3, Spring Data JPA, OpenFeign, Resilience4j · porta 8082 interna · banco `notificacao_db`)
>
> Responsável pelas unidades do condomínio e pelas notificações de infração. O síndico registra
> notificações (unidade, tipo de infração, descrição e data) e as consulta com filtros por unidade
> e por status. O proprietário vê apenas as notificações das suas unidades: o filtro pelo id dele,
> recebido do Gateway no cabeçalho `X-User-Id`, é sempre aplicado no servidor. Uma notificação
> nasce **Pendente** e tem prazo de contestação de 5 dias corridos a partir do registro, contado
> no fuso `America/Fortaleza`.
>
> **Comunicação.** Recebe as requisições do API Gateway por HTTP/REST com JSON, com os
> cabeçalhos `X-User-Id` e `X-User-Role` extraídos do JWT. Registra-se no Eureka com heartbeat a
> cada 5 s. No detalhe da notificação, consulta a contestação no `contestacao-service` via
> **OpenFeign**, com o endereço descoberto pelo Eureka e protegido por **Circuit Breaker
> (Resilience4j)** com timeout de 30 s. Se o outro serviço estiver fora do ar, o detalhe abre do
> mesmo jeito e mostra o aviso "contestações indisponíveis". No sentido contrário, expõe as rotas
> `/internal/notificacoes/**`, que o `contestacao-service` chama para ler dono, status e prazo e
> para mudar o status. Essas rotas não têm rota no Gateway.
>
> **Consistência.** A mudança de status é idempotente: repetir a chamada depois de um timeout não
> dá erro. Só aceita as transições do ciclo de vida (Pendente → Contestada → Encerrada), e
> transições inválidas retornam 409. Um bloqueio otimista (`@Version`) impede que duas mudanças
> simultâneas se sobrescrevam.
>
> **Camadas.** `controller` → `service` → `repository` → `model`, com `dto`, `client` (Feign) e
> `exception` (`@RestControllerAdvice`: 400, 401, 403, 404, 409).

## Rotas

### Públicas (via Gateway)

Todas exigem `X-User-Id` e `X-User-Role` (`ADMIN` ou `PROPRIETARIO`), preenchidos pelo Gateway.
Se os cabeçalhos faltarem, a resposta é 401.

| Método | Rota | Perfil | Resposta |
|---|---|---|---|
| `POST` | `/api/notificacoes` | ADMIN (outros → 403) | 201 + notificação |
| `GET` | `/api/notificacoes?unidadeId=&status=` | ADMIN: todas · PROPRIETARIO: só as suas (unidade de outro → 403) | lista |
| `GET` | `/api/notificacoes/{id}` | ADMIN ou dono (outro → 403) | notificação + `contestacao` + `contestacaoIndisponivel` |
| `GET` | `/api/notificacoes/tipos-infracao` | qualquer perfil | `[{codigo, descricao}]` |
| `GET` | `/api/unidades` | ADMIN: todas · PROPRIETARIO: só as suas | lista |

Corpo do `POST`:

```json
{ "unidadeId": 1, "tipoInfracao": "BARULHO", "descricao": "Som alto após as 22h", "dataInfracao": "2026-12-05" }
```

Tipos de infração: `BARULHO`, `ESTACIONAMENTO_IRREGULAR`, `ANIMAIS`, `LIXO`,
`USO_INDEVIDO_AREA_COMUM`, `OBRA_FORA_DO_HORARIO`, `DANO_AO_PATRIMONIO`, `OUTROS`.

Notificação devolvida (listagem e criação):

```json
{
  "id": 1,
  "unidade": { "id": 1, "bloco": "A", "numero": "101", "identificacao": "Bloco A - 101", "proprietarioId": 2 },
  "tipoInfracao": "BARULHO",
  "tipoInfracaoDescricao": "Barulho excessivo",
  "descricao": "Som alto após as 22h",
  "dataInfracao": "2026-12-05",
  "dataRegistro": "2026-12-06T14:30:00",
  "prazoContestacao": "2026-12-11T14:30:00",
  "status": "PENDENTE",
  "contestavel": true
}
```

O detalhe tem os mesmos campos e mais `"contestacao": {...} | null` e `"contestacaoIndisponivel": false`.

Erros seguem o formato `{ "status": 400, "erro": "Bad Request", "mensagem": "...", "timestamp": "...", "campos": { "descricao": "Informe a descrição." } }`.
O campo `campos` só aparece em erros de validação.

### Internas (só dentro da rede Docker), para o Integrante 3

| Método | Rota | Uso |
|---|---|---|
| `GET` | `/internal/notificacoes/{id}` | Validar uma contestação (dono, status, prazo) |
| `PUT` | `/internal/notificacoes/{id}/status` | Mudar o status |

`GET /internal/notificacoes/{id}` → 200 (ou 404):

```json
{ "id": 1, "unidadeId": 1, "proprietarioId": 2, "status": "PENDENTE",
  "dataRegistro": "2026-12-06T14:30:00", "prazoContestacao": "2026-12-11T14:30:00", "dentroDoPrazo": true }
```

`PUT /internal/notificacoes/{id}/status` com `{ "status": "CONTESTADA" }` → 200 com o mesmo corpo acima.

| Status atual → pedido | Resultado |
|---|---|
| PENDENTE → CONTESTADA | 200 (contestação registrada) |
| CONTESTADA → ENCERRADA | 200 (síndico respondeu) |
| CONTESTADA → PENDENTE | 200 (**compensação**: use só se a gravação da contestação falhar depois do PUT) |
| X → X (mesmo status) | 200, sem alterar nada (idempotente, pode repetir após timeout) |
| qualquer outra | 409 |
| id inexistente | 404 |

### Contrato que este serviço espera do contestacao-service (Integrante 3)

`GET /internal/contestacoes/notificacao/{notificacaoId}`, com o nome registrado no Eureka como
`contestacao-service`:

- **200** com a contestação:
  ```json
  { "id": 5, "notificacaoId": 1, "texto": "Não fui eu", "status": "AGUARDANDO_ANALISE",
    "dataContestacao": "2026-12-07T09:00:00", "justificativa": null, "dataResposta": null }
  ```
  `status`: `AGUARDANDO_ANALISE`, `ACEITA` ou `REJEITADA`.
- **404** se a notificação não tiver contestação. Não é erro: o detalhe mostra "nenhuma contestação".

Esta chamada só é feita para notificações **Contestadas** ou **Encerradas**.

## Combinados com o Integrante 1 (infra)

**IDs dos usuários do seed.** As unidades guardam o id do proprietário que está no `auth_db`, e o
seed usa estes ids:

| id | usuário | unidades |
|---|---|---|
| 1 | admin@multaja.com | — |
| 2 | ana@multaja.com | 1 (A-101), 2 (A-102) |
| 3 | bruno@multaja.com | 3 (B-201), 4 (B-202) |

**Rotas no Gateway** (sem `StripPrefix`, porque o serviço já atende em `/api/...`):

```yaml
- id: notificacao-service
  uri: lb://notificacao-service
  predicates:
    - Path=/api/notificacoes/**,/api/unidades/**
```

**docker-compose** (sugestão):

```yaml
  notificacao-db:
    image: postgres:16
    environment:
      POSTGRES_DB: notificacao_db
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports: ["5434:5432"]
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U postgres -d notificacao_db"]
      interval: 5s
      retries: 10

  notificacao-service:
    build: ./notificacao-service
    environment:
      DB_URL: jdbc:postgresql://notificacao-db:5432/notificacao_db
      DB_USERNAME: postgres
      DB_PASSWORD: postgres
      EUREKA_URL: http://eureka-server:8761/eureka
    depends_on:
      notificacao-db:
        condition: service_healthy
      eureka-server:
        condition: service_started
```

Variáveis de ambiente aceitas: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `EUREKA_URL`,
`SERVER_PORT` (padrão 8082) e `SEED_ENABLED` (padrão `true`).

## Seed

Na primeira subida (com o banco vazio) o serviço cria as 4 unidades e 3 notificações Pendentes de
exemplo:

- Bloco A - 101, barulho, registrada há 2 dias: dentro do prazo.
- Bloco A - 102, lixo, registrada há 10 dias: prazo vencido.
- Bloco B - 201, estacionamento, registrada há 5 horas: dentro do prazo.

## Frontend (telas do síndico)

| Arquivo | Tela |
|---|---|
| `frontend/src/pages/admin/NotificacoesAdmin.jsx` | Lista com filtros por unidade e status (RF-A03) |
| `frontend/src/pages/admin/NovaNotificacao.jsx` | Formulário de nova notificação (RF-A02) |
| `frontend/src/pages/admin/DetalheNotificacao.jsx` | Detalhe com a contestação (RF-A04) |
| `frontend/src/pages/admin/rotasNotificacoes.jsx` | Rotas `/admin/notificacoes`, `/nova` e `/:id`, para ligar no roteador |
| `frontend/src/services/notificacaoApi.js` | Chamadas à API (token lido de `localStorage["token"]`) |
| `frontend/src/components/StatusBadge.jsx` | Etiqueta de status (reutilizável pelo Integrante 3) |

**Para o Integrante 3:** os botões de aceitar/rejeitar entram no detalhe pela prop
`acoesContestacao`:

```jsx
<DetalheNotificacao acoesContestacao={({ contestacao, recarregar }) =>
  <ResponderContestacao contestacao={contestacao} onRespondida={recarregar} />} />
```

## Rodar e testar

```bash
cd notificacao-service
mvn test                 # 29 testes (unitários + integração com H2, incluindo o fallback do circuit breaker)
mvn spring-boot:run      # precisa do Postgres em localhost:5434 e do Eureka em localhost:8761
```
