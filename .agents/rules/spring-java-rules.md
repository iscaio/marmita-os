# Regras Spring / Java — MarmitaOS (`api/`)

Regras obrigatórias para qualquer código no backend `api/`. Violações devem ser corrigidas antes de concluir a tarefa.

## 1. Nunca expor entidades JPA nos controllers

- Endpoints devem aceitar DTOs `*Request` e retornar DTOs `*Response` (`record`), nunca entidades de `domain/`.
- Conversões entidade <-> DTO ficam em métodos estáticos `from(...)` no próprio DTO de resposta ou no service.
- Motivo: evita vazamento de detalhes de persistência, loops de serialização e acoplamento da API ao schema.

## 2. Controller não acessa repository

- Controllers só podem depender de `service/`.
- Toda regra de negócio, transação e consulta fica no service.
- Controllers devem ser finos: validar entrada (`@Valid`), delegar ao service e definir o status HTTP.

## 3. `@Valid` obrigatório

- Todo `@RequestBody` de entrada deve usar `@Valid`.
- DTOs de request devem ser `record` com anotações de Bean Validation (`@NotBlank`, `@NotNull`, `@Min`, `@PositiveOrZero`, `@Size`, `@NotEmpty`, etc.) e mensagens em português.
- Erros de validação são tratados pelo `GlobalExceptionHandler` retornando 400.

## 4. Um Service coeso por entidade

- Cada entidade de domínio possui um service correspondente (`MarmitaService`, `IngredienteService`, `ReceitaService`, `PerfilDietaService`).
- O service da entidade é o único que acessa o `JpaRepository` dessa entidade.
- Services não retornam entidades para controllers; retornam DTOs. Quando outro service precisar de dados internos, expõe um método explícito (ex.: `obterEntidadeAtual()`).
- Classes de orquestração/IA (ex.: `IaService`) podem ler repositories de apoio, mas devem delegar regras da entidade ao service dono.
- Usar `@Transactional` no service; `@Transactional(readOnly = true)` em consultas.

## 5. Testes unitários obrigatórios

- Toda alteração em `service/` deve ter testes unitários em `api/src/test/java/br/com/marmitaos/service/` cobrindo caminho feliz e exceções (`RecursoNaoEncontradoException`, `RegraNegocioException`).
- Testes unitários usam JUnit 5 + Mockito, sem subir contexto Spring.
- Rodar `mvn test` dentro de `api/` e garantir que tudo passe antes de finalizar.

## 6. Lombok e entidades JPA

- Proibido `@Data` em entidades JPA. Usar `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@Builder`.
- Campos `@ElementCollection`/coleções devem ser inicializados com `@Builder.Default`.
- Igualdade de entidades gerenciadas pelo JPA não deve depender de `equals`/`hashCode` gerados por `@Data`.

## 7. Exceções e HTTP

- `RegraNegocioException` -> 422.
- `RecursoNaoEncontradoException` -> 404.
- Erros de validação/JSON inválido -> 400.
- Mensagens de erro em português, no formato de `ErroResponse`.
