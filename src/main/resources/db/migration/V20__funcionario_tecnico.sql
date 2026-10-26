-- Separa técnicos de campo do pessoal do estoque; quem já existe continua podendo receber material.
ALTER TABLE funcionario ADD COLUMN tecnico BOOLEAN NOT NULL DEFAULT TRUE;
