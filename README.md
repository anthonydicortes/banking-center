# Banking Center

Prueba técnica de microservicios bancarios con Spring Boot. Dos microservicios que se comunican de forma
asincrónica por Kafka:

| Microservicio | Entidades | Puerto | Estado |
|---|---|---|---|
| `customer-service` | Persona, Cliente | 8081 | CRUD de clientes listo: GET, POST, PUT y DELETE (`docs/specs/customer-service.md`) |
| `account-service` | Cuenta, Movimiento, Reportes | 8082 | CRUD de cuentas listo: GET, POST, PUT y DELETE (`docs/specs/account-service.md`); `/movimientos` (BANK-4) y `/reportes` (BANK-8) listos |

## Tecnologías
Java 25, Spring Boot 3.5, Gradle (Groovy), JPA, H2 (modo PostgreSQL), Flyway, Kafka, `CompletableFuture`,
Spock, ArchUnit, Docker y Docker Compose. Arquitectura hexagonal por microservicio.

## Cómo ejecutar
Requiere JDK 25 (`JAVA_HOME`) y, para Docker, Docker Desktop.
```bash
./gradlew build                      # compila y ejecuta las pruebas Spock + ArchUnit
./gradlew :customer-service:bootRun  # http://localhost:8081
docker compose up --build            # Kafka + customer-service (8081) + account-service (8082)
```

### Pruebas de integración
Viven en `account-service/src/test/groovy/.../integracion` y `.../mensajeria` y corren con `./gradlew build` sobre H2 real con
sus migraciones (y un Kafka embebido para los eventos): rollback de crear cuenta con su movimiento de saldo inicial, bloqueo de
cuenta con retiros simultáneos (10 cuentas, dos retiros de 700 sobre 1000: uno aprobado y otro `Saldo no disponible`),
idempotencia, reporte y consumo/publicación de eventos de cliente.

### Pruebas de API con Karate
El módulo `pruebas-karate` prueba todos los endpoints REST (clientes, cuentas y movimientos) contra los servicios ya
levantados y verifica estados HTTP y mensajes exactos. No forma parte de `./gradlew build`. Usa Java 21 (Karate 1.4.1 no
arranca sobre Java 25; Gradle lo descarga solo).
```bash
./gradlew :customer-service:bootRun &   # 8081
./gradlew :account-service:bootRun &    # 8082
./gradlew :pruebas-karate:karate        # reporte HTML en pruebas-karate/build/karate-reports/karate-summary.html
```
Contra los contenedores: `docker compose up --build -d` y, cuando estén `healthy`, `./gradlew :pruebas-karate:karate`
(los puertos 8081 y 8082 son los mismos). Las URLs se cambian con `CUSTOMER_URL` y `ACCOUNT_URL`. Cada escenario crea sus propios datos únicos y los elimina,
así que se puede repetir sobre la misma base.
La base de datos H2 (modo PostgreSQL) se crea con Flyway y trae los 3 clientes de prueba. Para usar PostgreSQL real
basta cambiar `DB_URL`, `DB_USER`, `DB_PASSWORD` y agregar el driver.

### Endpoints de `customer-service`
| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/clientes` | 200, lista de clientes |
| GET | `/clientes/{id}` | 200 el cliente, 404 si no existe |
| POST | `/clientes` | 201 + `Location` si lo crea; 200 con el cliente guardado si la identificación ya existe; 400 datos inválidos |
| PUT | `/clientes/{id}` | 200 el cliente actualizado; 400; 404; 409 identificación duplicada |
| DELETE | `/clientes/{id}` | 204; 404 |

La `identificacion` es única. Si el POST trae una identificación que ya existe, no crea otro cliente: responde 200 con el que
ya estaba guardado y registra un `WARN` de solicitud repetida (`identificacion=...`). En el PUT, una identificación de otro cliente responde 409.

```bash
curl http://localhost:8081/clientes
curl http://localhost:8081/clientes/1

# crear (si repites el comando, responde 200 con el cliente ya guardado)
curl -i -X POST http://localhost:8081/clientes \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Ana Torres","genero":"Femenino","fechaNacimiento":"1995-03-10","identificacion":"1700000004","direccion":"Av. Colon y 6 de Diciembre","telefono":"099123456","contrasena":"9999","estado":true}'

# actualizar
curl -i -X PUT http://localhost:8081/clientes/4 -H "Content-Type: application/json" \
  -d '{"nombre":"Ana Torres","genero":"Femenino","fechaNacimiento":"1995-03-10","identificacion":"1700000004","direccion":"Nueva direccion 123","telefono":"099123456","contrasena":"9999","estado":true}'

# eliminar
curl -i -X DELETE http://localhost:8081/clientes/4
```
### Endpoints de `account-service`
| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/cuentas` | 200, lista de cuentas |
| GET | `/cuentas/{id}` | 200 la cuenta, 404 si no existe |
| POST | `/cuentas` | 201 + `Location` si la crea (y registra un depósito por el saldo inicial en la misma transacción, con clave de idempotencia única); 200 con la cuenta guardada si el `numeroCuenta` ya existe; 400 datos inválidos |
| PUT | `/cuentas/{id}` | 200 la cuenta actualizada; 400; 404; 409 número de cuenta de otra cuenta |
| DELETE | `/cuentas/{id}` | 204 (borra también sus movimientos); 404 |

El `numeroCuenta` es único. El `tipo` es `Ahorros` o `Corriente`. Un POST repetido no crea otra cuenta: responde 200 con la ya guardada y registra un `WARN`.

```bash
curl http://localhost:8082/cuentas
curl http://localhost:8082/cuentas/1

# crear la cuenta 585545 de Jose Lema (si repites el comando, responde 200 con la cuenta ya guardada)
curl -i -X POST http://localhost:8082/cuentas \
  -H "Content-Type: application/json" \
  -d '{"numeroCuenta":"585545","tipo":"Corriente","saldoInicial":1000,"estado":true,"clienteId":1}'

# actualizar
curl -i -X PUT http://localhost:8082/cuentas/5 -H "Content-Type: application/json" \
  -d '{"numeroCuenta":"585545","tipo":"Corriente","saldoInicial":1500,"estado":true,"clienteId":1}'

# eliminar
curl -i -X DELETE http://localhost:8082/cuentas/5
```

Entregables: `BaseDatos.sql` (esquema y semilla), colección Postman en `postman/`, este README.

## Eventos de cliente (Kafka)
`customer-service` publica en el tópico `clientes.eventos.v1` (clave `clienteId`) cada vez que crea, actualiza o elimina un
cliente: `{idEvento, tipo: CREADO|ACTUALIZADO|ELIMINADO, fecha, clienteId, nombre, estado}`. `account-service` lo consume y
mantiene la tabla local `clientes_locales` (idempotente; los eventos inválidos van a `clientes.eventos.v1-dlt`). Los clientes
1, 2 y 3 vienen sembrados en ambos lados. Con `bootRun` hace falta un Kafka en `KAFKA_BOOTSTRAP_SERVERS` (por defecto
`localhost:9092`; el compose lo expone para el host en `localhost:9094`). Sin broker la API sigue funcionando: los eventos
no se publican y el error queda en el log.

## Logs
SLF4J, en español, una línea por hecho y datos como `clave=valor` al final, solo ids (nunca nombre, identificación, número de
cuenta ni contraseña). Por defecto solo se ven WARN y superiores; para ver los INFO de negocio:
`LOG_LEVEL_APP=INFO` (y `LOG_LEVEL_ROOT` para el resto).
- **INFO:** un cambio de estado confirmado (`Cliente creado: clienteId=4`, `Movimiento registrado: movimientoId=5, cuentaId=5,
  tipo=Retiro`), un evento publicado o aplicado.
- **WARN:** repeticiones idempotentes, fallos al publicar un evento y mensajes enviados al tópico `-dlt`.
- **ERROR:** solo errores inesperados, una vez y con su traza, en el `ManejadorExcepciones`.
- Se silencia `SqlExceptionHelper` de Hibernate porque registraba en ERROR el valor duplicado de la clave única.

## Datos de prueba
Tomados del enunciado. El enunciado no entrega género, fecha de nacimiento ni identificación: los valores marcados con * son de
ejemplo.


### Reportes (`account-service`)
`GET /reportes?fecha=2022-02-01,2022-02-28&cliente=1` devuelve en JSON el estado de cuenta del cliente: su nombre (de la copia
local alimentada por Kafka), cada cuenta con su `saldoDisponible` (saldo del último movimiento), `totalDepositos`,
`totalRetiros` y el detalle de `movimientos` dentro del rango (ambos días incluidos, del más antiguo al más reciente).
`fecha` es un día (`2022-02-10`) o un rango separado por coma; `cliente` es el id numérico. 404 si el cliente no existe, 400 si
falta un parámetro, la fecha es inválida o el rango está invertido.

### Movimientos (`account-service`)
| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/movimientos` | 200, lista (el más reciente primero) |
| GET | `/movimientos/{id}` | 200 el movimiento, 404 si no existe |
| POST | `/movimientos` | Header `Idempotency-Key` (UUID) obligatorio y body `{numeroCuenta, valor}`. 201 + `Location`; 200 si la clave ya existe (devuelve el guardado, no crea otro); 404 cuenta inexistente; **422 `Saldo no disponible`**; 400 datos inválidos |
| PUT | `/movimientos/{id}` | Header `Idempotency-Key` y body `{valor}`. Corrige por **reverso**: registra el movimiento contrario y uno nuevo con el valor corregido. 200; 404; 409 si ya fue corregido o es un reverso; 422 |

El `valor` lleva signo: positivo es `Deposito` y negativo es `Retiro` (el tipo lo deduce el servicio; no puede ser 0). Cada movimiento guarda el `saldo` disponible tras aplicarse, por eso el libro es inmutable y nunca se edita ni se borra un movimiento. Al crear una cuenta con saldo inicial mayor que 0 se registra un depósito inicial. Se bloquea la cuenta mientras se registra el movimiento, de modo que dos retiros simultáneos no pueden dejar el saldo negativo.

```bash
curl -i -X POST http://localhost:8082/movimientos -H 'Content-Type: application/json' \
  -H "Idempotency-Key: $(uuidgen)" -d '{"numeroCuenta":"478758","valor":-575}'
```

### 1. Clientes
| Nombre | Dirección | Teléfono | Contraseña | Estado | Género* | Fecha de nacimiento* | Identificación* |
|---|---|---|---|---|---|---|---|
| Jose Lema | Otavalo sn y principal | 098254785 | 1234 | true | Masculino | 1990-05-15 | 1700000001 |
| Marianela Montalvo | Amazonas y NNUU | 097548965 | 5678 | true | Femenino | 1994-08-20 | 1700000002 |
| Juan Osorio | 13 junio y Equinoccial | 098874587 | 1245 | true | Masculino | 1987-11-03 | 1700000003 |

Ejemplo `POST /clientes`:
```json
{ "nombre": "Jose Lema", "genero": "Masculino", "fechaNacimiento": "1990-05-15", "identificacion": "1700000001",
  "direccion": "Otavalo sn y principal", "telefono": "098254785",
  "contrasena": "1234", "estado": true }
```

### 2. Cuentas (`account-service`)
| Número cuenta | Tipo | Saldo inicial | Estado | Cliente |
|---|---|---|---|---|
| 478758 | Ahorros | 2000 | true | Jose Lema |
| 225487 | Corriente | 100 | true | Marianela Montalvo |
| 495878 | Ahorros | 0 | true | Juan Osorio |
| 496825 | Ahorros | 540 | true | Marianela Montalvo |

### 3. Nueva cuenta corriente para Jose Lema
| Número cuenta | Tipo | Saldo inicial | Estado | Cliente |
|---|---|---|---|---|
| 585545 | Corriente | 1000 | true | Jose Lema |

### 4. Movimientos
| Número cuenta | Tipo | Saldo inicial | Estado | Movimiento |
|---|---|---|---|---|
| 478758 | Ahorros | 2000 | true | Retiro de 575 |
| 225487 | Corriente | 100 | true | Depósito de 600 |
| 495878 | Ahorros | 0 | true | Depósito de 150 |
| 496825 | Ahorros | 540 | true | Retiro de 540 |

### 5. Reporte de movimientos por fechas y cliente
| Fecha | Cliente | Número cuenta | Tipo | Saldo inicial | Estado | Movimiento | Saldo disponible |
|---|---|---|---|---|---|---|---|
| 10/2/2022 | Marianela Montalvo | 225487 | Corriente | 100 | true | 600 | 700 |
| 8/2/2022 | Marianela Montalvo | 496825 | Ahorros | 540 | true | -540 | 0 |

Ejemplo JSON del reporte:
```json
{ "Fecha": "10/2/2022", "Cliente": "Marianela Montalvo", "Numero Cuenta": "225487", "Tipo": "Corriente",
  "Saldo Inicial": 100, "Estado": true, "Movimiento": 600, "Saldo Disponible": 700 }
```

## Flujo de trabajo (git flow)
`main` (estable) y `develop` (integración). Cada tarea sale de `develop` en `feature/<TAREA>_<título>` y se une de
vuelta a `develop` por pull request. Las carpetas que empiezan por punto (`.claude`, `.doc`, `.idea`) nunca se
suben al repositorio.
