# 2026-12-18 — Relatório de Segurança (`@seguranca`)

Revisão estática de `api/src/` com base em `.agents/agents/seguranca.md`, `.agents/skills/endpoint-seguro/SKILL.md` e no `Relatorio_Segurança.md`. Nenhum arquivo de código foi alterado e `mvn test` não foi executado nesta revisão.

**Veredito: APROVADO — nenhum item obrigatório em aberto.** Restam apenas pontos opcionais de hardening (severidade Baixo).

## Tabela — Checklist obrigatório

| Item | Status | Severidade | Micro-etapa sugerida |
| --- | --- | --- | --- |
| JWT/BCrypt (`SecurityConfig`, `JwtAuthenticationFilter`, `JwtService`, `AuthService`) | **OK** | — | Nenhuma obrigatória: `SecurityConfig` stateless, `BCryptPasswordEncoder`, JWT HS256 com segredo ≥ 32 bytes via env, apenas `/api/auth/**` e `/error` com `permitAll()`, demais rotas exigem autenticação e respondem `401` JSON. Opcional: rate limit em `/api/auth/login`. |
| Isolamento por `usuario_id` | **OK** | — | Nenhuma obrigatória: `MarmitaService`, `IngredienteService`, `ReceitaService` e `PerfilDietaService` resolvem o usuário via `UsuarioAutenticadoProvider`; listagens/buscas usam `findAllByUsuarioId...` e `findByIdAndUsuarioId`; recurso de outro usuário retorna `404`. Manter o padrão e os testes cruzados em novas features. |
| Validação de entrada (`@Valid` + limites) | **OK** | — | Nenhuma obrigatória: `@Valid` em todos os `@RequestBody`; DTOs `record` com `@NotBlank/@NotNull/@Size/@Min/@Max/@Digits/@PositiveOrZero`. |
| Banco, configuração e SQL (`application.yml`, `docker-compose.yml`, migrations) | **OK** | — | Nenhuma obrigatória: segredos via env (`DB_PASSWORD`, `JWT_SECRET`, `GEMINI_API_KEY`), sem senha default; Postgres em `127.0.0.1:5435:5432`; Flyway `V1__init.sql`/`V2__...sql` com `ddl-auto: validate`; nenhum SQL/JPQL concatenado. Opcional: fixar digest da imagem Postgres no compose. |
| Rate limit em `/api/ia/sugerir` (`RateLimitFilter`, `FilterConfig`) | **OK** | — | Nenhuma obrigatória: 5 requisições/minuto por usuário autenticado (fallback IP), resposta `429` com `ErroResponse` e `Retry-After`. |
| CORS (`CorsConfig`) | **OK** | — | Nenhuma obrigatória: rejeita `*` na inicialização, `trim()` nas origens, origem padrão `http://localhost:4200`, métodos e headers explícitos (`Content-Type`, `Authorization`), `allowCredentials(false)`. |
| Prompt injection e resposta da IA (`IaService`, `GeminiSugestaoClient`) | **OK** | — | Nenhuma obrigatória: dados do usuário em bloco JSON delimitado e com `<`/`>` escapados, instrução explícita para ignorar comandos, `preferencia` com allowlist e limite de 500 caracteres; resposta limitada em tamanho, validada por tipo, faixas (`kcal` 0–20000, `proteina` 0–2000, `rendimento` 1–100), tamanho de textos e itens faltantes, com fallback local. Opcional: allowlist também nos demais textos livres (nome, receita, modo de preparo). |
| Status HTTP e erros (`GlobalExceptionHandler`, `ApiErrorController`, `SecurityConfig`) | **OK** | — | Nenhuma obrigatória: handlers para `400`, `401`, `403`, `404`, `405`, `409`, `415`, `422` e `500` genérico; `IllegalArgumentException` retorna mensagem fixa; sem stacktrace, SQL ou constraint no corpo; `/error` padronizado como `ErroResponse` e sem loop `401`. |

## Itens de severidade Baixo (opcionais)

| Sev. | Arquivo | Risco | Correção recomendada |
| --- | --- | --- | --- |
| Baixo | `api/src/main/java/br/com/marmitaos/config/RateLimitFilter.java` | Rate limit em memória (por instância) e sem limite em `/api/auth/login`. | Se houver múltiplas instâncias, migrar para store compartilhado (ex.: Redis/Bucket4j); opcionalmente limitar tentativas de login. |
| Baixo | `api/src/main/java/br/com/marmitaos/config/CorsConfig.java` | Configuração de origens em produção depende de variável/configuração correta. | Garantir origem explícita de produção em `cors.allowed-origins` (sem `*`, já bloqueado em runtime). |
| Baixo | `api/src/main/java/br/com/marmitaos/service/GeminiSugestaoClient.java` | Textos livres do usuário (nome de ingrediente/receita/perfil) entram no bloco JSON delimitado, porém sem allowlist própria. | Aplicar sanitização/limite semelhante à de `preferencia` ou manter o isolamento atual por bloco JSON e validação de saída. |
| Baixo | `api/Dockerfile` / `api/docker-compose.yml` | Imagem `postgres:16` sem digest fixo. | Fixar a imagem do Postgres por digest para reduzir risco de supply chain. |
