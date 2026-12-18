---
name: endpoint-seguro
description: Checklist obrigatório ao criar ou alterar qualquer endpoint da API MarmitaOS, cobrindo autenticação, isolamento multiusuário por usuario_id, validação de entrada, blindagem SQL/erros, status HTTP e testes.
---

# Endpoint seguro — MarmitaOS (`api/`)

Use este roteiro **sempre** que criar ou alterar um endpoint em `api/src/main/java/br/com/marmitaos/controller/`.
Nenhuma etapa é opcional; só considere o endpoint concluído com todos os itens verificados e `mvn test` verde dentro de `api/`.

## 1. Autenticação e isolamento multiusuário

- **Rota protegida no `SecurityConfig`** (`config/SecurityConfig.java`):
  - Apenas `/api/auth/**` e `/error` são públicos (`permitAll()`).
  - Todo o resto cai em `.anyRequest().authenticated()`. Não adicione exceções novas sem justificativa explícita.
  - Requisições sem token Bearer válido devem retornar `401` com corpo `ErroResponse` (tratado pelo `authenticationEntryPoint`).
- **Sempre filtrar pelo usuário autenticado:**
  - Resolver o usuário logado via `UsuarioAutenticadoProvider` (`obter()` / `obterId()`) no `service/`. Controllers não acessam o `SecurityContext` nem repositories.
  - Listagens devem usar consultas derivadas por usuário (ex.: `findAllByUsuarioIdOrderByIdAsc(usuarioId)`).
  - Buscas/updates/deletes por id devem usar consulta derivada que combine id e usuário (ex.: `findByIdAndUsuarioId(id, usuarioId)`), lançando `RecursoNaoEncontradoException` (→ `404`) se não existir **ou** se pertencer a outro usuário.
  - Nunca confie em `usuario_id` vindo do request/body/path; o dono do registro é sempre o usuário do token.
  - Ao criar um registro, associar a entidade ao `Usuario` autenticado (`usuarioAutenticadoProvider.obter()`).
  - Em operações que envolvem entidades relacionadas (ex.: receita + ingredientes), validar que todos os registros referenciados também pertencem ao usuário logado.
  - Retornar `404` (e não `403`) para registros de outro usuário, evitando enumeração de IDs.

## 2. Validação de entrada

- Todo `@RequestBody` deve usar `@Valid` (ex.: `@Valid @RequestBody MeuRequest request`).
- Requests e responses devem ser DTOs `record`, nunca entidades JPA.
- Em `*Request`, anotar todos os campos:
  - Obrigatórios: `@NotBlank` (texto) ou `@NotNull` (demais tipos).
  - Limites coerentes com a coluna do banco e a migration: `@Size(max = ...)`, `@Min`, `@Max`, `@PositiveOrZero`, `@Digits` para valores decimais, `@NotEmpty`/`@Size` em coleções.
  - Mensagens de validação em português.
- Validação condicional/regra de negócio fica no `service/` e lança `RegraNegocioException` (→ `422`).

## 3. Blindagem SQL e erros

- **Consultas:**
  - Usar apenas métodos derivados do Spring Data JPA (`findBy...`, `existsBy...`) ou JPQL parametrizado (`@Query` com `:param` / `?#{[...]}`).
  - **Proibido** concatenar SQL/JPQL com dados da requisição, usar `nativeQuery` com string montada ou `EntityManager.createQuery` com concatenação.
- **Erros:**
  - Exceções de negócio: `RegraNegocioException` (422).
  - Recurso inexistente ou de outro usuário: `RecursoNaoEncontradoException` (404).
  - Violação de integridade/constraint: deixar `DataIntegrityViolationException` chegar ao `GlobalExceptionHandler` (→ `409` genérico).
  - O `GlobalExceptionHandler` deve devolver `ErroResponse` `{ status, erro, mensagem, detalhes, timestamp }` limpo, sem stacktrace, nome de tabela, coluna, constraint ou mensagem de driver.
  - Não lançar `IllegalStateException`/`RuntimeException` genérica esperando virar 4xx; o fallback é `500` genérico.

## 4. Status HTTP e testes

- **Status esperados por operação/cenário:**
  - `200 OK` — GET, PUT, PATCH.
  - `201 Created` — POST que cria recurso.
  - `204 No Content` — DELETE.
  - `400 Bad Request` — falha de Bean Validation, JSON inválido, parâmetro de tipo inválido.
  - `401 Unauthorized` — sem token, token inválido/expirado.
  - `404 Not Found` — recurso inexistente **ou** pertencente a outro usuário.
  - `409 Conflict` — conflito de integridade no banco (ex.: unique constraint).
  - `422 Unprocessable Entity` — violação de regra de negócio.
- **Testes obrigatórios:**
  - Unitários do service em `api/src/test/java/br/com/marmitaos/service/` (JUnit 5 + Mockito, sem contexto Spring), cobrindo caminho feliz, `RecursoNaoEncontradoException`, `RegraNegocioException` e o filtro por `usuarioId` (verificar que outro usuário resulta em 404 e que nenhuma alteração é persistida).
  - Testes de integração (ex.: `@SpringBootTest` + `MockMvc`, perfil `test` com H2) cobrindo para cada endpoint: sucesso, `401` sem token e `404` para id inexistente/de outro usuário; sempre que aplicável, `400` de validação e `422` de regra.
  - Em testes de integração, criar o usuário, gerar token JWT válido e garantir que outro usuário não acessa o registro.
- **Validação final:** executar dentro de `api/`:

```
!mvn test
```

- Só finalizar com todos os testes verdes.

## Checklist rápido

- [ ] Rota continua exigindo autenticação no `SecurityConfig`.
- [ ] `usuario_id` do token aplicado em listar/buscar/atualizar/deletar.
- [ ] Registro de outro usuário retorna `404`.
- [ ] `@Valid` em todo `@RequestBody`.
- [ ] DTO `record` com `@NotBlank`/`@NotNull` e limites (`@Size`, `@Min`, `@Max`).
- [ ] Sem SQL/JPQL concatenado.
- [ ] Erros saem apenas como `ErroResponse` limpo.
- [ ] Status HTTP conferidos (200/201/204/400/401/404/409/422).
- [ ] Testes de sucesso, 401 e 404 criados/atualizados.
- [ ] `!mvn test` em `api/` passou.
