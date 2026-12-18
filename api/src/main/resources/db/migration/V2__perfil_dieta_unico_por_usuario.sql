-- Perfil de dieta é único por usuário.
-- Remove perfis duplicados históricos, mantendo o mais antigo (menor id) de cada usuário.
DELETE FROM perfis_dieta
WHERE id NOT IN (
    SELECT MIN(id) FROM perfis_dieta GROUP BY usuario_id
);

ALTER TABLE perfis_dieta
    ADD CONSTRAINT uk_perfis_dieta_usuario UNIQUE (usuario_id);
