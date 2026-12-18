---
name: nova-feature-camadas
description: Passo a passo para adicionar uma nova feature no backend MarmitaOS seguindo a arquitetura por camada técnica (domain, repository, dto, service, controller e testes), com validação final via mvn test.
---

# Nova feature por camadas — MarmitaOS

Use este roteiro ao criar ou estender uma entidade/feature em `api/src/main/java/br/com/marmitaos/`.
Siga a ordem abaixo; cada etapa depende da anterior.

## 1. `domain/`

- Criar/ajustar a entidade JPA em `br.com.marmitaos.domain`.
- Anotar com `@Entity`, `@Table(name = "...")`, `@Id` + `@GeneratedValue(strategy = GenerationType.IDENTITY)`.
- Lombok: `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@Builder`. **Nunca `@Data`**.
- Enums de domínio ficam em `domain/` e são persistidos com `@Enumerated(EnumType.STRING)`.
- Coleções (`@ElementCollection`) inicializadas com `@Builder.Default`.

## 2. `repository/`

- Criar a interface em `br.com.marmitaos.repository` estendendo `JpaRepository<Entidade, Long>`.
- Adicionar derived queries apenas se necessário; manter a interface enxuta.

## 3. `dto/`

- Criar `EntidadeRequest` e `EntidadeResponse` como `record`.
- `*Request`: anotações de Bean Validation em cada campo (mensagens em português).
- `*Response`: incluir método estático `from(Entidade)` para conversão; calcular campos derivados aqui (ex.: `dataValidade`, `estoqueBaixo`).
- Nunca retornar a entidade JPA diretamente.

## 4. `service/`

- Criar `EntidadeService` em `br.com.marmitaos.service` com `@Service`, `@RequiredArgsConstructor` e `@Transactional`.
- Injetar apenas o repository da entidade.
- Implementar CRUD (`listar`, `buscarPorId`, `criar`, `atualizar`, `deletar`) e regras específicas.
- Lançar `RecursoNaoEncontradoException` quando o id não existir e `RegraNegocioException` para violações de regra.
- Retornar DTOs; manter método privado `buscarEntidade(Long id)` para uso interno.
- Consultas com `@Transactional(readOnly = true)`.

## 5. `controller/`

- Criar `EntidadeController` com `@RestController`, `@RequestMapping("/api/<recurso>")`, `@RequiredArgsConstructor`.
- Injetar apenas o service.
- Usar `@Valid` em todo `@RequestBody`.
- Status: `201 Created` no POST, `204 No Content` no DELETE, `200 OK` nos demais.
- Ações pontuais usam `PATCH` (ex.: `/api/marmitas/{id}/incrementar`).

## 6. Testes

- Criar `EntidadeServiceTest` em `api/src/test/java/br/com/marmitaos/service/`.
- Usar JUnit 5 + Mockito (`@ExtendWith(MockitoExtension.class)`, `@Mock`, `@InjectMocks`), sem contexto Spring.
- Cobrir: caminho feliz de cada operação e exceções (`RecursoNaoEncontradoException`, `RegraNegocioException`), além de campos calculados.
- Verificar que efeitos colaterais não ocorrem em erro (ex.: `verify(repository, never()).save(any())`).

## 7. Validação final

- Executar os testes dentro de `api/`:

```
!mvn test
```

- Se a feature envolver integração externa (ex.: Gemini), cobrir também o fallback e o caminho de sucesso com `MockRestServiceServer` ou mocks.
- Só considerar a feature concluída com todos os testes verdes e sem entidades JPA expostas nos controllers.
