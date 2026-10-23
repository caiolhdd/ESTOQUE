-- Condição do item na entrada (bom/defeito), para filtrar peças ruins vindas de clientes ou fornecedores.
ALTER TABLE movimento ADD COLUMN condicao VARCHAR(10) CHECK (condicao IN ('BOM','DEFEITO'));
CREATE INDEX ix_movimento_defeito ON movimento (produto_id) WHERE condicao = 'DEFEITO';
