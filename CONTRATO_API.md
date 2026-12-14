# Contrato de API — Backend CORPALIV

> **Consumidor:** App Android (Retrofit). **Autor:** equipo Backend.
> **Última actualización:** 2026-12-09

Este documento es la **fuente de verdad** de la API para la app móvil. Reemplaza cualquier ejemplo desactualizado del `README.md`.

## Base URL

- **Emulador (Android Studio):** `http://10.0.2.2:8080`
- **Teléfono físico (misma red Wi-Fi que el PC):** `http://IP_DEL_PC:8080`

> **Solo el puerto `8080` (gateway) está expuesto.** No usar `8081`, `8082` ni `8083`: están cerrados al host y la app no podrá conectarse. **Todo** pasa por el gateway.

## Autenticación

1. Tras `POST /auth/login`, guarda el `token` que llega en la respuesta (SharedPreferences / DataStore).
2. En **toda** llamada protegida agrega el header:

   ```
   Authorization: Bearer <TOKEN>
   ```

3. El token es un **JWT** y **contiene el rol**: `{"sub":"email","role":"EMPRESA","iat":...,"exp":...}`.
4. **Vence 1 hora** después de emitido. Si recibes `401`, vuelve a hacer login.

## Roles

| Rol | Quién es | Puede |
|---|---|---|
| **ADMIN** | Personal de Corpaliv | Todo (catálogo + solicitudes) |
| **EMPRESA** | Empresa que contacta a Corpaliv | Crear/ver solicitudes de alianza; ver catálogo |
| **DONANTE** | Persona que quiere donar | Ver catálogo + enviar/ver postulaciones de donación |
| **VOLUNTARIO** | Persona que quiere ser voluntario | Ver catálogo + enviar/ver postulaciones de voluntariado |

> El rol **ADMIN** no se puede registrar por API: viene de una semilla automática (ver más abajo).

## Matriz de permisos (a través del gateway `:8080`)

| Endpoint | Método | Acceso |
|---|---|---|
| `/auth/register` | POST | **Público** |
| `/auth/login` | POST | **Público** |
| `/auth/forgot-password` | POST | **Público** |
| `/auth/reset-password` | POST | **Público** |
| `/auth/me` | GET | Autenticado (cualquier rol) |
| `/api/productos` | GET | **Público** |
| `/api/productos/{id}` | GET | **Público** |
| `/api/productos` | POST | **ADMIN** |
| `/api/productos/{id}` | PUT / DELETE | **ADMIN** |
| `/api/solicitudes` | GET / POST | **ADMIN / EMPRESA** |
| `/api/solicitudes/{id}` | GET | **ADMIN / EMPRESA** |
| `/api/solicitudes/{id}` | PUT / DELETE | **ADMIN** |
| `/api/postulaciones` | GET / POST | **VOLUNTARIO / DONANTE / ADMIN** |
| `/api/postulaciones/{id}` | GET | **VOLUNTARIO / DONANTE** (solo la suya; si no → 404) / **ADMIN** (todas) |
| `/api/postulaciones/{id}` | PUT | **ADMIN** |

> Público = sin `Authorization`. Autenticado = requiere `Bearer <TOKEN>` válido y no vencido. Si el rol no corresponde → **403**.
>
> 🔎 **Aislamiento por empresa:** un usuario **EMPRESA** solo ve **sus propias** solicitudes (las que tienen su email como `emailContacto`). Al crear una, el backend **fuerza** `emailContacto` al email de su token. **ADMIN** ve todas.
>
> 🔎 **Aislamiento por postulante:** un **VOLUNTARIO/DONANTE** solo ve sus propias postulaciones. El backend **fuerza** `emailContacto` y `tipo` desde el JWT (aunque el cliente envíe otros valores). **ADMIN** ve todas. **EMPRESA** no puede usar este endpoint → 403.

## Códigos de respuesta

| Código | Significado |
|---|---|
| `200 / 201 / 204` | OK |
| `400` | Datos inválidos (ej. código de recuperación incorrecto) |
| `401` | Falta token, o token inválido/vencido → **relogin** |
| `403` | Token válido pero el rol no tiene permiso |
| `404` | El recurso no existe |

---

# Endpoints

## 1. Autenticación (`auth-service`)

### POST `/auth/register` — Público

Body:

```json
{ "email": "empresa@x.cl", "password": "123456", "role": "EMPRESA" }
```

- `role` permitido: `EMPRESA`, `DONANTE`, `VOLUNTARIO`. **`ADMIN` es rechazado.**
- Respuesta (**siempre HTTP 200**; hay que **leer el `message`**):

```json
{ "message": "Usuario registrado exitosamente!" }
```

Posibles mensajes de error (también HTTP 200):

- `"Usuario ya existe!"`
- `"Rol inválido!, Usar EMPRESA, DONANTE O VOLUNTARIO"`
- `"No se puede registrar un usuario con rol ADMIN!"`

### POST `/auth/login` — Público

Body:

```json
{ "email": "empresa@x.cl", "password": "123456" }
```

- **Éxito:**

```json
{ "status": "ok", "token": "eyJhbGciOi..." }
```

- **Fallo (clave errónea):** HTTP 200 con:

```json
{ "status": "error", "token": null }
```

> La app debe chequear **`status == "ok"`**, no solo que el HTTP sea 200.

### GET `/auth/me` — Autenticado

Header: `Authorization: Bearer <TOKEN>`

- **200:**

```json
{ "email": "empresa@x.cl", "role": "EMPRESA" }
```

- **401:**

```json
{ "error": "Token inválido o ausente" }
```

### POST `/auth/forgot-password` — Público

Body:

```json
{ "email": "empresa@x.cl" }
```

- Respuesta (**modo demo**, no hay servidor de correo):

```json
{
  "message": "Si el correo existe, se enviará un código de recuperación.",
  "code": "319182"
}
```

- Si el correo **no existe**, responde el mismo `message` **sin `code`**.
- En producción el `code` **no** se devuelve en la respuesta: se envía por correo.

### POST `/auth/reset-password` — Público

Body:

```json
{ "email": "empresa@x.cl", "code": "319182", "newPassword": "nueva123" }
```

- **200:** `{"message":"Contraseña actualizada exitosamente"}`
- **400:** `{"error":"Código inválido o expirado"}`

El `code` es de **6 dígitos**, vence a los **15 minutos** y es de **un solo uso**.

**Flujo en la app:**

1. Pantalla "¿Olvidaste tu contraseña?" → pide email → `POST /auth/forgot-password`.
2. Pantalla "Ingresa el código" → pide código + nueva contraseña → `POST /auth/reset-password`.
3. Si responde 200 → volver al login con la nueva contraseña.

---

## 2. Solicitudes de alianza (`alianza-service`)

| Método | Ruta | Acceso | Body |
|---|---|---|---|
| GET | `/api/solicitudes` | ADMIN (todas) / EMPRESA (solo las suyas) | — |
| GET | `/api/solicitudes/{id}` | ADMIN / EMPRESA (solo si es suya; si no → 404) | — |
| POST | `/api/solicitudes` | ADMIN / EMPRESA | sí |
| PUT | `/api/solicitudes/{id}` | **ADMIN** | sí |
| DELETE | `/api/solicitudes/{id}` | **ADMIN** | — |

Body `POST` (nombres exactos):

```json
{
  "nombreEmpresa": "Fundación Inclusiva Chile",
  "emailContacto": "contacto@fundacion.cl",
  "telefono": "+56912345678",
  "cantidadTrabajadores": 45,
  "fechaReunion": "2026-12-15",
  "requiereCapacitacion": true,
  "aceptaTerminos": true
}
```

- El `estado` parte como `"PENDIENTE"` por defecto.
- En `PUT` se puede enviar el objeto completo incluyendo `"estado"` (ej. `"APROBADA"`, `"RECHAZADA"`).
- **Si el usuario es EMPRESA**, el backend **ignora** el `emailContacto` del body y usa el email del token: la solicitud queda siempre a su nombre y solo él la ve.

---

## 3. Postulaciones de voluntariado / donación (`alianza-service`)

| Método | Ruta | Acceso | Body |
|---|---|---|---|
| GET | `/api/postulaciones` | ADMIN (todas) / VOLUNTARIO y DONANTE (solo las suyas) | — |
| GET | `/api/postulaciones/{id}` | ADMIN / VOLUNTARIO o DONANTE (solo si es suya; si no → 404) | — |
| POST | `/api/postulaciones` | VOLUNTARIO / DONANTE / ADMIN | sí |
| PUT | `/api/postulaciones/{id}` | **ADMIN** | `{"estado":"APROBADA"}` |

Body `POST` (nombres exactos):

```json
{
  "nombre": "Juan Pérez",
  "emailContacto": "voluntario@x.cl",
  "telefono": "+56912345678",
  "cantidad": 1,
  "fechaDisponible": "2026-12-20",
  "requiereOrientacion": true,
  "aceptaTerminos": true,
  "tipo": "VOLUNTARIO"
}
```

- `emailContacto` y `tipo` **se ignoran del body**: se toman del JWT (`sub` y `role`).
- El `estado` parte como `"PENDIENTE"` por defecto.
- Respuesta `201` con el objeto creado (incluye `id`).
- `PUT /api/postulaciones/{id}` cambia **solo** el `estado`; admite `PENDIENTE`, `APROBADA` o `RECHAZADA` (sin distinción de mayúsculas). Otros valores → `400`. Solo **ADMIN**.
- Esta es la ruta que debe usar la app para el formulario de **VOLUNTARIO/DONANTE**. El formulario de **EMPRESA** sigue usando `/api/solicitudes`.

## 4. Catálogo de productos (`catalogo-service`)

| Método | Ruta | Acceso |
|---|---|---|
| GET | `/api/productos` | **Público** |
| GET | `/api/productos?soloActivos=true` | **Público** |
| GET | `/api/productos/{id}` | **Público** |
| POST | `/api/productos` | **ADMIN** |
| PUT | `/api/productos/{id}` | **ADMIN** |
| DELETE | `/api/productos/{id}` | **ADMIN** |

Body `POST` (**¡nombres exactos!** — si usas `nombre`, `precio`, `stock`, etc., da error):

```json
{
  "nombreProducto": "Pulsera Trenzada Inclusiva",
  "descripcionProducto": "Elaborada en talleres de CORPALIV",
  "precioProducto": 3500.0,
  "stockProducto": 30,
  "categoriaProducto": "ARTESANIA",
  "activo": true
}
```

- El `id` del producto se llama **`productoId`** en las respuestas.

---

## Usuario ADMIN semilla (para pruebas)

- **Email:** `admin@corpaliv.cl`
- **Password:** `admin123`
- Se crea automáticamente al arrancar `auth-service` si no existe (`AdminSeeder`).

## Ejemplos rápidos (curl)

```bash
# Login
curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@corpaliv.cl","password":"admin123"}'

# Perfil (reemplaza <TOKEN>)
curl -s http://localhost:8080/auth/me -H "Authorization: Bearer <TOKEN>"

# Catálogo público (sin token)
curl -s http://localhost:8080/api/productos

# Postulación como VOLUNTARIO (token de un usuario VOLUNTARIO)
curl -s -X POST http://localhost:8080/api/postulaciones \
  -H "Authorization: Bearer <TOKEN_VOLUNTARIO>" \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Juan Pérez","emailContacto":"ignorado@x.cl","telefono":"912345678",
       "cantidad":1,"fechaDisponible":"2026-12-20","requiereOrientacion":true,
       "aceptaTerminos":true,"tipo":"ADMIN"}'
```

## Notas para la app

- Configura Retrofit con un **Interceptor** que agregue `Authorization: Bearer <token>` a todas las peticiones **excepto** login/register/recuperación.
- Un `Interceptor` de `Authenticator`/response puede detectar `401` y forzar relogin.
- `usesCleartextTraffic="true"` en `AndroidManifest.xml` es obligatorio (HTTP sin TLS en desarrollo).
