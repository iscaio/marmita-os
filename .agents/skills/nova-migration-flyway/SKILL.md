---
name: nova-migration-flyway
description: Passo a passo para toda alteração de schema no PostgreSQL do MarmitaOS via nova migration Flyway versionada, mantendo entidades JPA alinhadas ao ddl-auto validate e compatíveis com os testes.
---

# Nova migration Flyway — MarmitaOS (`api/`)

Use este roteiro para **qualquer** alteração de schema no PostgreSQL (nova tabela, coluna, constraint, índice, etc.).
O schema é versionado em `api/src/main/resources/db/migration/` e a aplicação roda com `spring.jpa.hibernate.ddl-auto: validate`.

## 1. Criar uma nova migration versionada

- Local: `api/src/main/resources/db/migration/`.
- Nomenclatura: `V<N>__descricao_curta.sql` (ex.: `V3__adicionar_meta_calorica_em_marmitas.sql`).
- `N` é o próximo número inteiro sequencial após a última migration existente (conferir o diretório; atualmente existem `V1__init.sql` e `V2__perfil_dieta_unico_por_usuario.sql`).
- **Nunca** editar, renomear ou apagar uma migration já criada/aplicada — o Flyway valida checksum e a alteração deve ser incremental.
- Se for corrigir algo de uma migration anterior, crie uma nova migration com `ALTER TABLE ...`.
- Escreva SQL compatível com PostgreSQL (o H2 em testes não executa migrations; veja seção 4).

## 2. Boas práticas de schema

- Colunas obrigatórias usam `NOT NULL`; defina `DEFAULT` apenas quando fizer sentido para dados existentes (em tabelas já populadas, adicione a coluna com default ou em passos: adicionar nullable → preencher → `SET NOT NULL`).
- Modelar invariantes com `CHECK` constraints (ex.: `CHECK (quantidade >= 0)`, limites de enum com `IN (...)`).
- Tabelas de domínio do usuário devem ter `usuario_id BIGINT NOT NULL` com FK para `usuarios(id)` (ex.: `FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE`) e um índice em `usuario_id`.
- Criar índices apropriados para consultas reais (colunas de filtro por usuário, FKs de relacionamento, colunas de busca/ordenação) com nome padronizado `idx_<tabela>_<coluna>`.
- Unique constraints com nome explícito (`CONSTRAINT uk_<tabela>_<coluna> UNIQUE (...)`); constraints em geral devem ter nome (`fk_...`, `ck_...`).
- Evitar `DROP` destrutivo sem necessidade; ao adicionar `NOT NULL` em coluna existente, garantir que não há registros nulos/inválidos (tratar/backfill na mesma migration antes da constraint).
- Tipos e tamanhos explícitos (`VARCHAR(n)`, `INTEGER`, `DOUBLE PRECISION`, `DATE`, `BIGINT`) coerentes com a entidade.

## 3. Atualizar a entidade JPA em `domain/`

- Ajustar a entidade em `api/src/main/java/br/com/marmitaos/domain/` para bater **exatamente** com a migration:
  - `@Table(name = "...")` e `@Index` coerentes com os índices criados.
  - `@Column(name = "...", nullable = false, length = ...)` espelhando nome, obrigatoriedade e tamanho da coluna.
  - `@Enumerated(EnumType.STRING)` para enums persistidos como texto (os valores do enum devem bater com o `CHECK IN (...)`).
  - Relacionamento com usuário via `@ManyToOne(fetch = FetchType.LAZY, optional = false)` e `@JoinColumn(name = "usuario_id", nullable = false)`.
  - Coleções (`@ElementCollection`) inicializadas com `@Builder.Default` e, quando aplicável, `@CollectionTable`/`@Column` refletindo a migration.
- Lombok: **proibido `@Data`**. Usar `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@Builder`.
- Como o perfil principal usa `ddl-auto: validate`, qualquer divergência entre entidade e schema PostgreSQL quebra a subida da aplicação.
- Se a alteração de schema exigir novos campos no DTO/service, respeite `.agents/rules/spring-java-rules.md` e a skill `nova-feature-camadas`.

## 4. Compatibilidade com o ambiente de testes

- `api/src/test/resources/application-test.yml` usa H2 em memória com `ddl-auto: create-drop` e `flyway.enabled: false`.
- Portanto, os testes **não** executam a migration: valide o SQL manualmente/mentalmente para PostgreSQL e garanta que a entidade JPA continua criando o schema compatível no H2 (tipos suportados, sem sintaxe específica no mapeamento JPA).
- Se o SQL usar recursos exclusivos do PostgreSQL (ex.: `USING`, tipos especiais), documente no comentário da migration e verifique se os testes em H2 continuam verdes.
- Ao alterar entidade/campos usados por services e testes, atualizar testes unitários afetados.

## 5. Validação final

- Rodar os testes dentro de `api/`:

```
!mvn test
```

- Conferir que não há migration antiga modificada e que a nova migration segue a numeração e o nome corretos.
- Só considerar a alteração concluída com todos os testes verdes.

## Checklist rápido

- [ ] Novo arquivo `V<N>__descricao_curta.sql` criado (numeração seguinte à última).
- [ ] Nenhuma migration existente editada/apagada.
- [ ] `NOT NULL`, `CHECK`, FKs (`usuario_id` para dados por usuário) e índices definidos onde aplicável.
- [ ] Entidade em `domain/` alinhada (colunas, tipos, tamanhos, nullable, índices) e sem `@Data`.
- [ ] Compatibilidade com H2/testes avaliada.
- [ ] `!mvn test` em `api/` passou.
