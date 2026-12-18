-- Baseline do MarmitaOS (multiusuário).
-- Todas as tabelas de domínio pertencem a um usuário via usuario_id.

CREATE TABLE usuarios (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL,
    senha VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'ROLE_USER',
    CONSTRAINT uk_usuarios_email UNIQUE (email)
);

CREATE TABLE marmitas (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    categoria VARCHAR(255) NOT NULL,
    quantidade INTEGER NOT NULL,
    kcal DOUBLE PRECISION NOT NULL,
    proteina DOUBLE PRECISION NOT NULL,
    data_preparo DATE NOT NULL,
    validade_dias INTEGER NOT NULL,
    usuario_id BIGINT NOT NULL,
    CONSTRAINT fk_marmitas_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT ck_marmitas_quantidade CHECK (quantidade >= 0),
    CONSTRAINT ck_marmitas_kcal CHECK (kcal >= 0),
    CONSTRAINT ck_marmitas_proteina CHECK (proteina >= 0),
    CONSTRAINT ck_marmitas_validade CHECK (validade_dias >= 1)
);

CREATE INDEX idx_marmitas_usuario_id ON marmitas (usuario_id);

CREATE TABLE ingredientes (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    categoria VARCHAR(255) NOT NULL,
    quantidade INTEGER NOT NULL,
    unidade VARCHAR(255) NOT NULL,
    usuario_id BIGINT NOT NULL,
    CONSTRAINT fk_ingredientes_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT ck_ingredientes_quantidade CHECK (quantidade >= 0),
    CONSTRAINT ck_ingredientes_categoria
        CHECK (categoria IN ('PROTEINA', 'CARBOIDRATO', 'VEGETAL', 'TEMPERO'))
);

CREATE INDEX idx_ingredientes_usuario_id ON ingredientes (usuario_id);

CREATE TABLE receitas (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    kcal DOUBLE PRECISION NOT NULL,
    proteina DOUBLE PRECISION NOT NULL,
    rendimento INTEGER NOT NULL,
    modo_preparo VARCHAR(2000) NOT NULL,
    usuario_id BIGINT NOT NULL,
    CONSTRAINT fk_receitas_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT ck_receitas_kcal CHECK (kcal >= 0),
    CONSTRAINT ck_receitas_proteina CHECK (proteina >= 0),
    CONSTRAINT ck_receitas_rendimento CHECK (rendimento >= 1 AND rendimento <= 100)
);

CREATE INDEX idx_receitas_usuario_id ON receitas (usuario_id);

CREATE TABLE receita_ingredientes (
    receita_id BIGINT NOT NULL,
    ingrediente VARCHAR(255) NOT NULL,
    CONSTRAINT fk_receita_ingredientes_receita
        FOREIGN KEY (receita_id) REFERENCES receitas (id) ON DELETE CASCADE
);

CREATE INDEX idx_receita_ingredientes_receita_id ON receita_ingredientes (receita_id);

CREATE TABLE perfis_dieta (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    objetivo VARCHAR(255) NOT NULL,
    calorias_diarias INTEGER NOT NULL,
    proteinas_diarias INTEGER NOT NULL,
    refeicoes_por_dia INTEGER NOT NULL,
    observacoes VARCHAR(1000),
    usuario_id BIGINT NOT NULL,
    CONSTRAINT fk_perfis_dieta_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT ck_perfis_dieta_objetivo
        CHECK (objetivo IN ('DEFINICAO', 'MANUTENCAO', 'GANHO')),
    CONSTRAINT ck_perfis_dieta_calorias CHECK (calorias_diarias >= 1),
    CONSTRAINT ck_perfis_dieta_proteinas CHECK (proteinas_diarias >= 0),
    CONSTRAINT ck_perfis_dieta_refeicoes CHECK (refeicoes_por_dia >= 1 AND refeicoes_por_dia <= 20)
);

CREATE INDEX idx_perfis_dieta_usuario_id ON perfis_dieta (usuario_id);
