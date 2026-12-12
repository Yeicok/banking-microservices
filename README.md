# Banking Microservices

Prueba técnica de arquitectura de microservicios (Java 21, Spring Boot 3.5). Dos servicios que se comunican de forma **asíncrona** mediante RabbitMQ:

- **customer-service** (`:8081`): Persona y Cliente. CRUD en `/api/clientes`.
- **account-service** (`:8082`): Cuenta y Movimientos. CRU en `/api/cuentas` y `/api/movimientos`, y reporte en `/api/reportes`.

Cada servicio usa arquitectura hexagonal (dominio, aplicación, infraestructura) y su propia base de datos (`customer_db` / `account_db`) en una misma instancia de PostgreSQL.

## Arquitectura

```mermaid
flowchart LR
    C[Cliente HTTP / Postman] -->|/api/clientes| CS[customer-service :8081]
    C -->|/api/cuentas, /api/movimientos, /api/reportes| AS[account-service :8082]
    CS -->|base customer_db| PG[(PostgreSQL)]
    AS -->|base account_db| PG
    CS -->|CustomerEvent CREATED/UPDATED/DELETED| MQ{{RabbitMQ}}
    MQ -->|cola + reintentos + DLQ| AS
```

El `account-service` mantiene una copia local (snapshot) de los clientes alimentada por eventos, así que nunca llama de forma síncrona al `customer-service`.

## Requisitos

- Docker y Docker Compose v2 (para ejecutar la solución).
- JDK 21 y Maven 3.8+ (solo para correr las pruebas desde el código fuente).

## Ejecución

```bash
docker compose up -d --build
docker compose ps          # esperar a que todos estén "healthy"
docker compose down -v     # detener y borrar contenedores y volumen
```

Servicios expuestos: customer-service `http://localhost:8081`, account-service `http://localhost:8082`, RabbitMQ management `http://localhost:15672` (usuario `bank` / clave `bank`).

**Puerto de Postgres ocupado.** Si el 5432 del host está en uso, definí `POSTGRES_PORT` con otro puerto. Solo cambia el puerto publicado en el host; los servicios siguen conectándose a `postgres:5432` dentro de la red de Docker.

```bash
# bash / zsh
POSTGRES_PORT=55432 docker compose up -d --build
```

```powershell
# PowerShell
$env:POSTGRES_PORT=55432; docker compose up -d --build
```

En cualquier sistema operativo también podés crear un archivo `.env` junto a `docker-compose.yml` con la línea `POSTGRES_PORT=55432`; Docker Compose lo lee automáticamente.

**Cambios en `BaseDatos.sql`.** El script solo se ejecuta cuando el volumen nombrado `pgdata` está vacío. Si lo editás, hacé `docker compose down -v` antes de volver a levantar.

## Pruebas

```bash
mvn test
```

Se ejecuta desde la raíz y necesita Docker (Testcontainers levanta PostgreSQL y RabbitMQ). Incluye pruebas unitarias, las pruebas Karate de cada servicio y la prueba de integración del flujo de movimientos (F6).

## Postman

1. Levantar el stack (`docker compose up -d --build`) sobre una base limpia.
2. Importar `postman/banking-microservices.postman_collection.json`.
3. Ejecutar la colección completa en orden (Collection Runner), o por línea de comandos:

```bash
npx --yes newman run postman/banking-microservices.postman_collection.json
```

Variables de colección: `customerUrl = http://localhost:8081/api` y `accountUrl = http://localhost:8082/api`. La colección sigue los casos de uso de la prueba (3 clientes, 5 cuentas, 4 movimientos, caso de saldo insuficiente y reporte). Como la copia local de clientes es eventualmente consistente, la primera petición de Cuentas espera 3 segundos antes de enviarse.

## Endpoints

| Servicio | Método | Ruta | Descripción |
|---|---|---|---|
| customer | POST | `/api/clientes` | Crear cliente (201) |
| customer | GET | `/api/clientes` | Listar clientes |
| customer | GET | `/api/clientes/{id}` | Obtener por id |
| customer | PUT | `/api/clientes/{id}` | Actualización completa |
| customer | PATCH | `/api/clientes/{id}` | Actualización parcial |
| customer | DELETE | `/api/clientes/{id}` | Eliminar (204) |
| account | POST | `/api/cuentas` | Crear cuenta (201) |
| account | GET | `/api/cuentas[?clienteId=]` | Listar cuentas |
| account | GET | `/api/cuentas/{numeroCuenta}` | Obtener por número |
| account | PUT / PATCH | `/api/cuentas/{numeroCuenta}` | Cambiar `tipoCuenta` y `estado` |
| account | POST | `/api/movimientos` | Registrar movimiento `{numeroCuenta, valor}` (201) |
| account | GET | `/api/movimientos[?numeroCuenta=]` | Listar movimientos |
| account | GET | `/api/movimientos/{id}` | Obtener por id |
| account | PUT | `/api/movimientos/{id}` | Corregir el último movimiento de la cuenta `{valor}` |
| account | GET | `/api/reportes?fecha=2022-02-01,2022-02-10&cliente=mmontalvo` | Estado de cuenta (JSON) |

## Formato de errores

Los errores siguen RFC 7807 (`ProblemDetail`). Ejemplo de un retiro sin saldo (HTTP 422):

```json
{
  "type": "about:blank",
  "title": "Unprocessable Entity",
  "status": 422,
  "detail": "Saldo no disponible",
  "instance": "/api/movimientos"
}
```

Códigos usados: 400 (validación o cuerpo mal formado, con el detalle por campo en `errors`), 404 (no encontrado), 409 (duplicado o movimiento no editable), 422 (regla de negocio) y 500 (error inesperado, sin exponer detalles).

## Mapeo de funcionalidades (F1 a F7)

| | Dónde se implementa |
|---|---|
| F1 CRUD/CRU | `CustomerController`, `AccountController`, `MovementController` |
| F2 Movimientos con signo | `MovementService`; el tipo se deriva del signo y actualiza el saldo |
| F3 "Saldo no disponible" | `InsufficientBalanceException` → `GlobalExceptionHandler` (422) |
| F4 Reporte | `ReportController` / `ReportService` en `/api/reportes` |
| F5 Prueba unitaria de Cliente | `customer-service/.../domain/model/CustomerTest` |
| F6 Prueba de integración | `account-service/.../integration/MovementFlowIntegrationTest` (más Karate en ambos servicios) |
| F7 Contenedores | `docker-compose.yml`, un `Dockerfile` por servicio y `BaseDatos.sql` |

## Decisiones clave

- El tipo de movimiento se deriva del signo: `valor > 0` es `Deposito`, `valor < 0` es `Retiro`, `valor == 0` devuelve 400.
- El saldo resultante puede ser exactamente 0; solo un saldo `< 0` lanza `Saldo no disponible`.
- La fecha del movimiento es la hora del servidor (`Clock`), no un dato del cliente.
- Un movimiento solo se puede corregir (PUT) si es el último de la cuenta; si no, 409. No hay PATCH ni DELETE de movimientos (CRU).
- En la cuenta, `numeroCuenta`, `saldoInicial` y `clienteId` son inmutables; PUT/PATCH solo cambian `tipoCuenta` y `estado`. No hay DELETE (CRU).
- En el cliente, `clienteId` e `identificacion` son inmutables.
- Registrar un movimiento bloquea la fila de la cuenta (`PESSIMISTIC_WRITE`) durante la transacción.
- Los eventos de cliente se publican `AFTER_COMMIT` (`@TransactionalEventListener`). El outbox transaccional queda como siguiente paso.
- Crear una cuenta exige un cliente activo en la copia local (404 `Cliente no encontrado` / 422 `Cliente inactivo`).
- El evento `DELETED` marca el cliente como inactivo en la copia local y desactiva todas sus cuentas.
- En el reporte, "Saldo Inicial" es el saldo previo al movimiento y "Saldo Disponible" el saldo posterior. Las líneas van por fecha descendente y el formato de fecha es `d/M/yyyy`.
- Consulta del reporte: fechas ISO separadas por coma, rango inclusivo (la fecha final cubre todo el día).

## Rendimiento, escalabilidad y resiliencia

Lo que ya existe:

- **Servicios sin estado**: se pueden escalar horizontalmente detrás de un balanceador.
- **Modelo de lectura local**: `account-service` valida clientes contra su propia copia, sin llamadas síncronas entre servicios, así que una caída de `customer-service` no afecta a las cuentas ni a los movimientos.
- **Bloqueo pesimista por cuenta**: serializa movimientos concurrentes sobre la misma cuenta y evita saldos inconsistentes.
- **Índices** en las columnas de consulta frecuente (ver `BaseDatos.sql`).
- **Reintentos del listener y DLQ**: los mensajes que fallan se reintentan y luego pasan a la cola de mensajes muertos.
- **Consumidor idempotente**: procesar dos veces el mismo evento deja el mismo estado.

Siguientes pasos (no implementados):

- Outbox transaccional para garantizar la publicación de eventos junto con la transacción.
- Circuit breaker (Resilience4j) ante cualquier llamada síncrona futura.
- Paginación en los listados.
- Caché de consultas frecuentes.
- API gateway.
- Observabilidad: métricas, trazas distribuidas y logs centralizados.
