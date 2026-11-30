-- V50 — Método da chuva do ponto em cada ciclo do alerta (ADR 0037, aprovado em 30/11/2026). Só adição.
-- A troca de MAXIMO para MAIS_PROXIMA é uma quebra de série: o modo sombra separa antes e depois por esta coluna.
-- Linhas anteriores a esta migração ficam nulas e foram calculadas com MAXIMO (ADR 0022), o único método que existia.
ALTER TABLE alert_point_cycle ADD COLUMN rain_method VARCHAR(20);
COMMENT ON COLUMN alert_point_cycle.rain_method IS 'Método da chuva do ponto no passo de 10 min (MAXIMO, MAIS_PROXIMA, IDW); nulo = antes da V50, MAXIMO';
