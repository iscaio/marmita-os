# AGENTS.md — MarmitaOS

Guia para agentes de IA que atuam no repositório do MarmitaOS (gestão de marmitas, despensa, receitas, dieta e sugestões com IA).

## Visão geral do repositório

- `api/` — backend REST em Java 17 + Spring Boot 3 (Maven).
- `.agents/` — engenharia de agentes: regras, skills e personas. **Consulte `.agents/` antes de qualquer alteração** e siga as instruções encontradas lá:
  - `.agents/rules/spring-java-rules.md` — regras obrigatórias de Java/Spring.
  - `.agents/skills/nova-feature-camadas/SKILL.md` — passo a passo para criar uma nova feature por camadas.
  - `.agents/skills/endpoint-seguro/SKILL.md` — checklist obrigatório ao criar/alterar endpoints (autenticação, isolamento por `usuario_id`, validação, erros, status HTTP e testes).
  - `.agents/skills/nova-migration-flyway/SKILL.md` — passo a passo para alterações de schema no PostgreSQL com novas migrations Flyway e entidades JPA alinhadas.
  - `.agents/skills/nova-feature-angular/SKILL.md` — padrão para a futura fase `app/` em Angular (standalone, signals, reactive forms, CSS retrô, services em `core/`, interceptor e tratamento de erros).
  - `.agents/agents/arquiteto.md` — persona de revisão de arquitetura.

## Arquitetura do backend (`api/`)

Organização por **camada técnica** em `api/src/main/java/br/com/marmitaos/`:

| Pacote | Responsabilidade |
| --- | --- |
| `domain/` | Entidades JPA e enums de domínio. Não depende de outras camadas. |
| `repository/` | Interfaces `JpaRepository` (uma por agregado). |
| `dto/` | `record`s de request/response com Bean Validation. Nunca expor entidades. |
| `service/` | Regras de negócio e orquestração; única camada que acessa repositories. |
| `controller/` | Endpoints REST finos: recebem DTOs, chamam services, devolvem DTOs. |
| `exception/` | Exceções de negócio, payload de erro e `GlobalExceptionHandler` (400/404/422). |
| `config/` | Configurações Spring (CORS, `RestClient`). |

Fluxo de dependência: `controller -> service -> repository -> domain`. Nunca o inverso.

## Regras de código

- **Java 17** (records, switch expressions, text blocks) e **Spring Boot 3.5.x**.
- **DTOs sempre como `record`** com anotações de Bean Validation (`@NotBlank`, `@NotNull`, `@Min`, etc.).
- Controllers usam `@Valid` nos `@RequestBody` e retornam DTOs (`*Request`/`*Response`), **nunca entidades JPA**.
- **Lombok sem `@Data` em entidades JPA**: usar `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@Builder` e `@Builder.Default` quando houver coleções inicializadas.
- Controllers não acessam repositories; a regra de negócio fica no service.
- Erros de negócio: `RegraNegocioException` (422); recurso inexistente: `RecursoNaoEncontradoException` (404).
- Toda feature nova deve vir acompanhada de testes unitários do service e passar em `mvn test` dentro de `api/`.
- `api/` usa `application.yml` (PostgreSQL na porta 5435) e `application-test.yml` (H2 em memória) para testes.

## Comandos úteis

Executar sempre a partir de `api/`:

- Testes: `mvn test`
- Build: `mvn package`
- Subir banco: `docker compose up -d`
