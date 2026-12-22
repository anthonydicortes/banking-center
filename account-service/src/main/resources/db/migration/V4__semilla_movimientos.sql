-- Movimiento de saldo inicial de las cuentas sembradas con saldo > 0 (la 495878 tiene saldo 0).
-- clave_idempotencia = UUID v5 (SHA-1) de 'saldo-inicial:' + numero_cuenta, igual que Movimiento.claveSaldoInicial.
INSERT INTO movimientos (cuenta_id, fecha, tipo, valor, saldo, clave_idempotencia)
SELECT id, CURRENT_TIMESTAMP, 'Deposito', saldo_inicial, saldo_inicial, CAST('53f79c18-009f-5dab-8e98-ba44a73d568b' AS UUID)
FROM cuentas WHERE numero_cuenta = '478758';
INSERT INTO movimientos (cuenta_id, fecha, tipo, valor, saldo, clave_idempotencia)
SELECT id, CURRENT_TIMESTAMP, 'Deposito', saldo_inicial, saldo_inicial, CAST('d941775e-3009-5efb-842e-71c071e7f517' AS UUID)
FROM cuentas WHERE numero_cuenta = '225487';
INSERT INTO movimientos (cuenta_id, fecha, tipo, valor, saldo, clave_idempotencia)
SELECT id, CURRENT_TIMESTAMP, 'Deposito', saldo_inicial, saldo_inicial, CAST('f5f0f4e1-8eb2-52d1-9167-dfd0f545e6f0' AS UUID)
FROM cuentas WHERE numero_cuenta = '496825';
