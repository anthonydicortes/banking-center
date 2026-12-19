# Banking Center

Prueba técnica de microservicios bancarios con Spring Boot. Dos microservicios que se comunican de forma
asincrónica por Kafka:

| Microservicio | Entidades | Puerto | Estado |
|---|---|---|---|
| `customer-service` | Persona, Cliente | 8081 | En desarrollo: `GET /clientes` y `GET /clientes/{id}` listos (`docs/specs/customer-service.md`) |
| `account-service` | Cuenta, Movimiento, Reportes | 8082 | Pendiente |

## Tecnologías
Java 21, Spring Boot 3, Gradle (Groovy), JPA, H2 (modo PostgreSQL), Flyway, Kafka, `CompletableFuture`,
Spock, ArchUnit, Docker y Docker Compose. Arquitectura hexagonal por microservicio.

## Cómo ejecutar
Requiere JDK 25 (`JAVA_HOME`) y, para Docker, Docker Desktop.
```bash
./gradlew build                      # compila y ejecuta las pruebas Spock + ArchUnit
./gradlew :customer-service:bootRun  # http://localhost:8081
docker compose up --build            # customer-service en http://localhost:8081
```
La base de datos H2 (modo PostgreSQL) se crea con Flyway y trae los 3 clientes de prueba. Para usar PostgreSQL real
basta cambiar `DB_URL`, `DB_USER`, `DB_PASSWORD` y agregar el driver.

### Endpoints de `customer-service`
| Método | Ruta | Respuesta |
|---|---|---|
| GET | `/clientes` | 200, lista de clientes |
| GET | `/clientes/{id}` | 200 el cliente, 404 si no existe |

```bash
curl http://localhost:8081/clientes
curl http://localhost:8081/clientes/1
```
Entregables: `BaseDatos.sql` (esquema y semilla), colección Postman en `postman/`, este README.

## Datos de prueba
Tomados del enunciado. El enunciado no entrega género, fecha de nacimiento ni identificación: los valores marcados con * son de
ejemplo.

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
  "clienteId": "jose.lema", "contrasena": "1234", "estado": true }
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
