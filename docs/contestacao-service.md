# contestacao-service

Microsserviço do **Integrante 3**. Guarda as **contestações** das notificações e a **resposta do
administrador**, e atende os requisitos RF-P03, RF-P04 e RF-A05. Também fornece a rota interna que o
`notificacao-service` usa para mostrar a contestação no detalhe da notificação (RF-A04).

## Trecho para o Documento de Arquitetura

> **contestacao-service** (Spring Boot 3.3, Spring Data JPA, OpenFeign, Resilience4j · porta 8083 interna · banco `contestacao_db`)
>
> Responsável pelas contestações. O proprietário contesta uma notificação das suas unidades com um texto
> livre, e o síndico aceita ou rejeita (com justificativa obrigatória na rejeição). Ao contestar, o serviço
> confere, nesta ordem: **(a)** se o usuário é o dono da unidade, **(b)** se a notificação está
> **Pendente**, **(c)** se está **dentro do prazo de 5 dias corridos** após o registro e **(d)** se ainda
> **não existe outra contestação** para ela. A unicidade também é garantida no banco, por uma restrição
> única em `notificacao_id`.
>
> **Comunicação.** Recebe as requisições do API Gateway por HTTP/REST com JSON, com os cabeçalhos
> `X-User-Id` e `X-User-Role` extraídos do JWT. Registra-se no Eureka com heartbeat a cada 5 s. Chama as
> rotas internas do `notificacao-service` via **OpenFeign**, com o endereço descoberto no Eureka e
> protegido por **Circuit Breaker (Resilience4j)** com timeout de 30 s: `GET /internal/notificacoes/{id}`
> para ler dono, status e prazo, e `PUT /internal/notificacoes/{id}/status` para mudar a notificação para
> Contestada ou Encerrada. No sentido contrário, expõe `GET /internal/contestacoes/notificacao/{id}`, sem
> rota no Gateway.
>
> **Consistência.** A contestação é gravada e, na mesma transação, a notificação muda para Contestada. Se
> essa chamada falhar (serviço fora do ar, timeout ou circuito aberto), a transação é desfeita e o
> usuário recebe **503** imediato (fail-fast): não fica contestação "órfã". Como compensação, se a
> transação for desfeita depois de o PUT ter sido enviado, o serviço devolve a notificação para Pendente
> (a transição Contestada → Pendente existe no `notificacao-service` só para isso). A resposta do síndico
> segue a mesma ideia: se o encerramento da notificação falhar, a resposta é desfeita e pode ser repetida,
> porque o PUT Encerrada é idempotente. Um bloqueio otimista (`@Version`) impede que dois síndicos
> respondam a mesma contestação ao mesmo tempo.
>
> **Camadas.** `controller` → `service` → `repository` → `model`, com `dto`, `client` (Feign + fallback)
> e `exception` (`@RestControllerAdvice`: 400, 401, 403, 404, 409, 503).

## Ciclo de vida

```
Notificação:  PENDENTE ──(proprietário contesta)──► CONTESTADA ──(síndico responde)──► ENCERRADA
Contestação:  AGUARDANDO_ANALISE ──► ACEITA      (justificativa opcional)
                                 └─► REJEITADA   (justificativa obrigatória)
```

## Rotas

### Públicas (via Gateway)

Todas exigem `X-User-Id` e `X-User-Role` (`ADMIN` ou `PROPRIETARIO`), preenchidos pelo Gateway a partir
do JWT. Se os cabeçalhos faltarem, a resposta é 401.

| Método | Rota | Perfil | Requisito | Resposta |
|---|---|---|---|---|
| `POST` | `/api/contestacoes` | PROPRIETARIO, dono da unidade | RF-P03 | 201 + contestação |
| `PUT` | `/api/contestacoes/{id}/resposta` | ADMIN | RF-A05 | 200 + contestação |
| `GET` | `/api/contestacoes/{id}` | ADMIN ou o proprietário que contestou | RF-P04 | 200 + contestação |

O acompanhamento do resultado (RF-P04) aparece no detalhe da notificação (`GET /api/notificacoes/{id}`
do `notificacao-service`), que busca a contestação pela rota interna abaixo.

Corpo do `POST`:

```json
{ "notificacaoId": 1, "texto": "Não fui eu, estava viajando no dia." }
```

Corpo do `PUT .../resposta` (`decisao`: `ACEITAR` ou `REJEITAR`):

```json
{ "decisao": "REJEITAR", "justificativa": "A câmera da portaria registrou o barulho." }
```

Contestação devolvida:

```json
{
  "id": 1,
  "notificacaoId": 1,
  "texto": "Não fui eu, estava viajando no dia.",
  "status": "AGUARDANDO_ANALISE",
  "dataContestacao": "2026-12-08T10:15:00",
  "justificativa": null,
  "dataResposta": null
}
```

Erros (mesmo formato dos outros serviços):

| Situação | HTTP |
|---|---|
| Sem cabeçalhos do Gateway | 401 |
| Síndico tentando contestar, proprietário tentando responder, notificação de outra pessoa | 403 |
| Notificação ou contestação inexistente | 404 |
| Notificação não está Pendente · já existe contestação · contestação já respondida | 409 |
| Prazo de 5 dias vencido · rejeitar sem justificativa · campos inválidos | 400 |
| `notificacao-service` fora do ar, timeout ou circuito aberto | 503 |

### Interna (só dentro da rede Docker), usada pelo notificacao-service

| Método | Rota | Resposta |
|---|---|---|
| `GET` | `/internal/contestacoes/notificacao/{notificacaoId}` | 200 com a contestação · 404 se não houver |

## Fluxo da contestação (RF-P03)

1. O frontend envia `POST /api/contestacoes` com `{notificacaoId, texto}` e o JWT.
2. O Gateway valida o token e encaminha com `X-User-Id` e `X-User-Role`.
3. O serviço chama `GET /internal/notificacoes/{id}` (Feign) e recebe dono, status e prazo.
4. Valida: dono → Pendente → dentro do prazo → sem outra contestação.
5. Abre a transação e grava a contestação como `AGUARDANDO_ANALISE` (`saveAndFlush`).
6. Chama `PUT /internal/notificacoes/{id}/status` com `CONTESTADA`.
7. Se o passo 6 falhar: a transação é desfeita, a compensação devolve a notificação para `PENDENTE` e a
   resposta é 503. Se der certo: commit e 201 Created.

## Configuração

Variáveis de ambiente: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `EUREKA_URL` e `SERVER_PORT` (padrão 8083).

Circuit Breaker (`application.yml`): janela de 10 chamadas, mínimo de 5, abre com 50% de falhas, fica
aberto 10 s e libera 2 chamadas de teste. Respostas 404 e 409 do `notificacao-service` não contam como
falha, porque são respostas normais de negócio.

## Frontend

| Arquivo | Tela |
|---|---|
| `frontend/src/pages/proprietario/MinhasNotificacoes.jsx` | Lista do proprietário com filtros e o prazo de cada notificação (RF-P02) |
| `frontend/src/pages/proprietario/DetalheProprietario.jsx` | Detalhe, formulário de contestação (RF-P03) e resultado (RF-P04) |
| `frontend/src/components/ResponderContestacao.jsx` | Botões de aceitar/rejeitar no detalhe do síndico (RF-A05) |
| `frontend/src/services/contestacaoApi.js` | Chamadas à API de contestações |

O `ResponderContestacao` entra no detalhe do síndico pela prop `acoesContestacao` do
`DetalheNotificacao`, ligada em `frontend/src/pages/admin/rotasNotificacoes.jsx`.

## Rodar e testar

```bash
cd contestacao-service
mvn test                 # 27 testes: regras de negócio, rotas HTTP com H2, transação/compensação e fallback
mvn spring-boot:run      # precisa do Postgres em localhost:5435 e do Eureka em localhost:8761
```

Sem Maven instalado, os testes rodam num container:

```bash
docker run --rm -v "$PWD/contestacao-service":/app -w /app maven:3.9-eclipse-temurin-17 mvn -B test
```
