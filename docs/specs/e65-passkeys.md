# E65 · Ingreso con huella (passkeys / WebAuthn): spec técnica y funcional

> Estado: **decisiones Q1–Q3 aceptadas por el dueño con la recomendación (21-dic-2026)**. Falta su aprobación explícita del mockup antes de codificar (issue #2539). No hay código.
> Mockup: https://claude.ai/artifact/3YaruruiALEVdp2jxqcXP4 (claro/oscuro, escritorio y móvil, revisado por `ux-advisor`: «aprobado con ajustes», ajustes aplicados).
> Migraciones: solo el bloque **V620–V624** reservado en #2535.
> Base del relevamiento: `origin/develop` al 21-dic-2026 (Spring Boot **4.2.0**, Java 21; el encargo decía «Spring Boot 3»: el `pom.xml` dice 4.2.0).

## 1. Qué se pide y alcance

El dueño pidió (21-dic) que los usuarios entren desde el celular con la huella digital si el dispositivo la tiene. Técnicamente es una **passkey** (WebAuthn): el dispositivo guarda una clave privada protegida por huella, rostro o PIN del sistema; el servidor solo guarda la clave pública.

Dentro: activar/listar/renombrar/quitar passkeys desde «Mi perfil»; ingresar con passkey (botón y autocompletado); revocación por administración; auditoría; configuración por ambiente.
Fuera (no se hace en E65): reemplazar la contraseña (sigue siendo el respaldo), registrarse sin contraseña, passkeys como único factor para crear cuentas, login con passkey en el entorno de la API para integraciones, llaves USB como política (se aceptan si el navegador las ofrece, sin promoverlas).

## 2. Hallazgo HTTPS: verificado, y corregido por la realidad de producción

### 2.1 El requisito de la plataforma web (verificado con fuentes)

- WebAuthn solo está disponible en **contexto seguro**: HTTPS, o `localhost` / `*.localhost` por HTTP. Fuentes: [Chromium, «Origins that support WebAuthn»](https://chromium.googlesource.com/chromium/src/+/main/content/browser/webauth/origins.md), [MDN, Web Authentication API](https://developer.mozilla.org/en-US/docs/Web/API/Web_Authentication_API) y [MDN, Secure contexts](https://developer.mozilla.org/en-US/docs/Web/Security/Secure_Contexts).
- El **RP ID** tiene que ser un dominio (el dominio del origen o un sufijo registrable de él): **no admite direcciones IP** ni sufijos públicos. Fuente: [web.dev, «RP ID deep dive»](https://web.dev/articles/webauthn-rp-id) y la discusión de la especificación [w3c/webauthn#1358](https://lists.w3.org/Archives/Public/public-webauthn/2020Jan/0041.html) (propuesta de permitir IP: sin adoptar, que sepamos).
- Consecuencia para `http://192.168.10.1` (la LAN del instituto, por IP y sin HTTPS): **las passkeys no pueden funcionar ahí**, ni se arregla con configuración. Tampoco con la IP por HTTPS (no hay RP ID válido).

### 2.2 Corrección del estado de producción (informada por la sesión de coordinación, 21-dic)

El encargo y `docs/deploy/` describen la instalación «por IP de la LAN sin HTTPS». La sesión coordinadora informó que **ya no es así**: producción responde por `https://plataforma.agustinabermejo.edu.ar` (certificado Let's Encrypt), a través de un «puente» DonWeb con Caddy que reenvía por Tailscale al servidor del instituto (detrás de CGNAT). La LAN sigue entrando por `http://192.168.10.1`.

> **No verificado desde esta sesión**: el proxy de la sesión en la nube no permite ese host y el repo no menciona el dominio (`docs/deploy/` sigue describiendo el camino LAN sin HTTPS: queda por actualizar, ver S0). Todo el diseño depende solo de que `rpId` y los orígenes sean **configuración**, por eso no cambia si el dato resulta distinto.

Por eso se **descarta el análisis comparativo de opciones de HTTPS** (Tailscale cert/Funnel, DDNS, túnel). Nota corta por si el puente deja de existir: el dominio `rpId` es lo único que importa; cualquier mecanismo que entregue HTTPS con un nombre de dominio estable sirve, y `tailscale cert` / Funnel entregan un nombre `*.ts.net` válido como RP ID (fuente: [Tailscale, Enabling HTTPS](https://tailscale.com/kb/1153)).

### 2.3 Qué implica para el diseño (obligatorio)

1. **Detectar contexto seguro en el cliente** (`window.isSecureContext && window.PublicKeyCredential`). Si no hay: el botón «Ingresar con huella» **no se muestra** y en Perfil la sección explica por qué, sin tecnicismos y con la contraseña como camino (mockup, estado «sin conexión segura»).
2. **Doble entrada (HTTPS + LAN por IP):** passkeys solo en la entrada HTTPS. Las passkeys registradas en `rpId` no existen en la LAN por IP; la contraseña sigue funcionando en ambas.
3. **Split-DNS (pregunta abierta, Q1):** si los equipos del instituto resolvieran `plataforma.agustinabermejo.edu.ar` a la IP de la LAN (o al propio puente), adentro también se usaría HTTPS y la huella. Hoy no se sabe si el DNS local lo hace. Verificarlo es una tarea de S0 (comando: `getent hosts plataforma.agustinabermejo.edu.ar` desde un equipo del instituto y desde un celular en el wifi; si resuelve a la IP pública del puente, funciona vía internet aunque sea más lento; si no resuelve, hace falta una entrada en el DNS del router).
4. **Cloudflare por delante (propuesta pendiente):** no afecta a WebAuthn mientras el **origen que ve el navegador** siga siendo `https://plataforma.agustinabermejo.edu.ar`. Cuidar: el RP ID y los orígenes no dependen de quién entrega el certificado; el backend valida `origin` del cliente (no la IP) y la IP del cliente para el rate limit sale de la cabecera que Caddy confíe (hoy `X-Forwarded-For`; con Cloudflare sería `CF-Connecting-IP`, a definir en esa propuesta; el rate limit de passkeys usa la misma resolución que el login).
5. **Cambio de dominio = passkeys huérfanas.** Una passkey queda atada a su RP ID para siempre. Si el dominio cambia, las passkeys viejas dejan de servir (la contraseña sigue). Por eso `person_passkey` guarda el `rp_id` con el que se creó y la app solo ofrece las del `rpId` vigente; el runbook avisa antes de cambiar el dominio. Mitigación opcional (no incluida): *Related Origin Requests* de WebAuthn L3 para sumar un dominio, soporte de navegadores variable: **no verificado**.
6. **Por ambiente:** dev (Tailscale), staging y producción tienen otro `rpId` y otros orígenes: variables de entorno, jamás en código ni en el front horneado.

## 3. Relevamiento del login actual (código real de `origin/develop`)

| Pieza | Archivo | Qué hace hoy | Qué toca E65 |
|---|---|---|---|
| Endpoints públicos | `identity/controller/AuthController.java` | `POST /auth/login` (200 con tokens, 202 si hay desafío MFA), `/auth/google`, `/auth/refresh`, `/auth/logout`, recuperación y activación. Todo `/auth/**` es `permitAll` (`config/SecurityConfig.java:105`). | Endpoints nuevos bajo `/auth/passkey/**` (públicos) y `/me/passkeys/**` (autenticados). Sin tocar los existentes. |
| Login por contraseña | `service/CredentialLoginTransaction.java` | Busca por usuario/email/DNI; bloqueo por intentos (`auth.lockout.*`), `login_attempt`, hash ficticio para no revelar si existe; rechaza si la clave temporal venció; llama a `MfaChallengeIssuer.requireNoChallenge` y a `AuthTokenIssuer.issueTokens`. | La passkey **no** usa este camino; reutiliza `AuthTokenIssuer`. |
| Emisión de sesión | `specialist/AuthTokenIssuer.java` | JWT de acceso (15 min) + refresh token opaco guardado como hash; `AuthTokens(access, refresh, expiresIn, mustChangePassword)`. | Se reutiliza tal cual: el login por passkey emite igual. |
| Refresh | `infrastructure/RefreshCookieSession.java`, `AuthController.withRefreshCookie` | Cookie `refresh_token` HttpOnly, `SameSite=Strict`, `Secure` según `app.auth.refresh-cookie-secure` (hoy configurable por entorno), path `/api/auth`, exige cabecera `X-Requested-With: fetch` y `Origin` permitido. | Los endpoints de login por passkey devuelven la cookie por el mismo `withRefreshCookie`. `Origin` ya se valida contra `app.cors.allowed-origins`. |
| MFA | `service/MfaTransaction.java`, `specialist/MfaPolicy.java`, `MfaChallengeIssuer.java`, tabla `mfa_challenge` (V577) | TOTP opcional por persona; **obligatorio solo para `PLATFORM_ADMIN`** si `app.mfa.platform-admin.required`. Desafío de 5 min, un solo uso, hash en base. | Ver sección 5.5 (la passkey suma/reemplaza). Mismo patrón de desafío para `passkey_challenge`. |
| Clave temporal (E61) | `config/PasswordChangeRequiredFilter.java`, `Person.mustChangePassword` | Con la marca activa solo se permite `/auth/**`, `GET /me` y `PUT /me/password`; el resto responde 403 `PASSWORD_CHANGE_REQUIRED`. | `/me/passkeys/**` **no** está en la lista de permitidos: no se puede activar una passkey con clave temporal (sección 5.7). |
| Rate limit | `infrastructure/LoginRateLimiter.java`, `MfaRateLimiter.java` | Bucket4j en memoria por IP (login 10/min) y por clave. | `PasskeyRateLimiter` hermano, mismas propiedades `auth.rate-limit.passkey.*`. |
| Auditoría | `specialist/IdentityAuditRecorder.java`, `shared/audit/AuditAction.java` | `AuditTrail.record(AuditRecord(...))`. | Acciones nuevas (5.9). |
| Retención | `specialist/IdentityDataRetentionJob.java` | Limpia tokens/desafíos viejos. | Suma limpieza de `passkey_challenge`. |
| Front | `features/identity/pages/Login.jsx`, `MiPerfil.jsx`, `components/mfa/MfaSettingsSection.jsx`, `context/AuthContext.jsx` | Login con usuario/clave + Google; Perfil con sección «Verificación en dos pasos». | Botón en Login; sección hermana «Ingreso con huella» debajo de la de dos pasos. |
| Seguridad web | `frontend/Caddyfile` | CSP `default-src 'self'`; `Permissions-Policy` sin `publickey-credentials-*` (se permite por defecto en el mismo origen). | **Sin cambios de CSP/Caddy**: WebAuthn no hace pedidos a terceros. A confirmar en S0 con prueba real. |

## 4. Librería Java

| | `com.yubico:webauthn-server-core` | `webauthn4j` | `spring-security-webauthn` (nativo de Spring Security 7) |
|---|---|---|---|
| Qué es | Biblioteca de servidor, enfocada (registro/autenticación), mantenida por Yubico | Biblioteca completa y genérica | Soporte de passkeys dentro de Spring Security (se apoya en webauthn4j) |
| Licencia | BSD de 2 cláusulas (POM del artefacto en Maven Central; ver [Maven Central](https://central.sonatype.com/artifact/com.yubico/webauthn-server-core/)) | Apache 2.0 (conocimiento previo, **verificar** en el repo antes de adoptar) | Apache 2.0 (Spring Security) |
| Versión vista | 2.9.0 ([doc Yubico](https://developers.yubico.com/java-webauthn-server/)) | 0.29.x usada por la doc de Spring 6.5 | Doc de [Spring Security 7.x](https://docs.spring.io/spring-security/reference/servlet/authentication/passkeys.html) |
| Java / Boot | Java 8+; sin dependencia de Spring; usa Jackson 2 | Java 8+; sin Spring | Spring Security 7 = Boot 4 (el proyecto ya está ahí) |
| Persistencia | Interfaz `CredentialRepository` propia: **encaja con nuestras entidades y módulos** | Tú modelas todo | Trae sus repositorios JDBC y tablas propias |
| Emisión de sesión | Neutral: devuelve «OK, persona X»; nosotros emitimos JWT + cookie | Neutral | Casada con la sesión de Spring Security: habría que adaptar el éxito para emitir JWT/refresh |
| Encaje con el proyecto | Alto | Medio | Bajo (sesión, tablas y filtros propios chocan con JWT + módulos Modulith + migraciones en bloque) |

**Recomendación: `webauthn-server-core` de Yubico.** Motivos: es neutral frente a la sesión (el proyecto emite JWT + refresh por `AuthTokenIssuer`), no obliga a tablas ajenas, es chico y específico, y permite manejar el desafío en nuestra base con el patrón de `mfa_challenge`. Compatibilidad: Jackson 2 ya está en el classpath del backend (`com.fasterxml.jackson.databind` se usa en `config/RecordRequiredModelConverter.java`, vía `jjwt-jackson`), conviviendo con `tools.jackson` de Boot 4; **no verificado** que la combinación de versiones resuelva sin conflictos hasta correr `mvn dependency:tree` en S1 (criterio de aceptación de S1). Plan B: `webauthn4j` si Yubico dejara de ser compatible con Boot 4. Plan C descartado: Spring Security nativo.

## 5. Diseño funcional y técnico

### 5.1 Configuración (por ambiente, sin dominio hardcodeado)

```properties
app.passkey.enabled=${PASSKEY_ENABLED:false}
app.passkey.rp-id=${PASSKEY_RP_ID:}
app.passkey.rp-name=${PASSKEY_RP_NAME:Red Escuela}
app.passkey.allowed-origins=${PASSKEY_ALLOWED_ORIGINS:}
app.passkey.max-per-person=${PASSKEY_MAX_PER_PERSON:10}
app.passkey.challenge-seconds=${PASSKEY_CHALLENGE_SECONDS:120}
app.passkey.satisfies-mfa=${PASSKEY_SATISFIES_MFA:true}
app.passkey.max-days-without-password=${PASSKEY_MAX_DAYS_WITHOUT_PASSWORD:30}
auth.rate-limit.passkey.capacity=10
auth.rate-limit.passkey.refill-per-minute=10
```

- **Apagado por defecto**: con `enabled=false` los endpoints responden `404 PASSKEY_NOT_AVAILABLE` y el front oculta todo (mismo patrón que `MfaStatusResponse.available`).
- **Validación al arrancar** (falla rápido, como `MfaPolicy`): con `enabled=true`, `rp-id` no vacío, no es una IP, en minúsculas y sin esquema/puerto; cada origen es `https://…` sin barra final y su host es igual al `rp-id` o subdominio de él; se admite `http://localhost` solo en el perfil `local`.
- Variables nuevas en `deploy/.env.example` y en el checklist de variables del dossier. Producción: `PASSKEY_RP_ID=plataforma.agustinabermejo.edu.ar` y `PASSKEY_ALLOWED_ORIGINS=https://plataforma.agustinabermejo.edu.ar` (valores de despliegue, no de código). Dev y staging con su propio dominio; mientras no tengan HTTPS con dominio quedan apagadas.
- Detrás de proxy: el `origin` que valida WebAuthn es el que el navegador firma en `clientDataJSON`, no el que ve el backend: no hay que reconstruirlo desde cabeceras.

### 5.2 Registro (desde «Mi perfil», con sesión iniciada)

Pantalla: sección «Ingreso con huella» (mockup, pantalla «Mi perfil»).

1. La persona toca «Activar ingreso con huella» → diálogo pide **la contraseña actual** (re-autenticación; si la cuenta no tiene contraseña —solo Google— se omite, igual que `MfaTransaction.requireOwnPassword`).
2. `POST /me/passkeys/registration/options` `{ currentPassword }` → `201 { challengeId, publicKey }` con `residentKey: required` (discoverable, para el login sin escribir usuario), `userVerification: required` (huella/rostro/PIN obligatorios), `attestation: none` (no pedimos identificar el modelo), `excludeCredentials` = passkeys ya registradas de la persona (evita duplicar en el mismo dispositivo), `user.id` = identificador opaco estable de la persona (no el DNI ni el email).
3. El navegador muestra el diálogo del sistema; el front llama `navigator.credentials.create`.
4. `POST /me/passkeys/registration/verify` `{ challengeId, credential, deviceName }` → `201` con la passkey. Se valida desafío (vigente, de un solo uso, de **esa** persona), origen, RP ID, `userVerified=true`. Nombre por defecto sugerido por el cliente («Celular de Lucía»: marca/navegador del `User-Agent` + nombre que escribe el usuario), editable, 1–60 caracteres, único por persona.
5. Tope: `max-per-person` (10) → `409 PASSKEY_LIMIT_REACHED`. Duplicado → `409 PASSKEY_ALREADY_REGISTERED`.

### 5.3 Ingreso con passkey

- **Botón «Ingresar con huella»** (variante `outline`, secundario, debajo de «Ingresar», arriba de «o continuá con»). Se muestra solo si `isSecureContext`, `PublicKeyCredential` existe y `GET /auth/passkey/availability` dice `available`.
- **Autocompletado condicional**: el campo Usuario lleva `autocomplete="username webauthn"` y, al montar, el front pide opciones sin `allowCredentials` y arma `navigator.credentials.get({ mediation: 'conditional' })`. El navegador ofrece la passkey en el desplegable del campo (Chrome, Safari, Edge; Firefox parcial: **no verificado**, no se depende de ello porque el botón siempre existe). Si el usuario escribe la contraseña y manda el formulario, se aborta la petición condicional (`AbortController`).
- **Ambos caminos usan los mismos endpoints** (el desafío conditional y el del botón son el mismo flujo; el botón además abre el diálogo modal del sistema).
- `POST /auth/passkey/login/options` (público, rate limit por IP) → `{ challengeId, publicKey }` sin `allowCredentials` (descubrible) y `userVerification: required`.
- `POST /auth/passkey/login/verify` `{ challengeId, credential }` → `200 AuthResponse` + cookie de refresh (**mismo contrato y mismo `withRefreshCookie`** que `/auth/login`), o `202 MfaChallengeResponse` en el caso 5.5. Si algo falla: `401 INVALID_PASSKEY` **genérico** (no revela si la cuenta existe, está bloqueada o inactiva).
- Pasos del servidor: consumir el desafío (UPDATE atómico `consumed_at is null` → 1 fila; si no, error); localizar la credencial por `credentialId`; verificar firma, origen, RP ID, `userHandle` coincide con el dueño; **contador de firmas**: si el contador del dispositivo es > 0 y no supera el guardado → se rechaza y se marca la passkey `suspect` (posible clon) + auditoría; si ambos son 0 (iCloud/Google Password Manager suelen devolver 0) no se aplica la regla; actualizar `sign_count` y `last_used_at`; verificar `person.status == ACTIVE`, no bloqueada (`lockedUntil`), no `mustChangePassword`; recién ahí `AuthTokenIssuer.issueTokens`.
- Registro de intentos: éxito y fallo en `login_attempt` con `attempted_username = 'passkey'` (sin tabla nueva). El bloqueo por intentos de la **contraseña** no se dispara por fallos de passkey (no hay secreto que adivinar), pero el rate limit por IP sí.

### 5.3.1 Vencimiento por falta de ingreso con contraseña (pedido del dueño, 21-dic)

La passkey deja de servir si pasaron más de `app.passkey.max-days-without-password` días (30 por defecto; `0` = sin vencimiento) desde el último ingreso de esa persona con usuario y contraseña. La fecha vive en `person_passkey_handle.last_password_login_at` (una por persona, no por dispositivo; nace al crear el identificador de la persona, es decir al registrar la primera huella, que ya exige la contraseña). Se reinicia al ingresar con contraseña cuando no hay segundo factor, o con contraseña y código aceptado (el desafío de dos pasos guarda `password_verified` para distinguirlo del que nace de una huella: huella más código **no** reinicia el plazo, ni Google). Al vencer, `POST /auth/passkey/login/verify` responde `401 PASSKEY_PASSWORD_REQUIRED` (el front muestra «Por seguridad, ingresá con tu contraseña.»); la passkey no se borra ni se marca. Las cuentas sin contraseña (solo Google) no vencen. `GET /me/passkeys` expone `expiresAt` (nulo si no hay vencimiento o no hay dispositivos) para mostrar «Vence el …» en Mi perfil.

### 5.4 Varios dispositivos por persona

Lista en Perfil: nombre, ícono celular/computadora (según `transports`/`authenticatorAttachment`), fecha de activación, último uso; acciones **Renombrar** y **Quitar** (diálogo de confirmación; en 390 px los botones pasan a íconos con `aria-label`). `GET /me/passkeys`, `PATCH /me/passkeys/{id}` `{ deviceName }`, `DELETE /me/passkeys/{id}` (204). Solo se pueden tocar las propias (el `{id}` se resuelve siempre contra la persona autenticada; un id ajeno da 404).

### 5.5 Relación con la verificación en dos pasos (criterio del dueño, 21-dic)

Son **dos mecanismos distintos que conviven**. Una passkey con `userVerification=required` ya combina «algo que tenés» (el dispositivo) y «algo que sos o sabés» (huella o PIN), por eso lo habitual (Google, Apple, GitHub) es que **no** pida el código después de ella. Más fricción es más seguridad, y esa elección es **de la persona**:

| Situación | Al entrar con huella | Al entrar con contraseña |
|---|---|---|
| Sin código de dos pasos activado | Entra directo | Entra directo |
| Con código activado, opción apagada (por defecto) | Entra directo | Pide el código |
| Con código activado, opción «Pedir también el código al entrar con huella» encendida | Pide el código (`202 MfaChallengeResponse`) | Pide el código |
| Rol que exige dos pasos (`PLATFORM_ADMIN`, si `app.mfa.platform-admin.required`) | Pide el código siempre; la opción no se puede apagar | Pide el código |

- Activar cualquiera de los dos después del otro no genera conflicto ni orden obligatorio; ninguno desmonta al otro.
- La opción vive en la sección «Ingreso con huella» del Perfil y solo aparece si la persona tiene el código activado. `PUT /me/passkeys/settings` `{ requireMfaCode }`: encenderla no pide nada más; **apagarla pide la contraseña actual** (baja la seguridad). Sin código activado responde `409 MFA_NOT_ENABLED`.
- Si la persona desactiva su código de dos pasos, la opción se apaga sola; si su rol lo exige, el código no se puede desactivar (ya es así hoy).
- Los permisos y el rol activo no cambian: la sesión emitida es idéntica a la del login por contraseña.
- Configuración: `app.passkey.satisfies-mfa` (por defecto `true`) permite exigir el código a todos si el dueño lo decide. Decidido el 21-dic: por defecto la huella entra directo y la persona elige si pide también el código.

### 5.6 Pérdida del celular y revocación

- La contraseña sigue funcionando siempre: perder el dispositivo nunca deja afuera a la persona.
- Autoservicio: desde otro dispositivo (con contraseña) → Perfil → «Quitar».
- **Revocación por administración:** `GET /staff/{personId}/passkeys` (lista) y `DELETE /staff/{personId}/passkeys` `{ reason }` (revoca todas: `revoked_at`, quién y por qué; 204). Además cierra las sesiones de la persona con `SessionRevoker` y deja auditoría. Para alumnos, el mismo par bajo `/students/{personId}/passkeys`. Quién puede: el permiso se define en la grilla (`/permissions/*`), nuevo código `identity.passkeys.revoke` asignado por defecto a Director y Administrativo (mismos roles que hoy restablecen contraseñas; la matriz exacta la fija S4 copiando el patrón de la grilla). Docente/preceptor ven «No tenés permiso» (mockup, estado «Sin permiso»). El motivo es obligatorio (mínimo 5 caracteres), con el componente `ModalMotivo`.

### 5.7 Reglas con la clave temporal (E61)

- Activar una passkey con `mustChangePassword = true` se rechaza: `PasswordChangeRequiredFilter` ya bloquea todo menos `/auth/**`, `GET /me`, `PUT /me/password`, así que `/me/passkeys/**` queda bloqueado **sin tocar el filtro** (403 `PASSWORD_CHANGE_REQUIRED`); el front muestra el estado «Primero cambiá tu contraseña temporal».
- Si la administración le asigna una clave temporal a alguien que ya tenía passkeys, el **login por passkey se rechaza** (401 genérico) hasta que cambie la contraseña: una clave temporal puede significar «cuenta recuperada» y no debe haber atajos que la salteen. Las passkeys no se borran.

### 5.8 Esquema (migraciones V620–V624)

Numeración dentro del bloque reservado; antes de crear cada archivo, `scripts/next-migration.sh --check <n>`.

```sql
create table person_passkey_handle (
    person_id bigint primary key references person on delete cascade,
    user_handle bytea not null unique,
    require_mfa_code boolean not null default false,
    created_at timestamp(6) not null
);

create table person_passkey (
    id bigint generated by default as identity primary key,
    person_id bigint not null references person on delete cascade,
    rp_id varchar(253) not null,
    credential_id bytea not null unique,
    public_key_cose bytea not null,
    sign_count bigint not null default 0,
    aaguid uuid,
    transports varchar(100),
    backup_eligible boolean not null default false,
    backup_state boolean not null default false,
    device_name varchar(60) not null,
    user_agent_summary varchar(120),
    suspect boolean not null default false,
    created_at timestamp(6) not null,
    last_used_at timestamp(6),
    revoked_at timestamp(6),
    revoked_by_person_id bigint references person,
    revoke_reason varchar(200)
);
create unique index ux_person_passkey_name on person_passkey (person_id, lower(device_name)) where revoked_at is null;
create index ix_person_passkey_person on person_passkey (person_id);

create table passkey_challenge (
    id bigint generated by default as identity primary key,
    token_hash varchar(64) not null unique,
    purpose varchar(12) not null,
    person_id bigint references person on delete cascade,
    options_json text not null,
    ip_address varchar(45),
    expires_at timestamp(6) not null,
    consumed_at timestamp(6),
    created_at timestamp(6) not null
);
create index ix_passkey_challenge_expires on passkey_challenge (expires_at);
```

| Archivo | Contenido |
|---|---|
| V620 | `person_passkey_handle`, `person_passkey` |
| V621 | `passkey_challenge` |
| V622 | Código de permiso `identity.passkeys.revoke` y su asignación por defecto (si la grilla lo requiere en migración) |
| V623 | Reservada para el permiso de revocación (S4) |
| V624 | `person_passkey_handle.last_password_login_at`, `mfa_challenge.password_verified` y la acción de auditoría `PASSKEY_SUSPECT_COUNTER` en el CHECK de `audit_log` (S3) |

- `purpose` ∈ `REGISTER`, `LOGIN`. `token_hash` es el SHA-256 del `challengeId` opaco (mismo patrón que `mfa_challenge`); `options_json` guarda las opciones emitidas (incluido el desafío aleatorio de 32 bytes) para validar la respuesta. `person_id` es nulo en el login descubrible.
- Baja de una passkey por la propia persona: borrado físico (no hay dato que auditar más allá del registro de auditoría). Revocación por administración: `revoked_at` (queda trazada) y deja de aceptarse.
- No se guarda biometría ni nada del dispositivo: solo la clave pública, el contador y metadatos.

### 5.9 Auditoría, privacidad y rate limit

- `AuditAction` nuevas: `PASSKEY_REGISTERED`, `PASSKEY_RENAMED`, `PASSKEY_REMOVED`, `PASSKEY_REVOKED_BY_ADMIN`, `PASSKEY_SUSPECT_COUNTER`. Registran persona, id de passkey y nombre; nunca la clave, el `credentialId` completo ni el `User-Agent` íntegro. Verificar en S1 si `AuditAction` tiene restricción en base (enum como texto sin `check` constraint: **no verificado**).
- Rate limit: `PasskeyRateLimiter` por IP en `options` y `verify` (10/min, configurable), 429 con el mensaje común del login; y por persona en el registro (misma capacidad que MFA).
- Retención: `IdentityDataRetentionJob` borra `passkey_challenge` vencidos o consumidos con más de un día.
- Datos personales: el nombre del dispositivo lo escribe la persona y se muestra solo a ella y a quien tenga el permiso de revocar. El repo es público: ningún dato real en fixtures ni en el PR.

### 5.10 Compatibilidad

| Entorno | Estado esperado | Notas |
|---|---|---|
| Chrome / Edge Android | Passkey con huella/rostro/PIN del sistema; autocompletado condicional | Sincronización con Google Password Manager: la passkey aparece en otros dispositivos del mismo usuario Google |
| Safari iOS / iPadOS, Safari macOS | Face ID / Touch ID; passkey en iCloud Keychain | Requiere iOS 16 / macOS Ventura o posterior (conocimiento previo, **verificar** el mínimo con el parque real del instituto) |
| Chrome / Edge / Firefox escritorio | Windows Hello, Touch ID, o celular por QR (híbrido) | Firefox: autocompletado condicional **no verificado** |
| **PWA instalada** (pantalla de inicio) | **No verificado.** Hay reportes de fallas de passkeys al abrir páginas de login desde accesos directos de iOS ([foro de Apple](https://developer.apple.com/forums/thread/815784)); sin datos concluyentes para PWA standalone | Prueba obligatoria en S5 en iPhone y Android reales antes de prometerlo al instituto. Plan de contingencia: si falla en PWA, el botón sigue disponible pero se agrega «Abrir en el navegador» y la contraseña queda de respaldo |
| WebView embebida (apps que abren links) | Limitado | Se oculta el botón si falla la detección |
| Dispositivo sin biometría | El sistema ofrece **PIN/patrón del dispositivo** si hay bloqueo de pantalla; `userVerification: required` lo cubre | Sin bloqueo de pantalla configurado: no se puede crear passkey → mensaje «Este dispositivo no permite…» y se sigue con contraseña |
| Página sin contexto seguro (LAN por IP) | No disponible | Sección 2.3 |

El front hace *feature detection* (`isSecureContext`, `PublicKeyCredential`, `isUserVerifyingPlatformAuthenticatorAvailable`), nunca por `User-Agent`.

### 5.11 Contrato de API (OpenAPI aditivo)

Solo rutas y esquemas nuevos; ningún cambio rompedor (verificar con `scripts/contract-diff.sh`; sin etiqueta `contract-break-approved`). Respuestas de error con códigos nuevos en `docs/api/error-catalog.md` y mensajes en el front (`features/identity/lib/passkeyErrors.js`, como `mfaErrors.js`).

| Método y ruta | Auth | Respuestas |
|---|---|---|
| `GET /auth/passkey/availability` | pública | 200 `{available}` |
| `POST /auth/passkey/login/options` | pública | 200 `{challengeId, publicKey}`; 404 `PASSKEY_NOT_AVAILABLE`; 429 |
| `POST /auth/passkey/login/verify` | pública | 200 `AuthResponse` + cookie; 202 `MfaChallengeResponse`; 401 `INVALID_PASSKEY`; 429 |
| `GET /me/passkeys` | sesión | 200 lista y `requireMfaCode` |
| `PUT /me/passkeys/settings` | sesión | 200; 409 `MFA_NOT_ENABLED`; 400 contraseña al apagar |
| `POST /me/passkeys/registration/options` | sesión | 200; 400/401 contraseña; 403 clave temporal; 409 `PASSKEY_LIMIT_REACHED`; 429 |
| `POST /me/passkeys/registration/verify` | sesión | 201; 400 `INVALID_PASSKEY_CHALLENGE`; 409 `PASSKEY_ALREADY_REGISTERED` |
| `PATCH /me/passkeys/{id}` | sesión | 200; 404; 409 nombre repetido |
| `DELETE /me/passkeys/{id}` | sesión | 204; 404 |
| `GET /staff/{id}/passkeys`, `GET /students/{id}/passkeys` | permiso | 200 |
| `DELETE /staff/{id}/passkeys`, `DELETE /students/{id}/passkeys` | permiso | 204 con `{reason}`; 403 |

Módulos (ADR 0002): todo en `identity` (`controller`, `usecase`, `service`, `specialist`, `entity`, `repository`, `dto`), sin dependencias nuevas hacia otros módulos; la librería se usa solo dentro de `specialist` (un `PasskeyRelyingParty` que arma `RelyingParty` desde la configuración). Reglas del repo: identificadores en inglés, **sin comentarios ni javadoc** en código nuevo, nombres de tests en inglés, `package-info.java` solo si se crea un paquete nuevo.

## 6. Mockups

Artifact: https://claude.ai/artifact/3YaruruiALEVdp2jxqcXP4 (selector de pantalla, tema, ancho y estado). Revisión `ux-advisor`: **APROBADO CON AJUSTES**; aplicados: errores y carga dentro de los diálogos (contraseña incorrecta, límite, cancelación, ya activada, vencimiento), motivo obligatorio con botón deshabilitado, sección oculta por completo sin permiso (Docente y Preceptor, decisión de Gabriel del 21-dic: sin aviso), estados cargando y error de la lista, `aria-labelledby` y Escape en diálogos, diálogos dentro del marco móvil como hoja inferior, «Renombrar» (íconos en 390 px), texto sin tecnicismos. Pendientes para la implementación (no son del mockup): usar los componentes reales (`Dialog`/`ConfirmActionDialog`, `ModalMotivo`, `StatusPill`, `EmptyState`, `LoadErrorState`, `Skeleton`, `PasswordInput`), el botón de Google real en Login, `aria-live` en «Esperando tu huella», y verificar contraste AA con las herramientas del navegador. Las skills `mockup-direccion-b` / `vidrio-liquido-mockup` que nombran `CLAUDE.md` y el encargo **no existen en este entorno**: el mockup se armó a mano con los tokens de `frontend/src/theme/tokens.css` (copiados al archivo; si cambian, hay que re-sincronizar). La pantalla requiere aprobación explícita del dueño antes de codificar (`docs/context/frontend.md`).

Mapa de componentes reales: Login → `Card`, `AuthCardTitle`, `Input`, `PasswordInput`, `Button` (primary / outline), `Notice`. Perfil → sección hermana de `MfaSettingsSection`, `Card`, `Button`, `Notice`, `EmptyState`, `Skeleton`, `LoadErrorState`, `StatusPill`, `Dialog`. Administración → `ModalMotivo`, `StatusPill`, `EmptyState` para la lista vacía; sin permiso la sección no se muestra.

## 7. Casos de test

Backend (JUnit, sin mocks del reloj real: `ApplicationTime`; los de integración con Testcontainers según `docs/context/testing.md`):
- `registrationStoresCredentialWithCurrentRpId`, `registrationRejectsOriginOutsideAllowedList`, `registrationRejectsWrongRpIdHash`, `registrationRejectsMissingUserVerification`, `registrationRequiresCurrentPassword`, `registrationBlockedWhilePasswordChangeRequired`, `registrationRejectsDuplicateCredential`, `registrationRejectsBeyondLimit`.
- `loginWithValidAssertionIssuesTokensAndRefreshCookie`, `loginWithConsumedChallengeFails`, `loginWithExpiredChallengeFails`, `challengeIsConsumedAtomicallyUnderConcurrentVerify`, `loginWithUnknownCredentialReturnsGenericError`, `loginForInactiveOrLockedPersonReturnsGenericError`, `loginRejectedWhilePasswordChangeRequired`, `loginRejectsUserHandleOfAnotherPerson`.
- `signCountRegressionMarksPasskeySuspectAndRejects`, `zeroSignCountOnBothSidesIsAccepted`.
- `passkeyLoginSkipsMfaByDefault`, `passkeyLoginAsksCodeWhenPersonOptedIn`, `passkeyLoginAlwaysAsksCodeWhenRoleRequiresMfa`, `passkeyDoesNotDisableExistingTotp`, `enablingTotpAfterPasskeyKeepsBothWorking`, `disablingTotpTurnsOffRequireCodeOption`, `turningOptionOffRequiresCurrentPassword`, `optionRequiresTotpEnabled`.
- `removePasskeyOfAnotherPersonReturns404`, `adminRevokeRequiresPermissionAndReason`, `adminRevokeEndsSessionsAndAudits`, `revokedPasskeyCannotLogIn`.
- `rateLimitReturns429AfterCapacity`, `endpointsReturn404WhenDisabled`.
- `startupFailsWhenRpIdIsAnIpAddress`, `startupFailsWhenOriginHostIsOutsideRpId`, `startupAllowsLocalhostOnlyInLocalProfile`.
- `credentialsFromAnotherRpIdAreNotOffered`.
- Arquitectura: pasar `ModulePatternRulesTest`, `JavadocOnlyInPackageInfoTest`, línea base de violaciones de módulos sin aumento; contrato OpenAPI aditivo; `pre-migration-checks.sql` actualizado si corresponde.

Frontend (Vitest + MSW): botón oculto sin `isSecureContext`, sin `PublicKeyCredential` o con `available=false`; ingreso feliz con botón; autocompletado condicional abortado al enviar el formulario; cancelación (`NotAllowedError`) muestra el aviso neutro sin marcar error de cuenta; cada código de error del catálogo muestra su texto; activación con contraseña incorrecta y con 429; lista con skeleton, vacía, con error y con dispositivos; quitar y renombrar; sección en estado «clave temporal»; admin sin permiso.

Pruebas manuales obligatorias (no se automatizan): iPhone Safari, iPhone con la PWA instalada, Android Chrome (con y sin PWA), Windows Hello, y un equipo del instituto en el wifi.

## 8. Rebanadas verticales, orden y estimación

Estimaciones de una sesión del equipo (horas de trabajo asistido, sin la espera de revisión y CI).

| # | Rebanada | Qué entrega | Depende de | Est. |
|---|---|---|---|---|
| S0 | **Infra y verificación** | Confirmar dominio HTTPS y orígenes, split-DNS del instituto, actualizar `docs/deploy/` (hoy describe LAN sin HTTPS), variables `PASSKEY_*` en `.env.example`; prueba de una página de WebAuthn mínima con el CSP real | Decisión Q1 | 3–4 h |
| S1 | Base backend | Dependencia Yubico, configuración y validación de arranque, `PasskeyRelyingParty`, V620–V621, repositorios y entidades, `passkey_challenge`, limpieza en `IdentityDataRetentionJob`, `GET availability` | S0 | 6–8 h |
| S2 | Registro y gestión (backend + Perfil) | Endpoints `/me/passkeys/**`, auditoría, front: sección en Perfil con lista, activar, renombrar, quitar; mensajes | S1, mockup aprobado | 10–12 h |
| S3 | Ingreso con passkey (backend + Login) | `/auth/passkey/login/*`, contador de firmas, reglas de MFA/clave temporal/estado de la persona, botón y autocompletado condicional | S2 | 10–12 h |
| S4 | Revocación por administración | Permiso (V622), endpoints de staff/alumno, `ModalMotivo`, sección oculta sin permiso | S2 | 5–6 h |
| S5 | Pruebas en dispositivos y PWA | Matriz de la sección 5.10 en equipos reales, ajustes, guía para el instituto | S3 | 4–6 h |
| S6 | Documentación y cierre | Runbook (cambio de dominio, qué pasa con las passkeys), ayuda al usuario en `/ayuda`, liberar V623–V624 si no se usan | S5 | 2–3 h |

Total estimado: **40–51 h** de trabajo asistido en 7 PRs chicos. Camino crítico: S0 → S1 → S2 → S3. Cada PR lleva etiqueta `(E65 …)` y cumple las reglas de `CLAUDE.md` (CI local antes de abrir, PRs contra `develop`).

## 9. Riesgos y no verificado

- **PWA instalada** (sobre todo iOS): sin evidencia concluyente; prueba obligatoria en S5.
- **Dominio cambiante / Cloudflare**: las passkeys quedan atadas al RP ID; mitigaciones en 2.3.
- **Dato de producción** (dominio HTTPS) informado por la sesión de coordinación, no verificado desde la nube.
- **Compatibilidad de Jackson 2 de Yubico con Boot 4**: se verifica en S1.
- **Passkeys sincronizadas**: la cuenta del proveedor (Google/Apple) pasa a ser parte de la seguridad; se registra `backup_eligible/backup_state`, sin imponer política.
- **Doble entrada**: usuarios en la LAN por IP no verán el botón; el mensaje del Perfil los orienta.
- **Cookie `Secure`**: el entorno LAN por IP necesita `REFRESH_COOKIE_SECURE=false`, el de HTTPS `true`; con las dos entradas a la vez, una sola instalación tiene un solo valor. Si coexisten, la cookie debería decidirse por esquema de la petición (`X-Forwarded-Proto`): fuera del alcance de E65, anotarlo para la tarea de infraestructura (S0).

## 10. Preguntas al dueño

**Resueltas el 21-dic-2026: el dueño aceptó la recomendación en Q1, Q2 y Q3.** Q1(a): el instituto pasa a entrar por el dominio HTTPS (S0 verifica el DNS local); Q2(b): la huella reemplaza el TOTP salvo `PLATFORM_ADMIN`; Q3(a): revocan Director y Administrativo. Se conserva el texto original como registro.

**Q1 · Entrada HTTPS para todos**
- Contexto: la huella solo funciona entrando por `https://plataforma.agustinabermejo.edu.ar`; la LAN por IP (`http://192.168.10.1`) nunca la va a soportar.
- Pregunta: ¿los equipos y celulares del instituto deben pasar a entrar siempre por el dominio HTTPS?
- Opciones: (a) sí, con una entrada de DNS en el router del instituto: todos usan huella, requiere internet para entrar; (b) no, dentro del instituto sigue la IP y la huella queda para quien entra por internet: sin cambios en la red, menos usuarios con huella.
- Recomiendo: (a) si el parque de celulares entra por el wifi del instituto, porque es el único camino para que la huella llegue a quien más la usa; antes confirmar en S0 si el DNS actual ya resuelve el dominio.
- Mientras tanto: diseño y mockup avanzan; S0 verifica el DNS y no se codifica nada.

**Q2 · ¿La huella reemplaza el segundo factor? (afinada el 21-dic: lo decide cada persona, ver 5.5)**
- Contexto: hoy la verificación en dos pasos (código de la app) es opcional y obligatoria solo para el operador de plataforma.
- Pregunta: ¿quien entra con huella se saltea el código de dos pasos?
- Opciones: (a) sí para todos, también para el operador de plataforma; (b) sí, salvo el operador de plataforma, que sigue con el código; (c) no: huella y código siempre.
- Resolución: aceptada la recomendación y refinada: por defecto la huella basta y la persona puede elegir pedir también el código; el rol que lo exige lo pide siempre. Recomendación original: (b), porque la huella ya es un segundo factor y (c) quita la comodidad pedida, mientras que el operador de plataforma tiene el mayor privilegio (config `PASSKEY_SATISFIES_MFA_PLATFORM_ADMIN`, reversible).
- Mientras tanto: el diseño asume (b).

**Q3 · Quién puede revocar huellas de otras personas**
- Contexto: si alguien pierde el celular puede quitar la huella desde otro dispositivo, pero necesita ayuda si perdió también la contraseña.
- Pregunta: ¿quién revoca las huellas de otra persona?
- Opciones: (a) Director y Administrativo (los que hoy restablecen contraseñas); (b) solo Director.
- Recomiendo: (a), mismo criterio que el restablecimiento de contraseña.
- Mientras tanto: el permiso va por la grilla, ajustable sin migración nueva.

Decisiones del día a día que se tomaron sin preguntar están al final del informe del PR («Decisiones que tomé»).

## Fuentes

- [Chromium, Origins that support WebAuthn](https://chromium.googlesource.com/chromium/src/+/main/content/browser/webauth/origins.md)
- [MDN, Web Authentication API](https://developer.mozilla.org/en-US/docs/Web/API/Web_Authentication_API) · [MDN, Secure contexts](https://developer.mozilla.org/en-US/docs/Web/Security/Secure_Contexts)
- [web.dev, RP ID deep dive](https://web.dev/articles/webauthn-rp-id) · [w3c/webauthn#1358 (IP como RP ID)](https://lists.w3.org/Archives/Public/public-webauthn/2020Jan/0041.html)
- [Yubico java-webauthn-server](https://developers.yubico.com/java-webauthn-server/) · [Maven Central](https://central.sonatype.com/artifact/com.yubico/webauthn-server-core/)
- [Spring Security, Passkeys](https://docs.spring.io/spring-security/reference/servlet/authentication/passkeys.html)
- [Tailscale, Enabling HTTPS](https://tailscale.com/kb/1153) · [Tailscale Funnel](https://tailscale.com/kb/1223/funnel)
- [Apple Developer Forums, passkeys desde accesos directos del Home Screen](https://developer.apple.com/forums/thread/815784)
