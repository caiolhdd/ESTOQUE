CREATE TABLE IF NOT EXISTS modelo_produto (id BIGSERIAL PRIMARY KEY, produto_id BIGINT NOT NULL REFERENCES produto(id), nome VARCHAR(160) NOT NULL, descricao VARCHAR(500), foto_padrao VARCHAR(500), ativo BOOLEAN NOT NULL DEFAULT TRUE, criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, CONSTRAINT uk_modelo_produto_nome UNIQUE (produto_id, nome));
ALTER TABLE unidade_serializada ADD COLUMN IF NOT EXISTS modelo_id BIGINT REFERENCES modelo_produto(id);
CREATE INDEX IF NOT EXISTS ix_modelo_produto_produto ON modelo_produto(produto_id);
