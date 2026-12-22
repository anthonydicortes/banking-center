-- Datos de prueba del enunciado; cliente_id es el id de la semilla de customer-service.
-- La cuenta 585545 no se siembra: se crea por POST /cuentas.
INSERT INTO cuentas (numero_cuenta, tipo, saldo_inicial, estado, cliente_id) VALUES
    ('478758', 'Ahorros',   2000, TRUE, 1),
    ('225487', 'Corriente',  100, TRUE, 2),
    ('495878', 'Ahorros',      0, TRUE, 3),
    ('496825', 'Ahorros',    540, TRUE, 2);
