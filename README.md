# Task Manager — Backend

Sistema de gerenciamento de tarefas para equipes de desenvolvimento. Desafio técnico Elotech.

## Stack

- Java 17 + Spring Boot 3.2
- Spring Security + JWT (jjwt 0.12)
- Spring Data JPA + Hibernate
- PostgreSQL (produção) / H2 (testes)
- Bean Validation
- ProblemDetail (RFC 7807)
- SpringDoc OpenAPI (Swagger UI)
- JUnit 5 + Mockito + AssertJ

---

## Como rodar

### Pré-requisitos

- Java 17+
- Maven 3.8+ (ou usar `./mvnw`)
- Docker + Docker Compose (para o PostgreSQL local)

### Subir o banco

```bash
docker compose up -d
```

### Derrubar o banco

```bash
docker compose dwon
```

### Rodar a aplicação

```bash
./mvnw spring-boot:run
```

Aplicação sobe em `http://localhost:8080`.

### Documentação Swagger

`http://localhost:8080/swagger-ui.html`

### Rodar testes

```bash
./mvnw test
```

---

## Variáveis de ambiente

| Variável | Default | Descrição |
|---|---|---|
| `DATABASE_URL` | `jdbc:postgresql://localhost:55432/taskmanager` | URL do PostgreSQL |
| `DATABASE_USER` | `taskmanager` | Usuário do banco |
| `DATABASE_PASS` | `taskmanager` | Senha do banco |
| `JWT_SECRET` | secret (Base64) | Chave HMAC-SHA256 (mínimo 32 bytes em Base64) |

---

## Criado uma collection no Postman para realizar os testes nos endpoints

`Task Manager.postman_collection.json`

---

## Primeiros passos pela API

```bash
# 1) Registrar usuário
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Alice","email":"alice@test.com","password":"secret123"}'

# 2) Login
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@test.com","password":"secret123"}'
# → copie o accessToken da resposta

# 3) Criar projeto
curl -X POST http://localhost:8080/api/v1/projects \
  -H "Authorization: Bearer SEU_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Meu Projeto","description":"Demo"}'

# 4) Criar tarefa
curl -X POST http://localhost:8080/api/v1/projects/{projectId}/tasks \
  -H "Authorization: Bearer SEU_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title":"Primeira tarefa","priority":"MEDIUM"}'
```

---

## Arquitetura

### Package-by-feature com sublayers (Layered + DDD + Clean Architecture)

```
br.com.taskmanager/
├── shared/                    Código transversal (não é feature)
│   ├── config/                SecurityConfig, OpenApiConfig
│   ├── exception/             GlobalExceptionHandler + custom exceptions
│   └── security/              JwtService, JwtAuthenticationFilter, SecurityUtils
├── user/                      Feature: usuários + autenticação
│   ├── domain/                Entidades + enums
│   ├── repository/            Interfaces JPA
│   ├── service/               Lógica de aplicação
│   ├── controller/            Endpoints REST
│   └── dto/                   Request/Response
├── project/                   Mesma estrutura: domain/repository/service/controller/dto
└── task/                      Mesma estrutura
```

Cada feature é internamente dividida em sublayers que separam claramente as responsabilidades:

- **`domain/`** — entidades JPA com regras invariantes + enums. Núcleo estável da aplicação.
- **`repository/`** — interfaces `JpaRepository` (ports de persistência).
- **`service/`** — orquestra regras, transações e segurança. Único ponto de mutação de estado.
- **`controller/`** — adapta HTTP ↔ service. Sem lógica de negócio.
- **`dto/`** — contratos imutáveis (records) para a API.

**Regra de dependências:** `controller → service → repository → domain`. O `domain` não conhece as outras camadas.

---

## Decisões técnicas e tradeoffs

### 1. Monólito modular (não Microserviços)

**Escolhido:** monólito simples com pacotes por feature.

**Por quê:** o sistema tem 3 domínios pequenos e bem coesos (user, project, task). Microserviços trariam complexidade operacional (rede, deploy, observabilidade distribuída, transações entre serviços) sem nenhum ganho concreto.

**Tradeoff:** se o sistema crescer e times separados precisarem evoluir em ritmos diferentes, microserviços ou módulos Maven separados podem fazer sentido. Hoje, não fazem.

### 2. Package-by-feature + sublayers internas

**Escolhido:** features no topo (`user`, `project`, `task`); cada feature subdividida em `domain/`, `repository/`, `service/`, `controller/`, `dto/`.

**Por quê:** une o melhor dos dois mundos. Package-by-feature dá alta coesão (tudo de "tarefas" em um único lugar); sublayers internas tornam a separação de responsabilidades explícita e facilitam encontrar onde cada tipo de código vive — inspirado em Arquitetura em Camadas, DDD e Clean Architecture.

**Tradeoff:** mais pastas para navegar dentro de cada feature. Em features muito pequenas (1-2 classes por camada) pode parecer overhead. Aqui o sistema tem 3-6 classes por sublayer, então o ganho de organização compensa.

### 3. Entidades com comportamento (não Anêmicas)

**Escolhido:** regras invariantes da entidade ficam dentro dela. Exemplo: `Task.changeStatus()` valida `DONE → TODO` e `CRITICAL só ADMIN`.

**Por quê:** a regra "tarefa concluída não pode voltar para TODO" é uma invariante da tarefa. Colocar isso no service espalharia a lógica entre vários callers e criaria risco de esquecer a validação em algum fluxo.

**Tradeoff:** entidades JPA com lógica acoplam regras de negócio ao framework de persistência. Em arquitetura hexagonal pura, separaríamos modelo de domínio (POJO) e modelo de persistência. Para o escopo do desafio, seria over-engineering.

### 4. JWT stateless (não Sessão)

**Escolhido:** JWT HS256 com expiração de 24h.

**Por quê:** API stateless escala horizontalmente sem precisar de store compartilhado de sessão (Redis). Cliente envia token a cada request.

**Tradeoff:** não dá para invalidar token antes do vencimento. Logout no servidor não revoga o token — apenas o cliente descarta. Em produção real, geralmente combina-se JWT com lista negra (Redis) para suportar revogação.

### 5. Mapeamento manual (não MapStruct)

**Escolhido:** factory methods `from(Entity)` nos records de DTO.

**Por quê:** explícito, sem magia, debugável passo a passo. Fácil explicar o que acontece.

**Tradeoff:** boilerplate cresce em projetos com dezenas de DTOs. MapStruct elimina esse boilerplate via annotation processor — mas adiciona dependência e dificulta debug.

### 6. Records imutáveis para DTOs

**Escolhido:** todos os DTOs são `record`.

**Por quê:** imutáveis por padrão, equals/hashCode/toString gerados, sintaxe enxuta. Java 17 tornou records nativos.

**Tradeoff:** records não suportam herança e têm Bean Validation um pouco mais limitado em alguns casos extremos. Para DTOs de entrada/saída, são ideais.

### 7. `ddl-auto: update` + sem Flyway

**Escolhido:** `ddl-auto: update` em desenvolvimento; H2 com `create-drop` em testes.

**Por quê:** zero configuração. Para o desafio, basta. O Hibernate cria/atualiza o schema a partir das entidades.

**Tradeoff:** para produção, Flyway (ou Liquibase) é mandatório — migrations versionadas, rastreáveis, com rollback. `ddl-auto: update` em produção é arriscado: o Hibernate só adiciona, nunca remove ou altera tipos com segurança. Está documentado como "o que faria com mais tempo".

### 8. ProblemDetail (RFC 7807) para erros

**Escolhido:** Spring Boot 3 já suporta nativamente. `GlobalExceptionHandler` mapeia exceções para `ProblemDetail`.

**Por quê:** padrão HTTP moderno e bem definido. Evita inventar formato próprio e melhora interop com clientes que entendem o padrão.

**Tradeoff:** alguns clientes esperam formatos antigos com `{ "error": "...", "code": ... }`. Como a API é nova, optei pelo padrão correto.

### 9. Histórico de alterações simples (não Spring Data Envers)

**Escolhido:** entidade `TaskHistory` registrada manualmente no service após cada mutação.

**Por quê:** auditado só os campos relevantes (status, priority, title, assignee). Envers cria tabelas-espelho de cada entidade auditada — overkill para 4 campos.

**Tradeoff:** se o conjunto de campos auditados crescer ou se quisermos rastrear o estado completo no histórico, Envers passaria a fazer sentido.

### 10. Busca textual com `LIKE` (não pg_trgm + GIN)

**Escolhido:** `LOWER(title) LIKE LOWER(CONCAT('%', :q, '%'))`.

**Por quê:** funciona em H2 e PostgreSQL, é simples e atende ao requisito básico. O desafio menciona "considere performance" — a nota está no README.

**Tradeoff:** `LIKE '%termo%'` não usa índice B-tree, então em tabelas grandes degrada. Em produção real, usaria `pg_trgm` + índice GIN para busca de subtring eficiente, ou Full Text Search (`tsvector` + `tsquery`) para busca por relevância.

---

## Regras de negócio (resumo)

| Regra | Onde está | Por quê ali |
|---|---|---|
| `DONE → TODO` proibido | `Task.changeStatus()` | Invariante da entidade |
| Tarefa `CRITICAL` só ADMIN fecha | `Task.changeStatus()` | Depende só do estado da tarefa + papel |
| WIP limit (5 IN_PROGRESS por responsável) | `TaskService.validateWipLimit()` | Requer query ao banco |
| Responsável deve ser membro do projeto | `TaskService.resolveAssignee()` | Requer verificação cruzada |
| Só membros do projeto veem tarefas | `ProjectSecurityService.requireMembership()` | Centralizado para evitar duplicação |
| Apenas dono exclui o projeto | `ProjectService.delete()` | Regra simples e local |

---

## Endpoints principais

```
POST   /api/v1/auth/register
POST   /api/v1/auth/login
GET    /api/v1/users/me

POST   /api/v1/projects
GET    /api/v1/projects
GET    /api/v1/projects/{id}
PUT    /api/v1/projects/{id}
DELETE /api/v1/projects/{id}
POST   /api/v1/projects/{id}/members
DELETE /api/v1/projects/{id}/members/{userId}

POST   /api/v1/projects/{projectId}/tasks
GET    /api/v1/projects/{projectId}/tasks
GET    /api/v1/projects/{projectId}/tasks/{id}
PUT    /api/v1/projects/{projectId}/tasks/{id}
PATCH  /api/v1/projects/{projectId}/tasks/{id}/status
DELETE /api/v1/projects/{projectId}/tasks/{id}
GET    /api/v1/projects/{projectId}/tasks/search?q=
GET    /api/v1/projects/{projectId}/tasks/{id}/history
GET    /api/v1/projects/{projectId}/report
```

---

## O que faria com mais tempo

- **Flyway** para migrations versionadas (substituir `ddl-auto`)
- **`pg_trgm` + índice GIN** para busca textual eficiente em PostgreSQL
- **Testes de integração mais amplos** cobrindo casos de erro (autorização negada, regras violadas)
- **Rate limiting** no endpoint de login (Bucket4j ou Spring Cloud Gateway)
- **Eventos de domínio** (Spring `ApplicationEventPublisher`) para desacoplar audit log do service
- **Testes BDD** com Cucumber em fluxos críticos
- **Pipeline CI** com SonarQube/SpotBugs
- **Observabilidade** com Micrometer + Prometheus + traces (Sleuth/OpenTelemetry)
