# Despliegue

Guía para poner la API en producción y generar el APK que la consume.

**Orden obligatorio:** base de datos → backend → APK. El APK lleva la URL del backend
compilada dentro, así que necesitas la URL de Render antes de generarlo.

---

## 1. Base de datos en Supabase

1. Crea un proyecto en [supabase.com](https://supabase.com) (plan gratuito).
   Guarda la contraseña de la base de datos: **solo se muestra al crearla**.
2. Ve a **Project Settings → Database → Connection string → JDBC**.
3. Elige la pestaña **Session pooler**.

### ⚠️ Usa el pooler, no la conexión directa

Este es el error que hace perder una tarde entera. La conexión directa de Supabase
(`db.<ref>.supabase.co`) **solo resuelve por IPv6**, y Render sale a internet por IPv4. El
despliegue falla con `network is unreachable` o un timeout, y nada en el mensaje sugiere que
el problema es el protocolo.

Y entre los dos pooler, elige **Session** (puerto `5432`), no Transaction (`6543`):
**Flyway necesita advisory locks de PostgreSQL para no aplicar dos veces la misma migración**,
y el modo transaction no los soporta.

### Valores para Render

```
DB_URL       jdbc:postgresql://aws-0-<region>.pooler.supabase.com:5432/postgres?sslmode=require
DB_USERNAME  postgres.<project-ref>
DB_PASSWORD  <la contraseña del proyecto>
```

`<project-ref>` es el identificador del proyecto (lo ves en la URL del panel). Fíjate en que
el usuario del pooler lleva **el punto y la referencia**: `postgres.abcdefghij`, no `postgres`.

No hay que crear tablas: **Flyway las crea en el primer arranque**, junto con los usuarios y
los 10 créditos del anexo.

> **Alternativas igual de rápidas:** [Neon](https://neon.tech) (soporta IPv4 directamente, sin
> el lío del pooler) o el PostgreSQL del propio Render (más simple aún, pero en plan gratuito
> **caduca a los 30 días** y se borra).

---

## 2. Backend en Render

1. Sube este repositorio a GitHub.
2. En [render.com](https://render.com) → **New → Blueprint** → conecta el repositorio.
   Render detecta [`render.yaml`](render.yaml) y preconfigura el servicio.
3. Rellena las variables marcadas como *secret* (Environment):

| Variable | Valor |
|---|---|
| `DB_URL` | La cadena JDBC del pooler |
| `DB_USERNAME` | `postgres.<project-ref>` |
| `DB_PASSWORD` | La contraseña de Supabase |
| `MAIL_HOST` | `smtp-relay.brevo.com` |
| `MAIL_PORT` | `2525` |
| `MAIL_USERNAME` | El login que da Brevo (`<id>@smtp-brevo.com`, **no** tu correo) |
| `MAIL_PASSWORD` | La clave SMTP de Brevo (`xsmtpsib-...`) |
| `MAIL_FROM` | Un remitente **verificado** en Brevo |

`JWT_SECRET` lo genera Render solo (`generateValue: true`) y lo conserva entre despliegues.

### ⚠️ Render bloquea los puertos SMTP habituales

El segundo error que hace perder una tarde. En el plan gratuito, Render **no deja salir tráfico
por los puertos 25, 465 ni 587**, que son los tres que documenta cualquier proveedor de correo.
Gmail con una contraseña de aplicación funciona perfectamente desde tu máquina y falla en
Render, y el mensaje no dice nada de puertos:

```
MailConnectException: Couldn't connect to host, port: smtp.gmail.com, 587; timeout 10000;
nested exception is: java.net.SocketTimeoutException: Connect timed out
```

Fíjate en **`Connect timed out`**, no `authentication failed`: la conexión TCP nunca llega a
establecerse. Si el error hablara de autenticación, el problema serían las credenciales; si
habla de timeout, es la red.

La salida es un proveedor que ofrezca un puerto alternativo. **Brevo escucha en el 2525**, que
Render no bloquea, y su plan gratuito entrega 300 correos al día. El panel de Brevo muestra
el 587 por defecto: hay que cambiarlo a mano.

Dos detalles de Brevo que no son evidentes:

- El **login no es tu correo**, es un identificador propio con la forma `<id>@smtp-brevo.com`.
- Hay que **verificar el remitente** en *Remitentes* antes del primer envío. Si no, la conexión
  se establece pero el envío se rechaza, que es un fallo distinto y con otro mensaje.

Cambiar de proveedor es solo cuestión de variables de entorno: el envío está detrás de
`NotificationSenderPort`, así que ni el dominio ni los casos de uso se enteran.

> Alternativas con puerto no bloqueado: [Resend](https://resend.com) (2465) o
> [Mailgun](https://mailgun.com) (2525). La API HTTP de cualquiera de ellos también sirve y
> esquiva el problema por completo, a cambio de escribir otro adaptador del puerto de salida.

4. **Deploy**. El primer build tarda unos 5 minutos (compila Maven dentro de Docker).

Cuando termine tendrás una URL tipo `https://onestep-credit-api.onrender.com`.
Compruébala:

```bash
curl https://onestep-credit-api.onrender.com/api/actuator/health
# {"status":"UP"}
```

Swagger queda en `https://<tu-url>/api/swagger-ui.html`.

### El plan gratuito duerme

Render apaga los servicios gratuitos tras **15 minutos sin tráfico**. Dos consecuencias
reales, no teóricas:

- **La primera petición tarda ~50 segundos** mientras el contenedor vuelve a arrancar. Por eso
  el APK está configurado con `EXPO_PUBLIC_API_TIMEOUT=60000`; con los 15 s por defecto, el
  primer login de una demostración fallaría siempre.
- **Mientras duerme, el cron no corre.** Los correos encolados salen cuando el servicio
  despierta. No se pierde ninguno —para eso está la cola— pero se retrasan.

Si vas a enseñarlo en vivo, abre la URL del health check un minuto antes para despertarlo.

---

## 3. APK del frontend

En el repositorio del frontend:

1. Pon la URL real de Render en `eas.json`, en los perfiles `preview` y `production`
   (sustituye `https://onestep-credit-api.onrender.com/api`; **debe terminar en `/api`**).

2. Asocia el proyecto con Expo:

```bash
npm install -g eas-cli
eas login
eas init          # escribe el projectId real en app.json
```

3. Genera el APK:

```bash
eas build --platform android --profile preview
```

EAS devuelve un enlace de descarga al terminar (15–20 min la primera vez).

### Tres perfiles, tres propósitos

| Perfil | Qué produce | Cuándo usarlo |
|---|---|---|
| `demo` | APK con datos en memoria | Enseñar la app sin depender de la red ni del arranque en frío |
| `preview` | APK contra el backend real | La prueba de integración completa |
| `production` | AAB contra el backend real | El entregable para Google Play |

El perfil `demo` es el más práctico para que un evaluador pruebe la interfaz en 30 segundos:
no necesita conexión, no espera a que Render despierte, y lleva los 10 registros del anexo.

---

## 4. Comprobación final

Con el APK `preview` instalado:

1. Login con `comercial@fya.com` / `Fya2025*`.
2. La lista debe mostrar los 10 créditos del anexo (vienen de Supabase, no del mock).
3. Registra un crédito → aparece arriba con la etiqueta **"Correo en cola"**.
4. Espera ~15 s y desliza para refrescar → pasa a **"Correo enviado"**.
5. Revisa `fyasocialcapital@gmail.com`: el correo está ahí.

Si el paso 1 falla con error de red, casi siempre es el arranque en frío: espera un minuto y
reintenta.

---

## Notas de seguridad para producción

Lo que está bien para una prueba técnica y habría que cambiar en un despliegue real:

- **Las credenciales de demostración** (`comercial@fya.com` / `Fya2025*`) vienen en la
  migración `V2__seed_data.sql`. Bórralas o cambia las contraseñas.
- **CORS está abierto** (`allowedOriginPatterns: *`) porque el cliente es una app móvil sin
  origen web estable. Con un frontend web, restringir a su dominio.
- **El rate limit vive en memoria**, así que sirve para una instancia. Con varias réplicas
  cada una contaría por su cuenta; habría que mover el contador a Redis.
- **`findPending` no bloquea filas.** Con varias instancias, dos podrían tomar la misma
  notificación y enviar el correo dos veces. Se resuelve con
  `SELECT ... FOR UPDATE SKIP LOCKED`.
