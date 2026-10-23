ALTER TABLE atendimento_item ADD COLUMN IF NOT EXISTS funcionario_responsavel_id BIGINT;
CREATE INDEX IF NOT EXISTS idx_atendimento_item_responsavel ON atendimento_item(funcionario_responsavel_id);
