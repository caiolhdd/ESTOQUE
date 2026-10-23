-- Índices para paginação e carregamento das telas operacionais.
CREATE INDEX IF NOT EXISTS ix_movimento_realizado_em ON movimento (realizado_em DESC);
CREATE INDEX IF NOT EXISTS ix_movimento_produto_realizado ON movimento (produto_id, realizado_em DESC);
CREATE INDEX IF NOT EXISTS ix_unidade_produto_serie ON unidade_serializada (produto_id, numero_serie);
CREATE INDEX IF NOT EXISTS ix_foto_unidade_enviada ON foto_unidade_serializada (unidade_id, enviada_em DESC);
CREATE INDEX IF NOT EXISTS ix_produto_ativo_nome ON produto (ativo, nome);
