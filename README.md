# OneStep Credit — Backend (Spring Boot + PostgreSQL)

API REST para **registrar créditos** y **consultarlos**, con envío automático de un correo
de notificación en segundo plano. Desarrollada para la prueba técnica de Fya Social Capital
(documento `GH - CTP - I+D - ET - 01`).


## 🚀 Desplegado y funcionando

| | |
|---|---|
| **API** | https://onestep-credit-api.onrender.com/api |
| **Swagger UI** | https://onestep-credit-api.onrender.com/api/swagger-ui.html |
| **Health** | https://onestep-credit-api.onrender.com/api/actuator/health |
| **Frontend** | https://github.com/DevCarl0s/onestep-credit-frontend |

Infraestructura: **Render** (contenedor Docker) + **Supabase** (PostgreSQL 17).


> **La primera petición puede tardar ~50 s.** El plan gratuito de Render duerme el servicio
> tras 15 minutos sin tráfico. Abre el enlace del *health* y espera a que responda `UP`; a
> partir de ahí todo va inmediato.

---

## Tabla de contenido

- [Requisitos cubiertos](#requisitos-cubiertos)
- [Stack](#stack)
- [Arquitectura hexagonal](#arquitectura-hexagonal)
- [Puesta en marcha](#puesta-en-marcha)
- [Variables de entorno](#variables-de-entorno)
- [Base de datos](#base-de-datos)
- [Endpoints](#endpoints)
- [Documentación OpenAPI](#documentación-openapi)
- [Seguridad](#seguridad)
- [El correo asíncrono](#el-correo-asíncrono)
- [Pruebas](#pruebas)
- [Despliegue](#despliegue)
- [Decisiones de diseño](#decisiones-de-diseño)

---

## Requisitos cubiertos

| # | Requisito del enunciado | Dónde está |
|---|---|---|
| 1 | Formulario de registro (6 campos mínimos) | `POST /api/credits` — `CreateCreditRequest` |
| 2 | Correo automático a `fyasocialcapital@gmail.com` | Tabla `credit_notifications` (outbox) |
| 2 | Envío independiente / en segundo plano | El `POST` responde tras el commit; el envío lo hace un worker aparte |
| 3 | Tabla con todos los créditos | `GET /api/credits` |
| 3 | Filtros por nombre, ID o comercial | Parámetro `search` |
| 3 | Ordenamiento por fecha o valor | `sortBy` + `sortDir` |
| — | Manejo de errores y validación de campos | `GlobalExceptionHandler` + Bean Validation + invariantes de dominio |
| — | Rutas seguras (autenticación) | JWT en todas las rutas salvo login y documentación |
| — | OpenAPI | Swagger UI en `/api/swagger-ui.html` |
| — | Script para crear la base de datos | `database/` + migraciones Flyway |
| — | Escapar entradas para prevenir inyecciones | Consultas parametrizadas + lista blanca de orden |
| — | Rate Limit | `RateLimitFilter` (5 intentos/min en login, 100/min en el resto) |

---

## Stack

| Pieza | Elección | Por qué |
|---|---|---|
| Framework | **Spring Boot 4.1** | Requisito del enunciado (Java/Spring) |
| Java | **17** (compilado con JDK 25) | Baseline de Boot 4; el `--release 17` mantiene compatibilidad amplia |
| Base de datos | **PostgreSQL 16** | Tipos `NUMERIC` exactos para dinero e índices funcionales para la búsqueda |
| Migraciones | **Flyway** | El esquema es código versionado, no un dump suelto |
| Seguridad | Spring Security + **JJWT 0.13** | JWT sin estado |
| Documentación | **springdoc-openapi 3.1** | Swagger UI generado del propio código |
| Correo | Spring Mail (SMTP) | Detrás de un puerto de salida: Gmail, Brevo o cualquier SMTP se cambian con variables de entorno |

### Tres trampas de Spring Boot 4

Las tres costaron un arranque fallido cada una. Si vienes de Boot 3, te las vas a encontrar:

1. **Jackson 3.** El `ObjectMapper` ya no está en `com.fasterxml.jackson.databind` sino en
   **`tools.jackson.databind`**. Inyectar el paquete antiguo *compila*, pero al arrancar
   falla con `No qualifying bean of type ObjectMapper`. Las anotaciones (`@JsonInclude`,
   `@JsonProperty`) sí siguen en `com.fasterxml.jackson.annotation`.

2. **Las autoconfiguraciones se separaron en módulos.** `org.flywaydb:flyway-core` aporta
   solo la librería; sin **`org.springframework.boot:spring-boot-flyway`** las migraciones
   nunca se ejecutan. Y no avisa: la app arranca, Flyway no aparece ni en el log, y el error
   que ves es `Schema validation: missing table`, que apunta al sitio equivocado.

3. **`spring.jackson.serialization.write-dates-as-timestamps` ya no existe.** Jackson 3 lo
   eliminó de `SerializationFeature` (ahora las fechas son ISO-8601 por defecto).
   Configurarlo impide que la aplicación arranque, con un error de *binding* de propiedades.

---

## Arquitectura hexagonal

Estructura calcada del patrón de referencia (`DevTalles-corp/patrones-spring-boot-sec-9`),
ampliada con lo que pide la prueba:

```
src/main/java/com/example/onestepcredit/
├── domain/                          # Java puro. No conoce Spring, JPA ni HTTP.
│   ├── model/
│   │   ├── Credit.java              # Agregado central: valida sus invariantes al construirse
│   │   ├── CreditNotification.java  # Entrada del outbox de correos
│   │   ├── CreditQuery.java         # Criterios de consulta (normaliza y acota)
│   │   ├── CreditSummary.java  PageResult.java  User.java
│   │   └── CreditStatus.java  NotificationStatus.java  CreditSortField.java
│   │       SortDirection.java  UserRole.java
│   └── exception/
│       ├── DomainException.java     # Raíz; las demás heredan de ella
│       ├── InvalidCreditException.java     DuplicateCreditException.java
│       └── CreditNotFoundException.java    InvalidCredentialsException.java
│
├── application/                     # Orquestación. Depende de puertos, no de tecnología.
│   ├── port/in/                     # Lo que la aplicación OFRECE
│   │   ├── RegisterCreditUseCase.java     ListCreditsUseCase.java
│   │   ├── GetCreditUseCase.java          GetCreditSummaryUseCase.java
│   │   ├── AuthenticateUseCase.java       RegisterCreditCommand.java
│   ├── port/out/                    # Lo que la aplicación NECESITA
│   │   ├── CreditRepositoryPort.java      CreditNotificationPort.java
│   │   ├── UserRepositoryPort.java        TokenProviderPort.java
│   │   └── PasswordHasherPort.java
│   └── service/
│       ├── CreditService.java       # Implementa los 4 casos de uso de créditos
│       └── AuthService.java
│
└── infrastructure/                  # Adaptadores: aquí vive toda la tecnología.
    ├── adapter/in/rest/             # Adaptador de ENTRADA
    │   ├── CreditController.java    AuthController.java
    │   ├── GlobalExceptionHandler.java
    │   └── dto/                     # DTOs con Bean Validation
    ├── adapter/out/persistence/     # Adaptador de SALIDA (JPA)
    │   ├── CreditJpaEntity.java     CreditPersistenceMapper.java
    │   ├── SpringDataCreditRepository.java  JpaCreditRepositoryAdapter.java
    │   └── (equivalentes de User y CreditNotification)
    ├── adapter/out/security/        # Adaptador de SALIDA (JWT, BCrypt)
    │   ├── JwtTokenProviderAdapter.java     BCryptPasswordHasherAdapter.java
    └── config/
        ├── ApplicationConfig.java   OpenApiConfig.java
        ├── JwtProperties.java  RateLimitProperties.java  NotificationProperties.java
        └── security/
            ├── SecurityConfig.java  JwtAuthenticationFilter.java  RateLimitFilter.java
```

**La regla que sostiene todo:** las flechas de dependencia apuntan hacia adentro.
`infrastructure → application → domain`. El dominio no importa nada de Spring; la capa de
aplicación no importa nada de JPA ni de HTTP. Por eso el agregado `Credit` se puede probar
sin levantar un contexto, y cambiar Postgres por otro motor solo obliga a escribir otro
adaptador.

**Entidad de dominio ≠ entidad JPA.** `Credit` (record inmutable, con validación en el
constructor) y `CreditJpaEntity` (clase mutable con anotaciones de Hibernate) son dos cosas
distintas, unidas por `CreditPersistenceMapper`. Es más código, y es el precio de que las
exigencias de Hibernate —constructor vacío, setters, ausencia de `final`— no deformen el
modelo de negocio.

---

## Puesta en marcha

Requisitos: **JDK 17 o superior** y **PostgreSQL 14+** corriendo.

### 1. Crear la base de datos

```bash
psql -U postgres -f database/00_create_database.sql
```

O manualmente:

```sql
CREATE DATABASE onestep_credit;
```

No hace falta crear tablas: **Flyway las crea al arrancar**, junto con los 10 créditos del
anexo de la prueba y los usuarios de demostración.

### 2. Configurar el acceso

```bash
# Linux / macOS
export DB_URL=jdbc:postgresql://localhost:5432/onestep_credit
export DB_USERNAME=postgres
export DB_PASSWORD=tu_password
export JWT_SECRET=una-clave-de-al-menos-32-caracteres-aqui
```

```powershell
# Windows PowerShell
$env:DB_PASSWORD="tu_password"
$env:JWT_SECRET="una-clave-de-al-menos-32-caracteres-aqui"
```

### 3. Arrancar

```bash
./mvnw spring-boot:run          # Linux / macOS
.\mvnw.cmd spring-boot:run      # Windows
```

La API queda en `http://localhost:8080/api` y Swagger en
`http://localhost:8080/api/swagger-ui.html`.

### 4. Probar

```bash
# Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"comercial@fya.com","password":"Fya2025*"}'

# Consultar (con el token que devolvió el login)
curl http://localhost:8080/api/credits \
  -H "Authorization: Bearer <TOKEN>"
```

**Credenciales de demostración**

| Correo | Contraseña | Rol |
|---|---|---|
| `comercial@fya.com` | `Fya2025*` | COMMERCIAL |
| `admin@fya.com` | `Admin2025*` | ADMIN |

---

## Variables de entorno

| Variable | Por defecto | Descripción |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/onestep_credit` | Conexión JDBC |
| `DB_USERNAME` | `postgres` | Usuario de la base de datos |
| `DB_PASSWORD` | `postgres` | Contraseña |
| `SERVER_PORT` | `8080` | Puerto HTTP |
| `JWT_SECRET` | *(clave de desarrollo)* | **Mínimo 32 caracteres.** La app no arranca si es más corta |
| `RATE_LIMIT_ENABLED` | `true` | Activa el limitador de peticiones |
| `TRUST_PROXY` | `false` | Confiar en `X-Forwarded-For`. Solo detrás de un proxy propio |
| `NOTIFICATION_RECIPIENT` | `fyasocialcapital@gmail.com` | Destinatario del correo |
| `NOTIFICATIONS_ENABLED` | `false` | Con `false` el envío se simula y se registra en el log |
| `MAIL_HOST` / `MAIL_PORT` | `smtp.gmail.com` / `587` | Servidor SMTP. En Render hay que cambiarlo: bloquea los puertos 25, 465 y 587 (ver [DEPLOY.md](DEPLOY.md)) |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | *(vacío)* | Credenciales SMTP (en Gmail, contraseña de aplicación) |
| `MAIL_FROM` | valor de `MAIL_USERNAME` | Remitente del correo |
| `MAIL_SMTP_AUTH` / `MAIL_SMTP_STARTTLS` | `true` / `true` | Bajar a `false` solo contra un SMTP local de pruebas |
| `NOTIFICATION_POLL_MS` | `15000` | Espera entre pasadas del planificador |
| `NOTIFICATION_INITIAL_DELAY_MS` | `10000` | Espera antes de la primera pasada |
| `NOTIFICATION_BATCH_SIZE` | `20` | Correos procesados por pasada |

---

## Base de datos

Tres tablas, definidas en `src/main/resources/db/migration/`:

| Tabla | Para qué |
|---|---|
| `credits` | Los créditos registrados |
| `users` | Usuarios que acceden a la API |
| `credit_notifications` | Cola de correos pendientes (outbox) |

`V1__create_schema.sql` crea el esquema; `V2__seed_data.sql` inserta los usuarios y los 10
registros del anexo. **Ese es el "script o dump" del entregable**, y además es lo que se
ejecuta de verdad al arrancar, así que no puede quedar desactualizado respecto al código.

Las restricciones de negocio están duplicadas a propósito: como `CHECK` en la tabla y como
invariantes en el agregado `Credit`. La base de datos es la última línea de defensa —
protege incluso de un `INSERT` manual que no pase por la aplicación.

`spring.jpa.hibernate.ddl-auto` está en **`validate`**: Hibernate nunca modifica el esquema,
solo comprueba que las entidades y las migraciones coinciden. Si divergen, la aplicación no
arranca en lugar de corromper datos en silencio.

---

## Endpoints

Todos bajo el prefijo `/api`.

| Método | Ruta | Auth | Descripción |
|---|---|---|---|
| `POST` | `/auth/login` | — | Devuelve el JWT |
| `POST` | `/auth/logout` | JWT | Confirmación; el cliente descarta el token |
| `POST` | `/credits` | JWT | Registra un crédito y encola el correo |
| `GET` | `/credits` | JWT | Lista con filtros, orden y paginación |
| `GET` | `/credits/{id}` | JWT | Detalle |
| `GET` | `/credits/summary` | JWT | Métricas agregadas |
| `GET` | `/actuator/health` | — | Health check |

**Parámetros de `GET /credits`**

| Parámetro | Valores | Por defecto |
|---|---|---|
| `search` | Texto libre: nombre del cliente, cédula o comercial | — |
| `sortBy` | `createdAt` \| `amount` | `createdAt` |
| `sortDir` | `asc` \| `desc` | `desc` |
| `page` | ≥ 1 | `1` |
| `pageSize` | 1–100 | `20` |

**Ejemplo de respuesta**

```jsonc
{
  "items": [
    {
      "id": "a1000000-0000-4000-8000-000000000001",
      "clientName": "Pepito Perez",
      "clientDocument": "1010200300",
      "amount": 7800000.00,
      "interestRate": 2.00,
      "termMonths": 10,
      "commercialName": "Carolina Mesa",
      "status": "ACTIVE",
      "notificationStatus": "SENT",
      "createdAt": "2026-08-09T15:24:00Z",
      "monthlyPayment": 868233.51,   // calculado por el dominio
      "totalPayment": 8682335.10,
      "totalInterest": 882335.10
    }
  ],
  "page": 1, "pageSize": 20, "total": 10, "totalPages": 1
}
```

**Formato de error** — uniforme en toda la API:

```jsonc
{
  "timestamp": "2026-08-10T20:15:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Revisa los datos ingresados.",
  "path": "/api/credits",
  "errors": [
    { "field": "clientDocument", "defaultMessage": "La cedula debe tener entre 6 y 15 digitos..." }
  ]
}
```

El array `errors` conserva la forma `field` / `defaultMessage` de Spring, que es
exactamente la que el cliente móvil ya sabe leer para pintar el mensaje junto a cada campo.

---

## Documentación OpenAPI

Con la aplicación arrancada:

- **Swagger UI:** http://localhost:8080/api/swagger-ui.html
- **Esquema JSON:** http://localhost:8080/api/v3/api-docs

Para probar rutas protegidas desde Swagger: ejecuta `POST /auth/login`, copia el `token`,
pulsa **Authorize** arriba a la derecha y pégalo.

---

## Seguridad

**JWT sin estado.** Firmado con HMAC-SHA256, 8 h de validez. No hay sesión en servidor ni
cookie, así que CSRF se desactiva de forma justificada: sin cookie de sesión no existe el
vector de petición falsificada entre sitios.

**La clave se valida al arrancar.** Si `JWT_SECRET` tiene menos de 32 caracteres la
aplicación no levanta. Es preferible un arranque fallido y ruidoso a firmar tokens con una
clave débil que nadie va a auditar.

**El usuario se relee en cada petición** en lugar de confiar en los *claims* del token. Así
una cuenta deshabilitada pierde el acceso de inmediato, sin esperar a que caduque su JWT.

**Contraseñas con BCrypt** (coste 10). El login ejecuta siempre un `BCrypt`, exista o no el
correo, comparando contra un hash de descarte: sin eso, un correo inexistente respondería
mucho antes que uno válido con contraseña incorrecta, y ese desfase permite enumerar cuentas.
El mensaje de error tampoco distingue ambos casos.

**Rate limit** con ventana fija, en memoria:

| Ruta | Límite |
|---|---|
| `POST /auth/login` | 5 por minuto y por IP |
| Resto de la API | 100 por minuto y por IP |

Al superarlo se devuelve `429` con cabecera `Retry-After`. La cuota se informa en
`X-RateLimit-Limit` y `X-RateLimit-Remaining`.

> **Limitación conocida:** el contador vive en memoria, así que sirve para una sola
> instancia. Con varias réplicas cada una contaría por su cuenta y el límite efectivo se
> multiplicaría; ahí el contador tendría que moverse a Redis.

**Contra inyecciones:** todas las consultas son JPQL parametrizado — el término de búsqueda
viaja como parámetro vinculado, nunca concatenado. El campo de ordenamiento **no** proviene
del texto de la petición: se resuelve contra el enum `CreditSortField`, que actúa como lista
blanca. Un `sortBy` desconocido cae al valor por defecto en lugar de llegar al SQL.
Verificado: `GET /credits?sortBy=amount;DROP TABLE credits--` responde `200` con el orden
por defecto, sin que la cadena llegue nunca a la base de datos.

**No se filtra información interna:** `server.error.include-stacktrace=never`, y el handler
de errores 500 devuelve un mensaje genérico mientras la traza real queda en el log.

---

## El correo asíncrono

El enunciado exige que el envío sea **independiente**, en segundo plano. La solución es el
**patrón outbox**:

1. `POST /credits` guarda el crédito **y** una fila en `credit_notifications` con estado
   `QUEUED`, ambas **en la misma transacción**.
2. La petición responde `201` en cuanto se confirma el *commit*. **Nunca espera al SMTP.**
3. `NotificationScheduler` (`@Scheduled`, cada 15 s) invoca el caso de uso
   `ProcessPendingNotificationsUseCase`, que lee la cola, envía el correo y marca `SENT` o
   cuenta el intento fallido.
4. El estado se copia al crédito, de modo que la app móvil lo muestra junto a cada registro.

Por qué así y no un `@Async` que envíe directamente: si el servidor SMTP está caído o el
proceso muere a mitad, con `@Async` el correo **se pierde en silencio** y nadie se entera.
Con la cola en base de datos, la notificación sigue pendiente y se reintenta —hasta 5 veces—
sin que el crédito se vea afectado.

### Piezas

| Pieza | Capa | Qué hace |
|---|---|---|
| `NotificationScheduler` | `adapter/in/scheduler` | Dispara el caso de uso cada 15 s |
| `ProcessPendingNotificationsUseCase` | `application/port/in` | Contrato del despacho |
| `NotificationDispatchService` | `application/service` | Recorre la cola y decide reintento o éxito |
| `NotificationSenderPort` | `application/port/out` | Contrato de entrega |
| `SmtpNotificationSenderAdapter` | `adapter/out/notification` | Envío real por SMTP |
| `LoggingNotificationSenderAdapter` | `adapter/out/notification` | Envío simulado (por defecto) |
| `CreditEmailComposer` | `adapter/out/notification` | Asunto, cuerpo HTML y texto plano |

El planificador es un **adaptador de entrada**, igual que un controlador: solo cambia el
disparador (el reloj en vez de una petición HTTP). Por eso vive en `adapter/in/` y no
contiene lógica.

### Contenido del correo

Los cuatro datos que exige el enunciado —**nombre del cliente, valor del crédito, nombre del
comercial y fecha de registro**— más cédula, tasa, plazo, cuota mensual, total a pagar e
identificador. Va en multiparte: HTML con la identidad visual y alternativa en texto plano.
Todo dato de origen humano se escapa antes de entrar en el HTML.

### Modo simulado

Con `NOTIFICATIONS_ENABLED=false` (**el valor por defecto**) se usa
`LoggingNotificationSenderAdapter`: el correo se escribe completo en el log y nunca sale por
SMTP. Ejercita la cola entera —estados, reintentos, sincronización— sin credenciales y sin
mandar correos reales durante el desarrollo.

### Verificado con envío SMTP real

- Registro → fila `QUEUED` → el cron entrega → `SENT` en `credit_notifications` **y** en
  `credits`, con `sent_at` poblado.
- Conversación SMTP completa capturada: `EHLO` → `MAIL FROM` → `RCPT TO` → `DATA`, mensaje
  multiparte de ~5 KB con el asunto y los cuatro datos del enunciado.
- Con el SMTP caído: el `POST` sigue devolviendo `201`, la notificación acumula intentos, y
  al quinto pasa a `FAILED` guardando el último error. El crédito queda intacto.
- **Recuperación tras un fallo prolongado:** una notificación que falló cuatro veces con
  credenciales SMTP incorrectas se entregó en el quinto intento al apuntar a un servidor
  válido, sin intervención manual. Es exactamente lo que la cola existe para garantizar y lo
  que un `@Async` no ofrece.

### Enviar de verdad

El script [`run-email-test.ps1`](run-email-test.ps1) arranca la API con el envío activado.
Cambia `$PROVEEDOR` entre `"mailtrap"` y `"gmail"`. **Contiene credenciales, por eso está en
`.gitignore`.**

Desde PowerShell:

```powershell
.\run-email-test.ps1
```

Desde Git Bash el `.ps1` no se ejecuta directamente:

```bash
powershell -ExecutionPolicy Bypass -File ./run-email-test.ps1
```

| Proveedor | Para qué | Requisito |
|---|---|---|
| **Mailtrap** | Demostrar el envío sin entregar a buzones reales | Usuario y contraseña de la bandeja sandbox |
| **Gmail** | Entrega real | **Contraseña de aplicación de 16 letras** (`myaccount.google.com/apppasswords`), con verificación en dos pasos activada |

> Con Gmail, ni la contraseña de la cuenta ni un código de seguridad funcionan por SMTP:
> ambos devuelven `Authentication failed`. Tiene que ser una contraseña de aplicación.

---

## Pruebas

```bash
./mvnw test
```

Las pruebas usan **H2 en memoria** (`src/test/resources/application.yml`), de modo que no
hace falta un Postgres levantado para ejecutarlas. Flyway queda desactivado ahí porque las
migraciones usan sintaxis específica de Postgres (`~` para regex, `INTERVAL`) que H2 no
acepta; el esquema de pruebas lo genera Hibernate.

El rate limit también se desactiva en pruebas: si no, un test que hiciera varias peticiones
seguidas empezaría a recibir `429` y fallaría de forma intermitente.

---

## Despliegue

Pasos completos en **[DEPLOY.md](DEPLOY.md)**: PostgreSQL en Supabase, API en Render y
generación del APK.

El repositorio ya trae [`Dockerfile`](Dockerfile) (multi-etapa: compila con Maven y ejecuta
sobre un JRE, con usuario sin privilegios) y [`render.yaml`](render.yaml), de modo que Render
crea el servicio configurado sin rellenar formularios.

Dos avisos que ahorran horas y están detallados en la guía:

- **Con Supabase hay que usar el *Session pooler*, no la conexión directa.** La directa solo
  resuelve por IPv6 y Render sale por IPv4: el despliegue falla con un error de red que no
  menciona el protocolo por ningún lado. Y entre los dos pooler, el *Session* (puerto 5432),
  porque Flyway necesita advisory locks que el *Transaction* no soporta.
- **El plan gratuito de Render duerme el servicio** tras 15 minutos sin tráfico. La primera
  petición tarda ~50 s, y mientras duerme el cron no corre (los correos salen al despertar,
  no se pierden).

## Decisiones de diseño

**Records inmutables en el dominio.** `Credit` valida en su constructor compacto, así que no
existe forma de tener en memoria un crédito con un monto fuera de rango — ni desde una
prueba, ni desde el mapeador de persistencia.

**El cálculo de la cuota vive en el dominio.** `monthlyPayment()`, `totalPayment()` y
`totalInterest()` son reglas de negocio, no de presentación: el correo y la API deben
mostrar exactamente la misma cifra, y eso solo se garantiza si hay una única implementación.

**`Clock` inyectado.** Los servicios no llaman a `Instant.now()`. Con el reloj como *bean*,
una prueba puede fijar el tiempo y verificar cosas como la ventana de detección de duplicados.

**Detección de duplicados.** Dos registros idénticos (misma cédula y mismo monto) en menos de
60 segundos se rechazan con `409`. Sin esto, un doble toque en "Registrar crédito" crearía
dos créditos y dispararía dos correos.

**`open-in-view` desactivado.** Por defecto Spring mantiene la sesión de Hibernate abierta
durante todo el renderizado de la respuesta, lo que esconde consultas N+1 y retiene
conexiones del pool más tiempo del necesario.

**Desnormalización deliberada.** `notification_status` se guarda también en `credits`. Es
información duplicada, y evita un `JOIN` con la tabla de notificaciones en cada consulta del
listado, que es la operación más frecuente de la app.

---

## Licencia

Proyecto desarrollado como prueba técnica para Fya Social Capital.
