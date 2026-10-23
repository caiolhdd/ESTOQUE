ALTER TABLE modelo_produto ADD COLUMN IF NOT EXISTS estoque_atual NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (estoque_atual >= 0);
ALTER TABLE movimento ADD COLUMN IF NOT EXISTS modelo_id BIGINT REFERENCES modelo_produto(id);
CREATE INDEX IF NOT EXISTS ix_movimento_modelo ON movimento(modelo_id);
