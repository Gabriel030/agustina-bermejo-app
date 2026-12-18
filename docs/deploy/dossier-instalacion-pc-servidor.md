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
> del backend. **Instalar solo desde un tag que ya incluya el arreglo del #2412.** Verificado:
> `ls backend/src/main/resources/db/migration | sed -E 's/^V([0-9]+)__.*/\1/' | sort | uniq -d` imprimió `576` y `577`.
> Antes de elegir el tag, correr ese comando sobre el tag: tiene que imprimir nada.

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

## 2. Puertos y dominio

- [ ] Los puertos **80 y 443** del router reenvían a la PC servidor. El 80 es necesario aunque se use HTTPS:
  el certificado se pide con el desafío HTTP-01. Si el proveedor de internet usa CGNAT (la IP del router no es
  pública), HTTP-01 no llega: pedir una IP pública.
- [ ] Un dominio que resuelva a la IP pública de la PC (el runbook usa un subdominio gratis de deSEC más el servicio
  `ddns`, sección «DNS dinámico (deSEC)» del README). Comprobar:
  ```bash
  dig +short <dominio>        # tiene que devolver la IP pública
  ```
  **No verificado.**
- [ ] El firewall del sistema deja pasar 80 y 443.
- Para un ensayo sin dominio: `SITE_ADDRESS=:80` y `HTTP_PORT=8088` (HTTP plano; el login con Google no funciona).

## 3. Código y variables

```bash
git clone https://github.com/Gabriel030/agustina-bermejo-app.git && cd agustina-bermejo-app
git fetch --tags
git tag --sort=-creatordate | head      # los tags tienen el formato release-NN
git checkout <tag>                      # siempre un tag, no una rama
cp deploy/.env.example deploy/.env
chmod 600 deploy/.env
```

**No verificado** (necesita el servidor). Los tags de este repo se llaman `release-NN` (por ejemplo `release-40`).

Editar `deploy/.env`. Qué poner en cada variable obligatoria:

| Variable | Valor |
|---|---|
| `APP_VERSION` | El tag exacto del `git checkout` (descomentar la línea). Sin ella las imágenes quedan como `local` y no hay rollback |
| `SITE_ADDRESS` | El dominio, sin `https://` |
| `CORS_ALLOWED_ORIGINS`, `FRONTEND_BASE_URL` | `https://<dominio>` |
| `BACKEND_BASE_URL` | `https://<dominio>/api` |
| `POSTGRES_PASSWORD` | `openssl rand -base64 32 \| tr -d '/+='` (se fija al crear el volumen: cambiarla después no la cambia en la base) |
| `JWT_SECRET` | `openssl rand -base64 48 \| tr -d '\n'` (mínimo 32 caracteres y 10 distintos) |
| `BROADCAST_UNSUBSCRIBE_SECRET` | `openssl rand -base64 48 \| tr -d '\n'`, distinta de `JWT_SECRET`. Vacía, el backend no arranca en prod |
| `MFA_ENCRYPTION_KEY` | `openssl rand -base64 32 \| tr -d '\n'` (exactamente 32 bytes en base64). Vacía, el backend no arranca en prod |
| `MAIL_FROM_ADDRESS` | Un remitente del dominio |
| `BREVO_SMTP_USERNAME`, `BREVO_SMTP_KEY` | Los de Brevo; ver el paso 8, son necesarios para dar de alta al primer Director |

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

### Por qué no se usa `deploy/deploy.sh` la primera vez

**Leído en el código** (`deploy/deploy.sh`, paso 2): el script busca la imagen del backend en marcha para saber a qué versión volver.
Si no hay ninguna (primer despliegue) o es `local`, **se niega a seguir** con el mensaje
`No se pudo determinar una versión anterior válida ... para un primer despliegue ... seguir el runbook manual`.
Con `--dry-run` solo avisa y sigue. **Verificado** con `--dry-run` sobre `release-40`:
`AVISO: No se pudo determinar la versión anterior (imagen '<ninguna>'): el despliegue real se negaría.`
Desde el segundo despliegue en adelante se usa `deploy/deploy.sh` (ver «Actualizar»).

### Camino manual (**no verificado**: necesita Docker y el tiempo del build)

Con `APP_VERSION=<tag>` ya puesto en `deploy/.env`:

```bash
export COMPOSE_FILE=docker-compose.prod.yml
GIT_SHA=$(git rev-parse --short HEAD) BUILD_TIME=$(date -u +%Y-%m-%dT%H:%M:%SZ) \
  docker compose --env-file deploy/.env build
GIT_SHA=$(git rev-parse --short HEAD) BUILD_TIME=$(date -u +%Y-%m-%dT%H:%M:%SZ) \
  docker compose --env-file deploy/.env up -d --no-build
docker compose --env-file deploy/.env ps
```

El build tarda varios minutos. Los servicios llevan `pull_policy: never`, así que `build` y `up --no-build` van separados a propósito.
Esperar a que `ps` muestre `postgres`, `backend` y `caddy` en `healthy`. Si el backend queda `unhealthy`:

```bash
docker compose --env-file deploy/.env logs --tail=100 backend caddy
```

Causas típicas: variable obligatoria vacía (`MFA_ENCRYPTION_KEY`, `BROADCAST_UNSUBSCRIBE_SECRET`, `JWT_SECRET`), contraseña de
Postgres distinta a la del volumen, o migraciones duplicadas.

### Verificar `/actuator/health` (**no verificado**)

```bash
curl -fsS https://<dominio>/api/actuator/health          # {"status":"UP",...}
curl -sI https://<dominio>/ | grep -i "content-security\|strict-transport"
```

Y la prueba completa del repo:

```bash
SMOKE_DB_VERSION_CMD="docker compose --env-file deploy/.env -f docker-compose.prod.yml exec -T postgres sh -c 'psql -U \"\$POSTGRES_USER\" -d \"\$POSTGRES_DB\" -Atc \"select max(version::int) from flyway_schema_history where success and version is not null\"'" \
  deploy/smoke.sh --require-migrations https://<dominio>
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
4. **El Director define su clave con un código que le llega por mail**: el alta emite un código de recuperación de clave
   (`PasswordResetCodeIssuer`). Ese mail sale por **SMTP de Brevo** (`BREVO_SMTP_*`), no por el proveedor transaccional; por eso sigue funcionando
   con `TRANSACTIONAL_MAIL_PROVIDER=mock`, pero **solo si `BREVO_SMTP_USERNAME`/`BREVO_SMTP_KEY` son reales**.
5. Terminado el alta, **borrar las tres variables `APP_PLATFORM_ADMIN_*` de `deploy/.env`** y reiniciar el backend.

Lo que **no** se pudo averiguar leyendo el código ni verificar: qué hace el alta si el SMTP no está configurado (no se corrió).

### Pregunta al dueño

- **Contexto:** el primer Director se da de alta sin perfil `local`, y recibe su clave por un mail que sale por SMTP de Brevo. Hoy la
  cuenta de Brevo no figura como lista (el dominio, el remitente verificado y SPF/DKIM están pendientes en el README, «Pendiente de A2»).
- **Pregunta:** ¿cómo recibe el primer Director su clave el 19-dic?
- **Opciones:** (A) tener Brevo SMTP configurado con un remitente verificado para ese día; (B) sin Brevo, que quien instala lea el código en el
  log del backend y se lo pase en persona (**no verificado**: no se confirmó que el código aparezca en el log); (C) posponer el alta del Director
  hasta tener Brevo.
- **Recomiendo A** porque es el único camino que el código implementa como flujo normal.
- **Mientras tanto:** se instala hasta el paso 7 y el alta del Director queda pendiente.

## 9. Smoke manual por rol

Con el Director ya creado (todo **no verificado**; es la primera vez que se corre en la PC):

- [ ] **Administrador de plataforma**: entra con segundo factor; ve Institutos, Módulos y Primer director; confirma que la facturación sigue en `OFF`.
- [ ] **Director**: entra con su clave nueva; abre el tablero; crea una persona de cada rol que se vaya a probar (Preceptor, Docente, Alumno).
- [ ] **Preceptor**: entra; ve el listado de alumnos.
- [ ] **Docente**: entra; ve sus comisiones.
- [ ] **Alumno**: entra; ve «Mis pagos» sin cobro online disponible.
- [ ] Un mail de los que salen por SMTP llega (recuperación de clave); uno transaccional queda solo en el log (`Mail simulado ...`).
- [ ] Una copia manual nueva (paso 4.3) después de crear los usuarios, y se lista.

No se usan los usuarios de `docs/context/test-users.md`: son del perfil `local` y no existen en prod.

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
