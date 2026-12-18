# Arquitetura do Banco de Dados — MarmitaOS

> Documento gerado em **18/12/2026** a partir do banco PostgreSQL real (`marmita_db`) no container `marmitaos-postgres` (imagem `postgres:16`, PostgreSQL 16.16), com inventário obtido via `information_schema` e `pg_catalog`.

## 1. Resumo executivo

| Item | Valor |
| --- | --- |
| SGBD | PostgreSQL 16.16 (Docker), porta host `127.0.0.1:5435` → `5432` |
| Banco / usuário | `marmita_db` / `marmita_db` |
| Tabelas de domínio | 6 (`usuarios`, `marmitas`, `ingredientes`, `receitas`, `receita_ingredientes`, `perfis_dieta`) + 1 técnica (`flyway_schema_history`) |
| Colunas de domínio | 37 |
| Constraints | 25 (5 PRIMARY KEY, 5 FOREIGN KEY, 2 UNIQUE, 13 CHECK) |
| Índices | 12 (5 de PK, 2 de UNIQUE, 5 de apoio) |
| Migrações Flyway | 2 aplicadas com sucesso (`V1__init.sql`, `V2__perfil_dieta_unico_por_usuario.sql`) |
| Alinhamento JPA | `spring.jpa.hibernate.ddl-auto: validate`; entidades em `api/src/main/java/br/com/marmitaos/domain/` |
| Isolamento multiusuário | `usuario_id BIGINT NOT NULL` com FK para `usuarios(id)` em todas as tabelas de domínio |
| Normalização | **3FN atendida (e BCNF)**, com ressalvas de integridade documentadas na seção 6.2 |

### Artefatos gerados na raiz do projeto

| Arquivo | Conteúdo |
| --- | --- |
| `Arquitetura_Banco_de_Dados.md` | Este documento |
| `Arquitetura_Banco_de_Dados.xlsx` | Planilha com abas `Resumo`, `Tabelas`, `Colunas`, `Constraints`, `Indices`, `Relacionamentos`, `Normalizacao`, `Migracoes`, `Graficos` (gráficos nativos) e `Diagrama ER` |
| `Arquitetura_Banco_de_Dados_erd.png` | Diagrama entidade-relacionamento |
| `Arquitetura_Banco_de_Dados_graficos.png` | Gráficos de métricas (colunas, constraints, tipos de dados e índices de apoio) |

## 2. Diagrama entidade-relacionamento

![Diagrama ER do MarmitaOS](Arquitetura_Banco_de_Dados_erd.png)

## 3. Gráficos de métricas

![Gráficos do banco MarmitaOS](Arquitetura_Banco_de_Dados_graficos.png)

## 4. Tabelas

| Tabela | Colunas | Constraints (PK/FK/UK/CK) | Índices | Papel |
| --- | ---: | --- | ---: | --- |
| `usuarios` | 5 | 2 (1/0/1/0) | 2 | Conta autenticada do usuário; e-mail único, senha com hash BCrypt e papel de acesso. Raiz do isolamento multiusuário. |
| `marmitas` | 9 | 6 (1/1/0/4) | 2 | Estoque de marmitas do usuário: nome, categoria, quantidade, kcal, proteína, data de preparo e validade em dias. Campos derivados (data de validade, dias para vencer, estoque baixo, perto de vencer) são calculados em `MarmitaResponse` e não persistidos. |
| `ingredientes` | 6 | 4 (1/1/0/2) | 2 | Despensa do usuário: insumos categorizados por enum (`PROTEINA`, `CARBOIDRATO`, `VEGETAL`, `TEMPERO`), quantidade e unidade. |
| `receitas` | 7 | 5 (1/1/0/3) | 2 | Receitas do usuário: nome, kcal, proteína, rendimento, modo de preparo e lista de ingredientes (mapeada em `receita_ingredientes`). |
| `receita_ingredientes` | 2 | 1 (0/1/0/0) | 1 | Tabela de elementos (`@ElementCollection`) com os nomes textuais dos ingredientes de cada receita. Não declara PK/UNIQUE e não referencia `ingredientes.id` (texto livre). |
| `perfis_dieta` | 8 | 7 (1/1/1/4) | 3 | Perfil único de dieta por usuário (1:1 garantido por `uk_perfis_dieta_usuario`): objetivo, metas diárias e refeições por dia. Médias por refeição são calculadas em `PerfilDietaResponse`. |
| **Total** | **37** | **25 (5/5/2/13)** | **12** | 6 tabelas de domínio (+ `flyway_schema_history`, técnica) |

Legenda: `PK` = primary key, `FK` = foreign key, `UK` = unique, `CK` = check. Índices: 5 de PK + 2 de UK + 5 de apoio (`idx_marmitas_usuario_id`, `idx_ingredientes_usuario_id`, `idx_receitas_usuario_id`, `idx_receita_ingredientes_receita_id`, `idx_perfis_dieta_usuario_id`).

## 5. Relacionamentos

| Origem | Destino | Cardinalidade | Coluna FK | `ON DELETE` | Regra de negócio |
| --- | --- | :---: | --- | --- | --- |
| `usuarios` | `marmitas` | 1:N | `usuario_id` | CASCADE | Um usuário possui zero ou muitas marmitas; cada marmita pertence a exatamente um usuário. |
| `usuarios` | `ingredientes` | 1:N | `usuario_id` | CASCADE | Um usuário possui zero ou muitos ingredientes; cada ingrediente pertence a exatamente um usuário. |
| `usuarios` | `receitas` | 1:N | `usuario_id` | CASCADE | Um usuário possui zero ou muitas receitas; cada receita pertence a exatamente um usuário. |
| `usuarios` | `perfis_dieta` | 1:1 | `usuario_id` | CASCADE | Cada usuário possui no máximo um perfil de dieta; `uk_perfis_dieta_usuario UNIQUE (usuario_id)` garante a cardinalidade 1:1. |
| `receitas` | `receita_ingredientes` | 1:N | `receita_id` | CASCADE | Uma receita possui uma lista de nomes de ingredientes; cada linha pertence a exatamente uma receita. |

- Todas as tabelas de domínio filhas carregam `usuario_id BIGINT NOT NULL` com FK para `usuarios(id)` e `ON DELETE CASCADE`, garantindo o isolamento multiusuário também no banco (além do filtro por `usuario_id` nos repositories).
- `perfis_dieta` é 1:1 com `usuarios` por causa de `uk_perfis_dieta_usuario UNIQUE (usuario_id)` (adicionada na migration `V2__perfil_dieta_unico_por_usuario.sql`).
- `receita_ingredientes` é uma tabela de elementos (`@ElementCollection` em `Receita.ingredientes`) ligada apenas a `receitas(id)`; não possui relacionamento com `ingredientes`.

## 6. Normalização (1FN, 2FN, 3FN e BCNF)

**Veredito: o modelo atende à 3FN (e também à BCNF).** Não há atributos multivalorados, grupos repetidos, dependências parciais nem dependências transitivas. As ressalvas encontradas são de **integridade/consistência** (chaves e domínio), não de normalização.

| Tabela | 1FN | 2FN | 3FN | BCNF | Observação |
| --- | :---: | :---: | :---: | :---: | --- |
| `usuarios` | SIM | SIM | SIM | SIM | PK simples `id`, chave candidata `email` (UNIQUE). Sem dependências transitivas. |
| `marmitas` | SIM | SIM | SIM | SIM | Campos derivados (data de validade, dias para vencer, estoque baixo, perto de vencer) são calculados em `MarmitaResponse` e não persistidos; não há redundância. `categoria` é texto livre (sem CHECK). |
| `ingredientes` | SIM | SIM | SIM | SIM | `categoria` restrita por CHECK ao enum `CategoriaIngrediente`. Sem dependências parciais/transitivas. |
| `receitas` | SIM | SIM | SIM | SIM | Lista multivalorada de ingredientes extraída para `receita_ingredientes` (atende à 1FN). `rendimento` com CHECK 1..100. |
| `receita_ingredientes` | SIM | SIM | SIM | SIM | **Ressalva:** não declara PK/UNIQUE composta, permitindo duplicatas na mesma receita; `ingrediente` é texto livre sem FK para `ingredientes.id`. Como não há atributo não-chave, não existe violação de 2FN/3FN/BCNF por dependência funcional; a lacuna é de integridade. |
| `perfis_dieta` | SIM | SIM | SIM | SIM | 1:1 com `usuarios` via `uk_perfis_dieta_usuario`; médias por refeição calculadas em `PerfilDietaResponse`, sem redundância. `objetivo` restrito por CHECK ao enum `ObjetivoDieta`. |

### 6.1 Detalhamento das dependências funcionais

- **`usuarios`**: `id → nome, email, senha, role` e `email → id` (chave candidata natural). Todos os atributos são atômicos; não há transitividade. O e-mail é normalizado em minúsculas em `AuthService` e a senha é armazenada como hash BCrypt.
- **`marmitas`**: `id → nome, categoria, quantidade, kcal, proteina, data_preparo, validade_dias, usuario_id`. `data_validade = data_preparo + validade_dias`, `dias_para_vencer`, `estoque_baixo` e `perto_de_vencer` são derivados de apresentação (DTO), não colunas.
- **`ingredientes`**: `id → nome, categoria, quantidade, unidade, usuario_id`.
- **`receitas`**: `id → nome, kcal, proteina, rendimento, modo_preparo, usuario_id`.
- **`receita_ingredientes`**: `(receita_id, ingrediente)` é a chave natural lógica, mas sem constraint declarada. Como não há atributo não-chave, não há violação de 2FN/3FN/BCNF por dependência funcional; a lacuna é de integridade (duplicidade e ausência de FK para `ingredientes.id`).
- **`perfis_dieta`**: `id → nome, objetivo, calorias_diarias, proteinas_diarias, refeicoes_por_dia, observacoes, usuario_id` e `usuario_id → id` (1:1).

### 6.2 Ressalvas e recomendações (não impedem 3FN)

| ID | Objeto | Recomendação | Objetivo |
| --- | --- | --- | --- |
| R1 | `receita_ingredientes` | Adicionar PK composta `(receita_id, ingrediente)` ou surrogate `id` + `UNIQUE (receita_id, ingrediente)` para impedir duplicidade. Opcionalmente trocar o texto livre por FK para `ingredientes.id` (mudança de modelo, criando relação N:N). | Integridade / evitar duplicatas |
| R2 | `marmitas.categoria` | Aplicar CHECK/allowlist na categoria (ex.: `ALMOCO`, `JANTAR`, ...) ou criar tabela de catálogo caso o conjunto feche. | Domínio / padronização |
| R3 | Limites superiores | Espelhar no banco os CHECKs superiores dos DTOs (`kcal ≤ 20000`, `proteina ≤ 2000`, `calorias_diarias ≤ 20000`, `proteinas_diarias ≤ 2000`, quantidades `≤ 1_000_000`). | Defesa em profundidade |
| R4 | Tamanhos `VARCHAR` | O banco usa `VARCHAR(255)` em campos cujos DTOs limitam a 120/50/1000; alinhar o schema (ex.: `nome VARCHAR(120)`) ou manter, pois a API já valida. | Documentação / consistência |
| R5 | Integração receita × despensa | `receita_ingredientes.ingrediente` é texto livre e não se relaciona com `ingredientes.id`; a IA cruza por nome normalizado (`SugestaoLocalRanker`). Modelar N:N com `ingrediente_id` se for necessário controle de estoque por receita. | Evolução de modelo |

## 7. Dicionário de dados

### 7.1 `usuarios`

| # | Coluna | Tipo | Nullable | Default | Chave/Constraint | Descrição |
| ---: | --- | --- | :---: | --- | --- | --- |
| 1 | `id` | BIGINT | NÃO | `nextval('usuarios_id_seq')` | PK | Identificador único. |
| 2 | `nome` | VARCHAR(120) | NÃO | — | — | Nome de exibição. |
| 3 | `email` | VARCHAR(180) | NÃO | — | UK | E-mail de login único; normalizado em minúsculas na aplicação. |
| 4 | `senha` | VARCHAR(255) | NÃO | — | — | Hash BCrypt da senha. |
| 5 | `role` | VARCHAR(30) | NÃO | `'ROLE_USER'` | — | Papel de autorização. |

### 7.2 `marmitas`

| # | Coluna | Tipo | Nullable | Default | Chave/Constraint | Descrição |
| ---: | --- | --- | :---: | --- | --- | --- |
| 1 | `id` | BIGINT | NÃO | `nextval('marmitas_id_seq')` | PK | Identificador único. |
| 2 | `nome` | VARCHAR(255) | NÃO | — | — | Nome/descrição (DTO limita a 120). |
| 3 | `categoria` | VARCHAR(255) | NÃO | — | — | Categoria textual livre (DTO limita a 50). Sem CHECK/catálogo. |
| 4 | `quantidade` | INTEGER | NÃO | — | CK | Quantidade em estoque (`>= 0`). |
| 5 | `kcal` | DOUBLE PRECISION | NÃO | — | CK | Valor energético (`>= 0`). |
| 6 | `proteina` | DOUBLE PRECISION | NÃO | — | CK | Proteína em gramas (`>= 0`). |
| 7 | `data_preparo` | DATE | NÃO | — | — | Data de preparo. |
| 8 | `validade_dias` | INTEGER | NÃO | — | CK | Validade em dias após o preparo (`>= 1`). |
| 9 | `usuario_id` | BIGINT | NÃO | — | FK | Dono do registro; `ON DELETE CASCADE`. |

### 7.3 `ingredientes`

| # | Coluna | Tipo | Nullable | Default | Chave/Constraint | Descrição |
| ---: | --- | --- | :---: | --- | --- | --- |
| 1 | `id` | BIGINT | NÃO | `nextval('ingredientes_id_seq')` | PK | Identificador único. |
| 2 | `nome` | VARCHAR(255) | NÃO | — | — | Nome do ingrediente (DTO limita a 120). |
| 3 | `categoria` | VARCHAR(255) | NÃO | — | CK | Enum `CategoriaIngrediente`: `PROTEINA`, `CARBOIDRATO`, `VEGETAL`, `TEMPERO`. |
| 4 | `quantidade` | INTEGER | NÃO | — | CK | Quantidade disponível (`>= 0`). |
| 5 | `unidade` | VARCHAR(255) | NÃO | — | — | Unidade de medida (DTO limita a 50). |
| 6 | `usuario_id` | BIGINT | NÃO | — | FK | Dono do registro; `ON DELETE CASCADE`. |

### 7.4 `receitas`

| # | Coluna | Tipo | Nullable | Default | Chave/Constraint | Descrição |
| ---: | --- | --- | :---: | --- | --- | --- |
| 1 | `id` | BIGINT | NÃO | `nextval('receitas_id_seq')` | PK | Identificador único. |
| 2 | `nome` | VARCHAR(255) | NÃO | — | — | Nome da receita (DTO limita a 120). |
| 3 | `kcal` | DOUBLE PRECISION | NÃO | — | CK | Valor energético (`>= 0`). |
| 4 | `proteina` | DOUBLE PRECISION | NÃO | — | CK | Proteína da receita (`>= 0`). |
| 5 | `rendimento` | INTEGER | NÃO | — | CK | Porções (`1..100`). |
| 6 | `modo_preparo` | VARCHAR(2000) | NÃO | — | — | Modo de preparo. |
| 7 | `usuario_id` | BIGINT | NÃO | — | FK | Dono do registro; `ON DELETE CASCADE`. |

### 7.5 `receita_ingredientes`

| # | Coluna | Tipo | Nullable | Default | Chave/Constraint | Descrição |
| ---: | --- | --- | :---: | --- | --- | --- |
| 1 | `receita_id` | BIGINT | NÃO | — | FK | Receita dona da linha; `ON DELETE CASCADE`. |
| 2 | `ingrediente` | VARCHAR(255) | NÃO | — | — | Nome textual do ingrediente; sem FK para `ingredientes.id`, sem PK/UNIQUE. |

### 7.6 `perfis_dieta`

| # | Coluna | Tipo | Nullable | Default | Chave/Constraint | Descrição |
| ---: | --- | --- | :---: | --- | --- | --- |
| 1 | `id` | BIGINT | NÃO | `nextval('perfis_dieta_id_seq')` | PK | Identificador único. |
| 2 | `nome` | VARCHAR(255) | NÃO | — | — | Nome do perfil (DTO limita a 120). |
| 3 | `objetivo` | VARCHAR(255) | NÃO | — | CK | Enum `ObjetivoDieta`: `DEFINICAO`, `MANUTENCAO`, `GANHO`. |
| 4 | `calorias_diarias` | INTEGER | NÃO | — | CK | Meta diária (`>= 1`). |
| 5 | `proteinas_diarias` | INTEGER | NÃO | — | CK | Meta diária de proteínas (`>= 0`). |
| 6 | `refeicoes_por_dia` | INTEGER | NÃO | — | CK | Refeições por dia (`1..20`). |
| 7 | `observacoes` | VARCHAR(1000) | SIM | — | — | Observações livres. |
| 8 | `usuario_id` | BIGINT | NÃO | — | FK, UK | Dono do perfil; `ON DELETE CASCADE`; UNIQUE garante 1:1. |

## 8. Constraints (resumo)

| Tabela | Constraint | Tipo | Regra |
| --- | --- | --- | --- |
| `usuarios` | `usuarios_pkey` | PK | `PRIMARY KEY (id)` |
| `usuarios` | `uk_usuarios_email` | UNIQUE | `UNIQUE (email)` |
| `marmitas` | `marmitas_pkey` | PK | `PRIMARY KEY (id)` |
| `marmitas` | `fk_marmitas_usuario` | FK | `usuario_id → usuarios(id) ON DELETE CASCADE` |
| `marmitas` | `ck_marmitas_quantidade` | CHECK | `quantidade >= 0` |
| `marmitas` | `ck_marmitas_kcal` | CHECK | `kcal >= 0` |
| `marmitas` | `ck_marmitas_proteina` | CHECK | `proteina >= 0` |
| `marmitas` | `ck_marmitas_validade` | CHECK | `validade_dias >= 1` |
| `ingredientes` | `ingredientes_pkey` | PK | `PRIMARY KEY (id)` |
| `ingredientes` | `fk_ingredientes_usuario` | FK | `usuario_id → usuarios(id) ON DELETE CASCADE` |
| `ingredientes` | `ck_ingredientes_quantidade` | CHECK | `quantidade >= 0` |
| `ingredientes` | `ck_ingredientes_categoria` | CHECK | `categoria IN ('PROTEINA','CARBOIDRATO','VEGETAL','TEMPERO')` |
| `receitas` | `receitas_pkey` | PK | `PRIMARY KEY (id)` |
| `receitas` | `fk_receitas_usuario` | FK | `usuario_id → usuarios(id) ON DELETE CASCADE` |
| `receitas` | `ck_receitas_kcal` | CHECK | `kcal >= 0` |
| `receitas` | `ck_receitas_proteina` | CHECK | `proteina >= 0` |
| `receitas` | `ck_receitas_rendimento` | CHECK | `rendimento BETWEEN 1 AND 100` |
| `receita_ingredientes` | `fk_receita_ingredientes_receita` | FK | `receita_id → receitas(id) ON DELETE CASCADE` |
| `perfis_dieta` | `perfis_dieta_pkey` | PK | `PRIMARY KEY (id)` |
| `perfis_dieta` | `fk_perfis_dieta_usuario` | FK | `usuario_id → usuarios(id) ON DELETE CASCADE` |
| `perfis_dieta` | `uk_perfis_dieta_usuario` | UNIQUE | `UNIQUE (usuario_id)` |
| `perfis_dieta` | `ck_perfis_dieta_objetivo` | CHECK | `objetivo IN ('DEFINICAO','MANUTENCAO','GANHO')` |
| `perfis_dieta` | `ck_perfis_dieta_calorias` | CHECK | `calorias_diarias >= 1` |
| `perfis_dieta` | `ck_perfis_dieta_proteinas` | CHECK | `proteinas_diarias >= 0` |
| `perfis_dieta` | `ck_perfis_dieta_refeicoes` | CHECK | `refeicoes_por_dia BETWEEN 1 AND 20` |

A definição SQL completa (gerada pelo PostgreSQL) está na aba `Constraints` da planilha.

## 9. Índices

| Tabela | Índice | Tipo | Motivo |
| --- | --- | --- | --- |
| `usuarios` | `usuarios_pkey` | PK | Chave primária. |
| `usuarios` | `uk_usuarios_email` | UNIQUE | Unicidade do e-mail (login). |
| `marmitas` | `marmitas_pkey` | PK | Chave primária. |
| `marmitas` | `idx_marmitas_usuario_id` | INDEX | Filtro por dono (`findAllByUsuarioIdOrderByIdAsc`). |
| `ingredientes` | `ingredientes_pkey` | PK | Chave primária. |
| `ingredientes` | `idx_ingredientes_usuario_id` | INDEX | Filtro por dono (listagem e categoria). |
| `receitas` | `receitas_pkey` | PK | Chave primária. |
| `receitas` | `idx_receitas_usuario_id` | INDEX | Filtro por dono. |
| `receita_ingredientes` | `idx_receita_ingredientes_receita_id` | INDEX | Carregamento da lista de ingredientes por receita. |
| `perfis_dieta` | `perfis_dieta_pkey` | PK | Chave primária. |
| `perfis_dieta` | `idx_perfis_dieta_usuario_id` | INDEX | Filtro por dono. |
| `perfis_dieta` | `uk_perfis_dieta_usuario` | UNIQUE | Garante 1 perfil por usuário (1:1). |

## 10. Migrações Flyway

| Rank | Versão | Descrição | Script | Checksum | Instalada em | Tempo (ms) | Sucesso |
| ---: | :---: | --- | --- | ---: | --- | ---: | :---: |
| 1 | 1 | init | `V1__init.sql` | -71220814 | 2026-12-18 11:59:40 | 405 | SIM |
| 2 | 2 | perfil dieta unico por usuario | `V2__perfil_dieta_unico_por_usuario.sql` | -1401869665 | 2026-12-18 11:59:41 | 45 | SIM |

- Local das migrations: `api/src/main/resources/db/migration/`.
- `V1__init.sql` cria as 6 tabelas de domínio, FKs, CHECKs e índices de apoio.
- `V2__perfil_dieta_unico_por_usuario.sql` remove duplicatas históricas de perfil (mantém o de menor `id` por usuário) e adiciona `uk_perfis_dieta_usuario UNIQUE (usuario_id)`.
- A aplicação sobe com `spring.jpa.hibernate.ddl-auto: validate`; divergências entre entidades JPA e schema quebram a inicialização.
- Regra do projeto (`.agents/skills/nova-migration-flyway/SKILL.md`): nunca editar migrations já aplicadas; qualquer alteração futura deve entrar como `V3__...sql`.

## 11. Como reproduzir / validar

A partir de `api/`:

```powershell
# Subir o PostgreSQL (porta 127.0.0.1:5435)
docker compose up -d

# Conferir apenas a estrutura
docker exec marmitaos-postgres psql -U marmita_db -d marmita_db -c "\dt"
docker exec marmitaos-postgres psql -U marmita_db -d marmita_db -c "SELECT * FROM flyway_schema_history ORDER BY installed_rank;"

# Validar alinhamento JPA x schema e testes (H2 em memória)
mvn test
```

Os arquivos `Arquitetura_Banco_de_Dados.xlsx`, `Arquitetura_Banco_de_Dados_erd.png` e `Arquitetura_Banco_de_Dados_graficos.png` foram gerados a partir do catálogo real (`information_schema.columns`, `pg_constraint`, `pg_indexes` e `flyway_schema_history`) em 18/12/2026.
