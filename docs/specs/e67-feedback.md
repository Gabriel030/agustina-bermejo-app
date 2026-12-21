# E67 — Feedback desde cualquier pantalla, visible solo para el dueño de la plataforma

> Spec técnica y funcional. Issue [#2541](https://github.com/Gabriel030/agustina-bermejo-app/issues/2541). Sesión `e67-feedback-spec`, 21-dic-2026.
> Relevado contra `origin/develop` (`ed905b2b`). Migraciones: bloque **V630–V634** reservado en #2535.
> **Dependencia:** la arquitectura central de E68 (#2542). Al momento de escribir esto `docs/specs/e68-backoffice-plataforma.md` no está en `develop` ni hay PR abierto: todo lo que depende de E68 está marcado **[dep. E68]** y apoya en lo que ya existe (ADR 0005: panel central E56, credencial por instituto, latido). Al aparecer la spec de E68 se revisa la sección 4.3 y la 5.4.
> Mockups: ver la sección 9 (Artifact interactivo, revisado por `ux-advisor`).

## 1. Qué se pide y qué no

**Pedido del dueño (21-dic):** una etiqueta horizontal «Feedback» pegada a un borde de todas las pantallas. Al tocarla se abre un formulario con título, detalle, adjunto de imagen con tope de tamaño y la pregunta «¿es sobre esta pantalla?», que guarda la ruta y el nombre de la pantalla. Solo lo ve el rol supremo de la plataforma (`PLATFORM_ADMIN`); no lo ve ningún rol del instituto, ni el Director.

**Alcance de E67:** capturar, entregar a la central y mostrarle al dueño una bandeja con moderación mínima.

**Fuera de alcance:** chat o conversación con el usuario, votos, roadmap público, adjuntos que no sean imagen, un buzón para los roles del instituto, traducción automática.

## 2. Relevamiento (lo que existe hoy)

### 2.1 Shell y layout común

- `frontend/src/layouts/RoleShell.jsx` es la estructura de **todos** los roles con sesión: `TopNav` o `Sidebar`, `TopHeader`, `SystemBar`, `LegalNoticeBanner`, `<main id="main-content">` y, debajo, `VersionLabel` (solo Director). Los siete layouts de rol (`AlumnoLayout` … `PlatformLayout`) lo envuelven; `AppRouter` también lo usa para las rutas compartidas (`SharedRoutesLayout`) y para el modo sin conexión (`OfflineShellRoutes`).
- Fuera de `RoleShell`: `PublicLayout` (login, registro, recuperar contraseña, activar cuenta, legales `/legal/*`, verificación de certificados, baja de comunicaciones, `/no-autorizado`), `RolePicker` y los tres *gates* que reemplazan al contenido (`PasswordChangeGate`, `GuardianGate`, `FirstLoginConsentGate`).
- Móvil: **no hay barra de pestañas inferior**; el menú es un cajón (`MobileMenu`). El borde inferior solo lo ocupan `StickyActionBar` (dentro de `<main>`, a ancho completo en <768 px, respeta la safe-area) y el `Toaster` (fijo abajo a la derecha, 356 px; en <600 px ocupa casi todo el ancho).
- `main` ya hace scroll propio (`overflow-y-auto`, `scroll-pb-32`): el shell mide exactamente el viewport (`h-screen`).

**Conclusión:** el único lugar común a todas las pantallas autenticadas es `RoleShell`. La etiqueta se monta ahí, **en el flujo** (un riel vertical a la derecha de `<main>`), no como elemento flotante superpuesto.

### 2.2 Cómo se identifica hoy una pantalla

| Fuente | Qué da | Límite |
|---|---|---|
| `routes/featureRoutes.jsx` → `FEATURE_ROUTES` (23 features) → `PUBLIC_ROUTES`, `SHARED_ROUTES`, `ROLE_ROUTES` | `path` con parámetros (`alumnos/:id`), `roles`, `element`, y en ~170 de ~195 entradas `trail` (`[['Institutos','institutos'],['Detalle']]`) | Los `path` de rol son relativos (`/{rol}/` + path); las rutas con `Navigate` son redirecciones, no pantallas |
| `routes/roleMenu.js` → `pageLabels()` (`slug → etiqueta`) y `routes/menuAccess.js` → `pageLabel(slug)` | Nombre visible de las pantallas de menú | Solo cubre pantallas de menú, no los detalles |
| `routes/__snapshots__/routeTable.test.jsx.snap` | Tabla `ámbito\|roles\|path\|Componente` ordenada, congelada en un snapshot | Es un guardia de regresión, no un registro consumible en runtime: no tiene nombre humano |
| `routes/screenPermissions.json` | `slug → códigos de permiso` | No sirve para nombres |
| `hooks/useBreadcrumb` + `composeMenuTrail` | Migas «Grupo > Pantalla > Detalle» | Dependen de datos cargados (el detalle puede incluir un nombre de persona): **no se usan** como nombre de pantalla |

**No existe un registro confiable ruta → nombre de pantalla.** Hay un `routeTable` con snapshot, pero sin nombre y sin forma de consultarlo en runtime. Tampoco hay una lista a mano (y no se crea).

### 2.3 Monitoreo del cliente

`frontend/src/lib/monitoring/` solo reenvía a Sentry (`startClientErrorMonitoring`, `scrubClientEvent`, `maskSensitiveText`, `clientEventThrottle`; tope 20 eventos por sesión). `lib/reportClientError.js` llama al *reporter* configurado y **no guarda nada localmente**: con `SENTRY_DSN` vacío (por ejemplo en DEV) no hay historial. Para «últimos errores» hace falta un buffer propio (ver 3.4). `scrubClientEvent` ya define qué mensajes de error son seguros (`KNOWN_MESSAGE_FORMS`; el resto se reemplaza por `[mensaje omitido]`) y se reusa tal cual.

### 2.4 Subida de imágenes existente

- Backend: `shared/storage/FileStorageService` (JPEG y PNG para avatar; PDF/JPEG/PNG para comprobantes), tipo **real por contenido** con `UploadedFileSignature` (firma mágica; hoy es *package-private*), nombre generado con UUID (nunca el del usuario), `spring.servlet.multipart.max-file-size=5MB` y `max-request-size=10MB`, `UnsupportedFileTypeException`.
- Frontend: `components/ReceiptDropzone.jsx` (zona de carga, tamaño, «Quitar») y la validación de `lib/bankTransferReceipt.js`.
- **Desajuste a resolver:** «5 MB por imagen y 3 imágenes» sumarían 15 MB, pero el tope de pedido multipart es 10 MB. Se define **tope por feedback = 10 MB en total** (coincide con el límite existente, no se toca la configuración global) y 5 MB por imagen. Con compresión en el cliente (3.5) una captura típica pesa 0,3–1 MB.

### 2.5 Infraestructura separada por instituto (ADR 0005, E56)

- Cada instituto tiene su app, su base y su dominio. La **misma base de código** corre en tres modos: instituto (normal), `app.platform.panel.enabled` (central) y `app.platform.panel-client.enabled` (la instalación consulta a la central).
- **Sentido de la conexión:** el instituto llama a la central (`PanelHeartbeatClient`, `POST /platform-sync/heartbeat`, cabecera `X-Institute-Credential`, HTTPS obligatorio, cada 300 s); **la central nunca llama al instituto** (sin puertos abiertos). El feedback sigue el mismo sentido.
- Seguridad HTTP (`SecurityConfig`): `/platform/**` exige `ROLE_PLATFORM_ADMIN`; todo lo demás autenticado **excluye** a `PLATFORM_ADMIN` (`authenticatedExceptPlatformAdmin`). `/platform-sync/heartbeat` es `permitAll` con credencial propia y tope por IP.
- Eventos: ADR 0003 (outbox de Spring Modulith, reintento cada 5 min con tope de 100 intentos, dead-letter con replay manual). Sirve para eventos de dominio livianos, **no** para binarios ni para un reintento con espera creciente (ver 5.3).
- Rate limit: `RequestRateLimitFilter` + `KeyedRateLimiter` (Bucket4j, en memoria por instancia; `user-write` 120/min por usuario).
- El rol `PLATFORM_ADMIN` **no se asigna desde la app del instituto** y no accede a datos de alumnos (D-484, ADR 0005). Consecuencia importante para esta spec: la bandeja vive **solo en la central**.

## 3. Captura en el frontend

### 3.1 Registro de pantallas derivado de la tabla de rutas

Nuevo `frontend/src/routes/screenRegistry.js` (sin lista manual). Se construye una vez al cargar a partir de `PUBLIC_ROUTES`, `SHARED_ROUTES` y `ROLE_ROUTES` (las mismas fuentes que `AppRouter`):

```js
export function buildScreenRegistry({ publicRoutes, sharedRoutes, roleRoutes, labels }) {
  const entries = [
    ...sharedRoutes.map((route) => toEntry(route, null)),
    ...roleRoutes.flatMap((route) => route.roles.map((role) => toEntry(route, role))),
  ].filter((entry) => !entry.redirect)
  return entries
}

export function detectScreen(pathname, registry) {
  const matches = registry
    .map((entry) => ({ entry, match: matchPath({ path: entry.pattern, end: true }, pathname) }))
    .filter(({ match }) => match)
  matches.sort((a, b) => a.entry.paramCount - b.entry.paramCount)
  return matches[0]?.entry ?? null
}
```

Cada entrada es `{ pattern, name, section, roleBase, paramCount, redirect }`:

- `pattern`: `/{rol}/{path}` para rutas de rol y `path` tal cual para compartidas; **con los parámetros sin resolver** (`/director/alumnos/:id/descuentos/nuevo`). Es lo único que se envía como «ruta»: nunca `location.pathname`, `search` ni `hash`.
- `name`: `trail` unido con « › » (`Institutos › Detalle`); si no hay `trail`, `pageLabels()[slug]`; si tampoco, `null`.
- `section`: etiqueta del grupo de menú (`composeMenuTrail` sobre el menú del rol, sin datos de detalle).
- `redirect`: el `element` es un `Navigate` (se descarta: no es pantalla).
- Se prefiere la coincidencia con **menos parámetros** (`alumnos/nuevo` gana a `alumnos/:id`).
- Si no hay coincidencia o `name` es `null`, el formulario dice «No pudimos detectar la pantalla», fuerza «No» y no manda ruta.

**Guardia anti-deriva** (reemplaza el mantenimiento a mano): `screenRegistry.test.jsx` recorre todas las rutas y falla si una ruta de pantalla no tiene `name`; la lista de excepciones vive en una deuda declarada (patrón `guardDebt` del repo) con tope que solo baja. El snapshot de `routeTable` sigue como está.

Privacidad de la ruta: al ser el *patrón* (no la URL real) no hay ids, DNI ni nombres; los parámetros de query no se envían.

### 3.2 Contexto adicional (lista cerrada, la arma el cliente y el servidor revalida)

| Dato | Origen | Nota |
|---|---|---|
| Rol activo | `useActiveRole().roleBase` | El servidor valida que el usuario lo tenga |
| Instituto, ambiente, versión del backend | **Los pone el servidor** (config de la instalación + `info.app.*`) | No se confía en el cliente |
| Versión de la app | `import.meta.env.VITE_BUILD_VERSION` + sha | Se manda para detectar PWA desactualizada |
| Tamaño de pantalla y densidad | `innerWidth × innerHeight`, `devicePixelRatio` | Redondeado a múltiplos de 10 |
| PWA o navegador | `matchMedia('(display-mode: standalone)')` / `navigator.standalone` (ya usado en `pwa/installPromptStore.js`) | Booleano |
| Modo claro / oscuro | atributo `data-theme` | |
| Conexión | `useOnlineStatus` | Booleano |
| Últimos 5 errores del cliente | buffer nuevo (3.4) | Solo forma depurada |
| Navegador y SO | `navigator.userAgentData` si existe, si no `userAgent` recortado a familia y versión mayor | Sin huella detallada |

**NO se captura:** nombre, mail, DNI, teléfono, id de persona, `location` real, query string, valores de campos de formularios, contenido del DOM, `localStorage`/`sessionStorage`, tokens, cookies, notas, datos de otros alumnos, el historial de navegación.

### 3.3 Qué se le avisa al usuario (privacidad)

Dentro del formulario, un bloque plegado «Qué se envía» (abierto la primera vez) con la lista del 3.2 en lenguaje llano, y una línea fija arriba del botón Enviar: «Lo ve solo el equipo de la plataforma, no la dirección de tu instituto». Junto al adjunto: «Si la imagen muestra datos de alumnos o de otras personas, taparlos antes de enviar o no la adjuntes». El usuario puede ver exactamente el contexto que se mandará (lectura, sin editar).

### 3.4 Buffer de errores recientes

`frontend/src/lib/monitoring/recentClientErrors.js`: anillo de 5 elementos en memoria (no persiste en disco). `reportClientError` lo alimenta **antes** de llamar al *reporter* (funciona aunque Sentry esté apagado). Cada elemento guarda solo `{ at, scope, name, message, status, code, requestId }` donde `message` pasa por la misma regla que `scrubClientEvent` (`KNOWN_MESSAGE_FORMS`; otra cosa → `[mensaje omitido]`) y `maskSensitiveText`. Se exporta una función `snapshotRecentErrors()`; sin stack.

### 3.5 Adjuntos en el cliente

- Hasta **3 imágenes**, **5 MB cada una** y **10 MB en total** (valores que lee de `GET /me/feedback-config`, para no duplicarlos).
- Tipo real por contenido: leer los primeros bytes (JPEG `FF D8 FF`, PNG `89 50 4E 47…`), no la extensión ni el `type` declarado; el servidor repite la verificación.
- **Compresión y limpieza:** se redibuja en un `canvas` (lado mayor ≤ 2048 px) y se exporta JPEG (calidad 0,8) o PNG si tiene transparencia; el redibujado **elimina EXIF** (ubicación, dispositivo).
- Reusa `ReceiptDropzone` para elegir/quitar (con `accept=".jpg,.jpeg,.png"`, `title`, `hint` propios) y la utilidad de tamaño de `bankTransferReceipt.js`; se agrega `lib/feedbackImages.js` (firma + canvas).
- WebP, HEIC, GIF y SVG se rechazan con mensaje claro (el SVG por ejecutable; el resto porque el servidor solo valida firma de JPEG/PNG). iOS entrega HEIC desde la galería: el canvas lo convierte si el navegador lo decodifica; si no, error «Formato no admitido».
- **Captura de pantalla opcional** (rebanada 7): «Sacar captura» dibuja la pantalla con `html-to-image` (carga diferida, solo al tocarla), **oculta la propia etiqueta y el diálogo**, y abre una vista previa con herramienta «Tapar» (rectángulos opacos) antes de adjuntarla. No se saca ninguna captura automática. En móvil, donde no se puede capturar fielmente, queda «Adjuntar desde la galería».

### 3.6 Estados del formulario

`reposo` → `editando` → `enviando` → `éxito` (cierra, aviso «Gracias, lo recibimos») | `error` (conserva todo lo escrito, botón «Reintentar») | `sin conexión` (el texto queda solo en memoria mientras el formulario siga abierto, sin guardarse en el dispositivo porque puede ser compartido; el botón Enviar se deshabilita con aviso y se rehabilita al volver la red). No hay cola offline en v1: el servidor encola lo que entra, no el navegador.

## 4. Dónde se guarda y quién lo ve

### 4.1 Principio

> El feedback **se guarda en la instancia del instituto, sin ninguna ruta de lectura para sus roles**, se entrega a la central y **solo se lee en la central**, bajo `/platform/**`.

Así el Director/ADMIN del instituto no puede verlo: no existe un `GET` que lo devuelva en la app del instituto, y la central es otra app, otra base y otro dominio en la que los roles del instituto no tienen cuenta.

### 4.2 En la instancia del instituto

Tabla propia que hace de bandeja de salida (*outbox*):

```sql
create table feedback_submission (
    id uuid primary key,
    submitted_by_person_id bigint not null references person (id),
    active_role varchar(30) not null,
    title varchar(120) not null,
    detail varchar(4000) not null,
    about_screen boolean not null,
    screen_pattern varchar(200),
    screen_name varchar(160),
    client_context jsonb not null,
    recent_errors jsonb not null,
    status varchar(12) not null,
    attempts integer not null default 0,
    next_attempt_at timestamptz not null,
    last_error_code varchar(40),
    created_at timestamptz not null,
    sent_at timestamptz,
    resolved_at timestamptz,
    resolution_notified_at timestamptz,
    purged_at timestamptz,
    constraint feedback_submission_status check (status in ('PENDING', 'SENT', 'REJECTED', 'EXPIRED'))
);
create index feedback_submission_due on feedback_submission (status, next_attempt_at) where status = 'PENDING';
create index feedback_submission_person on feedback_submission (submitted_by_person_id, created_at desc);

create table feedback_attachment (
    id uuid primary key,
    submission_id uuid not null references feedback_submission (id) on delete cascade,
    position smallint not null check (position between 1 and 3),
    storage_path varchar(255) not null,
    content_type varchar(20) not null,
    size_bytes integer not null,
    sha256 char(64) not null,
    unique (submission_id, position)
);
```

Migraciones: **V630** `feedback_submission`, **V631** `feedback_attachment`. Los archivos van bajo `uploads/feedback/{submissionId}/` con nombre UUID y extensión derivada del tipo real. Se agrega a `FileStorageService` un `storeFeedbackImage` que reusa la validación de firma (la clase `UploadedFileSignature` sigue privada: el método público es el único punto de entrada).

El usuario que envía **no puede leerlo después** (v1). La única lectura propia es la notificación de resuelto (6.2), que no incluye texto del dueño.

### 4.3 Permiso exclusivo de `PLATFORM_ADMIN`

| Acción | Endpoint | Quién | Cómo se hace cumplir |
|---|---|---|---|
| Enviar feedback | `POST /feedback` (instituto) | Cualquier usuario autenticado **que no sea** `PLATFORM_ADMIN` | Cae en `anyRequest().access(authenticatedExceptPlatformAdmin)`; sin permiso de la grilla (no lo gobierna el Director) |
| Leer config | `GET /me/feedback-config` | Ídem | Ídem |
| Recibir feedback | `POST /platform-sync/feedback` (central) | La instalación, con `X-Institute-Credential` | `permitAll` + credencial por instituto + tope por IP y por instituto |
| Leer, cambiar estado, notar, exportar | `/platform/feedback/**` (central) | `PLATFORM_ADMIN` | `/platform/**` ya exige `ROLE_PLATFORM_ADMIN`; controllers con `@ConditionalOnProperty(app.platform.panel.enabled)` |

Salvaguardas que se verifican con tests (sección 8): en el contrato OpenAPI **no hay ningún `GET`/`PUT`/`PATCH`/`DELETE` con «feedback» en el path fuera de `/platform/feedback/**`**; el Director recibe 403 en `/platform/feedback`; el `audit_log` y los logs no incluyen título ni detalle (solo el id); los dumps/exportaciones del instituto no incluyen la tabla (no hay endpoint de exportación genérico de tablas; se deja asentado en el test).

### 4.4 En la central **[dep. E68]**

La central es la misma base de código en modo `panel`. Sus tablas las crea el mismo Flyway (cada instalación tiene todas las tablas, las que no usa quedan vacías):

```sql
create table platform_feedback (
    id uuid primary key,
    institute_id bigint not null references platform_institute (id),
    external_id uuid not null,
    environment varchar(10) not null,
    active_role varchar(30) not null,
    reporter_ref char(16) not null,
    title varchar(120) not null,
    detail varchar(4000) not null,
    about_screen boolean not null,
    screen_pattern varchar(200),
    screen_name varchar(160),
    client_context jsonb not null,
    recent_errors jsonb not null,
    app_version varchar(40),
    backend_version varchar(40),
    status varchar(10) not null default 'NEW',
    submitted_at timestamptz not null,
    received_at timestamptz not null,
    status_changed_at timestamptz,
    unique (institute_id, external_id),
    constraint platform_feedback_status check (status in ('NEW', 'SEEN', 'RESOLVED'))
);
create index platform_feedback_inbox on platform_feedback (status, submitted_at desc);
create index platform_feedback_filters on platform_feedback (institute_id, environment, active_role, screen_pattern);

create table platform_feedback_attachment (
    id uuid primary key,
    feedback_id uuid not null references platform_feedback (id) on delete cascade,
    position smallint not null check (position between 1 and 3),
    storage_path varchar(255) not null,
    content_type varchar(20) not null,
    size_bytes integer not null,
    sha256 char(64) not null,
    unique (feedback_id, position)
);

create table platform_feedback_note (
    id uuid primary key,
    feedback_id uuid not null references platform_feedback (id) on delete cascade,
    author_person_id bigint not null,
    body varchar(1000) not null,
    created_at timestamptz not null
);
```

Migraciones: **V632** `platform_feedback`, **V633** `platform_feedback_attachment`, **V634** `platform_feedback_note`. Con eso el bloque V630–V634 queda **agotado**; si E68 o la rebanada de resolución necesitan más, se piden en #2535.

- `institute_id` sale de la **credencial**, nunca del cuerpo.
- `environment` (`dev`/`prod`) lo informa la instalación desde una propiedad nueva `app.environment` (variable `APP_ENVIRONMENT`, default `prod`). **[dep. E68]**: E68 muestra métricas «eligiendo ambiente (dev o prod) e instituto»; si E68 ya define la identidad del ambiente (por ejemplo un campo en `platform_institute` o en el latido), se usa esa y esta propiedad se descarta.
- `reporter_ref` = primeros 16 hex de `HMAC-SHA256(personId, sal-de-la-instalación)`: permite ver «tres reportes del mismo usuario» sin saber quién es. La sal es una propiedad de la instalación (`FEEDBACK_REPORTER_SALT`), no sale de ella.
- La central **no** guarda `person_id` ni nombre ni mail del remitente (ver pregunta 2).
- La instancia central también tiene la tabla `feedback_submission` (vacía): no hay envío desde el `PlatformLayout` (ver 7).

## 5. Entrega, reintentos y antispam

### 5.1 Contrato mínimo de entrega **[dep. E68]**

Se propone una sola interfaz, compatible con lo que ya hay (mismo sentido, misma credencial, mismo cliente HTTP seguro que `PanelHeartbeatClient`):

```http
POST /platform-sync/feedback
X-Institute-Credential: <credencial del instituto>
Idempotency-Key: 8f1d2c3e-0b7a-4c41-9d52-6a3b8e0c4f11
Content-Type: multipart/form-data

meta (application/json)
image1, image2, image3 (image/jpeg | image/png, opcionales)
```

```json
{
  "externalId": "8f1d2c3e-0b7a-4c41-9d52-6a3b8e0c4f11",
  "submittedAt": "2026-12-21T14:03:11Z",
  "environment": "prod",
  "activeRole": "docente",
  "reporterRef": "a91c07d2e44b8f10",
  "title": "No puedo cargar la nota",
  "detail": "Al tocar Guardar se queda cargando.",
  "aboutScreen": true,
  "screenPattern": "/docente/comisiones/:id/notas",
  "screenName": "Notas de la comisión",
  "appVersion": "53.0.1",
  "backendVersion": "53.0.1",
  "clientContext": { "viewport": "390x840", "dpr": 3, "pwa": true, "theme": "dark", "online": true, "browser": "Chrome 131" },
  "recentErrors": [{ "at": "2026-12-21T14:02:50Z", "scope": "screen", "name": "ApiError", "message": "ApiError status=500 code=GRADE_SAVE_FAILED", "requestId": "…" }]
}
```

Respuestas: `201` (guardado), `200` (ya recibido: idempotente por `(institute_id, externalId)`), `400/413/415/422` (rechazo definitivo), `401/403` (credencial inválida o revocada), `429` (tope; trae `Retry-After`), `5xx`/red (reintentable). La central **revalida todo**: firma real de las imágenes, tamaños, longitudes, lista cerrada de claves de `clientContext`, y descarta lo que sobre.

### 5.2 Envío desde el instituto

`POST /feedback` (multipart `meta` + `images[]`) valida, guarda `feedback_submission` + adjuntos en **una transacción** y responde `201 {id, status:"PENDING"}` **sin esperar a la central**: el usuario nunca ve un error por culpa de la central caída. El envío real lo hace el job.

### 5.3 Outbox propio con reintentos

No se usa el registro de eventos de Modulith (ADR 0003): sirve para efectos sin binarios y reintenta cada 5 min hasta 100 veces; acá hace falta espera creciente, un plazo de vida y estado visible. `FeedbackDeliveryJob` (ShedLock, cada 60 s, solo con `app.platform.panel-client.enabled`):

| Resultado de la central | Estado | Próximo intento |
|---|---|---|
| `2xx` | `SENT`, `sent_at` | — |
| red, timeout, `5xx`, `429` | `PENDING` | `now + backoff(attempts)`: 1 min, 5 min, 30 min, 2 h, 6 h, 12 h, luego cada 12 h (respeta `Retry-After` si es mayor) |
| `401/403` | `PENDING` | cada 6 h y alerta (credencial revocada: el latido también falla) |
| `400/413/415/422` | `REJECTED` | no se reintenta; contador y log con el código (sin texto) |
| 14 días sin éxito | `EXPIRED` | no se reintenta |

Métricas Prometheus: `feedback_outbox_pending`, `feedback_outbox_oldest_pending_seconds`, `feedback_outbox_rejected_total`, `feedback_outbox_expired_total`; regla de alerta si el más viejo supera 24 h (mismo estilo que `EventDeadLetterNotEmpty`). Un reintento manual de `REJECTED`/`EXPIRED` no se ofrece (no hay quién lo vea en el instituto); se diagnostica por métrica y log.

### 5.4 Antispam

- **Por usuario:** nuevo limitador en `RequestRateLimitFilter` para `POST /feedback`: `app.rate-limit.feedback.capacity=5`, `refill` de 5 por hora por usuario (más estricto que el genérico de escritura); `429` con `Retry-After` y `code=FEEDBACK_RATE_LIMITED`. Tope diario de 20 por usuario contado en base (`feedback_submission`).
- **Por instalación:** tope de 20 pendientes por persona (`FEEDBACK_BACKLOG_FULL`, 429) para que una central caída no llene el disco, y tope global de 500 pendientes.
- **En la central:** `/platform-sync/feedback` con tope por IP (como el latido) y por instituto (`app.rate-limit.feedback-ingest.*`, 60 por hora).
- **Contenido:** título y detalle se recortan y se normalizan (sin caracteres de control); se rechaza un envío idéntico (mismo hash de título+detalle del mismo usuario) en las últimas 24 h con `200` e id existente (no duplica); sin links activos en la bandeja (se muestran como texto).
- `KeyedRateLimiter` ya limita claves en memoria (`max-tracked-keys`): no crece.

## 6. Bandeja del dueño y moderación mínima

### 6.1 Bandeja (central, `PlatformLayout`) **[dep. E68: ubicación en el backoffice]**

Ruta `/platform_admin/feedback`, entrada «Feedback» del menú del `platform_admin` (`roleMenu.js`), con contador de «Nuevo». Reusa `DataTable` en modo servidor, `KpiSegmentedGroup`/`KpiFilterChip` (`segmented`) para estado (Nuevo / Visto / Resuelto, con contadores del backend), `TableToolbar` con buscador (título y detalle), y los filtros de columna `ColumnFilter`: **pantalla** (select por `screen_name`), **instituto**, **ambiente** (dev/prod), **rol** y **fecha** (rango). Fila clickeable con chevron (P1) → detalle en `Sheet` lateral (escritorio) / página (móvil) con: título, detalle, imágenes (visor ampliable), pantalla (nombre + patrón), contexto, errores recientes, estado, notas y acciones.

- **Estados:** `NEW` → `SEEN` → `RESOLVED`. Abrir el detalle pasa `NEW` a `SEEN` solo (reversible con «Marcar como nuevo»). `RESOLVED` se puede reabrir a `SEEN`.
- **Notas internas** del dueño (hasta 1000 caracteres, varias): nunca viajan al instituto.
- **Exportar:** CSV de lo filtrado (sin imágenes, máximo 5000 filas), UTF-8 con BOM, y neutralización de fórmulas (celdas que empiezan con `=`, `+`, `-`, `@` llevan `'` adelante).
- Cada cambio de estado, nota y exportación se registra en el log de auditoría de plataforma (`PlatformAuditLogController`), con el id y sin el texto.

### 6.2 Respuesta al usuario (pregunta abierta, ver 10)

Opción simple propuesta: al pasar a `RESOLVED`, la central lo marca; en el **siguiente latido** la respuesta (`InstituteHeartbeatReply`) trae `feedbackResolutions: [{externalId}]` (solo ids; sin notas ni texto); la instalación guarda `resolved_at` y le crea al autor **una notificación interna fija** «El feedback que enviaste («{título}») fue resuelto. ¡Gracias!» con el tipo nuevo `FEEDBACK_RESOLVED` (hay que actualizarlo también en el test de contrato de tipos, `notificationTypes.contract.test.js`). Nada de mail ni WhatsApp. Detrás de `app.feedback.notify-resolution` (default `false`). Mientras no se decida, el estado se guarda igual y no se notifica.

### 6.3 Retención

- **Instituto:** a los **30 días de `SENT`** (o de `REJECTED`/`EXPIRED`) un job nocturno (`FeedbackDataRetentionJob`, 03:55, ShedLock) borra adjuntos del disco y vacía `title`/`detail`/`client_context`/`recent_errors` dejando la fila mínima (`purged_at`). Se documenta en `docs/context/data-retention.md`.
- **Central:** se propone 12 meses desde `RESOLVED` (pregunta 4). Mientras tanto no se borra nada.

## 7. Dónde se muestra y dónde no

| Contexto | ¿Etiqueta? | Motivo |
|---|---|---|
| Todo `RoleShell` de los roles alumno, docente, preceptor, administrativo, subdirector, director | **Sí** | Pedido del dueño |
| Rutas compartidas (`SHARED_ROUTES`, por ejemplo Mi perfil, Novedades) | Sí | Usan el layout del rol activo |
| Pantallas de pago internas (estado de cuenta, pagar, subir comprobante) | **Sí** | Es donde más se necesita; el checkout de Mercado Pago es externo a la app y queda fuera por naturaleza |
| `PublicLayout`: login, registro, olvidé mi contraseña, activar cuenta, verificaciones de e-mail, legales `/legal/*`, baja de comunicaciones, verificación de certificados, `/no-autorizado` | **No** | Sin sesión: no se puede asociar a un instituto ni a un usuario, y evita abuso |
| `PasswordChangeGate`, `GuardianGate`, `FirstLoginConsentGate`, `RolePicker` | **No** | Pasos obligatorios que no deben distraer (hoy ya reemplazan al shell) |
| `PlatformLayout` (el propio dueño) | **No** | Tiene la bandeja; además `/feedback` no admite `PLATFORM_ADMIN` |
| Modo sin conexión (`OfflineShellRoutes`) | Sí, pero el envío queda deshabilitado | Coherente con el resto del shell |
| Impresión / PDF (`@media print`) | No | Oculta |
| Instalación con `app.feedback.enabled=false` | No | Interruptor por instalación; `GET /me/feedback-config` devuelve `enabled:false` |

## 8. API (OpenAPI aditivo) y errores

Cambios **solo aditivos** en `contracts/openapi.json` (sin ruptura; no requiere `contract-break-approved`). Regenerar contrato, mocks MSW del front y catálogo de errores.

| Método y ruta | Lado | Auth | Respuestas |
|---|---|---|---|
| `GET /me/feedback-config` | instituto | autenticado, no `PLATFORM_ADMIN` | `200 {enabled, maxImages, maxImageBytes, maxTotalBytes, titleMax, detailMax}` |
| `POST /feedback` | instituto | ídem | `201 {id, status}`; `400 FEEDBACK_INVALID`; `413 FEEDBACK_ATTACHMENT_TOO_LARGE`; `415 FEEDBACK_ATTACHMENT_TYPE_UNSUPPORTED`; `422 FEEDBACK_TOO_MANY_ATTACHMENTS`; `429 FEEDBACK_RATE_LIMITED` / `FEEDBACK_BACKLOG_FULL`; `404` si `enabled=false` (como un módulo apagado) |
| `POST /platform-sync/feedback` | central | credencial de instituto | ver 5.1 |
| `GET /platform/feedback` | central | `PLATFORM_ADMIN` | `200` página `{items[], page, totalPages, totalCount, counts{NEW,SEEN,RESOLVED}, facets{screen,institute,environment,role}}`; filtros `status`, `instituteId`, `environment`, `role`, `screenPattern`, `from`, `to`, `q`, `page`, `size`, `sort` |
| `GET /platform/feedback/{id}` | central | ídem | `200` detalle con notas; marca `SEEN` |
| `GET /platform/feedback/{id}/attachments/{position}` | central | ídem | `200` bytes; `Content-Type` real, `X-Content-Type-Options: nosniff`, `Cache-Control: private, no-store`; jamás URL pública |
| `PUT /platform/feedback/{id}/status` | central | ídem | `{status}` → `200`; transiciones válidas solamente |
| `POST /platform/feedback/{id}/notes` | central | ídem | `201 {id, body, createdAt}` |
| `GET /platform/feedback/export` | central | ídem | `200 text/csv` con los mismos filtros |

Ejemplo del cuerpo de `PUT /platform/feedback/{id}/status`:

```json
{ "status": "RESOLVED" }
```

Reglas de validación comunes: título 3–120, detalle 10–4000 (sin HTML; se muestra como texto), `screenPattern` solo si `aboutScreen=true`, `activeRole` entre los roles del usuario.

## 9. UX y accesibilidad

Mockup interactivo (claro/oscuro; escritorio y móvil PWA; etiqueta, formulario con todos sus estados y bandeja del dueño), revisado por `ux-advisor`: https://claude.ai/artifact/Wh3e4pvjWhBsJwgCxxhhxZ. El Artifact es solo para el diseño visual y de interacción; las pantallas reales se arman con los componentes del catálogo (9.4). No pude renderizar el Artifact en este entorno (la vista previa no arrancó): el control fue por lectura del código y por `ux-advisor`; falta verlo con ojos humanos antes de aprobar.. Nada de lo siguiente se codifica sin su aprobación.

### 9.1 Etiqueta

- **Riel vertical en el flujo, borde derecho** (pedido del dueño, 21-dic, con captura de referencia): columna de 28 px en escritorio y 32 px en móvil, a la derecha de `<main>`, dentro de `RoleShell`. `<main>` se achica ese ancho: nada queda tapado (tabla, `StickyActionBar`, botones principales, menú móvil). No es flotante. El `Toaster` flota por encima (sale a la izquierda del riel) y es transitorio.
- Etiqueta con ícono + «Feedback» en texto vertical (se lee de abajo hacia arriba), pegada al borde, **a media altura, algo por encima del centro**: lejos de la barra superior y de la `StickyActionBar` de abajo. Alto táctil ≥ 110 px y ancho de 28–32 px (excepción documentada a los 44 px de ancho: el mínimo WCAG 2.5.8 es 24 px y el alto sí supera 44).
- **Minimizable:** flecha « › » que la reduce a solo el ícono (44 px de alto; el riel conserva su ancho) y lo recuerda por dispositivo (`localStorage`, clave `feedbackTab:minimized`); restaurar tocando el ícono. No hay «cerrar para siempre» (el dueño pidió que esté en todas las pantallas).
- Costo asumido: se pierden 28–32 px de ancho útil en todas las pantallas, también en móvil (390 px → 358 px). Si Gabriel prefiere no perder ancho, la alternativa es superponerla sin riel (tapa el borde derecho del contenido); no se recomienda.
- Variantes descartadas: franja horizontal inferior (ocupa alto y compite con la barra de acciones) y botón flotante (tapa botones principales y choca con el toast).

### 9.2 Formulario

Escritorio: `Dialog` centrado (no `Sheet`, para no cubrir toda la pantalla que se comenta); móvil: `Sheet` inferior de alto casi completo. Campos: Título (obligatorio, contador), Detalle (obligatorio, `Textarea`, contador), «¿Es sobre esta pantalla?» (dos `ChoiceChip`: «Sí, sobre “Notas de la comisión”» / «No, es en general»; si no se detecta la pantalla, solo «No»), adjuntos (hasta 3, con «Sacar captura» en escritorio), bloque «Qué se envía» y botones Cancelar / Enviar (principal). Foco inicial en Título; Enviar siempre habilitado salvo enviando o sin conexión; al enviar se valida y se muestra el error bajo cada campo con foco en el primero.

### 9.3 Revisión de `ux-advisor` (21-dic) y qué se hizo

Veredicto: sin bloqueantes; 9 importantes. Incorporado en el mockup: estado minimizado como un solo ícono de 44 px (minimizar no devuelve el ancho del riel en v1: sirve para quitar ruido visual); la revisión de safe-area y de franja inferior quedó superada al pasar la etiqueta al borde derecho; se quitó «Si lo resuelven, te avisamos» (depende de P1); éxito = solo toast (el diálogo se cierra); validación al enviar con error por campo (`aria-invalid`, `aria-describedby`, `role="alert"`) en lugar de botón deshabilitado; avisos de privacidad reducidos (queda «Qué se envía», que ahora contiene «lo ve solo el equipo de la plataforma», y una advertencia solo cuando hay imagen adjunta); región llamada «Feedback»; «Producción»/«Desarrollo» en la bandeja; rol «Administrador de plataforma».

**Decisión sobre el borrador sin conexión:** el texto vive solo en memoria mientras el formulario siga abierto; no se guarda en el dispositivo (puede ser compartido). Cambia 3.6 y el test `keepsTextWhileOffline`.

Pendiente para la implementación (el mockup es una maqueta y no usa estos componentes): la bandeja usa `DataTable` en modo servidor, `ColumnFilter` por columna (fecha como rango, P14), `KpiSegmentedGroup`/`KpiFilterChip` para el estado (P4), `Paginador` (P5), «Ordenar y filtrar» en móvil (P6) y detalle en `Sheet` real; estados de carga (`Skeleton`), error (`LoadErrorState`), 403 (a `/no-autorizado`), vacío sin filtros y con filtros («Limpiar filtros») con `EmptyState` (P7); visor ampliable de imágenes con `alt`; autor y fecha en cada nota; aviso de fallo al cambiar estado o agregar nota. En el formulario: estado «pantalla no detectada», `ConfirmActionDialog` al cerrar con texto escrito y errores por imagen (tamaño, tipo, tope, compresión).

### 9.4 Componentes a usar

`ui/dialog` (escritorio) y `ui/sheet side="bottom"` (móvil; la hoja inferior es un componente compuesto nuevo), `ui/radio-group` para sí/no (no `ChoiceChip`), `ui/input`, `ui/textarea`, `ui/label`, `FieldError`, `Notice` (sin conexión, error de envío), `Button` con `loading`, `StatusPill` (`accent` Nuevo, `neutral` Visto, `success` Resuelto), `TabCount` (contador de nuevos en el menú), `ui/toaster`. **Componente nuevo `ImageAttachments`** (varias imágenes, compresión, captura): `ReceiptDropzone` es de un solo archivo y trae textos de comprobante; se extrae lo común sin romper sus usos. Tokens reales (`--ink-soft`, `--ink-faint`, `--accent-soft`, `--on-accent`, `--focus-ring`, `--sh-*`), nunca valores literales.

### 9.5 Accesibilidad

- La etiqueta es un `<button>` dentro de un `div role="region" aria-label="Enviar feedback"`, con `aria-haspopup="dialog"` y `aria-expanded`; nombre accesible «Enviar feedback» aunque esté minimizada; foco visible con `--focus-ring`.
- Diálogo con título (`h2`), trampa de foco, `Esc` cierra (pide confirmar si hay texto sin enviar), el foco vuelve a la etiqueta al cerrar. Etiquetas `<label>` reales, errores con `FieldError` + `aria-describedby`, `aria-invalid`.
- Resultado anunciado en una región `aria-live="polite"` («Feedback enviado» / «No se pudo enviar. Reintentá»); el aviso de éxito no depende solo del color.
- Miniaturas con `alt` descriptivo («Imagen adjunta 1: captura.png») y botón «Quitar imagen 1» por separado; el contador «2 de 3» se lee.
- Contraste con tokens (`--accent`, `--ink`), objetivos táctiles ≥ 44 px bajo `pointer: coarse`, `prefers-reduced-motion` sin animación de apertura.
- Orden de tabulación: el riel está después de `<main>`; `SkipToContent` no cambia. No se agrega atajo de teclado global (choca con lectores de pantalla).

## 10. Preguntas al dueño

**P1 — Respuesta al usuario**
- **Contexto:** el dueño recibe feedback de usuarios de varios institutos; hoy no hay forma de avisarles que se resolvió.
- **Pregunta:** ¿se les avisa cuando el feedback pasa a Resuelto?
- **Opciones:** (A) Sí, notificación interna fija sin texto del dueño, en el próximo latido (≤ 5 min). Costo: una rebanada (≈2 d) y un tipo de notificación nuevo. (B) No, el usuario nunca se entera. Costo: 0, pero no hay cierre de ciclo. (C) Sí, con un mensaje escrito por el dueño. Costo: moderar texto que llega a un instituto y filtrar datos personales.
- **Recomiendo:** A, porque reusa el latido existente (`PanelHeartbeatClient`, ADR 0005) sin abrir puertos y no expone las notas internas.
- **Mientras tanto:** el estado `RESOLVED` y `resolved_at` se guardan; la notificación queda tras `app.feedback.notify-resolution=false` (reversible: activar el flag).

**P2 — Quién figura como remitente**
- **Contexto:** el feedback es de personas de un instituto; D-484 dice que `PLATFORM_ADMIN` no accede a datos de alumnos.
- **Pregunta:** ¿el dueño ve quién escribió?
- **Opciones:** (A) Anónimo: rol + instituto + referencia seudónima (`reporter_ref`). (B) A + casilla opcional «Autorizo que me contacten» que comparte nombre y mail de esa persona. (C) Siempre con nombre y mail.
- **Recomiendo:** A para v1, porque no contradice D-484 y alcanza para agrupar reportes del mismo usuario; B se agrega después sin cambiar lo ya guardado.
- **Mientras tanto:** se implementa A; el modelo no guarda `person_id` en la central.

**P3 — Imágenes con datos de alumnos**
- **Contexto:** una captura de pantalla puede mostrar nombres, notas o DNI de alumnos, que el dueño no debería ver (D-484).
- **Pregunta:** ¿se permite adjuntar imágenes de pantallas con datos personales?
- **Opciones:** (A) Se permite con aviso explícito y herramienta de tapar antes de enviar. (B) Se permite sin herramienta, solo aviso. (C) Solo capturas de pantallas sin datos personales (no se puede verificar automáticamente).
- **Recomiendo:** A, porque el pedido original es el adjunto y la herramienta reduce el riesgo sin bloquear el uso; es la única opción que contradice D-484 lo mínimo.
- **Mientras tanto:** la captura automática queda para la rebanada 7; el adjunto manual lleva siempre el aviso.

**P4 — Cuánto se conserva en la central**
- **Contexto:** el feedback es texto e imágenes que se acumulan; no hay una política definida.
- **Pregunta:** ¿cuánto tiempo se guarda un feedback resuelto?
- **Opciones:** (A) 12 meses desde Resuelto, luego se borra todo. (B) 24 meses. (C) Indefinido.
- **Recomiendo:** A, porque es el plazo de `notification` y de las bitácoras operativas (`docs/context/data-retention.md`) y limita imágenes que pueden contener datos personales.
- **Mientras tanto:** no se borra nada en la central y el job se deja sin habilitar.

## 11. Casos de test

**Backend (JUnit 5 + Testcontainers, nombres en inglés)**

- `submitFeedbackStoresSubmissionAndReturnsPending`
- `submitFeedbackRejectsTitleShorterThanThree` / `submitFeedbackRejectsDetailLongerThanFourThousand`
- `submitFeedbackRejectsFourthImage`
- `submitFeedbackRejectsImageLargerThanFiveMegabytes`
- `submitFeedbackRejectsTotalLargerThanTenMegabytes`
- `submitFeedbackRejectsImageWhoseContentIsNotImageDespiteDeclaredType`
- `submitFeedbackRejectsSvgAndWebp`
- `submitFeedbackIgnoresClientSuppliedInstituteAndEnvironment`
- `submitFeedbackRejectsActiveRoleNotOwnedByUser`
- `submitFeedbackReturnsNotFoundWhenFeedbackIsDisabled`
- `platformAdminCannotSubmitFeedback`
- `submitFeedbackIsRateLimitedPerUser` y `rateLimitOfOneUserDoesNotAffectAnother`
- `identicalSubmissionWithinTwentyFourHoursIsNotDuplicated`
- `backlogLimitPerPersonReturnsTooManyRequests`
- `deliveryJobMarksSentOnCreated` / `deliveryJobTreatsAlreadyReceivedAsSent`
- `deliveryJobAppliesIncreasingBackoffOnServerError` y `deliveryJobHonorsRetryAfter`
- `deliveryJobMarksRejectedOnUnprocessableEntity` y `deliveryJobExpiresAfterFourteenDays`
- `deliveryJobKeepsPendingWhenCredentialIsRejected`
- `ingestStoresFeedbackWithInstituteFromCredential` / `ingestIsIdempotentByExternalId` / `ingestRevalidatesImageSignature` / `ingestRejectsRevokedCredential` / `ingestIsRateLimitedPerInstitute` / `ingestDropsUnknownContextKeys`
- `directorGetsForbiddenOnPlatformFeedback` y `institutionRolesGetForbiddenOnPlatformFeedback` (cada rol)
- `noFeedbackReadEndpointExistsOutsidePlatformPath` (recorre el OpenAPI generado)
- `listFeedbackFiltersByScreenInstituteEnvironmentRoleAndDateRange`
- `listFeedbackReturnsCountsPerStatusIgnoringStatusFilter`
- `openingDetailMovesNewToSeenOnlyOnce` / `statusTransitionsRejectInvalidMoves` / `resolvedCanBeReopened`
- `noteIsStoredAndNeverReturnedByInstituteApi`
- `exportCsvNeutralizesFormulaCells` / `exportCsvHonorsFiltersAndRowLimit` / `exportIsAudited`
- `attachmentIsServedWithRealContentTypeNoSniffAndNoStore`
- `auditLogDoesNotContainFeedbackText`
- `retentionJobDeletesFilesAndBlanksTextAfterThirtyDays` (instituto)
- `heartbeatReplyCarriesResolvedIdsOnly` y `resolvedFeedbackCreatesSingleNotificationForAuthor` (con el flag)
- ArchUnit/Modulith: el módulo nuevo `feedback` no depende hacia arriba; la base de violaciones no crece (`docs/context/modules.md`).

**Frontend (Vitest + Testing Library + MSW, nombres en inglés)**

- `screenRegistry`: `buildsOneEntryPerNonRedirectRoute`, `everyScreenRouteHasAName` (guardia, con deuda declarada), `prefersTheMatchWithFewerParams`, `neverIncludesQueryOrIdsInPattern`, `returnsNullForUnknownPath`.
- `recentClientErrors`: `keepsOnlyTheLastFive`, `masksUnknownMessages`, `worksWithoutSentry`, `neverStoresStack`.
- `feedbackImages`: `rejectsFileWhoseBytesAreNotJpegOrPng`, `stripsExifByRedrawing`, `downscalesLongSideTo2048`, `rejectsMoreThanThreeImages`, `rejectsTotalOverLimit`.
- `FeedbackTab`: `rendersInsideRoleShellAndNotInPublicLayout`, `isHiddenInPlatformLayoutAndGates`, `isHiddenWhenConfigDisabled`, `minimizesAndRemembersPerDevice`, `reservesRailWidthSoItNeverCoversContent` (el riel reduce el ancho de `main`), `isHiddenInPrint`.
- `FeedbackForm`: `submitsMultipartWithDetectedScreen`, `forcesNoWhenScreenIsNotDetected`, `showsFieldErrorsOnInvalidSubmit`, `showsWhatIsSentList`, `keepsTextOnError`, `keepsTextWhileOffline`, `blocksSendWhileOffline`, `successClosesAndAnnounces`.
- Accesibilidad (`jest-axe`, como `RoleShell.a11y.test.jsx`): `tabHasAccessibleNameWhenMinimized`, `dialogTrapsFocusAndReturnsItToTab`, `escapeAsksConfirmationWhenDirty`, `errorsAreAssociatedToFields`, `resultIsAnnouncedInLiveRegion`.
- `FeedbackInboxPage`: `listsWithServerFiltersAndCounts`, `opensDetailAndMarksSeen`, `changesStatusAndNotes`, `exportsWithCurrentFilters`, `rendersLoadingEmptyErrorAnd403States`, `isReachableOnlyForPlatformAdmin`.
- Contraste de mockup: `mockup-contrast` en claro/oscuro, 1280 y 390 px, estados vacío/carga/error/403.

## 12. Plan de rebanadas verticales

Estimación en días de un agente de la célula (incluye tests y documentación). Cada rebanada es un PR contra `develop`, con la etiqueta `(E67 …)` en el título y sin tocar `master`.

| # | Rebanada | Depende de | Estimación | Migración |
|---|---|---|---|---|
| S1 | **BE instituto: recibir y guardar.** Módulo `feedback`; `POST /feedback`, `GET /me/feedback-config`; validación, límites, `FileStorageService.storeFeedbackImage`; antispam por usuario; interruptor `app.feedback.enabled` (default `false`); contrato y mocks | — | 3,5 d | V630, V631 |
| S2 | **FE: base común.** `screenRegistry` + guardia, `recentClientErrors`, `feedbackContext`, `feedbackImages` | — (paralela a S1) | 2,5 d | — |
| S3 | **FE: etiqueta + formulario** (sin captura), estados, accesibilidad, privacidad, montaje en `RoleShell`; con MSW. Requiere mockup aprobado | S1, S2 | 4 d | — |
| S4 | **Entrega a la central.** Job con outbox, backoff, métricas y alerta; `POST /platform-sync/feedback`; tope por IP/instituto; `app.environment` | S1, **E68** (contrato de latido, ambiente) | 4 d | V632, V633 |
| S5 | **Bandeja del dueño.** Lista, filtros, detalle, estados, notas, exportar, auditoría; pantalla en `PlatformLayout`. Requiere mockup aprobado | S4, **E68** (shell del backoffice) | 5 d | V634 |
| S6 | **Retención y limpieza** (instituto; central tras P4) + docs de retención | S4 | 1,5 d | — |
| S7 | **Respuesta al usuario** (según P1): `feedbackResolutions` en el latido, notificación `FEEDBACK_RESOLVED` | S5, P1 | 2 d | — |
| S8 | **Captura de pantalla con «Tapar»** (según P3) | S3 | 3 d | — |

**Orden:** S1 ‖ S2 → S3 → S4 → S5 → S6 → S7 → S8. Total ≈ 25,5 d de agente; camino crítico S1 → S3 → S4 → S5 ≈ 16,5 d. S1–S3 no dependen de E68; sin S4 la etiqueta queda apagada (`app.feedback.enabled=false`) en todas las instalaciones, para no acumular feedback sin destino. Antes de S4: alinear 4.4 y 5.1 con `docs/specs/e68-backoffice-plataforma.md` cuando exista (credencial, latido, identidad del ambiente, ubicación de la pantalla).

**Riesgos:** (1) el desajuste 5 MB × 3 vs 10 MB multipart se resolvió con tope total (2.4); (2) imágenes con datos de alumnos (P3); (3) `html-to-image` es una dependencia nueva (S8, opcional: decidir al llegar); (4) si E68 cambia el contrato de latido, S4 y S7 se rehacen en la parte de transporte; (5) los 5 números de migración quedan agotados.

## 13. Documentación a actualizar al implementar

`docs/context/components.md` (riel/etiqueta de feedback y bandeja), `docs/context/data-retention.md` (jobs de retención), `docs/context/overload-protection.md` (limitadores de feedback), `docs/adr/0005-…` (estado del feedback en la central), catálogo de errores y `docs/context/test-users.md` (qué usuario prueba la bandeja).
