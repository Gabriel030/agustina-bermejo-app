# Despliegue de producción

Un despliegue por instituto, con el mismo código. Funciona en cualquier servidor con Docker y
Docker Compose v2. El modelo decidido es un **servidor Linux propio, todo autohosteado**: las
imágenes se construyen en el propio servidor (sin registro de imágenes) y el dominio es gratis con
DNS dinámico (ver «DNS dinámico (deSEC)»).

## Cómo está armado

```
Internet --443/80--> Caddy (imagen "frontend") --/api/*--> backend:8080 --> postgres:5432
                        |
                        +--> estáticos del front (con fallback a index.html)
```

- **Un solo origen.** El navegador habla con `https://<dominio>` para todo. La API vive en
  `/api/*`; Caddy le saca el prefijo `/api` antes de pasarle el pedido al backend, así que los
  contratos del backend no cambian. No hay CORS ni preflight.
- **Solo Caddy está expuesto** (puertos 80 y 443). Backend y Postgres están en una red interna
  de Docker. El backend sale a internet por una red aparte (Brevo, Google, Mercado Pago).
- **Caddy saca y renueva el certificado HTTPS solo** para el dominio de `SITE_ADDRESS`.
- Las cabeceras de seguridad (CSP, HSTS, etc.) y la política de caché las pone Caddy:
  `frontend/Caddyfile`. `index.html`, `sw.js`, `manifest.webmanifest` y `theme-init.js` van con
  `no-cache`; `/manifest.webmanifest` no sale de un archivo: Caddy lo pide al backend
  (`/institution/manifest.webmanifest`), que arma nombre e íconos del instituto (el ícono cargado en
  el branding, o los estáticos de `/icons/` si no hay); `/assets/*` (con hash en el nombre) va `immutable` por un año.
- Los endpoints internos de actuator (métricas, prometheus) devuelven 404 desde afuera. Solo
  `GET /api/actuator/health` es público.
- La IP real del cliente llega al backend por `X-Forwarded-For`. El backend confía en Caddy por
  `TRUSTED_PROXIES_REGEX` y `FORWARD_HEADERS_STRATEGY=native`, de modo que el bloqueo de
  recuperación de clave y el rate limit cuentan por cliente y no por la IP del proxy.
- Rate limit: lo hace el backend (Bucket4j). Caddy solo limita el tamaño del pedido (12 MB).

Archivos: `docker-compose.prod.yml`, `backend/Dockerfile`, `frontend/Dockerfile`,
`frontend/Caddyfile`, `deploy/.env.example`; para staging, `deploy/staging/`; overlay de
GlitchTip: `deploy/glitchtip/docker-compose.glitchtip.yml`.

## Antes de empezar (una sola vez por instituto)

1. Un servidor Linux con Docker (`docker --version` y `docker compose version` tienen que andar),
   con IP local fija y los puertos 80 y 443 del router reenviados a él. El 80 es necesario: el
   certificado se saca con el desafío HTTP-01 de Let's Encrypt. Si la IP del router no es pública
   (CGNAT), HTTP-01 no llega: hay que pedirle al proveedor una IP pública.
2. Un subdominio gratis de deSEC (`<nombre>.dedyn.io`) con el token de actualización, y el servicio
   `ddns` de este repo corriendo (sección «DNS dinámico (deSEC)»). Caddy no puede sacar el
   certificado hasta que el DNS resuelva a la IP pública.
3. Credenciales de los servicios externos: Brevo (SMTP), Google Cloud (Client ID de OAuth, con el
   dominio como origen de JavaScript autorizado) y Mercado Pago (access token y secreto del
   webhook). Los dos últimos son opcionales si todavía no se usan.

## Primer despliegue

```bash
git clone <repo> agustina-bermejo-app && cd agustina-bermejo-app
git fetch --tags && git checkout <tag>   # siempre un tag de git, no una rama
cp deploy/.env.example deploy/.env
chmod 600 deploy/.env
```

Editar `deploy/.env`. Las que no se pueden dejar con el valor de ejemplo:

| Variable | Qué poner |
|---|---|
| `APP_VERSION` | El tag que se despliega, igual al de `git checkout` (por ejemplo `v1.4.0`). Etiqueta las imágenes locales y es lo que permite volver atrás sin reconstruir |
| `SITE_ADDRESS` | El dominio, sin `https://` |
| `APP_INSTITUTION_NAME` | Opcional. Nombre del instituto que muestra la app instalada (PWA), por ejemplo `Instituto San Martín`; por defecto `Agustina Bermejo`. El nombre corto del ícono es el mismo si tiene hasta 12 caracteres; si no, la primera palabra más la inicial de la segunda (`Agustina B.`) |
| `CORS_ALLOWED_ORIGINS`, `FRONTEND_BASE_URL` | `https://<dominio>` |
| `BACKEND_BASE_URL` | `https://<dominio>/api` |
| `POSTGRES_PASSWORD` | `openssl rand -base64 32 \| tr -d '/+='` |
| `JWT_SECRET` | `openssl rand -base64 48 \| tr -d '\n'` |
| `JWT_SECRET` (paso previo al release 24.4) | Antes de desplegar, verificar que el valor actual tenga al menos 32 caracteres y al menos 10 distintos (`printf %s "$JWT_SECRET" \| fold -w1 \| sort -u \| wc -l`). Si no, el backend no arranca y el log dice `jwt.secret debe tener al menos 10 caracteres distintos`; rotarlo con el procedimiento de `docs/security/secrets-rotation.md` |
| `JWT_ACCEPT_MISSING_AUDIENCE` | Opcional, `true` por defecto. Acepta los access tokens emitidos antes de que existiera `aud` (duran 15 min). Dejarlo en `true` en el release 24.4 y pasarlo a `false` en el siguiente |
| `BROADCAST_UNSUBSCRIBE_SECRET` | `openssl rand -base64 48 \| tr -d '\n'`, distinta de `JWT_SECRET`; sin ella el backend no arranca en prod ni en staging |
| `PASSKEY_ENABLED` | Opcional, `false` por defecto. Con `true` se activa el ingreso con huella (passkeys). Con `true` el arranque falla si `PASSKEY_RP_ID` o `PASSKEY_ALLOWED_ORIGINS` no son válidos |
| `PASSKEY_RP_ID` | El dominio sin esquema ni puerto, en minúsculas (por ejemplo `plataforma.agustinabermejo.edu.ar`). No puede ser una IP. **Cambiar el dominio deja huérfanas las passkeys ya registradas**: la contraseña sigue funcionando, pero cada persona tiene que volver a activar la huella |
| `PASSKEY_RP_NAME` | Opcional. Nombre que muestra el dispositivo al registrar la huella (`Red Escuela` por defecto) |
| `PASSKEY_ALLOWED_ORIGINS` | Orígenes `https://...` separados por coma, sin barra final, cuyo host sea `PASSKEY_RP_ID` o un subdominio |
| `PASSKEY_MAX_PER_PERSON` | Opcional, `10` por defecto. Tope de passkeys activas por persona |
| `PASSKEY_CHALLENGE_SECONDS` | Opcional, `120` por defecto. Vigencia del desafío de registro o ingreso |
| `PASSKEY_SATISFIES_MFA` | Opcional, `true` por defecto. Con `true` entrar con huella no pide el código de dos pasos (salvo opción de la persona o rol que lo exige); con `false` se pide siempre |
| `PASSKEY_MAX_DAYS_WITHOUT_PASSWORD` | Opcional, `30` por defecto, `0` = sin vencimiento. Días desde el último ingreso con usuario y contraseña a partir de los cuales la huella deja de servir y se pide la contraseña (la huella no se borra; el contador se reinicia al ingresar con contraseña) |
| `MAIL_SMTP_*`, `MAIL_HOURLY_LIMIT`, `MAIL_FROM_ADDRESS` | Los de la casilla SMTP (DonWeb u otra); ver «Correo por SMTP propio». Con Brevo siguen valiendo `BREVO_SMTP_USERNAME` y `BREVO_SMTP_KEY` |
| `RESILIENCE_ENABLED` | Opcional. Circuit breakers y bulkheads de las integraciones externas; en `prod` y staging es `true` por defecto. Poner `false` solo para apagarlos ante un incidente. Límites en `docs/context/overload-protection.md` |
| `GOOGLE_OAUTH_CLIENT_ID` y `VITE_GOOGLE_CLIENT_ID` | El mismo Client ID en las dos |

**Passkeys y HTTPS (nota de la coordinación, no verificada desde el repositorio ni desde esta sesión).** Las passkeys solo funcionan en un contexto seguro con un dominio como RP ID. Según informó la coordinación, la entrada HTTPS `https://plataforma.agustinabermejo.edu.ar` las soporta; la entrada de la LAN por IP y `http` (por ejemplo `http://192.168.10.1`) no las soporta ni con configuración. Mientras no haya HTTPS con dominio, dejar `PASSKEY_ENABLED=false`. Verificar el dominio y el DNS del instituto antes de activarlas. Cómo prenderlas, apagarlas, cambiar de dominio y revocarlas: [passkeys.md](passkeys.md).

Después:

```bash
docker compose --env-file deploy/.env -f docker-compose.prod.yml build
docker compose --env-file deploy/.env -f docker-compose.prod.yml up -d --no-build
docker compose --env-file deploy/.env -f docker-compose.prod.yml ps
```

Los servicios llevan `pull_policy: never`: `BACKEND_IMAGE` y `FRONTEND_IMAGE` no pueden apuntar a un registro. El build y el arranque van separados a propósito (ver «Actualizar a una versión nueva»). El build
(varios minutos) y Flyway crea todas las tablas en la base
vacía (330 migraciones hasta la V484 en `develop`). Cuando `ps` muestre los tres servicios `healthy`, verificar:

```bash
curl -fsS https://<dominio>/api/actuator/health       # {"status":"UP",...}
curl -sI https://<dominio>/ | grep -i "content-security\|strict-transport"
```

y entrar a `https://<dominio>` desde el navegador.

> Para probar en una máquina sin dominio: `SITE_ADDRESS=:80` y `HTTP_PORT=8088`; queda en HTTP plano
> en `http://localhost:8088` (sin HTTPS, así que el login con Google no funciona).

### Atajo para no repetir flags

```bash
export COMPOSE_FILE=docker-compose.prod.yml
alias dc='docker compose --env-file deploy/.env'
```

El resto de este documento usa `dc` para abreviar.

## Aprovisionar un instituto nuevo (script)

`deploy/provision-institute.sh <slug> <dominio>` arma el `.env` de un instituto a partir de
`deploy/.env.example`: fija `COMPOSE_PROJECT_NAME` (el slug), el dominio y las URL derivadas
(`SITE_ADDRESS`, `CORS_ALLOWED_ORIGINS`, `FRONTEND_BASE_URL`, `BACKEND_BASE_URL`,
`MAIL_FROM_ADDRESS`) y genera con `openssl` los secretos: `POSTGRES_PASSWORD`, `JWT_SECRET`,
`BROADCAST_UNSUBSCRIBE_SECRET`, `ACTUATOR_USER`/`ACTUATOR_PASSWORD` y las claves de GlitchTip.

```bash
deploy/provision-institute.sh escuela-norte escuela-norte.dedyn.io            # escribe deploy/.env
deploy/provision-institute.sh escuela-norte escuela-norte.dedyn.io --output deploy/instances/escuela-norte.env
```

- **No pisa nada**: si el archivo de salida ya existe, termina con error y no lo toca. Para
  regenerarlo hay que borrarlo a propósito.
- El archivo queda con permisos `600`. No se sube al repo (`deploy/.env` está en `.gitignore`;
  si se usa `--output` en otra carpeta, asegurarse de que también lo esté).
- **No genera credenciales de terceros.** Quedan vacías y se completan a mano: `APP_VERSION`,
  Brevo (`BREVO_SMTP_USERNAME`, `BREVO_SMTP_KEY`, `BREVO_API_KEY`), Google (`GOOGLE_OAUTH_CLIENT_ID`
  y `VITE_GOOGLE_CLIENT_ID`) y, si se usan, Mercado Pago.
- Para varios institutos en un mismo servidor, un archivo por instituto y se elige con
  `--env-file` y `ENV_FILE` (ver «Primer despliegue»).

Después sigue el «Primer despliegue» de arriba.

## Versión desplegada

Cada despliegue informa qué versión corre:

- **Backend**: `GET /api/actuator/info` devuelve `app.version`, `app.commit` y `app.built-at`. Pide
  las credenciales de actuator (`ACTUATOR_USER` / `ACTUATOR_PASSWORD`, autenticación básica) y Caddy
  lo bloquea hacia afuera, así que se consulta desde el servidor:
  `docker compose --env-file deploy/.env -f docker-compose.prod.yml exec backend wget -qO- --user "$ACTUATOR_USER" --password "$ACTUATOR_PASSWORD" http://127.0.0.1:8080/actuator/info`.
- **Front**: el pie de la pantalla del Director muestra `Versión <tag> · <sha> · <fecha>`.
- Los valores se hornean al construir las imágenes. `APP_VERSION` sale de `deploy/.env`; el sha y la
  fecha los pasa quien construye:

```bash
GIT_SHA=$(git rev-parse --short HEAD) BUILD_TIME=$(date -u +%Y-%m-%dT%H:%M:%SZ) \
  docker compose --env-file deploy/.env -f docker-compose.prod.yml build
```

Sin `GIT_SHA` y `BUILD_TIME` el backend informa `unknown` y el front muestra solo el tag. Sin
`APP_VERSION` real (build vacío) el pie del front no se muestra: nunca se muestra un timestamp como versión.

La versión, el sha y la fecha viajan dentro del bundle público del front: cualquiera que abra la
página puede leerlos. Que solo el Director vea el pie es un filtro visual, no un control de acceso;
no hay que tratar esos datos como secretos.

## Desplegar con deploy.sh

Decisión de Gabriel (DC-47): el despliegue se hace con scripts que corren **en el servidor**, sin
workflow de GitHub Actions por SSH y sin claves de producción en GitHub. El procedimiento manual
de las secciones «Actualizar a una versión nueva», «Prueba posterior al despliegue» y «Rollback»
queda como referencia (es lo que los scripts automatizan) y como plan B si un script falla.

```bash
export BACKUP_DIR=/mnt/segundo-disco/backups   # existente, fuera del volumen de Docker
deploy/deploy.sh <tag> --dry-run               # imprime lo que haría y no cambia nada
deploy/deploy.sh <tag>                         # pide confirmación si el diagnóstico es destructivo, ilegible o con errores
deploy/deploy.sh <tag> --accept-destructive    # acepta eso sin preguntar (el diagnóstico igual se guarda)
```

`--yes` no pregunta lo no destructivo, pero **no** salta ninguna confirmación destructiva: para eso
existen `--accept-destructive` (diagnóstico) y `--accept-drop-database` (restauración en `rollback.sh`).

Antes: poner `APP_VERSION=<tag>` en `deploy/.env` (el script falla si no coincide con el tag).
Opciones: `--env-file <ruta>` (por defecto `deploy/.env`); `BACKUP_DIR`, `--env-file` y `--restore` pueden ser rutas relativas al directorio desde el que se corre. Variables: `BACKUP_DIR` (obligatoria),
`SMOKE_BASE_URL` (por defecto `https://<SITE_ADDRESS>`; con `SITE_ADDRESS=:80` es
`http://localhost:<HTTP_PORT>`, o `http://<BIND_IP>:<HTTP_PORT>` si hay `BIND_IP`), `DEPLOY_MIN_FREE_MB` (2048),
`DEPLOY_HEALTH_TIMEOUT` (300 s).

Qué hace, en orden:

1. Prechequeos: Docker y Compose v2, las reglas de red de Docker en iptables (se omite si no se
   pueden leer), el tag existe (`git fetch --tags`), árbol limpio, espacio en
   `BACKUP_DIR` y `APP_VERSION` igual al tag.
2. Anota la versión actual (tag de la imagen del backend en marcha) y el commit, y la versión de Flyway.
   Se niega a seguir si la versión anterior es vacía o `local`, si faltan sus imágenes locales (el
   rollback no sería posible) o si el tag es más viejo que la base.
3. Copia de la base con `pg_dump -Fc` a `BACKUP_DIR` (`pre-deploy-<fecha>-to-<tag>.dump`), verificando
   que no esté vacía y que `pg_restore -l` la lea. Sin copia válida no sigue.
4. Lista las migraciones nuevas y corre `docs/release/pre-migration-checks.sql` (del tag, solo
   lectura) contra la base viva; la salida queda junto a la copia (`.pre-migration-checks.txt`).
   Hay que guardarla antes del release: V528 es **irreversible**. Se pide confirmación si la salida
   trae el marcador `[DESTRUCTIVO]` (migraciones que borran o inventan datos), si `psql` falla, si
   falta la leyenda «Diagnostico de solo lectura» o si hay errores de SQL. El SQL empieza con
   `\set ON_ERROR_STOP off` a propósito (un error aislado no frena el resto), así que `psql` no corta
   solo: el cierre es por el código de salida, la leyenda y la búsqueda de `ERROR:`. Los bloques que
   corren siempre (V470) dicen «ABORTA» pero no llevan el marcador: abortar es fallar sin tocar datos.
5. `git checkout <tag>`, build con `GIT_SHA` y `BUILD_TIME`, `up -d --no-build` y espera a que
   postgres, backend y caddy estén sanos.
6. `deploy/smoke.sh --require-migrations` con `SMOKE_DB_VERSION_CMD`.

Si algo falla **antes de que corran migraciones** (la versión de Flyway no cambió), vuelve solo el
código a la versión anterior, sin reconstruir. Si **ya corrieron**, no restaura nada: imprime los
pasos de restauración (los de «Rollback») y sale con error.

```bash
deploy/rollback.sh <tag-anterior>                              # solo código, sin reconstruir
deploy/rollback.sh <tag-anterior> --restore <copia.dump>       # además restaura la base (pide escribir RESTAURAR)
```

`--restore` primero comprueba la copia con `pg_restore -l`, toma una copia de la base actual
(`pre-rollback-*.dump` en `BACKUP_DIR`) y recién entonces para backend y caddy y restaura; si la
restauración falla imprime cómo seguir. `--accept-drop-database` salta la pregunta.

### Límites conocidos de los scripts

- Con `BACKEND_IMAGE` o `FRONTEND_IMAGE` fijadas en `deploy/.env`, el chequeo de la imagen anterior
  valida esa imagen fijada y el rollback no cambia de imagen (solo cambia `APP_VERSION` y el código).

- Una migración que tarde más que `DEPLOY_HEALTH_TIMEOUT` hace fallar la espera aunque Flyway siga
  trabajando; subir el valor para releases con migraciones largas. La versión de Flyway se compara
  con `max(version)`: no ve migraciones repetibles ni versiones intermedias salteadas.
- `BACKUP_DIR` tiene que estar fuera del volumen de Docker (idealmente otro disco). Lo escrito entre
  el `pg_dump` y el arranque de la versión nueva se pierde si se restaura esa copia. `pg_restore -l`
  solo prueba que el índice (TOC) de la copia se lee; la prueba real de una copia es restaurarla
  (ver `backup-and-restore.md`).
- El script construye dentro de la misma ejecución: no separa el build de la ventana de corte. Un
  `--build-only` para construir antes queda como mejora futura.
- Si se interrumpe (Ctrl+C o `kill`) no recupera nada solo: imprime el estado y cómo seguir. Tras un
  rollback automático el árbol queda en el commit anterior (cabeza separada).

Los scripts son idempotentes, no escriben secretos en pantalla ni en argumentos (leen del
`deploy/.env` solo `APP_VERSION`, `SITE_ADDRESS`, `HTTP_PORT` y `BIND_IP`) y se prueban con `docker` y `git` simulados:
`bash deploy/deploy.test.sh`. Una versión por workflow con SSH (opción B) se puede sumar después
sobre los mismos scripts.

### El firewall y las reglas de Docker

El servicio `nftables` de Debian ejecuta `nft flush ruleset` al detenerse o reiniciarse, lo que borra
también las reglas de red de Docker. Los contenedores en marcha siguen respondiendo, pero el
siguiente `up` que recree uno con puertos publicados falla con `No chain/target/match by that name`.

En cada servidor, crear `/etc/systemd/system/nftables.service.d/keep-docker-rules.conf` para que al
detenerse borre solo la tabla propia (reemplazar `seguridad_iab` por la tabla de ese
`/etc/nftables.conf`):

```ini
[Service]
ExecStop=
ExecStop=-/usr/sbin/nft delete table inet seguridad_iab
```

Después, `systemctl daemon-reload`. `/etc/nftables.conf` no debe contener `flush ruleset`. Si las
reglas ya se borraron, `systemctl restart docker` las recrea (reinicia todos los contenedores).
`deploy/preflight.sh` y `deploy/deploy.sh` verifican que estén antes de seguir.

## Actualizar a una versión nueva (con migraciones)

Procedimiento manual, de referencia: lo automatiza `deploy/deploy.sh` (ver arriba).

Las migraciones de base de datos (Flyway) corren solas al arrancar el backend nuevo. Son
irreversibles hacia atrás, por eso se hace copia antes.

1. **Copia de la base** (siempre antes de actualizar):
   ```bash
   dc exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -Fc "$POSTGRES_DB"' > backup-$(date +%F-%H%M).dump
   ```
   Guardarla en el segundo disco interno (fuera del volumen de Docker). (Los backups programados tienen su propio runbook: [backup-and-restore.md](backup-and-restore.md).)
2. Anotar el tag actual para poder volver: `grep ^APP_VERSION deploy/.env` (o `git describe --tags`).
3. Traer el tag y **construir** las imágenes. El build es lo caro (Maven y Vite) y compite por
   memoria con la app que está sirviendo, así que se hace antes de la ventana de corte:
   ```bash
   git fetch --tags && git checkout <tag>
   export APP_VERSION=<tag>
   dc build
   ```
   Las imágenes quedan con tag local por versión (`agustina-bermejo-backend:<tag>` y
   `agustina-bermejo-frontend:<tag>`) y las versiones anteriores siguen en el servidor. Poner el
   mismo valor en `APP_VERSION` de `deploy/.env` para que un `up` posterior no cambie de versión.
4. **Arrancar** sin reconstruir (la ventana de corte son los segundos del recreado):
   ```bash
   dc up -d --no-build
   ```
   Si la imagen del tag no existe, el `up` falla en vez de construir o bajar algo de un registro.
5. Mirar el arranque del backend (ahí aparece Flyway):
   ```bash
   dc logs -f --tail=100 backend
   ```
   Esperar `Started BackendApplication` y que `dc ps` muestre `healthy`.
6. Correr la prueba posterior al despliegue (ver la sección siguiente) y entrar a la app.
7. Podar imágenes viejas conservando las 3 últimas versiones: borrar a mano con
   `docker image rm agustina-bermejo-backend:<tag-viejo> agustina-bermejo-frontend:<tag-viejo>`.
   No usar `docker system prune -a`: se llevaría las imágenes del rollback.

Las imágenes se construyen siempre en el servidor (arquitectura `amd64` probable), nunca se copian
de otra máquina; en una Mac con Apple Silicon saldrían `arm64`.

## Modo mantenimiento

Para que los usuarios vean un aviso (y no errores) mientras se despliega o se repara algo:

```bash
deploy/maintenance.sh on --message "Volvemos a las 18:00"   # prende; el mensaje es opcional
deploy/maintenance.sh status                                  # PRENDIDO/APAGADO y mensaje
deploy/maintenance.sh off                                     # apaga
```

- **No reinicia nada**: Caddy mira en cada pedido si existe el archivo `ON` en `MAINTENANCE_DIR` (por defecto `deploy/maintenance/`, montada solo-lectura en el contenedor de Caddy).
- **Qué ve el usuario**: una página «Estamos actualizando el sistema» (HTTP 503, con `Retry-After` y sin caché) y, en la app ya abierta, el aviso «El sistema está en mantenimiento» en lugar de errores. La API responde 503 con `{"code":"MAINTENANCE_MODE"}`.
- **Siempre pasan**: `/healthz`, `/api/actuator/health*` (smoke y monitoreo) y las IP de `MAINTENANCE_BYPASS_IPS` (VPN `100.64.0.0/10`, el propio servidor y la red de Docker), para que quien administra pruebe mientras los demás ven el aviso.
- **Por qué `172.16.0.0/12` (la red de Docker) está en esa lista:** el smoke de `deploy.sh` corre en la propia PC y llega a Caddy a través de Docker, que le pone como origen la dirección del «puente» de Docker (una IP `172.x`), no `127.0.0.1`. Sin esa red en la lista, el smoke vería el aviso 503 y el despliegue fallaría aunque todo estuviera bien.
- **El riesgo de ese atajo:** si Docker también «enmascara» a los usuarios de la red local con esa misma IP de puente, ellos entrarían por el bypass y **nunca verían la página de mantenimiento**. Por eso hay que comprobarlo (siguiente paso). **NO VERIFICADO** hasta correrlo en la PC real.
- **Verificación obligatoria en la PC real (primera instalación y tras cambiar la red o Docker):**
  1. `deploy/maintenance.sh on --message "Prueba"`.
  2. Desde **otro equipo de la red local** (por ejemplo un celular con wifi, sin VPN) abrir `http://<ip-del-servidor>/`: tiene que mostrar la página de mantenimiento (HTTP 503).
  3. Si en cambio abre la app normal, el bypass está dejando pasar a los usuarios: sacar `172.16.0.0/12` de `MAINTENANCE_BYPASS_IPS` en `deploy/.env` (por ejemplo `MAINTENANCE_BYPASS_IPS=100.64.0.0/10 127.0.0.1`), recrear Caddy (`docker compose --env-file deploy/.env -f docker-compose.prod.yml up -d caddy`) y repetir el paso 2.
  4. Con la red de Docker fuera de la lista, el smoke del deploy ve el 503: probarlo entonces con la IP real del servidor dentro de la lista (`MAINTENANCE_BYPASS_IPS=100.64.0.0/10 127.0.0.1 <ip-del-servidor>`) o apagar el mantenimiento antes del smoke a mano. Anotar en el dossier cuál quedó.
  5. `deploy/maintenance.sh off`.
- `deploy.sh` y `rollback.sh` lo prenden al empezar, lo apagan **solo** si todo terminó bien con el smoke en verde, respetan un mantenimiento que ya prendió el operador y, si fallan, lo dejan **prendido** e imprimen cómo apagarlo.
- Si la PC está caída no hay página que mostrar: ver el [dossier, sección 14](dossier-instalacion-pc-servidor.md#14-mantenimiento-y-qué-pasa-si-la-pc-cae).

## Operación remota, SHA instalado y monitoreo

El flujo remoto (Tailscale + SSH, Claude Code en el servidor, cómo no quedar afuera), la instalación **sin tag** (desplegar por SHA: `deploy/deploy.sh <sha>`, que ahora acepta un SHA además de un tag), el monitoreo solo por la VPN y el checklist de variables de la primera instalación están en el [dossier de instalación](dossier-instalacion-pc-servidor.md), secciones 7 y 12 a 17. Este runbook no los repite.

## Prueba posterior al despliegue

`deploy/smoke.sh` confirma, contra la URL pública, que la app responde y que las migraciones
corrieron. Se corre desde el checkout del código que se acaba de desplegar (de ahí toma el último
`V###` esperado):

```bash
SMOKE_DB_VERSION_CMD="docker compose --env-file deploy/.env -f docker-compose.prod.yml exec -T postgres sh -c 'psql -U \"\$POSTGRES_USER\" -d \"\$POSTGRES_DB\" -Atc \"select max(version::int) from flyway_schema_history where success and version is not null\"'" \
  deploy/smoke.sh --require-migrations https://<dominio>
```

Qué verifica: `/` sirve el `index.html` con las cabeceras de seguridad de Caddy (HSTS, nosniff,
DENY, Referrer-Policy, Permissions-Policy, COOP, CSP con `frame-ancestors 'none'`, sin `Server`),
`/api/actuator/health` en UP, el actuator interno oculto (404), `/api/me` sin sesión en 401 con
`code` `UNAUTHENTICATED` (y no 500) y que la última versión de Flyway aplicada es igual al último
`V###` del código. Sale con código 0 si todo pasa, 1 si algo falla.

Sin `SMOKE_DB_VERSION_CMD` (por ejemplo, si se corre desde otra máquina sin acceso a la base) las
migraciones quedan como `NO VERIFICADO`, que no cuenta como éxito de ese chequeo; con
`--require-migrations` eso hace fallar el script. Desde un job se usa igual: el comando y el código
de salida son los mismos.

**Si falla:** leer qué chequeo falló, mirar `dc logs --tail=100 backend caddy` y, si la causa no es
evidente y la app no está usable, seguir la sección «Rollback» de este runbook. El script no hace
rollback por sí mismo.

Si el release trae migraciones, mirar antes el PR del release: cualquier ventana de migraciones
se avisa ahí.

## Rollback

**Solo código (sin migraciones nuevas):** volver a la imagen del tag anterior, **sin reconstruir**.
Las imágenes de cada versión siguen en el servidor con su tag local:

```bash
docker image ls 'agustina-bermejo-*'        # confirmar que existen los dos tags anteriores
export APP_VERSION=<tag-anterior>
dc up -d --no-build
```

Poner también `APP_VERSION=<tag-anterior>` en `deploy/.env`. Ojo: un build con `APP_VERSION=local` (el valor por defecto) pisa el tag `local` de la imagen anterior, así que `local` no sirve como versión de rollback; usar siempre un tag de git. Si el tag ya fue podado, hay que
reconstruirlo (`git checkout <tag-anterior>`, `dc build`, `dc up -d --no-build`), lo que necesita
conexión a Maven Central y npm.

**Con migraciones nuevas:** Flyway no deshace migraciones. El camino seguro es volver al commit
anterior Y restaurar la copia hecha antes de actualizar (se pierde lo cargado desde entonces):

```bash
dc stop caddy backend
dc exec -T postgres sh -c 'dropdb -U "$POSTGRES_USER" --force "$POSTGRES_DB" && createdb -U "$POSTGRES_USER" "$POSTGRES_DB"'
dc exec -T postgres sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --no-owner' < backup-AAAA-MM-DD-HHMM.dump
export APP_VERSION=<tag-anterior>
dc up -d --no-build
```

## DNS dinámico (deSEC)

Decisión: dominio gratis `<nombre>.dedyn.io` de deSEC, certificado de Let's Encrypt por HTTP-01 con
el Caddy estándar de la imagen del front (sin plugins de DNS), y un contenedor liviano que mantiene
el registro A apuntando a la IP pública del servidor. Es opcional: vive en el perfil `ddns` de
`deploy/ddns/docker-compose.ddns.yml` y no corre salvo que se lo pida.

**Qué hace** (`deploy/ddns/update.sh`, imagen `alpine` con `curl` y `bash`): cada 5 minutos
(`DDNS_INTERVAL_SECONDS`) consulta la IP pública a **dos fuentes** (`api.ipify.org` y
`ifconfig.me/ip`); si no coinciden o no responden, no actualiza. Si la IP es igual a la última que
se envió, no llama a deSEC. Si cambió, hace un `GET` a `https://update.dedyn.io/` con
`hostname` y `myipv4`. El token no se imprime en los logs.

**Aviso de fallo (E59 C6).** Con `ALERT_WEBHOOK_URL` y/o `ALERT_TELEGRAM_BOT_TOKEN` + `ALERT_TELEGRAM_CHAT_ID` cargados (los mismos de backup y uptime-check), avisa cuando la actualización falla `DDNS_FAILURES_BEFORE_ALERT` veces seguidas (default 3, unos 15 minutos) y cuando se recupera; también avisa si no puede leer el token al arrancar.

**Token como secreto.** Se crea en deSEC (token propio del dispositivo, idealmente con política
que limite la escritura a ese subdominio) y se guarda en un archivo de una línea fuera del repo:

```bash
umask 077
printf '%s' '<token>' > deploy/ddns/token       # deploy/ddns/token* está en .gitignore
sudo chown 10001:10001 deploy/ddns/token && sudo chmod 400 deploy/ddns/token
```

Compose (sin swarm) monta el archivo como un bind mount en `/run/secrets/ddns_token`, **con el dueño
y los permisos del host**, y no pasa por `environment`. El contenedor corre como uid/gid `10001`
(`user:` en el overlay y en el `Dockerfile`), así que el archivo del host debe ser de ese uid o
legible por su grupo (por ejemplo `chown root:10001` y `chmod 440`). Si no se puede leer, el script
corta al arrancar con un mensaje que lo dice (no manda un token vacío a deSEC). El token viaja a
`curl` por stdin (`--config -`), no en los argumentos del proceso.

**El overlay solo funciona combinado con `docker-compose.prod.yml`** y corrido desde la raíz del repo
(el `build.context` y la ruta del secreto son relativos a ella); por eso el alias `dcd` pasa los dos `-f`.
Variables nuevas de `deploy/.env` (todas opcionales salvo `DDNS_DOMAIN` si se usa el perfil):

| Variable | Qué es |
|---|---|
| `DDNS_DOMAIN` | El subdominio completo, por ejemplo `escuela.dedyn.io` |
| `DDNS_TOKEN_FILE` | Ruta al archivo del token (por defecto `./deploy/ddns/token`) |
| `DDNS_INTERVAL_SECONDS` | Intervalo entre consultas (por defecto `300`) |
| `DDNS_UPDATE_URL` | Endpoint de actualización (por defecto `https://update.dedyn.io/`) |

```bash
alias dcd='docker compose --env-file deploy/.env -f docker-compose.prod.yml -f deploy/ddns/docker-compose.ddns.yml --profile ddns'
dcd build ddns && dcd up -d --no-build ddns
dcd logs --tail=20 ddns          # "IP actualizada de ... a ..." la primera vez y cuando cambie
```

**Verificado contra la documentación de deSEC** (<https://desec.readthedocs.io/en/latest/dyndns/update-api.html>
y <https://desec.readthedocs.io/en/latest/auth/tokens.html>, leídas el 28-nov-2026): endpoint
`GET update.dedyn.io` por HTTPS; autenticación con `Authorization: Token <secreto>` (o Basic con el
token como contraseña); parámetros `hostname` y `myipv4`; éxito con HTTP 200 y cuerpo `good`; 401 si
falla la autenticación; el token son 28 caracteres en base58 URL-safe (los viejos de 40 hex siguen
válidos); los registros llevan TTL de 60 segundos.

**No verificado:**
- Los límites de frecuencia de actualización de deSEC (su página de rate limits no se leyó); el
  script solo llama a deSEC cuando cambia la IP, lo que lo mantiene lejos de cualquier límite razonable.
- Que `api.ipify.org` y `ifconfig.me/ip` devuelvan solo la IP en texto plano (son servicios de
  terceros, no se consultaron). Se pueden cambiar con `DDNS_IP_SOURCE_1` y `DDNS_IP_SOURCE_2`.
- Que la IP elegida sea la que ve internet si hay IPv6 o un proxy; el script solo maneja IPv4. Si el
  dominio tiene un registro AAAA viejo, hay que borrarlo en deSEC.
- El comportamiento real del contenedor: el archivo compose se validó con `docker compose config`
  y el script con `bash -n`, pero el contenedor no se construyó ni corrió contra deSEC.

## Rotación de secretos

Procedimiento completo por secreto (impacto, pasos, verificación, rollback, cadencia y checklist de ensayo en staging): [docs/security/secrets-rotation.md](../security/secrets-rotation.md). Lo que sigue es el resumen.

Todos viven en `deploy/.env`. Después de cambiar uno: `dc up -d` (recrea solo lo que cambió). `dc` solo conoce `docker-compose.prod.yml`: el backup y el monitoreo son overlays aparte y hay que recrearlos con sus propios `-f` (ver el documento de rotación).

| Secreto | Efecto de rotarlo | Cómo |
|---|---|---|
| `JWT_SECRET` | Invalida los access tokens (15 min): el front renueva con el refresh y nadie pierde la sesión. Para cerrar las sesiones hay que revocar también los refresh tokens (ver el documento de rotación) | Generar uno nuevo, `dc up -d backend` |
| `POSTGRES_PASSWORD` | Hay que cambiarla también dentro de Postgres; `dc up -d` recrea `postgres` y las conexiones nuevas fallan entre el cambio y el reinicio del backend. El servicio `backup` se recrea aparte | `\password` interactivo dentro de `psql` (no pasar la clave en `-c`), editar `.env` y `dcb up -d`; pasos completos en el documento de rotación |
| `BREVO_SMTP_KEY` | Sin efecto si se cambia a la vez en Brevo | Crear la clave nueva en Brevo, editar `.env`, `dc up -d backend`, revocar la vieja |
| `MP_ACCESS_TOKEN`, `MP_WEBHOOK_SECRET` | Los cobros online usan el nuevo apenas reinicia | Cambiarlos en el panel de Mercado Pago y en `.env`, `dc up -d backend` |
| `MFA_ENCRYPTION_KEY` | Deja sin efecto todos los segundos factores enrolados: hay que enrolarlos de nuevo | Solo ante fuga; ver «Segundo factor: recuperar el acceso» y `docs/security/secrets-rotation.md` |
| `ACTUATOR_PASSWORD` | Solo afecta al monitoreo | Cambiar en `.env` y en el monitoreo |
| Token de deSEC (`deploy/ddns/token`) | Sin efecto hasta que expire el viejo; si se pierde, el dominio queda con la última IP | Crear un token nuevo en deSEC, reemplazar el archivo, `dcd up -d --force-recreate ddns`, borrar el viejo en deSEC |
| `GLITCHTIP_SECRET_KEY` | Cierra las sesiones de la interfaz de GlitchTip; no afecta los DSN | Cambiar en `.env` y recrear `glitchtip` con el overlay (`docs/deploy/glitchtip.md`) |

`GOOGLE_OAUTH_CLIENT_ID` / `VITE_GOOGLE_CLIENT_ID` no son secretos, pero el segundo se fija al
construir: si cambia, `dc build` y `dc up -d --no-build`.

## Segundo factor: recuperar el acceso

El administrador de plataforma entra con contraseña y un código de 6 dígitos de una aplicación de verificación (Google Authenticator, Authy u otra). En producción es obligatorio (`MFA_PLATFORM_ADMIN_REQUIRED=true` por defecto) y el arranque falla si falta `MFA_ENCRYPTION_KEY`. Cualquier persona puede activarlo además desde Mi perfil, solapa «Seguridad».

**Antes del primer despliegue**

1. Generar la clave: `openssl rand -base64 32 | tr -d '\n'` y cargarla como `MFA_ENCRYPTION_KEY` en `deploy/.env` (el script de aprovisionamiento ya lo hace).
2. El primer ingreso del administrador de plataforma pide enrolarse. Hasta que lo haga, **quien tenga la contraseña puede enrolar primero su propio segundo factor**: enrolarlo apenas se aprovisiona la cuenta, antes de compartirla.
3. Guardar los 10 códigos de recuperación (sirven una sola vez cada uno).

**Qué hacer si se perdió la aplicación y los códigos**

No hay recuperación por email: es una operación en el servidor, a cargo de quien administra la instalación.

1. Verificar por otro canal que quien lo pide es la persona. Anotar quién lo autorizó y cuándo.
2. Borrar su segundo factor (esto fuerza un nuevo enrolamiento en el próximo ingreso; reemplazar `<email>`):

   ```bash
   dc exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1' <<'SQL'
   begin;
   delete from person_mfa_recovery_code where person_id = (select id from person where email = '<email>');
   delete from person_mfa where person_id = (select id from person where email = '<email>');
   commit;
   SQL
   ```

3. La persona entra con su contraseña y el sistema le pide enrolar de nuevo.
4. Si el motivo fue un robo del teléfono o de los códigos, además cambiar la contraseña y cerrar sus sesiones.

**Bloqueos**: tras 10 intentos fallidos (cuentan también los códigos de recuperación) la persona queda bloqueada 15 minutos; el desafío de ingreso vence a los 5 minutos o a los 5 intentos. Si hace falta levantar el bloqueo antes: `update person_mfa set failed_attempts = 0, locked_until = null where person_id = (select id from person where email = '<email>');`

## Ver logs y estado

```bash
dc ps                                   # estado y salud
dc logs -f --tail=200 backend           # backend (en producción salen en JSON/ECS)
dc logs -f --tail=100 caddy             # proxy y certificados
dc logs --since 1h postgres             # base de datos
dc stats --no-stream                    # memoria y CPU por contenedor
```

## Enlace de calendario: el token viaja en la URL

`GET /api/public/calendar/<token>.ics` es el feed suscribible del calendario del alumno: el token (256 bits) es la única credencial y va en el path. Estado verificado en este repositorio:

- El `frontend/Caddyfile` **no define la directiva `log`**: Caddy no escribe access log por defecto, así que el path (y el token) no queda guardado en el proxy. Si alguien agrega `log` o un `access_log`, hay que enmascarar el path `/api/public/calendar/*` (filtro `replace` sobre `request>uri`) antes de habilitarlo.
- El backend no activa el access log de Tomcat ni loguea URIs de pedidos; el nivel raíz es INFO (WARN en un perfil) y el de `com.red_escuela.backend` INFO, sin DEBUG de Spring MVC. Hay un test (`CalendarFeedSecurityIT.tokenNeverAppearsInApplicationLogs`) que falla si el token aparece en un log de aplicación.
- Si el servidor está detrás de otro proxy o balanceador (CDN, WAF), ese componente puede guardar el path: configurar el enmascarado ahí.
- Un token filtrado se invalida regenerándolo o revocándolo desde la cuenta del alumno; el servidor deja de aceptar el token anterior de inmediato. Esto no cuenta la caché del cliente: la respuesta lleva `Cache-Control: private, max-age=900` y el feed declara `REFRESH-INTERVAL` de 1 h, así que un cliente (navegador, Google, Apple) puede seguir mostrando o pidiendo el feed viejo entre 15 minutos y 1 hora después de revocar.
- El límite por IP de pedidos con token inexistente (los que dan 404) usa la IP del cliente: requiere `FORWARD_HEADERS_STRATEGY=native` con `TRUSTED_PROXIES_REGEX` cubriendo la red del proxy (ver `docs/context/overload-protection.md`). Sin eso todos los clientes comparten la IP del proxy y los pedidos inválidos de un atacante bloquean los pedidos inexistentes de todos. Los pedidos con token válido nunca se cortan por IP, solo por el límite del propio token (120 por hora).
- Si no hay ningún bean `MyCalendarProvider`, el feed y la exportación responden 503 y el arranque deja un WARN `No MyCalendarProvider bean is registered`.

## Problemas típicos

- **Caddy no saca el certificado:** el DNS todavía no apunta al servidor o hay un firewall
  bloqueando 80/443. Mirar `dc logs caddy`. Para no agotar los límites de Let's Encrypt, no
  reiniciar en bucle: arreglar el DNS y esperar.
- **El backend no arranca con `Could not resolve placeholder 'JWT_SECRET'`:** falta la variable
  en `deploy/.env`.
- **El backend queda `unhealthy`:** mirar `dc logs backend`; lo más común es una contraseña de
  Postgres distinta a la que ya tiene el volumen (la contraseña se fija al crear el volumen).
- **Todos los usuarios comparten el bloqueo de rate limit:** el backend está viendo la IP del
  proxy. Revisar `TRUSTED_PROXIES_REGEX` contra la red de Docker (`docker network inspect`) y
  que `FORWARD_HEADERS_STRATEGY` sea `native`.
- **Hay un balanceador o CDN delante de Caddy:** poner sus rangos en `CADDY_TRUSTED_PROXIES`.

## Entorno de ensayo (staging)

Decisión del dueño (20-dic-2026, #2527): el entorno de ensayo es un **DEV permanente en la misma PC servidor**, con datos de prueba (institución demo) y **visible solo desde la VPN** (Tailscale). Análisis y alternativas: [analisis-entorno-dev.md](analisis-entorno-dev.md). Es un segundo despliegue igual al de producción, para probar los desarrollos, importaciones y actualizaciones con migraciones antes de tocar producción. Usa el mismo
`docker-compose.prod.yml` y las mismas imágenes; `deploy/staging/docker-compose.staging.yml` solo
cambia el perfil de Spring, el modo inicial de facturación y la cookie de sesión.

### DEV por VPN: puesta en marcha (una sola vez)

Requisito: la PC servidor con 8 GB de RAM o más (DEV suma 2,25 GB de tope a los de producción) y Tailscale ya instalado (ver el dossier). **No verificado en la PC real.**

1. **Carpeta de código propia.** `deploy.sh` hace `git checkout` en el repo donde corre; con la carpeta de producción cambiaría su código. Crear otra:
   ```bash
   git worktree add ../agustina-bermejo-dev origin/develop
   cd ../agustina-bermejo-dev
   ```
2. **Variables.** `cp deploy/.env.example deploy/.env.staging`, pegar al final lo de `deploy/staging/.env.staging.example`, cambiar `TS_IP` por la salida de `tailscale ip -4` y `TS_NAME` por el nombre de la PC en la VPN, y completar los secretos con valores **nuevos**. Dejar vacías `ALERT_TELEGRAM_*`, `BREVO_SMTP_*`, `MP_*` y las de Google: `chmod 600 deploy/.env.staging`.
3. **Primer arranque** (sin versión anterior, `deploy.sh` no sirve todavía): `sc up -d --build` y esperar `Seed demo listo` en `sc logs backend` (unos 9 a 15 minutos).
   El backend no queda `healthy` hasta que termina el seed, así que `sc up -d --build` termina con `dependency failed to start: container ... is unhealthy` y el Caddy queda creado sin arrancar. No es un error del DEV: cuando aparezca `Seed demo listo`, correr `sc up -d --no-deps caddy`. (Medido el 21-dic-2026 en la PC servidor: build de unos 6 minutos, backend arriba a los 90 s y seed completo en 867 s.)
4. **Probar desde la compu del dueño con Tailscale encendido:** `http://<TS_NAME>:8080`. Desde la red del local no tiene que responder.
5. **HTTPS con dominio válido** (celular, huella, cámara): [tailscale.md](tailscale.md).

### Desplegar una versión nueva en DEV

Desde la carpeta de DEV, con las dos variables que hacen que `deploy.sh` use el overlay y el archivo de DEV:

```bash
export DEPLOY_COMPOSE_FILE="docker-compose.prod.yml deploy/staging/docker-compose.staging.yml"
export BACKUP_DIR=<carpeta de copias de DEV, distinta de la de producción>
export SMOKE_BASE_URL=http://<TS_NAME>:8080
deploy/deploy.sh <tag-o-sha> --env-file deploy/.env.staging
```

Con `APP_VERSION=<tag-o-sha>` en `deploy/.env.staging`. Lo que pasó en DEV es lo que después se despliega en producción (la misma etiqueta o commit).

**Qué lo separa de producción** (todo sale de `COMPOSE_PROJECT_NAME`, que en staging es
`agustina-bermejo-staging`):

| Qué | Producción | Staging |
|---|---|---|
| Volúmenes (base, `/data`, Caddy) | `agustina-bermejo_*` | `agustina-bermejo-staging_*` |
| Contenedores y redes | `agustina-bermejo-*` | `agustina-bermejo-staging-*` |
| Puertos publicados | 80 / 443 en todas las interfaces | `HTTP_PORT` / `HTTPS_PORT` (8080 / 8443) solo en la IP de Tailscale (`BIND_IP`) |
| Dominio | `SITE_ADDRESS` de producción | otro dominio o subdominio |
| Archivo de variables | `deploy/.env` | `deploy/.env.staging` |
| Secretos | los reales | nuevos, nunca reutilizados |
| Correo | SMTP propio o Brevo | `TRANSACTIONAL_MAIL_PROVIDER=mock`: no sale ningún mail transaccional |

Atajo (el resto de la sección usa `sc`):

```bash
alias sc='docker compose --env-file deploy/.env.staging -f docker-compose.prod.yml -f deploy/staging/docker-compose.staging.yml'
```

### Levantar

```bash
cp deploy/.env.example deploy/.env.staging
chmod 600 deploy/.env.staging
```

Copiar al final de `deploy/.env.staging` lo de `deploy/staging/.env.staging.example` (o ajustar esas
variables en su lugar), completar los secretos con valores nuevos y levantar:

```bash
sc up -d --build
sc ps
```

Si staging comparte servidor con producción, los puertos tienen que ser distintos y, si hay otro
proxy delante, apuntarlo a `HTTP_PORT`. Sin dominio: `SITE_ADDRESS=:80`, `REFRESH_COOKIE_SECURE=false`
y entrar por `http://<servidor>:<HTTP_PORT>` (sin HTTPS el login con Google no funciona).

### Cargar datos de prueba

Elegir una de las dos:

- **Base vacía (como producción).** Es el valor por defecto (`STAGING_SPRING_PROFILES=prod`). Sirve
  para ensayar la importación de datos históricos desde cero.
- **Institución demo.** En `deploy/.env.staging`: `STAGING_SPRING_PROFILES=prod,local,demo` y
  `STAGING_DEMO_SEED=true`, y `sc up -d`. El backend siembra la institución demo hablando con su
  propia API (idempotente: si ya hay datos no repite). Crea las cuentas `*.demo` con clave
  `Test1234` (ver `docs/context/test-users.md`): **no dejar ese staging abierto a internet sin una
  barrera delante** (VPN, lista de IP o autenticación del proxy). Para volver a una base vacía hay
  que destruir los volúmenes (ver «Destruir»).

Con el perfil `demo` el reloj de la app es el `DemoClock`, que sin ninguna orden de viaje en el tiempo
(`travelTo`: no hay llamadas en el código principal) devuelve la hora real. Esto se verificó leyendo el
código. El seed `full` sí se corrió (27-nov-2026, Postgres 16 y jar de `develop` fuera de Docker): Flyway
aplica 330 migraciones hasta la V484 en unos 4 s y el seed tarda unos 9 minutos, y el backend queda
`healthy` **antes** de que termine; esperar `Seed demo listo` en `sc logs backend` antes de ensayar.
Con `TRANSACTIONAL_MAIL_PROVIDER=mock` los mails de autenticación igual intentan salir por SMTP: dejar
`BREVO_SMTP_*` vacías en un staging de prueba. Paso a paso, con la salida medida y lo que no se ejecutó:
[local-con-dominio-y-seed.md](local-con-dominio-y-seed.md).

### Correr la prueba posterior al despliegue

Es la misma de producción contra la URL de staging:

```bash
SMOKE_DB_VERSION_CMD="docker compose --env-file deploy/.env.staging -f docker-compose.prod.yml -f deploy/staging/docker-compose.staging.yml exec -T postgres sh -c 'psql -U \"\$POSTGRES_USER\" -d \"\$POSTGRES_DB\" -Atc \"select max(version::int) from flyway_schema_history where success and version is not null\"'" \
  deploy/smoke.sh --require-migrations https://<dominio-de-staging>
```

Si staging corre por HTTP plano (sin dominio), los chequeos de cabeceras HTTPS pueden fallar: eso es
esperable y no dice nada sobre producción.

### Ensayar antes de producción

1. **Actualización con migraciones:** desplegar en staging la etiqueta candidata siguiendo
   «Actualizar a una versión nueva» (con `sc` en lugar de `dc`) y correr la prueba posterior.
2. **Restauración:** restaurar en staging una copia de producción con el procedimiento de
   `docs/deploy/backup-and-restore.md` y contrastar los conteos. Una copia real tiene datos
   personales: staging queda con la misma protección que producción y los mails en `mock`.
3. **Importación:** ensayar la carga de datos históricos completa en staging y revisar el resultado
   antes de repetirla en producción.

### Promover a producción

Staging no promueve nada solo: lo que se ensayó es una etiqueta o commit del repo.

1. Anotar la etiqueta o el commit exacto que pasó el ensayo y la prueba posterior.
2. En producción, desplegar exactamente eso con «Actualizar a una versión nueva» (copia de la base
   primero) y correr la prueba posterior.
3. Si el ensayo falló, no se promueve: se corrige en una rama, se vuelve a desplegar en staging y
   se repite.

### Destruir

Borra contenedores y **todos** los volúmenes de staging (base, archivos y certificados), nada de producción:

```bash
sc down -v
```

Antes de correrlo confirmar con `echo $COMPOSE_PROJECT_NAME` (o mirando `sc config | head -1`) que el
nombre es el de staging.

### Pendiente de A2 (proveedor y dominio)

Parametrizado y sin definir: `SITE_ADDRESS` y las URLs del front y del backend de staging, el
servidor donde corre (y si comparte máquina con producción), y el registro DNS. Mientras A2 no se
resuelva el ejemplo usa `staging.escuela.example.com`.

## Correo por SMTP propio (DonWeb), sin Brevo

Con `TRANSACTIONAL_MAIL_PROVIDER=smtp` **todos** los mails salen por un servidor SMTP estándar y ninguno necesita
`BREVO_API_KEY`: invitaciones, avisos, recordatorios y masivos (gateway `SmtpTransactionalEmailGateway`) y, como siempre,
recuperación de clave, verificación y cambio de email y confirmación del tutor (por `spring.mail`).

### Variables a cargar en `deploy/.env`

| Variable | Valor para DonWeb | Notas |
|---|---|---|
| `TRANSACTIONAL_MAIL_PROVIDER` | `smtp` | Sin esto, invitaciones, avisos y masivos no salen (`mock`) o van por Brevo |
| `MAIL_SMTP_HOST` | El servidor SMTP que muestra el panel de DonWeb para la casilla | Sin verificar desde el repo; si queda vacía el arranque no falla pero el envío sí |
| `MAIL_SMTP_PORT` | `587` (STARTTLS) o `465` (SSL) | |
| `MAIL_SMTP_ENCRYPTION` | `starttls` con 587, `ssl` con 465, `none` solo para un relay interno | Con `starttls` y `ssl` se exige TLS y se valida el certificado del servidor |
| `MAIL_SMTP_USERNAME` | `no-responder@agustinabermejo.edu.ar` | En DonWeb el usuario es la dirección completa (sin verificar) |
| `MAIL_SMTP_PASSWORD` | La contraseña de la casilla (secreta) | Reemplaza a `BREVO_SMTP_KEY` |
| `MAIL_FROM_ADDRESS` | `no-responder@agustinabermejo.edu.ar` | Tiene que ser la misma casilla autenticada, si no el servidor puede rechazarlo |
| `MAIL_SENDER_NAME` | Nombre visible, opcional | |
| `MAIL_HOURLY_LIMIT` | `100` | Tope por hora de la casilla, compartido por todos los envíos. `0` lo apaga |
| `MAIL_HOURLY_RESERVED_FOR_IDENTITY` | `20` | Parte del tope que avisos y masivos no pueden usar |
| `BROADCAST_BREVO_DAILY_LIMIT` | A elección (por defecto 300) | Tope diario; el nombre es heredado y rige con cualquier proveedor. DonWeb permite hasta 2.400 por día por casilla |

`MAIL_SMTP_USERNAME` y `MAIL_SMTP_PASSWORD` tienen prioridad sobre `BREVO_SMTP_USERNAME` y `BREVO_SMTP_KEY`: si quedan
**vacías** en el `.env`, el envío falla aunque las de Brevo estén cargadas. `deploy/preflight.sh` exige las `MAIL_SMTP_*` y
`MAIL_HOURLY_LIMIT` con `smtp`. `docker-compose.prod.yml` no cambia: el backend ya recibe todo `deploy/.env` por `env_file`.
El servidor tiene que poder salir al puerto 587 o 465 del host SMTP (el firewall de la red local no debe bloquearlo).

### Límites de DonWeb y cómo se respetan

| Límite de DonWeb | Qué hace la app |
|---|---|
| 100 mails por hora por casilla | `MAIL_HOURLY_LIMIT`: ventana deslizante de 60 minutos en memoria, compartida por todos los envíos |
| 200 mails por hora por dominio | Si otras casillas del dominio mandan mail, bajar `MAIL_HOURLY_LIMIT` para dejarles lugar; la app no ve esos envíos |
| 20 destinatarios por mail | La app manda cada mail a **un** destinatario, nunca se acerca al límite |

Cómo se reparte el tope: los mails de identidad (claves, verificaciones, cambio de email, tutor) **nunca se demoran**: se envían
siempre y cuentan en la hora. Avisos, recordatorios, invitaciones y masivos se frenan cuando se llega a
`MAIL_HOURLY_LIMIT − MAIL_HOURLY_RESERVED_FOR_IDENTITY`; no gastan intentos ni quedan fallidos: el despacho los retoma
en la corrida siguiente, cuando sale de la hora el envío más viejo, y las invitaciones quedan diferidas. Si un pico de mails de
identidad supera la reserva, DonWeb rechazará los excedentes: la reserva existe para que eso no pase.

Límites de este diseño: el contador vive en memoria (un solo backend; al reiniciar vuelve a cero, así que tras un reinicio
puede haber hasta una hora de envíos que la app no recuerda) y no incluye otros programas que usen la misma casilla.

### Estado y eventos de entrega

Con `smtp` **no hay seguimiento de entrega**: `EmailDeliveryStatusJob` y `BrevoEmailDeliveryEventFeed` solo existen con
`brevo`, así que no se consulta ninguna API y no falla ni aparece nada inventado. Un mail aceptado por el servidor SMTP
queda en `SENT` y **no pasa nunca a `DELIVERED`**; los rebotes que DonWeb avise después por mail a la casilla remitente no
llegan a la app. Lo que sí se registra: rechazo inmediato del servidor (5xx, p. ej. casilla inexistente) como `PROVIDER_REJECTED`
sin reintento, y fallo temporal (4xx, sin conexión, credenciales) como `PROVIDER_ERROR` con reintentos. Si la casilla remitente
es una `no-responder`, alguien debería mirar su bandeja de rebotes.

### Qué no se verificó

No hubo envío real contra DonWeb: nombre del servidor SMTP, puerto y cifrado que acepta la casilla, usuario, que
`MAIL_FROM_ADDRESS` coincida con lo autenticado, SPF/DKIM del dominio y los límites de DonWeb (tomados de lo informado por el dueño).
Probar con la secuencia del ensayo de más abajo, cambiando `brevo` por `smtp`.

## Prueba de envío masivo con Brevo (punta a punta)

Ensayo en **staging** de un masivo real: dos personas adultas, cada una con una casilla propia,
reciben el mismo envío con `TRANSACTIONAL_MAIL_PROVIDER=brevo`. Sirve para comprobar, con mails
que llegan de verdad, el remitente, la autenticación del dominio, la cabecera `List-Unsubscribe`,
el enlace `/baja`, el cupo diario y que el correo no caiga en spam. Antes de esto no se manda
ningún masivo a personas reales.

Alcance: solo correo masivo institucional. No prueba WhatsApp, no prueba avisos promocionales
(el consentimiento promocional se habilita con `app.consent.promotional-enabled`, activo por defecto) y no prueba el
tratamiento automático de rebotes y quejas (no existe; los rebotes se miran en el panel de Brevo).

### Antes de empezar (lo prepara Gabriel, en Brevo)

- Remitente verificado (la misma dirección que `MAIL_FROM_ADDRESS`) y dominio autenticado con
  SPF y DKIM en estado verificado. Desde el repo no se puede saber si está hecho: **sin verificar**.
- Una API key v3 y una clave SMTP de la cuenta. Son secretas: no se pegan en chats, issues ni commits.
- Límite diario real del plan. El código asume **300 mails por día con 100 reservados** para
  transaccionales (`BROADCAST_BREVO_DAILY_LIMIT=300`, `BROADCAST_BREVO_RESERVED_FOR_TRANSACTIONAL=100`).
  Ese número es un supuesto: **el límite real lo informa Gabriel** y reemplaza a los valores de
  abajo antes de ensayar.
- Dos casillas propias de personas adultas, distintas de cualquier cuenta de producción.

### Variables a cargar en `deploy/.env.staging`

Los valores reales no van en este documento ni en el repo. Nombres verificados contra
`backend/src/main/resources/application.properties` y `deploy/.env.example`.

| Variable | Qué poner | Para qué |
|---|---|---|
| `TRANSACTIONAL_MAIL_PROVIDER` | `brevo` (en el ensayo; al final vuelve a `mock`) | Elige el gateway HTTP de Brevo para masivos e invitaciones |
| `BREVO_API_KEY` | API key v3 (secreta) | Sin ella el backend no arranca con `brevo` |
| `BREVO_SMTP_USERNAME` | Usuario SMTP de Brevo | Mails de autenticación por SMTP (`spring.mail`) |
| `BREVO_SMTP_KEY` | Clave SMTP (secreta) | Idem |
| `BREVO_SENDER_NAME` | Nombre visible del remitente (opcional) | Se envía como `sender.name` |
| `MAIL_FROM_ADDRESS` | El remitente verificado en Brevo | Se envía como `sender.email` en cada mail |
| `BROADCAST_UNSUBSCRIBE_SECRET` | Valor nuevo, distinto de `JWT_SECRET` (`openssl rand -base64 48 \| tr -d '\n'`) | Firma los enlaces de baja. Staging corre con perfil `prod`: sin ella no arranca |
| `FRONTEND_BASE_URL` | URL pública de staging, por ejemplo `https://staging.escuela.example.com` | Arma el enlace `<FRONTEND_BASE_URL>/baja?token=...`. Si queda en `localhost` el enlace no funciona |
| `BROADCAST_BREVO_DAILY_LIMIT` | El límite real del plan (por defecto 300) | Tope diario de la cuenta |
| `BROADCAST_BREVO_RESERVED_FOR_TRANSACTIONAL` | Reserva para transaccionales (por defecto 100) | Lo que los masivos no pueden tocar |
| `BROADCAST_DISPATCH_MAX_PER_RUN` | 100 (por defecto) | Máximo de mails por corrida del job (corre cada minuto) |
| `BROADCAST_DISPATCH_WINDOW_START` / `_END` | `09:00` / `20:00` (por defecto) | Franja de envío, en `APP_TIMEZONE` (por defecto `America/Argentina/Buenos_Aires`) |

Cupo: el código calcula lo que queda del día como
`límite − máximo(transaccionales_de_hoy, reserva) − masivos_de_hoy`, con piso en 0
(`BroadcastDailyQuota`). Las invitaciones cuentan como transaccionales. Con los supuestos de arriba
y sin transaccionales ese día, un masivo puede usar hasta 200 mails por día (300 − 100).

### Orden de pasos

Cada paso dice qué hacer y qué tiene que pasar antes de seguir. Si un paso no da el resultado
esperado, no se sigue: ver `docs/context/debugging.md`, sección de correo masivo.

1. **Verificar remitente y dominio en Brevo.** Resultado: el remitente figura verificado y SPF y
   DKIM del dominio están en verificado. (Los nombres exactos de las pantallas de Brevo: sin verificar.)
2. **Cargar las variables** de la tabla en `deploy/.env.staging` y `chmod 600 deploy/.env.staging`.
   Resultado: `sc config > /dev/null` termina sin error.
3. **Levantar staging con la nueva configuración:** `sc up -d` y luego `sc logs backend | tail -n 100`.
   Resultado: el backend queda `healthy` (`sc ps`), no aparece ningún error por `BREVO_API_KEY` ni por
   `BROADCAST_UNSUBSCRIBE_SECRET`.
4. **Prueba posterior al despliegue:** la de «Correr la prueba posterior al despliegue», contra la
   URL de staging. Resultado: pasa. Si los chequeos de HTTPS fallan por ser staging sin dominio, es
   esperable (ver esa sección).
5. **Crear dos personas de prueba** con sus casillas propias, en la base de staging (vacía o con demo,
   según «Cargar datos de prueba»). Verificar el mail de cada una por el flujo de activación de la app (el paso exacto en pantalla: sin verificar).
   Resultado: las dos personas aparecen con mail verificado. Si no, el masivo las excluye con
   `NO_VERIFIED_EMAIL` (es el resultado correcto del filtro, no un error del envío).
6. **Crear el masivo** en `comunicaciones/nuevo` (roles administrativo y director) con un segmento que
   incluya solo esas dos personas, categoría institucional y una plantilla corta que use `{{nombre}}`
   y `{{linkBaja}}`. No usar `{{carrera}}`, `{{materia}}` ni `{{comision}}`: hoy no tienen fuente por
   persona y dejan a la persona como SKIPPED con `MISSING_TEMPLATE_VARIABLE`.
   Resultado: la vista previa muestra 2 destinatarios y 0 excluidos.
7. **Confirmar el masivo.** Resultado: queda confirmado. Si se confirma fuera de 09:00–20:00 (hora de
   Buenos Aires), los mails quedan en cola hasta la próxima apertura de la franja.
8. **Esperar uno o dos minutos y mirar el envío.**
   - `sc logs backend | grep "Mail enviado por Brevo"`: una línea por destinatario, con la casilla
     enmascarada.
   - En la base, abrir psql dentro del contenedor y correr la consulta:
     ```bash
     sc exec postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
     ```
     ```sql
     select kind, status, count(*) from notification_delivery
     where scheduled_for = (now() at time zone 'America/Argentina/Buenos_Aires')::date
     group by kind, status;
     ```
     Resultado: los mails del masivo en `SENT` (no `SENT_SIMULATED`, que es lo que deja el modo `mock`),
     con `provider_message_id` no vacío (el id de Brevo, que no empieza con `mock-`).
9. **Recibir en las dos casillas.** Resultado: llegan con el asunto y el cuerpo con el nombre de cada
   una, no con `{{nombre}}` literal. Si un mail no llega, ver el paso 12 (spam) y el panel de Brevo
   (sección «Eventos» o registro de transaccionales, nombre sin verificar).
10. **Ver la cabecera `List-Unsubscribe`.** Ver la sección de abajo. Resultado: está presente y
    apunta a `<URL de staging>/baja?token=...`.
11. **Probar el enlace de baja** desde la casilla A: abrir el enlace del cuerpo, confirmar la baja.
    Resultado: la página `/baja` confirma la baja y la URL es la de staging, no `localhost`.
12. **Probar que la baja se respeta.** Crear otro masivo solo con A y B. Resultado: A queda SKIPPED con
    motivo `OPTED_OUT` y B recibe el mail. Después de este paso A queda sin consentimiento institucional:
    para seguir probando con A, usar una tercera casilla propia o restablecer el consentimiento desde
    la matriz de consentimiento (sin verificar la pantalla exacta).
13. **Revisar el cupo.** Con los dos envíos hechos, el cupo restante del día baja en 2 respecto de lo
    que había antes del ensayo, según la fórmula de arriba. Resultado: el número coincide con
    `límite − máximo(transaccionales, reserva) − masivos` (medido con el SQL del paso 8 y el panel de
    Brevo). Si no coincide, no se ensaya más hasta entender la diferencia.
14. **Volver a `mock` y cerrar el ensayo.** En `deploy/.env.staging`: `TRANSACTIONAL_MAIL_PROVIDER=mock`,
    luego `sc up -d`. Resultado: los envíos siguientes quedan como `SENT_SIMULATED` y no sale ningún mail.
    Se deja una nota en el Issue con fecha, resultado de cada paso y las casillas usadas enmascaradas.

### Autenticación del dominio: SPF, DKIM y spam

- **Panel de Brevo:** el dominio figura autenticado (SPF y DKIM verificados). Sin eso el mail sale
  con firma de Brevo y cae en spam con más frecuencia. (Brevo no se consulta desde el repo: sin verificar.)
- **Casilla de destino:** en Gmail, abrir el mail, «Mostrar original». Buscar `spf=pass`,
  `dkim=pass` y `dmarc=pass` en `Authentication-Results`. Resultado: los tres en `pass`.
- **Spam:** el mail tiene que aparecer en «Recibidos», no en «Spam» ni «Promociones» de la casilla
  de prueba. Si aparece en spam con SPF y DKIM en `pass`, anotarlo y revisar el contenido de la
  plantilla antes del siguiente ensayo (no hay forma de medirlo desde el repo: sin verificar).

### Cómo comprobar que Brevo respeta `List-Unsubscribe`

El backend manda el enlace en la cabecera `List-Unsubscribe` de cada masivo (el gateway lo pasa como
`headers` de la API v3). Lo que no está verificado es que Brevo lo reenvíe tal cual al destinatario
(ver `docs/cell/progress/933-3f.md`, «Pendiente de verificar a mano»). Para verificarlo:

1. En la casilla de prueba, abrir el mail del masivo y elegir «Mostrar original».
2. Buscar la línea `List-Unsubscribe:`. Resultado esperado: `<https://<staging>/baja?token=...>`.
   El backend manda solo esa URL (sin `List-Unsubscribe-Post`), así que **no** hay garantía de que
   aparezca el botón de baja en un clic de Gmail: si aparece, es comportamiento de Gmail, no del envío.
3. Comparar el token de la cabecera con el del enlace del cuerpo. Ambos son válidos (el del cuerpo se
   firma al confirmar, el de la cabecera al enviar), pero no tienen que ser iguales.
4. Abrir el enlace de la cabecera y comprobar que llega a `/baja`.

Si la cabecera no aparece en el mail recibido, Brevo la está quitando o la cuenta no la permite: no se
pasa a masivos reales hasta resolverlo, y se anota en el Issue de #933.

### Menores

Decisión de Gabriel (D2): un masivo a una persona menor de edad va **solo a su casilla propia**. Si no
tiene casilla propia, o si la casilla coincide con la del tutor, esa persona queda SKIPPED. Hoy el código
**no aplica esta regla**: en `notification/broadcast` no hay lógica de edad ni de tutor (la implementación
es la rebanada R6 de #933; sin verificar en el momento de escribir esto). Por eso el ensayo usa solo
personas adultas. No se incluye a ningún menor en el segmento de prueba.

### Si algo sale mal

Ver «Síntomas típicos de correo masivo» en `docs/context/debugging.md`.

## Qué NO hace este paquete

- No publica imágenes en ningún registro (el CI solo las construye para validar).
- No incluye backups ni monitoreo (viven en `deploy/backup/` y `deploy/monitoring/`).
- No levanta GlitchTip (el reporte de errores autoalojado vive en el overlay `deploy/glitchtip/`, apagado hasta tener servidor; ver `docs/deploy/glitchtip.md`).
- No define el proveedor de hosting ni el dominio.
