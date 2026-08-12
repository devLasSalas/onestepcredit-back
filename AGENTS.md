# AGENTS.md

Guía para agentes de IA y para cualquier persona que toque este repositorio por primera vez.
Describe cómo está organizado el código, qué convenciones se siguen y qué NO hacer.

**Proyecto:** OneStep Credit — API de registro y consulta de créditos.
**Stack:** Spring Boot 4.1 · Java 17 · PostgreSQL 16 · Flyway · Spring Security + JWT.
**Repositorio hermano:** el frontend React Native está en otro repositorio (ver README).

---

## 1. Comandos

```bash
./mvnw compile          # compilar
./mvnw test             # pruebas (H2 en memoria, no necesita Postgres)
./mvnw spring-boot:run  # arrancar (SÍ necesita Postgres)
./mvnw clean package    # generar el JAR
```

En Windows usa `.\mvnw.cmd`. Si `java` no está en el PATH pero sí `JAVA_HOME`, el wrapper lo
encuentra igual.

**Verificación mínima de cualquier cambio:** `./mvnw test` en verde. Si tocaste entidades o
migraciones, además hay que arrancar contra Postgres de verdad: `ddl-auto: validate` solo
detecta las divergencias entre entidad y esquema en el arranque real, no en las pruebas
(que usan `create-drop`).

---

## 2. Arquitectura hexagonal

Tres capas, y una única regla que las gobierna: **las dependencias apuntan hacia adentro.**

```
infrastructure  ──►  application  ──►  domain
   (adaptadores)      (casos de uso)    (reglas)
```

| Capa | Puede importar | NUNCA puede importar |
|---|---|---|
| `domain` | Solo JDK | Spring, JPA, Jackson, HTTP — **nada** |
| `application` | `domain`, sus puertos, `@Service`/`@Transactional` | JPA, HTTP, DTOs, entidades JPA |
| `infrastructure` | Todo | — |

### Estructura (calcada de `DevTalles-corp/patrones-spring-boot-sec-9`)

```
domain/model/            Agregados y value objects. Records inmutables.
domain/exception/        Errores de negocio. Heredan de DomainException.
application/port/in/     Lo que la aplicación OFRECE (casos de uso + comandos)
application/port/out/    Lo que la aplicación NECESITA (repositorios, token, hasher)
application/service/     Implementan los puertos de entrada, orquestan los de salida
infrastructure/adapter/in/rest/          Controllers, DTOs, GlobalExceptionHandler
infrastructure/adapter/out/persistence/  JpaEntity + SpringDataRepository + Adapter + Mapper
infrastructure/adapter/out/security/     JWT y BCrypt
infrastructure/config/                   Beans, properties y cadena de seguridad
```

### Convención de nombres

| Tipo | Patrón | Ejemplo |
|---|---|---|
| Puerto de entrada | `*UseCase` | `RegisterCreditUseCase` |
| Puerto de salida | `*Port` | `CreditRepositoryPort` |
| Servicio | `*Service` | `CreditService` |
| Entidad JPA | `*JpaEntity` | `CreditJpaEntity` |
| Repositorio Spring Data | `SpringData*Repository` | `SpringDataCreditRepository` |
| Adaptador de salida | `Jpa*Adapter` / `*Adapter` | `JpaCreditRepositoryAdapter` |
| Mapeador | `*PersistenceMapper` | `CreditPersistenceMapper` |

---

## 3. Reglas que no se negocian

### El dominio es Java puro
Si añades `import org.springframework...` o `import jakarta.persistence...` dentro de
`domain/`, has roto la arquitectura. La única excepción aceptable no existe: si el dominio
"necesita" Spring, es que la lógica estaba mal colocada.

### Entidad de dominio ≠ entidad JPA
`Credit` es un record inmutable que valida en su constructor. `CreditJpaEntity` es una clase
mutable con anotaciones de Hibernate. **No los fusiones** para "ahorrar código": esa fusión
es exactamente lo que hace que las exigencias de Hibernate (constructor vacío, setters, sin
`final`) deformen el modelo de negocio.

### La validación va en tres sitios, a propósito
1. **DTO** (`@NotBlank`, `@Min`…) → devuelve todos los errores de campo de una vez, que es lo
   que el cliente móvil necesita para pintarlos.
2. **Agregado de dominio** → protege la invariante aunque alguien no entre por el controller.
3. **`CHECK` en la migración** → última línea de defensa, incluso ante un `INSERT` manual.

Si cambias un límite (monto, plazo, tasa) hay que cambiarlo **en los tres**. Las constantes
del dominio están en `Credit` (`MIN_AMOUNT`, `MAX_TERM_MONTHS`…).

### Los errores de negocio no conocen HTTP
El dominio lanza `DomainException`; `GlobalExceptionHandler` es el **único** sitio que decide
códigos de estado. No devuelvas `ResponseEntity` desde un servicio.

---

## 4. Trampas específicas de este proyecto

### Spring Boot 4 usa Jackson 3
El `ObjectMapper` está en **`tools.jackson.databind`**, no en `com.fasterxml.jackson.databind`.
Inyectar el paquete antiguo compila pero falla al arrancar con *"No qualifying bean of type
ObjectMapper"*. Las **anotaciones** (`@JsonInclude`, `@JsonProperty`) sí siguen en
`com.fasterxml.jackson.annotation`.

Además, `spring.jackson.serialization.write-dates-as-timestamps` **ya no existe** (Jackson 3
lo quitó de `SerializationFeature`; las fechas ya salen en ISO-8601). Ponerlo en el YAML
rompe el arranque con un error de binding de `JacksonProperties`.

### Las autoconfiguraciones viven en módulos separados
Añadir la librería no basta: hace falta también el módulo de Boot que la integra. `flyway-core`
sin **`spring-boot-flyway`** deja las migraciones sin ejecutar, y el síntoma engaña — la app
arranca, Flyway no sale en el log, y el error es `Schema validation: missing table`. Si añades
otra integración (Redis, Quartz…), comprueba si necesita su `spring-boot-*` correspondiente.

### Postgres tipa los parámetros nulos como `bytea`
Un JPQL del estilo `WHERE :term IS NULL OR LOWER(campo) LIKE ...` compila y pasa las pruebas
en H2, pero contra Postgres revienta con `no existe la función lower(bytea)` cuando `:term`
llega nulo. Por eso `JpaCreditRepositoryAdapter` ramifica entre `search(...)` y `findAll(...)`
en lugar de meter el caso "sin filtro" dentro de la consulta.

### `ddl-auto` está en `validate`
Hibernate **no** modifica el esquema. Si añades un campo a una entidad, **tienes que escribir
la migración Flyway correspondiente** (`V3__...sql`, `V4__...sql`). Si no, la aplicación no
arranca. Eso es intencional.

### Nunca edites una migración ya aplicada
Flyway guarda un *checksum*. Modificar un `V1__*.sql` que ya corrió rompe el arranque con un
error de validación. Crea siempre una migración nueva.

### Las pruebas usan H2, no Postgres
Flyway está desactivado en `src/test/resources/application.yml` porque las migraciones usan
sintaxis de Postgres (`~` para regex, `INTERVAL`) que H2 rechaza. El esquema de pruebas lo
genera Hibernate. Consecuencia: **una prueba en verde no garantiza que la migración sea
válida** — eso solo lo confirma un arranque real contra Postgres.

### El rate limit está desactivado en pruebas
Si lo activas, cualquier test que haga varias peticiones seguidas empezará a recibir `429` de
forma intermitente.

---

## 5. Al añadir un caso de uso

1. Define el puerto de entrada en `application/port/in/` (`*UseCase` + su `*Command` si
   recibe varios datos).
2. Si necesita datos nuevos, añade el método al puerto de salida correspondiente.
3. Impleméntalo en el `*Service` que corresponda, con `@Transactional`
   (`readOnly = true` si solo lee).
4. Impleméntalo en el adaptador JPA.
5. Expón el endpoint en el controller, con su DTO validado.
6. Si toca el esquema, escribe la migración Flyway.
7. `./mvnw test` y, si tocaste el esquema, arranque real contra Postgres.

---

## 6. Qué NO hacer

- ❌ Importar Spring o JPA dentro de `domain/`.
- ❌ Devolver entidades JPA desde un controller. Siempre DTOs.
- ❌ Exponer `Page` de Spring Data en la API. Usa `PagedResponse`.
- ❌ Filtrar `passwordHash` en una respuesta. `LoginResponse.UserResponse` lo excluye.
- ❌ Concatenar texto de la petición dentro de una consulta. Todo parametrizado.
- ❌ Aceptar el nombre de la columna de ordenamiento desde la petición. Va por el enum
  `CreditSortField`, que es una lista blanca.
- ❌ Enviar el correo dentro de la transacción del `POST /credits`. El requisito es
  explícito: el envío es **independiente y en segundo plano**. Se encola en
  `credit_notifications` y lo procesa un worker aparte.
- ❌ Poner secretos en `application.yml`. Todo por variable de entorno; los valores del YAML
  son solo defaults de desarrollo.
- ❌ Subir el `JWT_SECRET` real al repositorio.
- ❌ Devolver la traza de una excepción al cliente.

---

## 7. Estado del proyecto

Implementado y **verificado contra PostgreSQL 16 real** (no solo con H2):

- Registro de créditos con validación en tres capas → `201`, y `409` ante duplicado reciente.
- Consulta con filtros (nombre, cédula, comercial), ordenamiento (fecha/valor, asc/desc) y
  paginación.
- Resumen agregado en una sola consulta.
- Autenticación JWT: `401` sin token, `401` con credenciales malas, token válido operativo.
- Rate limit por IP: el 6.º intento de login en un minuto devuelve `429`.
- OpenAPI / Swagger UI sirviendo en `/api/swagger-ui.html`.
- Migraciones Flyway aplicadas (v1 y v2), con los 10 registros del anexo.
- Outbox: al registrar un crédito se escribe la fila en `credit_notifications` con estado
  `QUEUED` y destinatario `fyasocialcapital@gmail.com`, en la misma transacción.
- Ordenamiento inyectado (`sortBy=amount;DROP TABLE credits--`) → `200`, ignorado por la
  lista blanca del enum.

- Worker de correo: `NotificationScheduler` (`@Scheduled` cada 15 s) →
  `NotificationDispatchService` → `NotificationSenderPort`. Verificado contra un SMTP real:
  el correo sale, la notificación pasa a `SENT` y, con el servidor caído, acumula 5 intentos
  y termina en `FAILED` sin afectar al crédito.

**Sobre el envío de correos, dos reglas:**

1. **Nunca envuelvas el lote en una única `@Transactional`.** Un fallo en el último correo
   revertiría el estado de los anteriores, que ya salieron de verdad y no se pueden
   "des-enviar"; además mantendría una conexión del pool retenida durante llamadas de red.
2. **La entrega es "al menos una vez".** Si el proceso muere entre el envío y el `markSent`,
   el correo se repite en la siguiente pasada. Es deliberado: un aviso duplicado es mucho
   menos grave que un crédito registrado del que nadie se entera.

**Limitación conocida:** `findPending` no bloquea filas, así que con varias instancias las
dos podrían tomar la misma notificación y enviarla dos veces. Con una sola instancia —el
escenario de esta prueba— no ocurre. La solución sería `SELECT ... FOR UPDATE SKIP LOCKED`.

---

## 8. Contexto de negocio

La API implementa la prueba técnica `GH - CTP - I+D - ET - 01` de Fya Social Capital. Tres
requisitos funcionales: **registro de créditos**, **correo automático en segundo plano** y
**consulta con filtros y ordenamiento**. Los datos semilla son los 10 registros del anexo del
enunciado; la tasa de referencia es **2 % mensual** y los plazos van de 5 a 60 meses.

La tabla de trazabilidad requisito → implementación está en el README.
