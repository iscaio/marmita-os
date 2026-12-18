# Relatório do Arquiteto — `api/` (2026-12-18)

Revisão do estado atual de `api/` com base em `AGENTS.md`, `.agents/rules/spring-java-rules.md` e nas skills `.agents/skills/nova-feature-camadas`, `endpoint-seguro`, `nova-migration-flyway` e `nova-feature-angular` (fase futura `app/`).
Validação executada em 18/12/2026: `mvn test` em `api/` → **93 testes, 0 falhas, 0 erros** (11 classes de teste).

**Veredito: APROVADO COM RESSALVAS.**
A base arquitetural está sólida: não há entidade JPA exposta em controller, controller não acessa repository, todo `@RequestBody` tem `@Valid`, não há `@Data` em entidade, os DTOs estão com limites de validação, o `GlobalExceptionHandler` cobre 400/401/404/405/409/415/422/500 e todos os services têm testes unitários. Restam **2 bloqueantes** (um bug de corrida transacional no perfil de dieta e lacunas nos testes de integração exigidos pelo `endpoint-seguro`) e alguns itens recomendados de coesão.

---

## 1. Tabela — O que está PRONTO para o back

| # | Verificação (regra/skill) | Status | Evidência |
| --- | --- | --- | --- |
| 1 | Entidades JPA não expostas em controllers (`spring-java-rules` §1) | **PRONTO** | Todos os controllers recebem `*Request` e retornam `*Response` (`record`); nenhum retorno de `domain/`. |
| 2 | Controller não acessa repository (`spring-java-rules` §2) | **PRONTO** | `MarmitaController`, `IngredienteController`, `ReceitaController`, `PerfilDietaController`, `IaController`, `AuthController` injetam apenas services. |
| 3 | `@Valid` em todo `@RequestBody` (`spring-java-rules` §3) | **PRONTO** | 10/10 ocorrências: `MarmitaController:40,45`, `IngredienteController:41,46`, `ReceitaController:39,44`, `PerfilDietaController:27`, `IaController:23`, `AuthController:24,29`. |
| 4 | DTOs `record` com Bean Validation e limites (`endpoint-seguro` §2) | **PRONTO** | `MarmitaRequest`, `IngredienteRequest`, `ReceitaRequest`, `PerfilDietaRequest`, `RegisterRequest`, `LoginRequest`, `SugestaoIaRequest` com `@NotBlank/@NotNull/@Size/@Min/@Max/@Digits/@PositiveOrZero` e mensagens em português. |
| 5 | Lombok sem `@Data`; `@Builder.Default`; `@Enumerated(STRING)` (`spring-java-rules` §6) | **PRONTO** | `Marmita`, `Ingrediente`, `Receita`, `PerfilDieta`, `Usuario` usam `@Getter/@Setter/@NoArgsConstructor/@AllArgsConstructor/@Builder`; `Receita.ingredientes` (linha 43) tem `@Builder.Default`; enums com `@Enumerated(EnumType.STRING)`. |
| 6 | Tratamento de erros e status HTTP (`spring-java-rules` §7 / `endpoint-seguro` §3-4) | **PRONTO** | `GlobalExceptionHandler` cobre 400, 401, 404, 405, 409, 415, 422 e 500 genérico sem stacktrace; `ApiErrorController` padroniza `/error` como `ErroResponse`; `ErroResponse` com `{status, erro, mensagem, detalhes, timestamp}`. |
| 7 | Autenticação JWT e isolamento multiusuário (`endpoint-seguro` §1) | **PRONTO** | `SecurityConfig` protege todo o resto e libera só `/api/auth/**` e `/error`; `JwtAuthenticationFilter`; services resolvem usuário por `UsuarioAutenticadoProvider`; repositories com `findAllByUsuarioId...` e `findByIdAndUsuarioId`; outro usuário → 404. |
| 8 | Um service coeso por entidade e `@Transactional` (`spring-java-rules` §4) | **PRONTO (com ressalvas)** | `MarmitaService`, `IngredienteService`, `ReceitaService`, `PerfilDietaService` (+ `PerfilDietaPadraoInitializer`, `GeminiSugestaoClient`, `SugestaoLocalRanker`) com `@Transactional`/`readOnly`; `IaService` virou orquestrador e delega regras aos services donos. |
| 9 | Antigo bloqueante: escrita em transação `readOnly` do `IaService` | **RESOLVIDO** | `PerfilDietaPadraoInitializer.criarPara` (linha 26) usa `@Transactional(propagation = Propagation.REQUIRES_NEW)`, permitindo o INSERT mesmo chamado por `IaService` (`@Transactional(readOnly = true)`); coberto por `PerfilDietaPadraoInitializerTest.criarDeveTerTransacaoRequeridaNovaParaPermitirEscrita`. |
| 10 | Testes unitários de todos os services (`spring-java-rules` §5) | **PRONTO** | Existem `MarmitaServiceTest` (14), `IngredienteServiceTest` (12), `ReceitaServiceTest` (8), `PerfilDietaServiceTest` (6), `PerfilDietaPadraoInitializerTest` (3), `IaServiceTest` (20), `AuthServiceTest` (6), `JwtServiceTest` (6); JUnit 5 + Mockito, sem contexto Spring. |
| 11 | Testes de integração base (`endpoint-seguro` §4) | **PARCIAL** | `ApiIntegrationTest` (11 testes) cobre fluxo feliz, 400, 401, 404, 405, 409, 415, 422, 429 e CORS; faltam cenários listados na atividade 2 abaixo. |
| 12 | Flyway + `ddl-auto: validate` (`nova-migration-flyway`) | **PRONTO** | `V1__init.sql`, `V2__perfil_dieta_unico_por_usuario.sql`; `application.yml` com `ddl-auto: validate` e `flyway.enabled: true`; H2 de teste com `create-drop`/`flyway: false`; entidades alinhadas às migrations (FK `usuario_id`, índices, unique do perfil). |
| 13 | Segurança complementar (relatório anterior) | **RESOLVIDO** | Credenciais via env (`application.yml`, `docker-compose.yml` com `127.0.0.1:5435` e `DB_PASSWORD` obrigatória); `GEMINI_API_KEY` via env; `CorsConfig` rejeita `*`, faz `trim()` e restringe headers; `RateLimitFilter` em `/api/ia/sugerir`; prompt do Gemini com bloco JSON delimitado e validação de limites da resposta; `Dockerfile` com imagens por digest e `mvn verify`. |

---

## 2. Tabela — O que FALTA fazer / está quebrado

| ID | Sev. | Atividade | Arquivo / linha | Por que | Micro-etapas (ver seção 4) |
| --- | --- | --- | --- | --- | --- |
| **B1** | Bloqueante | Retry de corrida do perfil de dieta dentro da mesma transação é ineficaz no PostgreSQL | `api/src/main/java/br/com/marmitaos/service/PerfilDietaService.java:18,32-46` | `atualizarAtual` é `@Transactional` (classe, linha 18) e captura `DataIntegrityViolationException` de `repository.save` (linhas 39-46) para reconsultar e salvar de novo na **mesma** transação. No JPA/PostgreSQL o `save` só faz flush no commit (fora do `try`), e após violação de unique a transação fica abortada (`current transaction is aborted`). Na prática o retry nunca funciona: o erro vira 409 ou falha de flush. O teste com mock (`PerfilDietaServiceTest.atualizarAtualDeveAtualizarPerfilCriadoConcorrentementeEmCasoDeCorrida`) simula `save` lançando exceção de forma síncrona e mascara o problema. | 1.1 a 1.5 |
| **B2** | Bloqueante | Testes de integração incompletos frente ao checklist obrigatório do `endpoint-seguro` (§4) | `api/src/test/java/br/com/marmitaos/controller/ApiIntegrationTest.java:47,55,109,228,272,325,366` | Só há `401` sem token para `GET /api/marmitas` (linha 47); `404` para outro usuário só em `GET/DELETE /api/marmitas/{id}` (linhas 184-186), `GET /api/ingredientes/{id}` (262) e `GET /api/receitas/{id}` (314). Faltam: `401` nos demais endpoints; `404` de outro usuário em `PUT/DELETE` de ingredientes e receitas e em `PATCH incrementar/decrementar`; `400` de validação em ingredientes; isolamento entre usuários no perfil de dieta (singleton por usuário). | 2.1 a 2.5 |
| **R1** | Recomendado | Entidade `Usuario` sem service dono; `UsuarioRepository` acessado por 4 classes | `AuthService.java:25`, `UsuarioAutenticadoProvider.java:19`, `PerfilDietaPadraoInitializer.java:24,28`, `JwtAuthenticationFilter.java:32,45` | `spring-java-rules` §4 exige um service por entidade e que só ele acesse o `JpaRepository`. Hoje não existe `UsuarioService`; um filtro em `config/` acessa repository diretamente. | 3.1 a 3.5 |
| **R2** | Recomendado | `PerfilDietaPadraoInitializer` acessa `PerfilDietaRepository` diretamente | `PerfilDietaPadraoInitializer.java:23,40` | Além de `UsuarioRepository`, acessa o repository de `PerfilDieta`, cujo dono é `PerfilDietaService`. A justificativa técnica (`REQUIRES_NEW` exige bean separado para passar pelo proxy) é válida, mas o componente deveria ser explicitamente um writer interno (ou encapsular a criação/atualização do perfil) e documentado como exceção. | 1.2 / 3.3 |
| **R3** | Recomendado | Métodos internos `listarEntidades(Long usuarioId)` aceitam `usuarioId` arbitrário e retornam entidades JPA | `IngredienteService.java:38-41`, `ReceitaService.java:33-36`, `IaService.java:42-44` | Receber `usuarioId` por parâmetro abre espaço para uso indevido (IDOR) em chamadas futuras; `IaService` já tem o usuário do token. Retornar `List<Ingrediente>`/`List<Receita>` para fora do service amplia a superfície de vazamento de entidade. | 4.1 a 4.4 |
| **R4** | Recomendado | Limite de `preferencia` divergente entre DTO e service | `SugestaoIaRequest.java:5-7` (`@Size(max = 500)`) × `IaService.java:29,72` (`MAX_PREFERENCIA = 200`) | O contrato aceita 500 caracteres e o service trunca silenciosamente em 200. A skill `nova-feature-angular` manda o formulário espelhar exatamente o DTO; o front enviaria dados que somem. | 5.1 a 5.2 |
| **R5** | Recomendado | `RateLimitFilter` sem limpeza de baldes e comentário desatualizado | `RateLimitFilter.java:24-26,33,47` | O mapa `baldes` cresce indefinidamente (uma entrada por usuário/IP); o comentário diz "token bucket", mas a implementação é contador de janela fixa. Risco de memória em uso longo com muitos usuários. | 6.1 a 6.2 |
| **O1** | Observação | `length` explícito ausente em colunas de entidades vs `VARCHAR(255)` das migrations | `Marmita.java:34-43`, `Ingrediente.java:34-44`, `Receita.java:37,46-52`, `PerfilDieta.java:37` | `ddl-auto: validate` não valida tamanho, então não quebra; os DTOs já limitam (ex.: nome ≤ 120). Alinhar `@Column(length = 255)` documenta o schema. |
| **O2** | Observação | Unique de `Usuario` sem nome explícito na entidade | `Usuario.java:17` | Migration tem `uk_usuarios_email`; entidade usa `@UniqueConstraint(columnNames = "email")` sem `name`. Cosmético (H2/testes). |
| **O3** | Observação | `FilterConfig` instancia `RateLimitFilter` com `new` | `FilterConfig.java:23` | Funciona (não é bean Spring e é registrado via `FilterRegistrationBean`), e o `JwtAuthenticationFilter` roda antes na cadeia de segurança; manter assim ou transformar em bean para consistência. |

---

## 3. Achados detalhados

### Bloqueante

**B1 — Corrida no `PerfilDietaService.atualizarAtual`**
- **Arquivo:** `api/src/main/java/br/com/marmitaos/service/PerfilDietaService.java:18,32-46`.
- **Problema:** o `catch (DataIntegrityViolationException)` está dentro do método transacional. Em JPA, `repository.save` em entidade nova pode não executar o INSERT até o commit (feito pelo interceptor `@Transactional` após o retorno do método); logo a exceção não é capturada pelo `try`. Mesmo quando há flush, após erro de constraint a transação é marcada como rollback-only/abortada e o `repository.findByUsuarioId` + `repository.save` seguintes falham. O cenário de teste atual só passa porque o mock lança a exceção dentro do `save` e o retry ocorre num contexto sem transação real.
- **Correção concreta:** extrair a escrita para um componente próprio com `REQUIRES_NEW` (ex.: renomear/estender `PerfilDietaPadraoInitializer` para `PerfilDietaWriter` com `criarPara(usuarioId)` e `atualizarPara(usuarioId, request)`), remover o `try/catch` de dentro da transação e capturar `DataIntegrityViolationException` no orquestrador `PerfilDietaService` (sem `@Transactional` no método de atualização), chamando uma segunda operação transacional para atualizar o perfil concorrente. Alternativa mais simples e robusta: em `atualizarAtual`, delegar a criação/atualização ao writer `REQUIRES_NEW` que faz `findByUsuarioId` → aplica dados → `saveAndFlush`, e no service capturar a exceção e repetir **uma vez** a chamada ao writer (nova transação). Ajustar `PerfilDietaServiceTest` para simular a exceção na primeira invocação do writer e sucesso na segunda (chamadas separadas), e adicionar um teste de integração com dois usuários para garantir que cada um tem seu próprio perfil.

**B2 — Cobertura de integração do `endpoint-seguro`**
- **Arquivo:** `api/src/test/java/br/com/marmitaos/controller/ApiIntegrationTest.java`.
- **Problema:** a skill exige, para cada endpoint, sucesso, `401` sem token e `404` para id inexistente/de outro usuário, além de `400`/`422` quando aplicável, com JWT real e verificação de que outro usuário não acessa o registro. Os testes atuais cobrem isso apenas parcialmente (ver tabela).
- **Correção concreta:** acrescentar os cenários das micro-etapas 2.1–2.4 no `ApiIntegrationTest` (reaproveitando os helpers `registrarUsuario()` e `json(...)`).

### Recomendado

- **R1 / R2 — Dono único do `UsuarioRepository` e do `PerfilDietaRepository`:** criar `UsuarioService` (leitura por e-mail/id, `existePorEmail`, `salvar`) e usá-lo em `AuthService`, `UsuarioAutenticadoProvider`, `PerfilDietaPadraoInitializer` e `JwtAuthenticationFilter`. O initializer passa a ser o writer interno do perfil (`PerfilDietaWriter`), acessando `PerfilDietaRepository` apenas dentro da transação própria, com comentário justificando a exceção ao §4.
- **R3 — Leitura interna sem `usuarioId` por parâmetro:** trocar `listarEntidades(Long usuarioId)` por `listarEntidades()` (resolve o usuário via `UsuarioAutenticadoProvider` internamente) e, se possível, devolver snapshots/DTOs internos imutáveis (`IngredienteSnapshot`, `ReceitaSnapshot`) em vez das entidades JPA. `IaService.sugerir` deixa de precisar de `usuarioId` para essas chamadas.
- **R4 — Limite de `preferencia`:** alinhar em um único valor (sugestão: `@Size(max = 500)` no DTO e `MAX_PREFERENCIA = 500` no `IaService`, ou `@Size(max = 200)` no DTO mantendo 200 no service). Atualizar `IaServiceTest.sanitizarPreferenciaDeveAplicarAllowlist` e o teste de 501 caracteres em `ApiIntegrationTest`.
- **R5 — `RateLimitFilter`:** remover periodicamente baldes com janela expirada (ex.: a cada N requisições ou quando o mapa passar de um limite, usando `baldes.entrySet().removeIf(...)`), e corrigir o comentário para "contador de janela fixa".

### Pontos fortes

- `PerfilDietaService.obterAtual` delega a criação do perfil padrão ao `PerfilDietaPadraoInitializer` com `REQUIRES_NEW`, resolvendo o bloqueante anterior de escrita em transação `readOnly` — e há teste por reflexão garantindo a anotação.
- `GeminiSugestaoClient` e `SugestaoLocalRanker` extraídos: `IaService` ficou fino (77 linhas), com prompt isolando dados do usuário em bloco JSON delimitado, sanitização de `preferencia` e validação de limites da resposta da IA; falhas caem no fallback local com `RestClientException | JsonProcessingException | RegraNegocioException`.
- `IngredienteService` usa derived query por categoria (não filtra mais em memória).
- `GlobalExceptionHandler` + `ApiErrorController` cobrem também 405/415/404 de rota inexistente e `/error` direto, com `ErroResponse` limpo.
- 93 testes verdes na revisão inicial (105 após a execução do plano em 18/12/2026), incluindo integração com MockMvc/H2, rate limit e CORS.

---

## 4. Plano de execução em micro-etapas (build leve)

> Objetivo: evitar builds completos a cada alteração. Rodar o teste da classe afetada após cada micro-etapa (`mvn -q -Dtest=<Classe> test` dentro de `api/`) e executar o `mvn test` completo apenas no fim de cada atividade (ou antes de cada commit).
> Nenhuma migration nova é necessária para estas atividades.

> **Status em 18/12/2026:** todas as atividades (1 a 6) e a validação final foram executadas e concluídas. `mvn test` final em `api/`: **105 testes, 0 falhas, 0 erros**.

### Atividade 1 — Corrigir corrida de `PerfilDietaService` (B1 + R2) — CONCLUÍDA
- [x] **1.1** Removido o `try/catch` interno de `atualizarAtual`; `PerfilDietaService` deixou de ser `@Transactional` na classe (apenas `obterAtual` é `@Transactional(readOnly = true)`).
- [x] **1.2** `PerfilDietaPadraoInitializer` renomeado para `PerfilDietaWriter`, com `criarPara(Long)` e `atualizarPara(Long, PerfilDietaRequest)` em `@Transactional(propagation = REQUIRES_NEW)` usando `saveAndFlush`; justificativa da exceção ao §4 documentada no Javadoc.
- [x] **1.3** `PerfilDietaService.atualizarAtual` (sem `@Transactional`) delega ao writer e faz retry único em nova transação ao capturar `DataIntegrityViolationException`; `obterAtual` continua usando o writer (`REQUIRES_NEW`).
- [x] **1.4** `PerfilDietaServiceTest` atualizado (writer mockado, retry com exceção na 1ª chamada e sucesso na 2ª, propagação se 2ª falhar); `PerfilDietaPadraoInitializerTest` substituído por `PerfilDietaWriterTest` (criar/atualizar/`REQUIRES_NEW` nos dois métodos); criado `UsuarioServiceTest` (5 testes).
- [x] **1.5** Testes parciais verdes e `mvn test` completo verde.

### Atividade 2 — Completar `ApiIntegrationTest` (B2) — CONCLUÍDA
- [x] **2.1** Adicionado `requisicoesSemTokenNosDemaisEndpointsDevemRetornar401` cobrindo `GET /api/ingredientes`, `GET /api/receitas`, `GET /api/dieta`, `POST /api/ia/sugerir` e token inválido em `/api/dieta`.
- [x] **2.2** Adicionados `404` para outro usuário em `PUT /api/marmitas/{id}`, `PATCH incrementar/decrementar`, `PUT/DELETE /api/ingredientes/{id}` e `PUT/DELETE /api/receitas/{id}`, com verificação de que o registro do dono permanece intacto.
- [x] **2.3** Adicionados `400` de validação para `POST /api/ingredientes` (categoria ausente; nome vazio/quantidade negativa/unidade em branco), `PUT /api/ingredientes/{id}` e `PUT /api/marmitas/{id}` inválidos e `PUT /api/receitas/{id}` inválido.
- [x] **2.4** Adicionado `perfilDeDietaDeveSerIsoladoPorUsuario` (A define `GANHO`; B recebe `MANUTENCAO`; B altera para `DEFINICAO` sem afetar A).
- [x] **2.5** `ApiIntegrationTest`: 13 testes, 0 falhas.

### Atividade 3 — Centralizar `UsuarioRepository` em `UsuarioService` (R1) — CONCLUÍDA
- [x] **3.1** Criado `api/src/main/java/br/com/marmitaos/service/UsuarioService.java` (`@Service`, `@RequiredArgsConstructor`, `@Transactional(readOnly = true)` na classe) com `buscarPorEmail`, `buscarPorId`, `existePorEmail` e `salvar` (`@Transactional`), único acesso ao `UsuarioRepository`.
- [x] **3.2** `AuthService` refatorado para injetar `UsuarioService`; `AuthServiceTest` ajustado; testes verdes.
- [x] **3.3** `UsuarioAutenticadoProvider` e `PerfilDietaWriter` usando `UsuarioService`; testes ajustados (`PerfilDietaWriterTest`, `UsuarioServiceTest`, `IaServiceTest`) e verdes.
- [x] **3.4** `JwtAuthenticationFilter` usa `UsuarioService.buscarPorEmail` (sem repository em `config/`); `ApiIntegrationTest` verde.
- [x] **3.5** Nenhum uso restante de `UsuarioRepository` fora de `UsuarioService` (confirmado por grep em `src/main`); `mvn test` verde.

### Atividade 4 — Encapsular leitura interna de `Ingrediente`/`Receita` (R3) — CONCLUÍDA
- [x] **4.1** `IngredienteService.listarEntidades()` sem parâmetro, resolvendo o usuário via `usuarioAutenticadoProvider.obterId()` internamente.
- [x] **4.2** `ReceitaService.listarEntidades()` sem parâmetro; `IaService.sugerir` usa os métodos sem argumento e a variável `usuarioId`/dependência `UsuarioAutenticadoProvider` foram removidas do `IaService`.
- [x] **4.3** `IngredienteServiceTest`, `ReceitaServiceTest` (novo teste de `listarEntidades`) e `IaServiceTest` atualizados.
- [x] **4.4** `IngredienteServiceTest`, `ReceitaServiceTest`, `IaServiceTest`: 42 testes, 0 falhas.

### Atividade 5 — Alinhar limite de `preferencia` (R4) — CONCLUÍDA
- [x] **5.1** Limite único definido em 500: `SugestaoIaRequest` (`@Size(max = 500)`) e `IaService.MAX_PREFERENCIA = 500`; adicionado teste `preferenciaDeveSerLimitadaA500Caracteres` em `IaServiceTest` (o caso de 501 caracteres em `ApiIntegrationTest` permanece cobrindo o DTO).
- [x] **5.2** `IaServiceTest` (21 testes) e `ApiIntegrationTest` (13 testes) verdes.

### Atividade 6 — Higiene do `RateLimitFilter` (R5) — CONCLUÍDA
- [x] **6.1** Adicionada limpeza de baldes expirados a cada 100 requisições (`limparBaldesExpiradosPeriodicamente`, com `synchronized` no balde) e comentário de classe corrigido para "contador de janela fixa".
- [x] **6.2** Adicionado teste `deveLimparBaldesExpiradosPeriodicamente` em `RateLimitFilterTest`; 4 testes, 0 falhas.

### Validação final — CONCLUÍDA
- [x] `mvn test` em `api/`: **105 testes, 0 falhas, 0 erros, BUILD SUCCESS** (11 classes + 2 novas: `PerfilDietaWriterTest`, `UsuarioServiceTest`).
- [x] Conferido: `controller/` não importa `repository/`; nenhum `@RequestBody` sem `@Valid`; nenhuma entidade usa `@Data`; `UsuarioRepository` e `PerfilDietaRepository` só são acessados por `UsuarioService` e `PerfilDietaWriter`/`PerfilDietaService` (respectivamente, conforme exceção documentada).

---

## 5. Resumo para decisão

| Situação | Itens |
| --- | --- |
| **Pronto para seguir o back** | Camadas, DTOs/validação, Lombok/JPA, segurança JWT + isolamento por usuário, tratamento de erros/status, Flyway + validate, testes unitários de todos os services, IA com fallback e proteção de prompt, CORS/rate limit. |
| **Corrigido em 18/12/2026 (bloqueantes)** | **B1** resolvido com `PerfilDietaWriter` (`REQUIRES_NEW`) + retry em nova transação; **B2** resolvido com os cenários 401/404/400/isolamento adicionados em `ApiIntegrationTest`. |
| **Melhorias recomendadas — aplicadas em 18/12/2026** | R1 (`UsuarioService`), R2 (`PerfilDietaWriter` com exceção documentada), R3 (`listarEntidades()` sem `usuarioId`), R4 (limite único de 500 em `preferencia`), R5 (limpeza de baldes no `RateLimitFilter`). |
| **Sem alteração de schema** | Nenhuma migration nova necessária; `V1` e `V2` permanecem intactas. |
| **Validação final** | `mvn test` em `api/`: 105 testes, 0 falhas, 0 erros (`BUILD SUCCESS`). |
