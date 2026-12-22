-- Copia local de los clientes de customer-service, mantenida con los eventos de clientes.eventos.v1.
CREATE TABLE clientes_locales (
    cliente_id   BIGINT       NOT NULL PRIMARY KEY,
    nombre       VARCHAR(100) NOT NULL,
    estado       BOOLEAN      NOT NULL,
    fecha_evento TIMESTAMP    NOT NULL
);

-- Clientes de prueba que customer-service ya trae sembrados (ids 1, 2 y 3): sus eventos nunca llegarán.
INSERT INTO clientes_locales (cliente_id, nombre, estado, fecha_evento) VALUES
    (1, 'Jose Lema',          TRUE, TIMESTAMP '2000-01-01 00:00:00'),
    (2, 'Marianela Montalvo', TRUE, TIMESTAMP '2000-01-01 00:00:00'),
    (3, 'Juan Osorio',        TRUE, TIMESTAMP '2000-01-01 00:00:00');
