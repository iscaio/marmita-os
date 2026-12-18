# Relatório do Arquiteto — `api/`

Revisão baseada em `AGENTS.md` e `.agents/rules/spring-java-rules.md`.
Veredito: **APROVADO COM RESSALVAS** — nenhuma violação de vazamento de entidade JPA, acesso a repository em controller, `@Data` ou `@Valid`; há 2 pontos bloqueantes (transação somente leitura + cobertura de testes) e recomendações de coesão.

## O que está OK

| Verificação | Status | Evidência |
| --- | --- | --- |
| Entidades JPA expostas em controllers | **OK** | Todos os endpoints de `controller/` recebem `*Request` e retornam `*Response`; os 10 DTOs em `dto/` são `record` (`MarmitaRequest/Response`, `IngredienteRequest/Response`, `ReceitaRequest/Response`, `PerfilDietaRequest/Response`, `SugestaoIaRequest/SugestaoReceitaResponse`). |
| Controller acessando repository | **OK** | Cada controller injeta apenas o respectivo service: `MarmitaController -> MarmitaService`, `IngredienteController -> IngredienteService`, `ReceitaController -> ReceitaService`, `PerfilDietaController -> PerfilDietaService`, `IaController -> IaService`. Nenhum import de `repository/` em `controller/`. |
| `@Data` em entidades JPA | **OK** | `Marmita`, `Ingrediente`, `Receita` e `PerfilDieta` usam apenas `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@Builder` (e `@Builder.Default` em `Receita.ingredientes`). Enums com `@Enumerated(EnumType.STRING)` em `Ingrediente` e `PerfilDieta`. |
| `@Valid` em `@RequestBody` | **OK** | 9/9 ocorrências com `@Valid`: `MarmitaController` (linhas 40, 45), `IngredienteController` (41, 46), `ReceitaController` (39, 44), `PerfilDietaController` (32, 42, 47), `IaController` (23, com `required = false`, body opcional). |
| `MarmitaService` bloqueia estoque negativo | **OK** | `MarmitaService.decrementar` (linhas 66-72) lança `RegraNegocioException` quando `quantidade <= 0`; `GlobalExceptionHandler` mapeia para HTTP 422. Coberto em `MarmitaServiceTest` (`decrementarDeveLancarRegraDeNegocioQuandoEstoqueZerado`, sem chamar `save`). |
| Fallback local RAG do `IaService` | **OK** | `application.yml` define `gemini.api-key: ${GEMINI_API_KEY:}` (vazio por padrão). `IaService.temApiKey()` trata `null`/blank e pula o Gemini, usando `gerarSugestoesLocais` (cruzamento despensa + receitas + perfil, normalização de acentos, `ingredientesFaltantes`, `cabeNaDieta`/justificativa, limite de 5). Também cai no fallback em erro/resposta inválida do Gemini. Coberto por 13 testes em `IaServiceTest`. |
| Separação de camadas / serviços coesos por entidade | **OK (com ressalvas)** | `MarmitaService`, `IngredienteService`, `ReceitaService` e `PerfilDietaService` injetam apenas o repository da própria entidade, têm `@Transactional` e retornam DTOs. Não há fragmentação excessiva: um service por entidade + `IaService` como orquestrador. |
| Tratamento de erros | **OK** | `GlobalExceptionHandler` trata 400 (validação, JSON, tipo), 404 (`RecursoNaoEncontradoException`), 422 (`RegraNegocioException`) e 500 genérico. |

## Precisa corrigir

### Bloqueante

1. **`api/src/main/java/br/com/marmitaos/service/IaService.java` (linha 32) + `PerfilDietaService.java` (linha 25) — escrita dentro de transação `readOnly`.**
   `IaService` é `@Transactional(readOnly = true)` e chama `perfilDietaService.obterEntidadeAtual()`. Quando não existe perfil, esse método executa `criarPerfilPadrao()` -> `repository.save(padrao)`, mas com propagação `REQUIRED` ele participa da transação externa somente leitura do `IaService`. Em PostgreSQL o INSERT pode falhar (`cannot execute INSERT in a read-only transaction`) ou não ser persistido (flush suprimido), fazendo o perfil padrão ser recriado a cada chamada. O teste com Mock não detecta isso.
   *Correção sugerida:* anotar `obterEntidadeAtual()` com `@Transactional(propagation = Propagation.REQUIRES_NEW)` ou mover a garantia de existência do perfil para um método de escrita fora do escopo `readOnly`.

2. **Testes unitários ausentes para 3 services — viola a regra 5 de `.agents/rules/spring-java-rules.md`.**
   Existem apenas `MarmitaServiceTest` e `IaServiceTest`. Não há testes em `api/src/test/java/br/com/marmitaos/service/` para:
   - `IngredienteService` (`listar` com/sem filtro de categoria, CRUD, 404);
   - `ReceitaService` (normalização de ingredientes, atualização, 404);
   - `PerfilDietaService` (criação do perfil padrão, `atualizarAtual`, CRUD, 404).
   *Correção sugerida:* criar `IngredienteServiceTest`, `ReceitaServiceTest` e `PerfilDietaServiceTest` cobrindo sucesso e `RecursoNaoEncontradoException`, seguindo o padrão JUnit 5 + Mockito dos testes existentes.

### Recomendado

3. **`api/src/main/java/br/com/marmitaos/service/IaService.java` (linhas 40-387) — acúmulo de responsabilidades.**
   A classe concentra três responsabilidades distintas: cliente HTTP do Gemini (`chamarGemini`, linhas 93-142), montagem de prompt/serialização (`montarPrompt`, linhas 218-278) e parsing/limpeza de resposta, além do motor de fallback local (`gerarSugestoesLocais`, `montarSugestaoLocal`, `construirJustificativa`, normalização — linhas 284-386). São ~387 linhas com 15 métodos privados.
   *Correção sugerida:* extrair `GeminiSugestaoClient` (HTTP + parsing), manter a montagem de prompt isolada e extrair `SugestaoLocalRanker` (fallback RAG), deixando `IaService` apenas como orquestrador fino (buscar dados -> tentar Gemini -> cair no local).

4. **`api/src/main/java/br/com/marmitaos/service/IaService.java` (linhas 42-43, 66-67) — acesso direto a repositories de outras entidades.**
   `IaService` injeta `IngredienteRepository` e `ReceitaRepository` e chama `findAll()` diretamente. A regra permite classes de orquestração/IA lerem repositories de apoio, mas isso contraria o princípio "o service da entidade é o único que acessa o `JpaRepository` dessa entidade". Se `Ingrediente`/`Receita` ganharem filtros ou regras de leitura, elas ficarão duplicadas aqui.
   *Correção sugerida:* expor métodos de leitura nos services donos (ex.: `IngredienteService.listarParaSugestao()` / `ReceitaService.listarParaSugestao()`, ou um método empacotado com os dados necessários) e removar os repositories de `IaService`.

5. **`api/src/main/java/br/com/marmitaos/service/PerfilDietaService.java` (linha 25) — método público devolve entidade JPA.**
   `public PerfilDieta obterEntidadeAtual()` expõe a entidade para fora do service (usado por `IaService`, linha 68). Embora não chegue ao controller, amplia a superfície de vazamento de entidade.
   *Correção sugerida:* retornar um DTO `record` interno (ou um snapshot imutável com os campos usados por `IaService`), ou tornar o método restrito ao pacote/renomear explicitamente como contrato interno.

6. **`api/src/main/java/br/com/marmitaos/service/IaService.java` (linhas 77, 96, 221) — captura/exceção genérica.**
   `catch (Exception ex)` em `sugerir` e `throws Exception` em `chamarGemini`/`montarPrompt` capturam qualquer erro (inclusive bugs de programação) e os mascaram como fallback local, registrando apenas `ex.getMessage()` sem stack trace.
   *Correção sugerida:* capturar `RestClientException` e `JsonProcessingException` especificamente, e logar com `log.warn("...", ex)`.

7. **`api/src/main/java/br/com/marmitaos/service/PerfilDietaService.java` — semântica ambígua (perfil único x múltiplos perfis).**
   O service expõe `obterAtual`/`atualizarAtual` (pressupõe perfil singleton) e, ao mesmo tempo, `criar`/`atualizar(id)`/`deletar(id)`/`buscarPorId(id)` que permitem vários perfis. Não há regra que impeça múltiplos registros, e `obterEntidadeAtual()` sempre usa o de menor `id`.
   *Correção sugerida:* decidir o modelo: ou perfil único (remover endpoints por id) ou múltiplos perfis com "ativo" explícito.

8. **`api/src/main/java/br/com/marmitaos/exception/GlobalExceptionHandler.java` (`handleGenerico`) — sem log.**
   O handler de 500 devolve mensagem genérica, mas não registra a exceção original, dificultando diagnóstico.
   *Correção sugerida:* usar `@Slf4j` e `log.error("Erro inesperado", ex)`.

### Observação (não bloqueia)

9. `api/src/main/java/br/com/marmitaos/service/IngredienteService.java` (`listar`) filtra categoria em memória via `stream().filter(...)` sobre `findAll()`. Preferível derived query `findByCategoria(CategoriaIngrediente)` no repository conforme a base crescer.
10. `api/src/main/java/br/com/marmitaos/config/CorsConfig.java` faz `split(",")` sem `trim()`; origens com espaço após a vírgula não casariam.
11. `api/src/main/java/br/com/marmitaos/exception/ErroResponse.java` é um `record` de resposta localizado em `exception/` em vez de `dto/`; funcional, apenas inconsistente com a organização por camada.
