-- Custo médio móvel por item e marcação de itens controlados por número de série.
ALTER TABLE produto ADD COLUMN custo_medio NUMERIC(18,6) NOT NULL DEFAULT 0 CHECK (custo_medio >= 0);
ALTER TABLE produto ADD COLUMN controla_serie BOOLEAN NOT NULL DEFAULT FALSE;
