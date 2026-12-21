# Dossier de instalación en la PC servidor (E29)

Checklist ejecutable para instalar la app en la PC servidor del dueño (19-dic-2026) y empezar a probarla.
Es un recorrido lineal; el detalle de cada tema está en [README.md](README.md) (runbook),
[backup-and-restore.md](backup-and-restore.md) y [monitoring.md](monitoring.md).

**Cómo leer las marcas.** Cada comando lleva una marca:

- **Verificado**: se corrió en la sesión que escribió este dossier (18-dic-2026), con la salida esperada indicada.
- **No verificado**: no se pudo correr ahí. La sesión no tenía el demonio de Docker ni acceso a un servidor, así que
  todo lo que levanta contenedores queda sin ejecutar. Se corre por primera vez en la PC servidor, con la persona
  al lado, y lo que difiera se corrige en este mismo archivo.
- **Leído en el código**: no es un comando, es un comportamiento confirmado leyendo el código.

> **Bloqueo conocido en `develop` al escribir esto:** hay dos migraciones con el mismo número
> (`V576__...` y `V577__...` duplicadas, hasta el PR #2412). Con ese estado Flyway rechaza el arranque
> del backend. **Instalar solo desde un commit (o tag) que ya incluya el arreglo del #2412** (mergeado el 18-dic). Verificado:
> `ls backend/src/main/resources/db/migration | sed -E 's/^V([0-9]+)__.*/\1/' | sort | uniq -d` imprimió `576` y `577`.
> Antes de elegir el commit, correr ese comando sobre él: tiene que imprimir nada.

> **Decisión del dueño (18-dic): la PC servidor es PRODUCCIÓN REAL, con base vacía.** No hay perfil `demo`, ni seed, ni usuarios `.demo`:
> el compose de producción fija `SPRING_PROFILES_ACTIVE: prod` y no hay forma de sembrar datos de prueba desde ahí. No usar `docs/context/test-users.md`,
> ni el entorno de ensayo (`deploy/staging/`), ni variables `STAGING_*` **en el despliegue de producción**. El DEV (20-dic, #2527) es un despliegue aparte, con su carpeta, su `.env.staging` y visible solo por la VPN: ver el runbook, «Entorno de ensayo (staging)». Todo dato que se cargue es real: la copia de seguridad del paso 4 va **antes**.

## 0. Qué se valida antes de ir (lo hace quien prepara la instalación)

| Chequeo | Resultado |
|---|---|
| `bash deploy/deploy.test.sh` | **Verificado**: `RESULTADO: 62 OK, 0 fallidos` |
| `bash deploy/smoke.test.sh` | **Verificado**: `Todos los casos pasaron` |
| `python3 .github/scripts/check-env-example.py .` | **Verificado**: `deploy/.env.example esta al dia` |
| `docker compose --env-file <env> -f docker-compose.prod.yml config -q` | **Verificado** (sin demonio): código de salida 0 con `ENV_FILE=<env>` apuntando al mismo archivo |
| `deploy/deploy.sh <tag> --dry-run` | **Verificado**: recorre los 6 pasos sin tocar nada (ver el límite del primer despliegue, paso 7) |

## 1. Requisitos de la PC servidor

- [ ] Linux de 64 bits con 4 GB de RAM libres como mínimo (los límites por defecto suman backend 1 GB +
  Postgres 1 GB + Caddy 256 MB) y disco con al menos 20 GB libres, más el espacio de las copias.
  *No medido: son los límites del compose, no una prueba de carga.*
- [ ] Docker y Compose v2 instalados. Comprobar (**no verificado** en la PC):
  ```bash
  docker --version
  docker compose version
  ```
- [ ] `git`, `curl`, `openssl` instalados.
- [ ] Un disco o carpeta **fuera del volumen de Docker** para las copias (`BACKUP_DIR`), idealmente otro disco.
- [ ] IP local fija; reloj sincronizado (`timedatectl` debe decir `System clock synchronized: yes`).
- [ ] Acceso a internet de salida (Maven Central, npm, Docker Hub para el build; Let's Encrypt para el certificado).

## 2. Red

**Decisión del dueño (18-dic):** la instalación del 19-dic arranca en **red local, sin dominio ni HTTPS**. El dominio con HTTPS se ve después, cuando se confirme si hay IP pública o CGNAT.

### Camino principal: red local sin dominio ni HTTPS (HTTP plano)

Solo se entra desde la misma red del local, con la IP de la PC (por ejemplo `http://192.168.1.50`). No necesita IP pública ni abrir puertos.

- [ ] IP fija para la PC (reserva en el router).
- [ ] En `deploy/.env`: `SITE_ADDRESS=:80`, `HTTP_PORT=80`, `CORS_ALLOWED_ORIGINS=http://<ip-de-la-pc>`, `FRONTEND_BASE_URL=http://<ip-de-la-pc>`,
  `BACKEND_BASE_URL=http://<ip-de-la-pc>/api` y **`REFRESH_COOKIE_SECURE=false`**.
- **Por qué `REFRESH_COOKIE_SECURE=false` (leído en el código):** la sesión se renueva con una cookie que por defecto es `Secure` (`app.auth.refresh-cookie-secure=true`).
  El navegador no guarda una cookie `Secure` que llega por HTTP plano (salvo en `localhost`), así que el login entra pero **la sesión no se renueva** al vencer el
  token de acceso (15 min). `SameSite=Strict` no molesta: el front y la API son del mismo origen. El backend exige además que el `Origin` del pedido de renovación
  esté en `CORS_ALLOWED_ORIGINS`, por eso tiene que ser exactamente `http://<ip-de-la-pc>` (con esquema, sin barra final).
- **No funciona en LAN por HTTP:** el login con Google, el cobro online (Mercado Pago, que además está apagado) y los enlaces de los mails para quien esté fuera de la red.
  Los enlaces de los mails se arman con `FRONTEND_BASE_URL`, o sea con la IP de la LAN.
- **No verificado:** que el login y la renovación de sesión anden de punta a punta por HTTP en un navegador (se probó solo leyendo el código), y que la PWA/service worker
  funcionen sin HTTPS (los navegadores los limitan a contextos seguros). Probar en la PC: iniciar sesión, esperar 16 minutos y navegar de nuevo.
- Pasar luego a la opción B es cambiar esas variables y reconstruir (la imagen del front hornea `VITE_*` al construir).

**Verificación del login por HTTP (hacer en la PC servidor, con el Director ya creado; ninguno está verificado todavía):**

1. Desde otra computadora de la misma red abrir `http://<ip-de-la-pc>` y entrar con el Director.
2. En las herramientas del navegador (Aplicación → Cookies) tiene que existir la cookie del refresh token. Si no aparece, `REFRESH_COOKIE_SECURE` sigue en `true`.
3. Dejar la sesión abierta 16 minutos y navegar: tiene que seguir adentro. Si pide iniciar sesión otra vez, la renovación falló: revisar `CORS_ALLOWED_ORIGINS` (exacto `http://<ip-de-la-pc>`) y la cookie.
4. Cerrar sesión y volver a entrar.
5. Probar desde el celular en el mismo wifi (la PWA puede no instalarse sin HTTPS).

### Más adelante: dominio con HTTPS

Se pasa de LAN a dominio cambiando las variables y reconstruyendo el front (hornea `VITE_*`). No hace falta reinstalar ni tocar la base.

### Cómo saber si tengo IP pública o CGNAT (en llano)

CGNAT significa que el proveedor de internet comparte una misma IP pública entre muchos clientes: desde afuera nadie puede llegar a tu PC, aunque abras puertos.

1. Entrar a la página del router (suele ser `192.168.0.1` o `192.168.1.1`) y buscar «IP WAN», «IP de internet» o «Estado». Anotar esa dirección.
2. Desde la PC (o el celular con datos móviles, sin wifi) abrir una página del tipo «cuál es mi IP» y anotar la que muestra. Por terminal: `curl -4 -s https://ifconfig.me` (**no verificado**).
3. Comparar:
   - **Son iguales** y no empiezan con `10.`, `192.168.` ni `172.16.` a `172.31.` → **IP pública**: se puede publicar con dominio y HTTPS.
   - **Son distintas**, o la del router empieza con `100.64.` a `100.127.`, `10.`, `192.168.` o `172.16.`–`172.31.` → **CGNAT**: desde internet no se llega. Hay que pedirle al proveedor una IP pública (a veces es gratis o tiene un costo chico) o usar la opción LAN.
4. Aunque sea pública, puede cambiar (IP dinámica): para eso está el servicio `ddns` con deSEC (README, «DNS dinámico»).

### Pasos para el dominio con HTTPS (deSEC)

Requiere IP pública (ver arriba), los puertos **80 y 443** del router reenviados a la PC (el 80 es necesario aunque se use HTTPS: el certificado se pide con el desafío HTTP-01)
y el firewall del sistema abierto para ambos.

- [ ] Un subdominio de deSEC (`<nombre>.dedyn.io`) y el servicio `ddns` corriendo (README, «DNS dinámico (deSEC)»).
- [ ] Comprobar que el dominio resuelve a la IP pública: `dig +short <dominio>` (**no verificado**).
- [ ] En `deploy/.env`: `SITE_ADDRESS=<dominio>` y `https://<dominio>` en `CORS_ALLOWED_ORIGINS`/`FRONTEND_BASE_URL`; `BACKEND_BASE_URL=https://<dominio>/api`. `REFRESH_COOKIE_SECURE` queda en su valor (`true`).
- Para no agotar los límites de Let's Encrypt, no reiniciar Caddy en bucle: arreglar el DNS y esperar.

## 3. Código y variables

```bash
git clone https://github.com/Gabriel030/agustina-bermejo-app.git && cd agustina-bermejo-app
git fetch --tags
git tag --sort=-creatordate | head      # los tags tienen el formato release-NN
git checkout <sha-o-tag>                # un commit fijo (o un tag si existe), no una rama que se mueva
cp deploy/.env.example deploy/.env
chmod 600 deploy/.env
```

**No verificado** (necesita el servidor). Los tags de release se llaman `release-NN` (por ejemplo `release-40`); la instalación del 19-dic va sin tag de release (ver el paso 7).

Editar `deploy/.env`. Qué poner en cada variable obligatoria:

| Variable | Valor |
|---|---|
| `APP_VERSION` | El tag exacto del `git checkout` (descomentar la línea). Sin ella las imágenes quedan como `local` y no hay rollback |
| `SITE_ADDRESS` | LAN: `:80`. Con dominio (más adelante): el dominio, sin `https://` |
| `CORS_ALLOWED_ORIGINS`, `FRONTEND_BASE_URL` | LAN: `http://<ip-de-la-pc>`. Con dominio: `https://<dominio>` |
| `BACKEND_BASE_URL` | LAN: `http://<ip-de-la-pc>/api`. Con dominio: `https://<dominio>/api` |
| `HTTP_PORT`, `REFRESH_COOKIE_SECURE` | Solo LAN: `80` y `false` (ver paso 2) |
| `POSTGRES_PASSWORD` | `openssl rand -base64 32 \| tr -d '/+='` (se fija al crear el volumen: cambiarla después no la cambia en la base) |
| `JWT_SECRET` | `openssl rand -base64 48 \| tr -d '\n'` (mínimo 32 caracteres y 10 distintos) |
| `BROADCAST_UNSUBSCRIBE_SECRET` | `openssl rand -base64 48 \| tr -d '\n'`, distinta de `JWT_SECRET`. Vacía, el backend no arranca en prod |
| `MFA_ENCRYPTION_KEY` | `openssl rand -base64 32 \| tr -d '\n'` (exactamente 32 bytes en base64). Vacía, el backend no arranca en prod |
| `BREVO_SMTP_USERNAME` | El «login SMTP» que muestra Brevo en *SMTP y API → SMTP* (no el mail de la cuenta). Servidor `smtp-relay.brevo.com`, puerto 587 con STARTTLS: ya fijados en `application.properties` |
| `BREVO_SMTP_KEY` | La «clave SMTP» generada en esa misma pantalla de Brevo (no es la clave de la API v3). **El primer Director depende de este mail** (paso 8) |
| `MAIL_FROM_ADDRESS` | El remitente verificado en Brevo. Con un dominio propio, además SPF y DKIM (README, «Autenticación del dominio») |
| `BREVO_API_KEY` | No hace falta mientras `TRANSACTIONAL_MAIL_PROVIDER=mock` |

Estado por defecto del resto, **leído en el código y en `deploy/.env.example`** (no hace falta tocarlo):

| Qué | Valor | Efecto |
|---|---|---|
| `TRANSACTIONAL_MAIL_PROVIDER` | `mock` | Los mails transaccionales y de invitación no salen, solo se registran en el log del backend. `BREVO_API_KEY` no hace falta |
| `BROADCAST_WHATSAPP_PROVIDER` | `none` | WhatsApp apagado: el canal no se puede prender |
| Facturación | `platform.provisioning.initial-billing-mode=OFF` | Nace apagada; la prende el administrador de plataforma desde la app. No es una variable |
| `MP_ACCESS_TOKEN`, `MP_WEBHOOK_SECRET` | vacías | Sin cobro online; los webhooks de Mercado Pago se rechazan |
| `ACTUATOR_USER`, `ACTUATOR_PASSWORD` | vacías | `/actuator/prometheus` inaccesible. Cargarlas solo si se activa el monitoreo (monitoring.md) |
| `LEGAL_TERMS_VERSION`, `LEGAL_PRIVACY_VERSION` | `2026-11-01` | Versión de los textos legales que se pide aceptar. Los textos modelo siguen pendientes de validación legal (C4) |
| `AUDIT_RETENTION_ENABLED` | `false` | No se borra auditoría. Con `true` se purga lo anterior a `AUDIT_RETENTION_MONTHS` (24) |
| `MFA_PLATFORM_ADMIN_REQUIRED` | `true` en prod | El administrador de plataforma tiene que enrolar el segundo factor |
| `GOOGLE_OAUTH_CLIENT_ID`, `VITE_GOOGLE_CLIENT_ID` | vacías | Sin login con Google |

Comprobar que el archivo es válido para Compose (**verificado** con un `.env` de prueba; hay que repetirlo con el real):

```bash
ENV_FILE=deploy/.env docker compose --env-file deploy/.env -f docker-compose.prod.yml config -q && echo OK
```

## 4. Copia de seguridad y restauración de prueba **antes de cargar datos**

El objetivo es comprobar que se puede volver atrás antes de que haya datos que perder. Todo **no verificado**
(necesita Docker); los pasos son los de [backup-and-restore.md](backup-and-restore.md).

1. [ ] En `deploy/.env` definir `BACKUP_DIR` (carpeta del host fuera del volumen, por ejemplo `/var/backups/agustina-bermejo`),
   `BACKUP_STATUS_DIR=$BACKUP_DIR/status` y, en una instalación nueva, `BACKUP_ALLOW_EMPTY_DATA=true` hasta que exista el primer archivo subido.
   Para cifrar: `BACKUP_AGE_RECIPIENT=age1...` (la clave privada se guarda fuera de la PC).
   ```bash
   sudo mkdir -p /var/backups/agustina-bermejo/status
   ```
2. [ ] Levantar la app (paso 7) y después el servicio de copias:
   ```bash
   docker compose -f docker-compose.prod.yml -f deploy/backup/docker-compose.backup.yml --env-file deploy/.env up -d backup
   ```
3. [ ] Hacer una copia manual y verla:
   ```bash
   docker compose -f docker-compose.prod.yml -f deploy/backup/docker-compose.backup.yml exec backup backup.sh
   docker compose -f docker-compose.prod.yml -f deploy/backup/docker-compose.backup.yml exec backup ls -la /backups
   ```
4. [ ] **Restauración de prueba** en una base nueva, sin tocar la viva (sección «B. Reemplazar la base completa», paso 4):
   ```bash
   docker compose -f docker-compose.prod.yml -f deploy/backup/docker-compose.backup.yml exec backup restore.sh /backups/<archivo>.dump --db agustina_bermejo_prueba
   ```
   Tiene que verificar el checksum y terminar sin error. Después borrar la base de prueba.
5. [ ] Anotar dónde queda guardada la clave privada de `age` (si se cifra). Sin ella la copia no se puede restaurar.

Hasta que los pasos 3 y 4 hayan funcionado una vez, **no se cargan datos reales**.

## 5. Qué queda apagado

- **Facturación**: nace en `OFF`. No se prende en esta etapa.
- **WhatsApp**: `BROADCAST_WHATSAPP_PROVIDER=none`.
- **Mercado Pago**: sin credenciales, no hay cobro.
- **Mails transaccionales**: en `mock` (ver paso 8 para la excepción de los mails por SMTP).
- **Login con Google**, **Sentry**, **GlitchTip**, **monitoreo**, **panel central**: sin configurar.

## 6. Verificación previa de la configuración

- [ ] `bash deploy/deploy.test.sh` y `bash deploy/smoke.test.sh` pasan (**verificado** en la sesión de preparación; repetir si se cambia algo en `deploy/`).
- [ ] No hay migraciones duplicadas en el tag (ver el bloqueo del principio).

## 7. Arranque (primer despliegue)

### Instalar sin tag de git (decisión del dueño)

**Leído en el código** (`deploy/deploy.sh` y `deploy/rollback.sh`): ambos exigen un **tag de git que exista** (`git rev-parse refs/tags/<tag>^{commit}`), un árbol limpio
(`check_clean_tree`) y `APP_VERSION` igual al tag. Además `deploy.sh` se niega a seguir sin una imagen del backend anterior ya en marcha (paso 2). Por eso:

| Validación | En el primer despliegue sin tag |
|---|---|
| Tag existente | Se salta usando el camino manual, o se cumple con un **tag local** (ver abajo) |
| Versión anterior válida | No existe en el primer despliegue: se salta (camino manual) |
| Árbol limpio | Se cumple igual: no tocar archivos versionados (el `.env` está ignorado por git) |
| Copia previa, diagnóstico de migraciones, smoke | No aplican al primer arranque (la base está vacía); el smoke se corre a mano (paso siguiente) |

**Camino recomendado: desplegar por SHA.** Desde este cambio `deploy.sh` y `rollback.sh` aceptan, además de un tag, el **SHA de un commit** (7 a 40 caracteres hexadecimales que existan en el checkout). Probado con los tests de `deploy/deploy.test.sh` (git y docker simulados); **no probado en la PC real**.

```bash
git fetch origin
SHA=$(git rev-parse --short=12 origin/master)        # el SHA que se instala
echo "$(date +%F) $SHA" >> ~/instalaciones.txt         # anotarlo: es la «versión desplegada»
git checkout --quiet "$SHA"
sed -i "s|^APP_VERSION=.*|APP_VERSION=$SHA|" deploy/.env   # APP_VERSION debe ser igual al valor que se le pasa al script
BACKUP_DIR=<carpeta-de-copias> deploy/deploy.sh "$SHA"      # desde el segundo despliegue; el primero es el camino manual de abajo
```

La «versión desplegada» es ese SHA: lo informan `GET /api/actuator/info` y el pie del Director (ver «Versión desplegada» en el [runbook](README.md)). Si prefiere un nombre legible puede crear un **tag local** (`git tag install-AAAAMMDD <sha>`, no se sube) y pasar ese nombre: los dos caminos funcionan. No usar nunca `APP_VERSION=local`.

**Cómo se vuelve atrás sin tag de release:**

1. Antes de actualizar, anotar el SHA instalado (`git rev-parse HEAD`) y el nombre de la imagen en marcha:
   ```bash
   docker image ls 'agustina-bermejo-*'      # tienen que existir los tags de la versión anterior
   ```
2. Cada versión nueva se construye con un `APP_VERSION` distinto (por ejemplo `install-AAAAMMDD`, `install-AAAAMMDD-2`); las imágenes viejas quedan en el servidor, así que volver es:
   `git checkout <SHA-anterior>`, poner `APP_VERSION=<versión-anterior>` en `deploy/.env` y `docker compose --env-file deploy/.env up -d --no-build` (**no verificado**).
3. Nunca usar `APP_VERSION=local`: un build con ese valor pisa la imagen anterior y no hay a dónde volver.
4. Si hubo migraciones, hay que restaurar además la copia previa (paso 10).

### Camino manual del primer despliegue (**no verificado**: necesita Docker y el tiempo del build)

Con `APP_VERSION` ya puesto en `deploy/.env`:

```bash
export COMPOSE_FILE=docker-compose.prod.yml
GIT_SHA=$(git rev-parse --short HEAD) BUILD_TIME=$(date -u +%Y-%m-%dT%H:%M:%SZ) \
  docker compose --env-file deploy/.env build
GIT_SHA=$(git rev-parse --short HEAD) BUILD_TIME=$(date -u +%Y-%m-%dT%H:%M:%SZ) \
  docker compose --env-file deploy/.env up -d --no-build
docker compose --env-file deploy/.env ps
```

**Verificado** con `--dry-run` que sin versión anterior el script solo avisa (`AVISO: No se pudo determinar la versión anterior ... el despliegue real se negaría`); sin `--dry-run` se niega.
El build tarda varios minutos. Los servicios llevan `pull_policy: never`, así que `build` y `up --no-build` van separados a propósito.
Esperar a que `ps` muestre `postgres`, `backend` y `caddy` en `healthy`. Si el backend queda `unhealthy`:

```bash
docker compose --env-file deploy/.env logs --tail=100 backend caddy
```

Causas típicas: variable obligatoria vacía (`MFA_ENCRYPTION_KEY`, `BROADCAST_UNSUBSCRIBE_SECRET`, `JWT_SECRET`), contraseña de
Postgres distinta a la del volumen, o migraciones duplicadas.

### Verificar `/actuator/health` (**no verificado**)

```bash
curl -fsS http://<ip-de-la-pc>/api/actuator/health          # LAN; con dominio: https://<dominio>/api/...  → {"status":"UP",...}
curl -sI http://<ip-de-la-pc>/ | grep -i "content-security\|strict-transport"
```

Y la prueba completa del repo:

```bash
SMOKE_DB_VERSION_CMD="docker compose --env-file deploy/.env -f docker-compose.prod.yml exec -T postgres sh -c 'psql -U \"\$POSTGRES_USER\" -d \"\$POSTGRES_DB\" -Atc \"select max(version::int) from flyway_schema_history where success and version is not null\"'" \
  deploy/smoke.sh --require-migrations http://<ip-de-la-pc>
```

Sale con código 0 si todo pasa. Si falla algo, no se sigue: ver el rollback.

## 8. Primer Director

**Leído en el código** (no se supone). En producción no existe el perfil `local`, así que no hay usuarios sembrados. El camino es:

1. **Crear al administrador de plataforma al arrancar.** `PlatformAdminProvisioner` (módulo identity) se activa solo si las tres propiedades
   `app.platform-admin.username`, `.email` y `.password` están definidas, y crea el rol `PLATFORM_ADMIN` **solo si todavía no existe ninguno**.
   Se pasan por variables de entorno del contenedor. Agregar a `deploy/.env` (no están en `.env.example` a propósito: vacías o incompletas rompen el arranque):
   ```
   APP_PLATFORM_ADMIN_USERNAME=admin.plataforma
   APP_PLATFORM_ADMIN_EMAIL=<un mail del dueño>
   APP_PLATFORM_ADMIN_PASSWORD=<clave larga, cumple la política de contraseñas>
   ```
   y reiniciar el backend: `docker compose --env-file deploy/.env up -d --no-build backend`. En el log aparece `platform_admin_provisioned username=...`.
   *Los nombres con guiones bajos funcionan por el mapeo de Spring de variables de entorno a propiedades; no se corrió.*
2. **Entrar como administrador de plataforma y enrolar el segundo factor.** En prod `MFA_PLATFORM_ADMIN_REQUIRED=true`: el primer ingreso pasa por
   `/auth/mfa/enrollment/start` y `/confirm` (código TOTP en una app de autenticación). Guardar los códigos de recuperación.
3. **Dar de alta la institución y al primer Director** desde la pantalla «Primer director» (ruta `/platform_admin/primer-director`), que llama a
   `POST /platform/provisioning/first-director` (institución, nombre, apellido, mail, documento y motivo). La pantalla consulta antes
   `GET /platform/provisioning/first-director/status`. Queda registrado en el log de aprovisionamiento.
4. **El Director recibe una contraseña temporal por mail**: el alta emite una contraseña temporal (`TemporaryCredentialsIssuer`) y manda un solo mail
   con el enlace de ingreso (`FRONTEND_BASE_URL` + `/login`) y esa contraseña. Vence a las 24 horas; al ingresar el sistema le obliga a elegir una propia.
   Si vence sin usarla, se vuelve a emitir desde Personal con «Resetear contraseña». El mail sale por **SMTP de Brevo** (`BREVO_SMTP_*`), no por el
   proveedor transaccional; por eso sigue funcionando con `TRANSACTIONAL_MAIL_PROVIDER=mock`, pero **solo si `BREVO_SMTP_USERNAME`/`BREVO_SMTP_KEY` son reales**.
5. Terminado el alta, **borrar las tres variables `APP_PLATFORM_ADMIN_*` de `deploy/.env`** y reiniciar el backend.

Lo que **no** se pudo averiguar leyendo el código ni verificar: qué hace el alta si el SMTP no está configurado (no se corrió).

### Decisión del dueño (19-dic): correo de DonWeb por SMTP, en lugar de Brevo

El dueño resolvió usar la casilla `no-responder` del hosting DonWeb (dominio `agustinabermejo.edu.ar`). Se carga
`TRANSACTIONAL_MAIL_PROVIDER=smtp` y las `MAIL_SMTP_*` (host, puerto, cifrado, usuario, contraseña) más `MAIL_FROM_ADDRESS` y
`MAIL_HOURLY_LIMIT=100`; no hace falta ninguna variable de Brevo. Tabla completa, límites y lo no verificado en
[README.md](README.md), sección «Correo por SMTP propio (DonWeb), sin Brevo». El alta del primer Director depende de que esas
variables sean reales, igual que con Brevo.

### Decisión anterior (18-dic): Brevo

El dueño crea hoy la cuenta de Brevo. Para que el alta del primer Director funcione hacen falta, ya cargadas en `deploy/.env` **antes** del paso 3 del primer Director:
`BREVO_SMTP_USERNAME`, `BREVO_SMTP_KEY` y `MAIL_FROM_ADDRESS` con un remitente **verificado** en Brevo (ver la tabla del paso 3).
**Sin esos tres, el primer Director no recibe su clave y no puede entrar.** Si Brevo no está listo ese día, el alta del Director queda pendiente; se instala igual hasta el paso 7.
Alternativa solo de emergencia (**no verificado**): leer el código en el log del backend y pasárselo en persona; no se confirmó que el código aparezca en el log.

## 9. Smoke manual por rol

Con el Director ya creado (todo **no verificado**; es la primera vez que se corre en la PC):

- [ ] **Administrador de plataforma**: entra con segundo factor; ve Institutos, Módulos y Primer director; confirma que la facturación sigue en `OFF`.
- [ ] **Director**: entra con su clave nueva; abre el tablero; crea una persona de cada rol que se vaya a probar (Preceptor, Docente, Alumno).
- [ ] **Preceptor**: entra; ve el listado de alumnos.
- [ ] **Docente**: entra; ve sus comisiones.
- [ ] **Alumno**: entra; ve «Mis pagos» sin cobro online disponible.
- [ ] Un mail de los que salen por SMTP llega (recuperación de clave); uno transaccional queda solo en el log (`Mail simulado ...`).
- [ ] Una copia manual nueva (paso 4.3) después de crear los usuarios, y se lista.

No se usan los usuarios de `docs/context/test-users.md` ni los `.demo`: son de los perfiles `local`/`demo` y no existen en producción.

## 10. Rollback

Detalle en el README, sección «Rollback». Resumen:

- **Solo código** (no hubo migraciones nuevas): `export APP_VERSION=<tag-anterior>` y `docker compose --env-file deploy/.env up -d --no-build`; poner el mismo
  `APP_VERSION` en `deploy/.env`. O `deploy/rollback.sh <tag-anterior>` (**verificado** solo con `docker` simulado en `deploy.test.sh`).
- **Con migraciones nuevas**: Flyway no deshace migraciones; hay que volver al código anterior **y** restaurar la copia previa
  (`deploy/rollback.sh <tag-anterior> --restore <copia.dump>`; se pierde lo cargado desde esa copia).
- **En el primer despliegue** no hay versión anterior a la que volver: el «rollback» es `docker compose --env-file deploy/.env down` (conserva los
  volúmenes) o `down -v` para empezar de cero (**borra todo**, solo antes de cargar datos reales).

## 11. Después del primer día

- A partir del segundo despliegue: `BACKUP_DIR=<carpeta> deploy/deploy.sh <tag>` (copia, diagnóstico de migraciones, build, arranque y smoke, con vuelta
  automática si falla antes de las migraciones). Antes: `APP_VERSION=<tag>` en `deploy/.env`.
- Copias automáticas cada 4 horas y prueba de restauración semanal (backup-and-restore.md); monitoreo opcional (monitoring.md).
- Cualquier diferencia entre este dossier y lo que pasó en la PC se corrige en este archivo, y las marcas «no verificado» pasan a «verificado» con la fecha.

## 12. Acceso remoto para desplegar y administrar (sin abrir SSH ni Postgres a internet)

### Qué hay hoy (verificado)

- `deploy/deploy.sh` y `deploy/rollback.sh` **no usan SSH**: se corren **en la propia PC servidor**, desde el checkout del repo (no hay ninguna llamada a `ssh` en `deploy/`).
  Para correrlos desde casa hace falta primero poder abrir una terminal en la PC.
- **Verificado** con `docker compose config` sobre `docker-compose.prod.yml`: lo único que se publica al exterior es Caddy (puertos 80, 443 y 443/udp).
  **Postgres y el backend no publican ningún puerto**; Postgres está en una red interna de Docker. Por eso la base se mira entrando al contenedor, no desde afuera:
  ```bash
  docker compose --env-file deploy/.env -f docker-compose.prod.yml exec postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'   # no verificado
  docker compose --env-file deploy/.env -f docker-compose.prod.yml logs --tail=100 backend caddy                                      # no verificado
  ```
- Regla: **no se agrega nunca `ports:` a Postgres** para «poder conectarse desde casa». Se llega a la PC primero y se entra al contenedor desde adentro.

### Qué se necesita: una terminal en la PC servidor, desde casa, sin abrir puertos

La app ya es pública (o de la LAN) por Caddy; lo que no debe quedar a la vista es el **administrador** (SSH). La idea de las tres opciones es la misma:
la PC y la computadora del dueño se «encuentran» por un canal cifrado y privado, y SSH escucha solo ahí.

| | 1. Tailscale (VPN privada) | 2. WireGuard propio | 3. Cloudflare Tunnel + Access |
|---|---|---|---|
| Costo | Gratis para uso personal (hasta unos pocos usuarios y 100 dispositivos; **confirmar el plan vigente** en su sitio) | Gratis (software libre); hay que tener o alquilar un punto de entrada | El túnel es gratis; Access es gratis hasta 50 usuarios (**confirmar**); hace falta un dominio en Cloudflare |
| Funciona con CGNAT (sin IP pública) | **Sí**: no abre puertos, la PC sale a internet y se conecta sola | **No** si la PC está detrás de CGNAT: necesita un puerto UDP abierto en una IP pública (o un servidor intermedio) | **Sí**: la PC sale a internet |
| Puertos que abrir en el router | **Ninguno** | 1 puerto UDP (por ejemplo 51820) | **Ninguno** |
| Dificultad | Baja: un instalador en cada equipo y un inicio de sesión | Media: claves, archivos de configuración, IP fija o dominio | Media/alta: dominio, túnel, política de acceso y cliente en la compu para SSH |
| Riesgo principal | Depende de un tercero (la cuenta con la que se inicia sesión es la llave de todo: usar doble factor) | Un puerto UDP expuesto (poco ruido, pero hay que mantener el software al día) | Depende de un tercero y de una política de acceso bien puesta; es la que más piezas tiene |
| Para qué sirve acá | Terminal remota de la PC, `deploy.sh`, logs, base | Lo mismo | Lo mismo; pensado más para publicar páginas web que para administrar |

**FortiClient:** el dueño lo usa en su empresa, pero eso es **solo el cliente** de una VPN. Para que sirva hace falta un **servidor FortiGate** (equipo o licencia paga) en la PC servidor o en el local. No aplica acá.

### Recomendación: Tailscale + SSH solo con clave escuchando únicamente en la VPN

**Por qué:** es la única que cumple a la vez (a) no abrir ningún puerto, (b) funcionar aunque el proveedor use CGNAT (todavía no se sabe, ver la sección 2), (c) costo cero y (d) pocas piezas que mantener.
WireGuard propio queda descartado hasta confirmar que hay IP pública; Cloudflare agrega un dominio y una política de acceso que no hacen falta para un solo administrador.

**Pasos (todo no verificado: no se pudo probar sin la PC servidor ni las cuentas):**

1. Crear la cuenta en Tailscale con un correo del dueño y **activar el doble factor** en ese correo. Esa cuenta controla el acceso.
2. En la PC servidor (Linux): instalar Tailscale siguiendo la guía oficial para la distribución (en Ubuntu/Debian, la que da el sitio de Tailscale) y ejecutar `sudo tailscale up`; abrir el enlace que imprime e iniciar sesión.
3. En la computadora del dueño (y en el celular si quiere): instalar Tailscale e iniciar sesión **con la misma cuenta**. Anotar la IP de la PC servidor dentro de la VPN: empieza con `100.` (`tailscale ip -4` en la PC).
4. Instalar el servidor SSH en la PC si no está (`sudo apt install openssh-server` en Ubuntu/Debian).
5. **Hacer una clave SSH en la computadora del dueño** (`ssh-keygen -t ed25519`) y copiar la clave pública a la PC (`ssh-copy-id <usuario>@<ip-100.x>` mientras la PC esté en la LAN o por la VPN).
6. **Dejar SSH solo con clave y solo en la VPN.** En `/etc/ssh/sshd_config.d/99-remoto.conf` de la PC:
   ```
   PasswordAuthentication no
   PermitRootLogin no
   KbdInteractiveAuthentication no
   ListenAddress <ip-100.x-de-la-pc>
   ```
   Con `ListenAddress` en la IP de la VPN, SSH no escucha en la red del local. Si al reiniciar la PC SSH arranca antes que Tailscale, esa dirección todavía no existe y SSH no levanta:
   en ese caso sacar `ListenAddress` y cerrar el puerto 22 con el firewall, dejándolo abierto solo en la interfaz de la VPN:
   ```bash
   sudo ufw default deny incoming
   sudo ufw allow in on tailscale0 to any port 22 proto tcp
   sudo ufw allow 80/tcp
   sudo ufw allow 443/tcp
   sudo ufw enable
   ```
   (Mantener esta sesión abierta mientras se prueba, para no quedar afuera.) Recargar: `sudo systemctl reload ssh`.
7. No tocar el router: **no se reenvía el 22 ni el 5432**. Comprobar desde afuera de casa que no responden.
8. Desde casa, con Tailscale encendido: `ssh <usuario>@<ip-100.x>` y de ahí, en la PC, `cd agustina-bermejo-app && BACKUP_DIR=<carpeta> deploy/deploy.sh <tag>`, los `logs` y el `psql` de arriba.
9. Probar una vez el camino completo **antes** de necesitarlo, y anotar en este dossier lo que difiera.

**Qué no hacer:** exponer el 22 a internet, publicar Postgres, dejar `PasswordAuthentication yes`, compartir la clave privada o dejar la cuenta de Tailscale sin doble factor.


## 13. Flujo remoto del día a día (resumen en llano)

Todo se hace **desde una terminal en la PC servidor**; desde casa se llega con Tailscale + SSH (sección 12). Esta sección es la hoja de ruta; los comandos de cada paso están en el [runbook](README.md).

1. **Prender Tailscale** en la compu de casa y entrar: `ssh <usuario>@<ip-100.x>`.
2. En la PC: `cd agustina-bermejo-app && git fetch origin` y elegir el SHA a instalar (`git rev-parse --short=12 origin/master`). Anotarlo.
3. **Revisar antes**: `deploy/preflight.sh` (si ya está mergeado; ver el PR «verificación de instalación») y `deploy/maintenance.sh status`.
4. **Desplegar**: `BACKUP_DIR=<carpeta> deploy/deploy.sh <sha>`. El script prende el mantenimiento solo, hace la copia, migra, corre el smoke y, si todo está verde, lo apaga.
5. **Si algo sale mal**: `deploy/rollback.sh <sha-anterior>` (código) o con `--restore <copia>` (código + base). Si el script falla deja el mantenimiento **prendido**: los usuarios ven el aviso hasta que lo apague quien administra (`deploy/maintenance.sh off`).
6. **Mirar**: `docker compose --env-file deploy/.env -f docker-compose.prod.yml logs --tail=100 backend caddy` y, para la base, `... exec postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'`.

### Claude Code en el servidor (decisión del dueño, 19-dic)

- Se instala en la PC servidor siguiendo la guía oficial de Anthropic para Linux y se **autentica el dueño**, iniciando sesión con su cuenta en la terminal de la PC. **No se guardan credenciales ni tokens en el repo** ni en `deploy/.env`.
- Se usa en el **modo de pedir aprobación en cada comando** (el predeterminado): el dueño lee y aprueba cada comando antes de que corra. No se activa ningún modo que apruebe solo.
- **Nunca pegar claves, contraseñas ni el contenido de `deploy/.env` en el chat.** Para revisar variables se usa `deploy/preflight.sh`, que dice si están o no sin imprimir valores.
- Claude Code puede correr `deploy.sh`, `rollback.sh`, `maintenance.sh`, los logs y `psql`; la decisión de desplegar o volver atrás es del dueño.

### Cómo no quedarse afuera al tocar SSH o el firewall

- Antes de cambiar `sshd_config` o `ufw`, **abrir una segunda sesión SSH y dejarla abierta** hasta probar la nueva configuración con una tercera. Si algo falla, la sesión abierta sigue funcionando.
- Validar con `sudo sshd -t` antes de recargar. No usar `ufw enable` sin haber permitido primero el puerto 22 en la interfaz de la VPN (`sudo ufw allow in on tailscale0 to any port 22 proto tcp`).
- Plan B si de todos modos se pierde el acceso: teclado y monitor en la PC servidor (hay que estar físicamente).
- **NO VERIFICADO**: nada de esta sección se probó en la PC real.

## 14. Mantenimiento y qué pasa si la PC cae

El detalle de uso (`maintenance.sh on|off|status`, qué ve el usuario, excepciones) está en el [runbook, «Modo mantenimiento»](README.md#modo-mantenimiento). Qué hacer en cada caso:

| Situación | Qué ve el usuario | Qué hacer |
|---|---|---|
| Despliegue o rollback con `deploy.sh`/`rollback.sh` | Aviso de mantenimiento (503) | Nada: el script lo prende y lo apaga solo |
| Tarea manual (restaurar, probar algo) | Nada, salvo que se prenda | `deploy/maintenance.sh on --message "Volvemos a las 18:00"` y al terminar `off` |
| Un script falló | Sigue el aviso | Revisar, arreglar o volver atrás y recién ahí `deploy/maintenance.sh off` |
| **La PC servidor está apagada, sin internet o sin luz** | **Ninguna página**: el navegador dice que no puede conectar | No hay forma de mostrar un aviso desde una PC que no responde. Entrar por Tailscale si hay conectividad; si no, ir al local. Avisar por el canal habitual (WhatsApp, mail) |

**Límite honesto:** con la red local sin dominio no hay nada «delante» de la PC que pueda mostrar un aviso cuando está caída. Cloudflare **gratis no permite una página de error propia** (es de plan pago) y hoy no hay dominio, así que se descartó por ahora. Queda como opción futura si el instituto consigue dominio y quiere pagar ese plan.

## 15. Monitoreo remoto

- **Solo por la VPN.** **Verificado leyendo** `deploy/monitoring/docker-compose.monitoring.yml`: Prometheus y Alertmanager **no publican puertos** y Grafana publica en `GRAFANA_BIND`, por defecto `127.0.0.1:3001` (solo la propia PC, no la red del local). No se cambia `GRAFANA_BIND` a `0.0.0.0`.
- Para ver Grafana desde casa: túnel SSH por la VPN, `ssh -L 3001:127.0.0.1:3001 <usuario>@<ip-100.x>` y abrir `http://localhost:3001` (**no verificado**). Alternativa: `GRAFANA_BIND=<ip-100.x>:3001` en `deploy/.env` (Grafana queda visible solo dentro de la VPN; **no verificado**).
- El perfil `monitoring` es **obligatorio** en esta instalación: `docker compose --env-file deploy/.env -f docker-compose.prod.yml -f deploy/monitoring/docker-compose.monitoring.yml --profile monitoring up -d` (**no verificado**).
- **Alertas por Telegram**: cargar `ALERT_TELEGRAM_BOT_TOKEN` y `ALERT_TELEGRAM_CHAT_ID` en `deploy/.env` cuando el dueño los tenga (decisiones en #2444; pasos en [monitoring.md](monitoring.md)). Hasta entonces quedan **vacías** y no sale ningún aviso: miraremos Grafana a mano.
- **Qué mirar cada mañana (2 minutos):** (1) `deploy/maintenance.sh status` dice APAGADO; (2) Grafana: backend arriba, sin alertas en rojo; (3) la copia de anoche existe y no está vacía (`ls -la $BACKUP_DIR | tail`); (4) espacio libre (`df -h $BACKUP_DIR`).

## 16. Checklist de primera instalación: variables (actualizado)

Se cargan en `deploy/.env` (copiado de `deploy/.env.example`). **Nunca con valores reales en el repo.**

- [ ] `MFA_ENCRYPTION_KEY`: clave propia generada para esta instalación (ver la nota del `.env.example`). Guardarla en un gestor de contraseñas: perderla deja sin segundo factor a quien lo tenga.
- [ ] `PASSKEY_ENABLED`, `PASSKEY_RP_ID`, `PASSKEY_RP_NAME`, `PASSKEY_ALLOWED_ORIGINS`, `PASSKEY_MAX_PER_PERSON`, `PASSKEY_CHALLENGE_SECONDS`, `PASSKEY_SATISFIES_MFA`, `PASSKEY_MAX_DAYS_WITHOUT_PASSWORD`: ingreso con huella, apagado por defecto. Para prenderlo: `PASSKEY_ENABLED=true`, `PASSKEY_RP_ID` con el dominio sin esquema (por ejemplo `plataforma.agustinabermejo.edu.ar`) y `PASSKEY_ALLOWED_ORIGINS` con `https://` + el mismo dominio. **Cambiar el dominio después deja huérfanas las passkeys registradas** (la contraseña sigue sirviendo). La coordinación informó que la entrada HTTPS por dominio las soporta y que la LAN por IP con `http` no (dato **no verificado** desde el repositorio): confirmarlo antes de prender la variable.
- [ ] `BREVO_SMTP_USERNAME` / `BREVO_SMTP_KEY`: los de la cuenta Brevo del instituto (mails de recuperación y alta del primer Director).
- [ ] `TRANSACTIONAL_MAIL_PROVIDER`: el `.env.example` quedó en `mock` desde el release 50 (no envía mails de verdad). **Pasar a `brevo` recién cuando** estén cargados `BREVO_SMTP_*` y la clave de API de Brevo y el dominio remitente esté autenticado (SPF/DKIM). Mientras sea `mock` nadie recibe mails de recuperación de clave.
- [ ] `APP_PLATFORM_ADMIN_*`: **solo la primera vez y fuera del archivo** (exportar las variables en la terminal para el primer arranque y no dejarlas en `deploy/.env`; ver el `.env.example`).
- [ ] `REFRESH_COOKIE_SECURE=false`: **obligatorio en red local sin HTTPS** (con `true` el navegador no guarda la sesión por HTTP). Volver a `true` cuando haya dominio con HTTPS.
- [ ] Facturación **apagada** (`OFF`; ver sección 5). No activar sin decisión del dueño.
- [ ] `ALERT_TELEGRAM_BOT_TOKEN` y `ALERT_TELEGRAM_CHAT_ID`: **vacías** hasta que el dueño las cargue.
- [ ] `APP_VERSION` = el SHA a instalar (sección 7), `SITE_ADDRESS` y `BACKUP_DIR` definidos.
- [ ] `MAINTENANCE_BYPASS_IPS`: por defecto incluye `172.16.0.0/12` (red de Docker, para el smoke local). **Verificarlo en la PC real** con un celular de la red local, siguiendo el [runbook, «Modo mantenimiento»](README.md#modo-mantenimiento); si los usuarios no ven el aviso, sacar esa red de la lista. **NO VERIFICADO.**

## 17. Qué NO está verificado (resumen)

Nada de lo anterior se corrió en la PC servidor real. En particular: Tailscale/SSH/ufw, Claude Code instalado, el perfil `monitoring` levantado, el modo mantenimiento con el Caddy real (ver el PR del modo mantenimiento), el despliegue por SHA fuera de los tests con git/docker simulados, y los túneles hacia Grafana. Marcar cada ítem como verificado solo después de correrlo y ver el resultado.
