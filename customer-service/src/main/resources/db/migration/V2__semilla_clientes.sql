-- Datos de prueba del enunciado. Género, fecha de nacimiento e identificación son valores de ejemplo.
INSERT INTO personas (nombre, genero, fecha_nacimiento, identificacion, direccion, telefono) VALUES
    ('Jose Lema',          'Masculino', DATE '1990-05-15', '1700000001', 'Otavalo sn y principal', '098254785'),
    ('Marianela Montalvo', 'Femenino',  DATE '1994-08-20', '1700000002', 'Amazonas y NNUU',        '097548965'),
    ('Juan Osorio',        'Masculino', DATE '1987-11-03', '1700000003', '13 junio y Equinoccial', '098874587');

INSERT INTO clientes (cliente_id, contrasena, estado)
    SELECT id, '1234', TRUE FROM personas WHERE identificacion = '1700000001';
INSERT INTO clientes (cliente_id, contrasena, estado)
    SELECT id, '5678', TRUE FROM personas WHERE identificacion = '1700000002';
INSERT INTO clientes (cliente_id, contrasena, estado)
    SELECT id, '1245', TRUE FROM personas WHERE identificacion = '1700000003';
