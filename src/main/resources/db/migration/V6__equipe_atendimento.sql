-- Vários técnicos podem sair juntos no mesmo atendimento; funcionario_id continua sendo o responsável principal.
CREATE TABLE atendimento_tecnico (
  atendimento_id BIGINT  NOT NULL REFERENCES atendimento (id) ON DELETE CASCADE,
  ordem          INTEGER NOT NULL,
  funcionario_id BIGINT  NOT NULL REFERENCES funcionario (id),
  PRIMARY KEY (atendimento_id, ordem),
  UNIQUE (atendimento_id, funcionario_id)
);
INSERT INTO atendimento_tecnico (atendimento_id, ordem, funcionario_id) SELECT id, 0, funcionario_id FROM atendimento;
CREATE INDEX ix_atendimento_tecnico_funcionario ON atendimento_tecnico (funcionario_id);
