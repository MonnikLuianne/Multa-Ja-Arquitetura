<div align="center">

# 🏢 MultaJá

### Sistema de Gerenciamento de Notificações de Infração de Condomínio

**Universidade Federal do Piauí — UFPI**<br>
Centro de Ciências da Natureza — Departamento de Computação<br>
Bacharelado em Ciência da Computação

**Disciplina:** Engenharia de Software I<br>
**Professor:** Prof. Pedro<br>
**Trabalho:** Implementação — Especificação Simplificada

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3-6DB33F?logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring_Cloud-2023-6DB33F?logo=spring&logoColor=white)
![React](https://img.shields.io/badge/React-18-61DAFB?logo=react&logoColor=black)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)

</div>

---

## 📋 Sumário

- [Sobre o projeto](#-sobre-o-projeto)
- [Funcionalidades](#-funcionalidades)
- [Arquitetura](#-arquitetura)
- [Tecnologias](#-tecnologias)
- [Estrutura do repositório](#-estrutura-do-repositório)
- [Como executar](#-como-executar)
- [Usuários de teste](#-usuários-de-teste)
- [Endpoints da API](#-endpoints-da-api)
- [Documentação](#-documentação)
- [Equipe](#-equipe)

---

## 📖 Sobre o projeto

O **MultaJá** é um sistema web para gerenciar notificações de infração em condomínios. Ele atende dois perfis de usuário:

| Perfil | Quem é | O que faz |
|---|---|---|
| **Administrador** | Síndico ou gestor do condomínio | Registra notificações, acompanha o histórico e analisa as contestações |
| **Proprietário** | Morador titular de uma ou mais unidades | Consulta as notificações das suas unidades, contesta dentro do prazo e acompanha o resultado |

**Objetivo pedagógico:** praticar autenticação e controle de acesso por perfil, operações CRUD em banco relacional, comunicação frontend/backend via API REST, organização em camadas e criação de serviços.

---

## ✅ Funcionalidades

### Módulo Administrador

| Código | Requisito |
|---|---|
| RF-A01 | Login com e-mail e senha (JWT) |
| RF-A02 | Registro de notificação (unidade, tipo de infração, descrição e data) |
| RF-A03 | Listagem de notificações com filtros por unidade e status |
| RF-A04 | Visualização detalhada da notificação e da contestação associada |
| RF-A05 | Resposta à contestação: aceitar ou rejeitar com justificativa |

### Módulo Proprietário

| Código | Requisito |
|---|---|
| RF-P01 | Login com e-mail e senha (acesso só às próprias unidades) |
| RF-P02 | Visualização das notificações das suas unidades |
| RF-P03 | Contestação da notificação (status Pendente e até 5 dias corridos após o registro) |
| RF-P04 | Acompanhamento do status e do resultado da contestação |

### Ciclo de vida

```
Notificação:  PENDENTE ──(proprietário contesta)──► CONTESTADA ──(administrador responde)──► ENCERRADA
Contestação:  AGUARDANDO ANÁLISE ──► ACEITA  ou  REJEITADA (com justificativa)
```

**Fora do escopo:** cadastro de moradores e unidades (via *seed*), envio de e-mails ou notificações *push*, pagamento de multas, relatórios e exportação de dados.

---

## 🏗️ Arquitetura

Arquitetura de **microsserviços com Spring Cloud**. Cada serviço tem o seu próprio banco de dados (*shared-nothing*), e toda a comunicação acontece por **HTTP/REST com JSON**.

```
                ┌──────────────────────────┐
  Navegador ──► │  Frontend (React + Nginx) │  :3000
                └────────────┬─────────────┘
                             │ REST/JSON + Authorization: Bearer <JWT>
                ┌────────────▼─────────────┐        ┌──────────────────┐
                │       API Gateway        │ ◄────► │  Eureka Server   │
                │  (valida JWT e roteia)   │  :8080 │ (Service Discov.)│ :8761
                └────┬──────────┬──────────┘        └──────────────────┘
                     │          │          │   REST/JSON + X-User-Id / X-User-Role
         ┌───────────▼──┐  ┌────▼────────────┐   ┌──▼────────────────┐
         │ auth-service │  │ notificacao-    │◄─►│ contestacao-      │
         │    :8081     │  │ service :8082   │ ▲ │ service :8083     │
         └──────┬───────┘  └──────┬──────────┘ │ └────────┬──────────┘
                │                 │   OpenFeign + Circuit Breaker
                │                 │                       │
         ┌──────▼──────┐  ┌───────▼────────┐   ┌──────────▼──────┐
         │   auth_db   │  │ notificacao_db │   │  contestacao_db │
         └─────────────┘  └────────────────┘   └─────────────────┘
                     PostgreSQL (um banco por serviço)
```

| Componente | Responsabilidade | Porta |
|---|---|---|
| **frontend** | Telas dos dois perfis; repassa `/api` ao Gateway | 3000 |
| **api-gateway** | Ponto único de entrada, roteamento e validação do JWT | 8080 |
| **eureka-server** | Registro e descoberta dos microsserviços | 8761 |
| **auth-service** | Login e emissão do token JWT | 8081 |
| **notificacao-service** | Unidades e notificações | 8082 |
| **contestacao-service** | Contestações e respostas do administrador | 8083 |

### Comunicação entre as partes

| De → Para | Tecnologia |
|---|---|
| Frontend → API Gateway | HTTP/REST + JSON, token JWT no cabeçalho `Authorization` |
| Gateway → microsserviços | Spring Cloud Gateway + LoadBalancer, endereços obtidos no Eureka |
| Microsserviço ↔ microsserviço | OpenFeign (cliente HTTP declarativo) + Circuit Breaker (Resilience4j) |
| Microsserviço → banco | Spring Data JPA / Hibernate + driver JDBC PostgreSQL |

Cada microsserviço é organizado em camadas: `controller → service → repository → model`, com `dto` e `exception`.

---

## 🛠️ Tecnologias

**Backend:** Java 17 · Spring Boot 3 · Spring Cloud Gateway · Netflix Eureka · OpenFeign · Resilience4j · Spring Data JPA · JJWT · BCrypt<br>
**Frontend:** React 18 · Vite · React Router · Nginx<br>
**Banco de dados:** PostgreSQL 16<br>
**Infraestrutura:** Docker · Docker Compose

---

## 📁 Estrutura do repositório

```
Multa-Ja-Arquitetura/
├── docs/                    # Documento de arquitetura
├── eureka-server/           # Service Discovery
├── api-gateway/             # API Gateway + validação JWT
├── auth-service/            # Autenticação
├── notificacao-service/     # Notificações e unidades
├── contestacao-service/     # Contestações
├── frontend/                # Aplicação React
├── docker-compose.yml       # Sobe todo o ambiente
└── README.md
```

---

## 🚀 Como executar

### Pré-requisitos

- [Docker](https://www.docker.com/) e Docker Compose

### Passo a passo

```bash
# 1. Clonar o repositório
git clone https://github.com/MonnikLuianne/Multa-Ja-Arquitetura.git
cd Multa-Ja-Arquitetura

# 2. Subir todo o ambiente
docker compose up --build
```

Aguarde cerca de 30 segundos para os serviços se registrarem no Eureka. Depois, acesse no navegador da máquina onde o Docker está rodando:

| Endereço | O que abre |
|---|---|
| http://localhost:3000 | Aplicação MultaJá |
| http://localhost:8761 | Painel do Eureka (serviços registrados) |
| http://localhost:8080/api | API REST (para testes no Postman) |

Para encerrar: `docker compose down` (use `docker compose down -v` para apagar também os dados dos bancos).

---

## 👤 Usuários de teste

Criados automaticamente (*seed*) ao iniciar o sistema. A senha de todos é **`123456`**.

| Perfil | Nome | E-mail | Unidades |
|---|---|---|---|
| Administrador | Síndico Carlos | admin@multaja.com | — |
| Proprietário | Ana Souza | ana@multaja.com | Bloco A — 101 e 102 |
| Proprietário | Bruno Lima | bruno@multaja.com | Bloco B — 201 e 202 |

---

## 🔌 Endpoints da API

Todas as rotas passam pelo Gateway (`http://localhost:8080`). Exceto o login, todas exigem o cabeçalho `Authorization: Bearer <token>`.

| Método | Rota | Perfil | Requisito |
|---|---|---|---|
| `POST` | `/api/auth/login` | Público | RF-A01, RF-P01 |
| `POST` | `/api/notificacoes` | Administrador | RF-A02 |
| `GET` | `/api/notificacoes?unidadeId=&status=` | Administrador / Proprietário | RF-A03, RF-P02 |
| `GET` | `/api/notificacoes/{id}` | Administrador / dono | RF-A04, RF-P04 |
| `GET` | `/api/notificacoes/tipos-infracao` | Administrador / Proprietário | apoio ao formulário (RF-A02) |
| `GET` | `/api/unidades` | Administrador / Proprietário | apoio às telas |
| `POST` | `/api/contestacoes` | Proprietário | RF-P03 |
| `PUT` | `/api/contestacoes/{id}/resposta` | Administrador | RF-A05 |
| `GET` | `/api/contestacoes/{id}` | Administrador / quem contestou | RF-P04 |

As rotas `/internal/**`, usadas só na comunicação entre os microsserviços, não têm rota no Gateway e não ficam acessíveis de fora.

---

## 📄 Documentação

Na pasta [`docs/`](docs/):

- [**Relatório do projeto (formato SBC)**](docs/MultaJa%20-%20Relatorio%20SBC.pdf): artigo com requisitos, arquitetura, implementação, validação e divisão do trabalho.
- **Documento de Arquitetura** (PDF e Word): diagrama das partes, tecnologias e comunicação entre elas.
- [`notificacao-service.md`](docs/notificacao-service.md): rotas, regras e decisões do serviço de notificações.
- [`contestacao-service.md`](docs/contestacao-service.md): rotas, regras e decisões do serviço de contestações.

---

## 👥 Equipe

| Integrante | E-mail | Responsabilidade |
|---|---|---|
| Monnik Luianne Oliveira Nascimento Veloso Barbosa | monnik.barbosa@ufpi.edu.br | Infraestrutura (Eureka, API Gateway, Docker Compose), autenticação e base do frontend |
| Gabriel Pereira Rego | gabriel.rego@ufpi.edu.br | Microsserviço de notificações e telas do administrador |
| Franciélio Evangelista dos Santos Castro | francielioevangelista@ufpi.edu.br | Microsserviço de contestações e telas do proprietário |

<div align="center">

---

UFPI · Engenharia de Software I · 2026

</div>
