-- reversa_de: id del movimiento que este reversa. UNIQUE: un movimiento se corrige una sola vez.
ALTER TABLE movimientos ADD COLUMN reversa_de BIGINT REFERENCES movimientos (id) ON DELETE CASCADE;
ALTER TABLE movimientos ADD CONSTRAINT uq_movimientos_reversa_de UNIQUE (reversa_de);
-- Búsqueda del último movimiento de una cuenta.
CREATE INDEX idx_movimientos_cuenta_id ON movimientos (cuenta_id, id);
