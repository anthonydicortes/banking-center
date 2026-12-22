# Spec: customer-service (Persona y Cliente)

Estado: **aprobado**. Decisiones: DELETE físico, sin PATCH. Implementado: CU-00 a CU-06, CU-08, CU-09 y CU-10 y CU-07 (publicación de eventos, BANK-7).
Fuente: `.doc/INSTRUCCIONES.md` (F1, F5, F6, F7, comunicación asincrónica). Alcance estricto: solo lo pedido.

## 1. Alcance
- Incluye: entidades `Persona` y `Cliente`, CRUD de `/clientes`, mensajes de error, publicación de eventos hacia
  `account-service`, pruebas, Docker, `BaseDatos.sql`, colección Postman.
- No incluye: autenticación, paginación avanzada, cifrado de contraseña, cuentas, movimientos ni reportes
  (son de `account-service`).

## 2. Decisiones técnicas
| Tema | Decisión |
|---|---|
| Stack | Spring Boot 3, Java 21, Gradle (Groovy) |
| Arquitectura | Hexagonal: `dominio/{entidades,excepcion}`, `aplicacion/{api,spi}`, `infraestructura/{web,excepciones,persistencia,mensajeria,config}` |
| Persistencia | JPA, H2 en modo PostgreSQL, Flyway; entidades JPA separadas del dominio |
| Asincronía | `CompletableFuture` en puertos `api` y controladores, con `Executor` propio |
| Mensajería | Kafka, un tópico `clientes.eventos.v1` |
| Errores | Un `ManejadorExcepciones` propio de este microservicio |
| Pruebas | Spock/Groovy (unitarias e integración), ArchUnit |
| Idioma | Español de Colombia, salvo el nombre del microservicio |

## 3. Modelo
Tablas en plural: `personas` y `clientes` (`clientes.id` es PK y FK hacia `personas.id`). Las PK y las restricciones
`UNIQUE` (`identificacion`) crean sus índices únicos automáticamente.
**Herencia por tabla unida:** `clientes.cliente_id` es PK y a la vez FK hacia `personas.id` (no hay un id propio de `clientes`). El `clienteId` es numérico, lo genera la base de datos al insertar en `personas` y vale lo mismo que `personas.id`; no viaja en la petición de creación.

**Persona** (clase base, `@Inheritance(JOINED)` en JPA; PK `id`)
| Campo | Tipo | Regla |
|---|---|---|
| id | Long | PK generada (índice único automático); es el id que usan los endpoints |
| nombre | String | obligatorio |
| genero | String | obligatorio |
| fechaNacimiento | LocalDate | obligatoria, se guarda en la BD; la `edad` no se guarda: `Persona.edad()` la calcula |
| identificacion | String | obligatoria, **única** |
| direccion | String | obligatoria |
| telefono | String | obligatorio |

**Cliente** (hereda de Persona)
| Campo | Tipo | Regla |
|---|---|---|
| clienteId | Long | PK de `clientes` = `personas.id`, autoincremental, **no se envía** al crear |
| contrasena | String | obligatoria; nunca se devuelve en las respuestas |
| estado | Boolean | obligatorio |

## 4. Funcionalidades y modelo recomendado
La columna *Modelo* indica el modelo de Claude con mejor relación dificultad / consumo de tokens para implementar
cada ítem. Criterio: Haiku 5.5 para trabajo mecánico y acotado, Sonnet 5.5 para lógica con varias capas o
concurrencia, Opus 5.5 solo si Sonnet falla dos veces seguidas en el mismo ítem. Fable 5.2 no se justifica en este
alcance.

| Id | Funcionalidad | Endpoint / artefacto | Dificultad | Modelo |
|---|---|---|---|---|
| CU-00 | Andamiaje del servicio (Gradle, capas, Dockerfile, ArchUnit) | `/init-spring-microservices` | Media (plantillas) | Sonnet 5.5 |
| CU-01 | Crear cliente (Persona + Cliente, validaciones, unicidad, async) | `POST /clientes` -> 201 + `Location`; identificación repetida -> 200 con el cliente ya guardado y `WARN` | Media | Sonnet 5.5 |
| CU-02 | Listar clientes | `GET /clientes` -> 200 | Baja | Haiku 5.5 |
| CU-03 | Consultar cliente por `id` (PK numérica) | `GET /clientes/{id}` -> 200 / 404 | Baja | Haiku 5.5 |
| CU-04 | Actualizar cliente completo | `PUT /clientes/{id}` -> 200 / 404 / 409 | Media | Sonnet 5.5 |
| ~~CU-05~~ | ~~Actualizar cliente parcialmente~~ | Descartado por el usuario (sin PATCH) | - | - |
| CU-06 | Eliminar cliente | `DELETE /clientes/{id}` -> 204 / 404 | Baja | Haiku 5.5 |
| CU-07 | Publicar evento de cliente creado/actualizado/eliminado | Kafka `clientes.eventos.v1` | Media-alta | Sonnet 5.5 |
| CU-08 | `ManejadorExcepciones` con cuerpo JSON de error | `@RestControllerAdvice` | Baja | Haiku 5.5 |
| CU-09 | Migración Flyway y `BaseDatos.sql` | `V1__crear_persona_cliente.sql` | Baja | Haiku 5.5 |
| CU-10 | Pruebas Spock de dominio (F5: entidad `Cliente`) | `ClienteSpec` | Baja | Haiku 5.5 |
| CU-11 | Pruebas Spock de servicio con `CompletableFuture` | `ClienteServicioImplSpec` | Media | Sonnet 5.5 |
| CU-12 | Prueba de integración (F6): POST + GET sobre H2 | `ClientesIntegracionSpec` | Media | Sonnet 5.5 |
| CU-13 | Docker: Dockerfile y `docker-compose` (servicio + Kafka) | `docker compose up` | Media | Sonnet 5.5 |
| CU-14 | Colección Postman | `postman/*.json` | Baja | Haiku 5.5 |

## 5. Reglas de negocio
- RN-01: `identificacion` es única; en el POST, repetirla devuelve el cliente ya guardado (200, con `WARN`); en el PUT, usar la de otro cliente devuelve 409.
- RN-02: todos los campos de Persona y Cliente son obligatorios; `fechaNacimiento` no futura; violaciones devuelven 400 con detalle por campo.
- RN-03: `contrasena` nunca aparece en una respuesta ni en un log.
- RN-04: consultar, actualizar o eliminar un cliente que no existe devuelve 404.
- RN-05: (descartado: sin PATCH)
- RN-06: eliminar un cliente borra físicamente la fila (CRUD completo del enunciado) y publica el evento.

## 6. API
Cuerpo de creación / `PUT` (la respuesta es el mismo objeto sin `contrasena`):
```json
{
  "nombre": "Jose Lema",
  "genero": "Masculino",
  "fechaNacimiento": "1990-05-15",
  "identificacion": "1700000001",
  "direccion": "Otavalo sn y principal",
  "telefono": "098254785",
  "contrasena": "1234",
  "estado": true
}
```
Error (todos los casos, generado por `ManejadorExcepciones`):
```json
{ "fecha": "2022-02-10T10:15:30", "estado": 404, "error": "No encontrado",
  "mensaje": "El cliente con id 99 no existe", "ruta": "/clientes/99" }
```
| Situación | HTTP |
|---|---|
| Validación / JSON mal formado | 400 |
| Cliente no existe | 404 |
| `identificacion` duplicada | 409 |
| Error inesperado | 500 (mensaje genérico) |

## 7. Evento (para `account-service`)
Tópico `clientes.eventos.v1`, clave = `clienteId`, JSON:
```json
{ "idEvento": "uuid", "tipo": "CREADO|ACTUALIZADO|ELIMINADO", "fecha": "2022-02-10T10:15:30",
  "clienteId": 1, "nombre": "Jose Lema", "estado": true }
```
Se publica después de confirmar la transacción. Nunca incluye la contraseña.
Un cliente repetido (`POST` que responde 200) no publica. Si Kafka falla, la operación ya confirmada no falla: se registra `ERROR` (límite conocido: sin outbox puede perderse un evento si el servicio cae justo entre el commit y el envío). Configuración: `KAFKA_BOOTSTRAP_SERVERS` (por defecto `localhost:9092`) y `mensajeria.topico-clientes`.

## 8. Criterios de aceptación
- [ ] CA-01: los 3 clientes del README se crean con `POST /clientes` y quedan en `GET /clientes`.
- [ ] CA-02: duplicar `identificacion` devuelve 409 con mensaje en español.
- [ ] CA-03: `PATCH` con `{"estado": false}` solo cambia el estado.
- [ ] CA-04: `DELETE` devuelve 204 y el `GET` posterior 404.
- [ ] CA-05: cada operación de escritura publica un evento en `clientes.eventos.v1`.
- [ ] CA-06: `./gradlew :customer-service:build` en verde (Spock + ArchUnit).
- [ ] CA-07: `docker compose up` deja el servicio `healthy` y responde en `http://localhost:8081/clientes`.
- [ ] CA-08: `BaseDatos.sql` y la colección Postman están en el repositorio.

## 9. Fuera de alcance / preguntas abiertas
- Valores de `genero`, `edad` e `identificacion` de los clientes de prueba no vienen en el enunciado; el README usa valores de ejemplo.
- Se asume que `DELETE` es físico (no cambia `estado`). Dime si prefieres borrado lógico.
- Se incluye `PATCH` porque el enunciado pide manejar ese verbo "donde aplique".
