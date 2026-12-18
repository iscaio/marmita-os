# MarmitaOS

Sistema full-stack para gestão de marmitas, despensa (ingredientes), receitas e perfil de dieta — com suporte a sugestões via IA.

Este repositório também funciona como um **estudo prático de Engenharia de Agentes, Spec-Driven Development (SDD) e uso de OpenCode**, desenvolvido durante a minha jornada de **estágio em desenvolvimento de software**.

---

##  Objetivo do Estudo

Explorar na prática como estruturar um projeto real para ser desenvolvido com apoio de agentes de IA de forma controlada, segura e previsível:

* **Spec-Driven Development (SDD):** divisão do desenvolvimento em fases e micro-etapas antes da implementação.
* **Engenharia de Agentes:** separação de papéis (arquitetura vs. segurança), regras de código e checklists reutilizáveis dentro de `.agents/`.
* **Qualidade & Segurança desde o início:** auditorias contínuas de autenticação, isolamento multiusuário, validação de entrada, banco versionado e cobertura de testes.

---

##  Estrutura de Agentes e Regras (OpenCode)

O projeto organiza o contexto da IA diretamente no repositório para evitar respostas genéricas e garantir consistência:

* **`AGENTS.md`** — guia principal com a arquitetura, convenções e regras globais do projeto.
* **`.agents/rules/`** — padrões técnicos específicos (ex.: `spring-java-rules.md`).
* **`.agents/agents/`** — perfis especializados em modo somente leitura para revisão:
  * `@arquiteto` — revisão de camadas, aderência às regras e cobertura de testes.
  * `@seguranca` — auditoria de AppSec (JWT, BCrypt, isolamento de dados, rate limit, CORS, prompt injection e status HTTP).
* **`.agents/skills/`** — fluxos passo a passo reutilizáveis:
  * `endpoint-seguro` — checklist obrigatório ao criar/alterar endpoints na API.
  * `nova-migration-flyway` — padrão para evolução de schema no PostgreSQL.
  * `nova-feature-angular` — diretrizes para a futura interface em Angular.

---

##  Arquitetura & Stack

### Backend (`api/`) — Concluído e testado
* **Java 17** + **Spring Boot 3** + **Maven**
* **PostgreSQL** via **Docker Compose** (porta local `5435`)
* **Flyway** (`V1__init.sql` com `ddl-auto: validate`)
* **Spring Security** stateless com **JWT** e **BCrypt**
* **Arquitetura multiusuário:** isolamento estrito de dados por `usuario_id` (retornando `404` caso um usuário tente acessar recursos de outro)
* **Blindagem adicional:**
  * DTOs em `record` com Bean Validation (`@Valid`, `@Size`, `@Min`, `@Max`)
  * `GlobalExceptionHandler` padronizado com `ErroResponse` (sem vazamento de stacktrace/SQL)
  * Rate limit em memória para `/api/ia/sugerir` (`429 Too Many Requests`)
  * CORS restritivo (sem wildcard `*`)
  * Proteção contra prompt injection na integração com IA + fallback local
* **Testes:** unitários e de integração cobrindo services, JWT, filtros, rate limit, CORS e isolamento multiusuário.

### Frontend (`app/`) — Próxima fase
* **Angular** (Standalone Components, Signals, Reactive Forms e HTTP Interceptor para JWT)
* CSS puro com variáveis `:root`

---

##  Estrutura de Pastas

```text
marmita-os/
├── .agents/
│   ├── agents/          # Subagentes (@arquiteto, @seguranca)
│   ├── rules/           # Regras técnicas do projeto
│   └── skills/          # Skills reutilizáveis
├── api/                 # Backend Spring Boot + Flyway + Docker
├── app/                 # Frontend Angular (Fase 2)
├── AGENTS.md            # Instruções principais para agentes
└── README.md