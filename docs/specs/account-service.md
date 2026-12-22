# Spec: account-service (Cuenta)

Estado: **aprobado por el usuario** (decisiones del 2026-12-19). Tarea: BANK-3. Modelo de referencia: `docs/specs/customer-service.md` y el código de `customer-service`.
Fuente: `.doc/INSTRUCCIONES.md` (F1: entidad Cuenta, endpoint `/cuentas`, clave única).

## 1. Alcance
- Incluye: scaffolding de `account-service` (puerto 8082) y CRUD de la entidad `Cuenta` en `/cuentas`, mensajes de error, pruebas Spock, Docker, `BaseDatos.sql`, README y colección Postman.
- No incluye (decisión del usuario): Kafka ni copia local de clientes, endpoints de movimientos (`/movimientos`), reportes, validar que el cliente exista en `customer-service`.
- La idempotencia por `Idempotency-Key` (UUIDv7) es para `/movimientos` (tarea posterior): las cuentas no la usan, su clave única es `numeroCuenta`.

## 2. Decisiones técnicas
Igual que `customer-service`: Spring Boot 3.5.x, Java 25, Gradle Groovy, hexagonal (`dominio`, `aplicacion/{api,spi}`, `infraestructura/{web,excepciones,persistencia,config}`), JPA + H2 modo PostgreSQL + Flyway, `CompletableFuture` con `Executor` propio y transacción dentro de la tarea, MapStruct, un `ManejadorExcepciones` propio, Spock + ArchUnit, español de Colombia. Paquete base `com.banking.accountservice`.

## 3. Modelo
Tabla `cuentas` (PK y `UNIQUE` crean su índice):
| Columna | Tipo | Regla |
|---|---|---|
| `id` | BIGINT IDENTITY PK | lo genera la base; es el id de la API (`/cuentas/{id}`) |
| `numero_cuenta` | VARCHAR(20) NOT NULL UNIQUE | clave única de negocio, solo dígitos |
| `tipo` | VARCHAR(20) NOT NULL | `Ahorros` o `Corriente` |
| `saldo_inicial` | NUMERIC(19,2) NOT NULL | >= 0 |
| `estado` | BOOLEAN NOT NULL | |
| `cliente_id` | BIGINT NOT NULL | id numérico del cliente en `customer-service`; sin FK ni validación |

No se guarda el saldo disponible (dato derivado: lo calculan los movimientos más adelante).

**Dominio** (`record`, paquete `dominio.entidades`): `Cuenta(Long id, String numeroCuenta, TipoCuenta tipo, BigDecimal saldoInicial, boolean estado, Long clienteId)`; `enum TipoCuenta { AHORROS("Ahorros"), CORRIENTE("Corriente") }` con `getEtiqueta()` y `static TipoCuenta desdeEtiqueta(String)`. Invariantes en el constructor compacto (lanzan `IllegalArgumentException`): `numeroCuenta` no vacío, `tipo` no nulo, `saldoInicial` no nulo y >= 0 (se normaliza a escala 2, `RoundingMode.HALF_UP`), `clienteId` no nulo. Como es `record`, los getters para MapStruct son los accesores `numeroCuenta()` etc. (MapStruct 1.6 los soporta).
Excepciones (`dominio.excepciones`): `CuentaNoEncontradaException(Long id)` -> mensaje `La cuenta con id {id} no existe`; `CuentaDuplicadaException` -> `Ya existe una cuenta con el mismo número de cuenta`.

## 4. Casos de uso y API
| Id | Caso | Endpoint | Respuesta |
|---|---|---|---|
| CU-01 | Listar cuentas | `GET /cuentas` | 200 lista |
| CU-02 | Consultar por id | `GET /cuentas/{id}` | 200; 404 `La cuenta con id 99 no existe`; id no numérico 400 |
| CU-03 | Crear | `POST /cuentas` | 201 + `Location: /cuentas/{id}`; si el `numeroCuenta` ya existe: 200 con la cuenta ya guardada y `WARN` (igual que clientes); 400 datos inválidos |
| CU-04 | Actualizar (reemplazo total) | `PUT /cuentas/{id}` | 200; 404; 400; 409 si el `numeroCuenta` es de otra cuenta |
| CU-05 | Eliminar (físico) | `DELETE /cuentas/{id}` | 204; 404 |

Contrato de puertos (los tres agentes lo respetan al pie de la letra):
- `aplicacion.api.CuentaServicio`: `CompletableFuture<List<Cuenta>> listar()`, `CompletableFuture<Cuenta> consultarPorId(Long id)`, `CompletableFuture<ResultadoCreacion> crear(Cuenta nueva)`, `CompletableFuture<Cuenta> actualizar(Long id, Cuenta datos)`, `CompletableFuture<Void> eliminar(Long id)`. `ResultadoCreacion(Cuenta cuenta, boolean creada)` es un `record` en `aplicacion.api`. Implementación `CuentaServicioImpl` en la misma carpeta (`@Service`, constructor `(CuentaRepositorio, TransactionOperations, @Qualifier("ejecutorAplicacion") Executor)`).
- `aplicacion.spi.CuentaRepositorio`: `List<Cuenta> listar()`, `Optional<Cuenta> buscarPorId(Long)`, `Optional<Cuenta> buscarPorNumeroCuenta(String)`, `Cuenta crear(Cuenta nueva)` (lanza `CuentaDuplicadaException` si viola unicidad), `Cuenta actualizar(Cuenta)` (lanza `CuentaNoEncontradaException` / `CuentaDuplicadaException`), `void eliminar(Long)`.
- Lógica de `crear` idéntica a `ClienteServicioImpl.crear` (insertar directo; ante `CuentaDuplicadaException` buscar por número en transacción nueva, `WARN` `Solicitud de creación repetida: ya existe una cuenta con este número de cuenta, no se crea otra: numeroCuenta={}` y devolver `creada=false`; si no aparece, relanzar).
- DTO de solicitud `CuentaSolicitudDto(numeroCuenta, tipo, saldoInicial, estado, clienteId)` y de respuesta `CuentaRespuestaDto(id, numeroCuenta, tipo, saldoInicial, estado, clienteId)`; `tipo` viaja como `"Ahorros"` / `"Corriente"` (`@Pattern`); Bean Validation: `numeroCuenta` `@NotBlank @Pattern(\d{1,20})`, `saldoInicial` `@NotNull @PositiveOrZero`, `estado` y `clienteId` `@NotNull`.

## 5. Errores (`ManejadorExcepciones`, campo `error` en español)
404 `No encontrado` (CuentaNoEncontradaException) · 409 `Conflicto` (CuentaDuplicadaException) · 400 `Solicitud inválida` (validación, JSON ilegible `El cuerpo de la solicitud es inválido`, id mal formado `El parámetro 'id' tiene un valor inválido`) · 500 `Error interno`. Mismo cuerpo `ErrorRespuesta(fecha, estado, error, mensaje, ruta)` que `customer-service`.

## 6. Datos de prueba (semilla V2, del enunciado; `cliente_id` = id de la semilla de customer-service)
| numero_cuenta | tipo | saldo_inicial | estado | cliente_id |
|---|---|---|---|---|
| 478758 | Ahorros | 2000 | true | 1 (Jose Lema) |
| 225487 | Corriente | 100 | true | 2 (Marianela Montalvo) |
| 495878 | Ahorros | 0 | true | 3 (Juan Osorio) |
| 496825 | Ahorros | 540 | true | 2 (Marianela Montalvo) |
La cuenta 585545 (Corriente, 1000, Jose Lema) NO se siembra: se crea por `POST /cuentas`.

## 7. Pruebas (Spock, sin ejecutarlas hasta cerrar toda la tarea)
Dominio (`CuentaSpec`, `where:` para invariantes), servicio (`CuentaServicioImplSpec`, mocks, ejecutor síncrono), mapeadores (`CuentaMapeadorSpec`, `CuentaDtoMapeadorSpec`), adaptador (`CuentaRepositorioAdaptadorSpec`), controlador (`CuentaControladorSpec`, standalone MockMvc + asyncDispatch), `ArquitecturaSpec`.

## 8. Entregables
Código, migraciones `V1__crear_cuenta.sql` y `V2__semilla_cuentas.sql`, sección en `BaseDatos.sql`, `Dockerfile` y servicio en `docker-compose.yml` (puerto 8082:8080), colección Postman, README (estado y endpoints).

## 9. Movimiento de saldo inicial (decisión del 2026-12-21)
- Al crear una cuenta con `saldoInicial` > 0 se inserta, **en la misma transacción**, un `Movimiento` de tipo `Deposito` con `valor` y `saldo` iguales al saldo inicial. Si falla uno de los dos inserts, no se guarda ninguno. Con saldo inicial 0 no se crea movimiento.
- Tabla `movimientos` (V3): `id`, `cuenta_id` (FK a `cuentas`, `ON DELETE CASCADE`), `fecha`, `tipo` (`Deposito`/`Retiro`), `valor` (negativo en retiros), `saldo` (saldo disponible tras el movimiento), `clave_idempotencia` UUID `NOT NULL UNIQUE`.
- Idempotencia: `clave_idempotencia` del saldo inicial es un UUID v5 (SHA-1) determinista de `saldo-inicial:{numeroCuenta}` (`Movimiento.claveSaldoInicial`). Si ya existe un movimiento con esa clave no se crea otro; el índice único es la garantía final (409 `Ya existe un movimiento con la misma clave de idempotencia`).
- El saldo disponible sale del `saldo` del último movimiento, no de `saldoInicial` + movimientos (el saldo inicial ya es un movimiento).
- Semilla V4: movimiento de saldo inicial de las cuentas sembradas con saldo > 0.
- Sigue fuera de alcance: `/movimientos` (API), retiros y la validación `Saldo no disponible`.

## 10. Movimientos `/movimientos` (BANK-4, aprobado el 2026-12-21)
Fuente: `.doc/INSTRUCCIONES.md` F1 (CRU), F2, F3. Sin DELETE. Fuera de alcance: Kafka, `/reportes`, paginación.
- **Libro inmutable:** un movimiento nunca se edita; "actualizar" = corrección por **reverso** (decisión del usuario).
- **Valor con signo:** `valor` > 0 es `Deposito`, `valor` < 0 es `Retiro`; el tipo lo deduce el dominio; 0 se rechaza. El `saldo` de cada movimiento es el saldo disponible tras aplicarlo: `saldoAnterior + valor`, donde `saldoAnterior` es el `saldo` del último movimiento de la cuenta (o `saldoInicial` si no tiene movimientos).
- **RN-M1 (F3):** si el `saldo` resultante sería negativo: 422 `Saldo no disponible` (`SaldoNoDisponibleException`, error `Regla de negocio`).
- **RN-M2:** la fecha la pone el servidor (`Clock` inyectado).
- **RN-M3 (concurrencia):** bloqueo pesimista de escritura sobre la fila de la cuenta dentro de la transacción.
- **RN-M4 (idempotencia):** header `Idempotency-Key` (UUID) obligatorio en POST y PUT; `clave_idempotencia` única. Con la cuenta bloqueada se busca la clave: si existe se devuelve ese movimiento (200, `WARN`) y no se crea otro; el índice único es la garantía final (409).

| Id | Caso | Endpoint | Respuesta |
|---|---|---|---|
| CU-M1 | Listar | `GET /movimientos` | 200, más reciente primero |
| CU-M2 | Consultar | `GET /movimientos/{id}` | 200; 404 `El movimiento con id 99 no existe` |
| CU-M3 | Registrar | `POST /movimientos` body `{numeroCuenta, valor}` | 201 + `Location`; 200 si la clave ya existe; 400; 404 `La cuenta con número X no existe`; 422 `Saldo no disponible`; 409 clave usada en otra cuenta |
| CU-M4 | Corregir | `PUT /movimientos/{id}` body `{valor}` | 200 con el movimiento corregido; en una transacción se registran el **reverso** (valor contrario, `reversa_de` = id original) y el movimiento nuevo; 404; 409 si el movimiento ya fue corregido o es un reverso; 422 si algún saldo queda negativo |

- Clave del reverso: UUID v5 derivado de la clave de la solicitud + `:reverso`; la del movimiento corregido es la clave de la solicitud.
- Respuesta: `{id, cuentaId, numeroCuenta, fecha, tipo, valor, saldo, reversaDe}`.
- Migración `V5__reversa_e_indice_movimientos.sql`: `reversa_de` (FK a `movimientos`, `UNIQUE`: un movimiento se corrige una sola vez, `ON DELETE CASCADE`) e índice `(cuenta_id, id)`.

## 11. Copia local de clientes por Kafka (BANK-7)
Aprobado el 2026-12-22. Consume `clientes.eventos.v1` (contrato en `docs/specs/customer-service.md` sección 7).
- Tabla `clientes_locales` (`V6`): `cliente_id` PK (lo asigna customer-service), `nombre`, `estado`, `fecha_evento`. La migración siembra los clientes 1, 2 y 3 porque sus eventos nunca llegarán.
- Caso de uso `ClienteLocalServicio.aplicar(EventoCliente)`, idempotente por naturaleza: CREADO y ACTUALIZADO reemplazan la copia, ELIMINADO la borra; un evento con fecha anterior al último aplicado se ignora (`INFO`). No necesita tabla de eventos procesados. La clave del mensaje es el `clienteId`, así que el orden por cliente se conserva.
- Consumidor `@KafkaListener` (grupo = nombre del servicio, `auto-offset-reset=earliest`): espera el resultado del caso de uso antes de confirmar el offset. Errores: 3 reintentos con 1 s y luego el mensaje va a `clientes.eventos.v1-dlt`.
- No se valida `clienteId` al crear cuentas (decisión del usuario); la copia es para el reporte F4.
- Pruebas: `ClienteLocalServicioImplSpec`, `ClienteEventoConsumidorSpec`, `ClienteLocalRepositorioAdaptadorSpec` y `ClienteEventosIntegracionSpec` (`@EmbeddedKafka`: creación, actualización, borrado, entrega duplicada, evento viejo y mensaje inválido a `-dlt`).

## 12. Reporte de estado de cuenta F4 (BANK-8)
Aprobado el 2026-12-22 (forma del endpoint definida según el enunciado: "defina la mejor manera de solicitar y retornar").
- `GET /reportes?fecha=<día>|<inicio>,<fin>&cliente=<clienteId>`; fechas ISO `aaaa-mm-dd`, ambos extremos incluidos. Un solo día equivale a un rango de un día.
- Lee solo la base de `account-service`: el nombre del cliente sale de `clientes_locales` (sección 11). Cliente que no está en la copia: 404 `El cliente con id {id} no existe`.
- Respuesta: `{cliente{clienteId,nombre,estado}, fechaInicio, fechaFin, cuentas[{id,numeroCuenta,tipo,estado,saldoInicial,saldoDisponible,totalDepositos,totalRetiros,movimientos[{id,fecha,tipo,valor,saldo,reversaDe}]}]}`. `saldoDisponible` es el saldo del último movimiento de la cuenta (no solo del rango) o el saldo inicial si no tiene; los totales son derivados del rango y no se guardan.
- Errores 400 (`Solicitud inválida`): parámetro faltante (`Falta el parámetro 'x'`), valor mal formado, más de dos fechas, rango invertido (`La fecha inicial no puede ser posterior a la final`).
- Sin paginación (los movimientos están acotados por el rango).
