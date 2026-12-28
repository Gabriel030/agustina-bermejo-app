# E68 — Backoffice de plataforma: salud y métricas por ambiente e instituto

Estado: **spec para revisión del dueño** (no hay código). Épica E68, issue #2542. Autor: sesión `e68-backoffice-spec`, 21-dic-2026. Depende de ella la épica E67 (feedback del dueño): ver sección 11.
Cada dato dice de dónde sale: **leído** (código o doc, con `archivo:línea`), **medido** (lo midió alguien y está escrito en un doc del repo), **estimado** (cuenta mía) o **no verificado** (hace falta la PC servidor o una corrida real). Rutas relativas a la raíz del repo; el backend vive en `backend/src/main/java/com/red_escuela/backend/` (abreviado `B/`).

## 0. Resumen

1. **Casi todo el esqueleto ya existe.** El panel central de institutos (E56) ya está implementado: cada instalación manda un latido saliente cada 300 s con su versión y sus módulos, con credencial por instituto y sin abrir puertos en el instituto (`docs/adr/0005-venta-por-instituto-y-modulos-activables.md`, «Falta confirmar»; `B/platform/infrastructure/PanelHeartbeatClient.java`, `B/platform/controller/InstituteSyncController.java:26`). Lo que falta es que ese latido lleve **salud y métricas**, que el panel las guarde, las evalúe y las dibuje, y distinguir **ambiente** (dev/prod).
2. **Recomendación: opción C+ (push por el latido existente, extendido).** Cada instancia arma un reporte compacto con lo que ya mide (Micrometer, su base, `/proc` del host, `status.json` del backup) y lo manda por el mismo canal HTTPS saliente. El panel lo guarda en Postgres, calcula el semáforo y lo muestra dentro de la pantalla «Institutos». Prometheus, Alertmanager y Grafana de cada instancia **no se tocan**: siguen siendo el detalle técnico y el canal de avisos (Telegram, E59).
3. **Cero contenedores nuevos** en la PC servidor y cero puertos nuevos. Costo estimado: ~4 MB de base por instancia por semana y CPU despreciable (sección 3).
4. **Hallazgo que condiciona el p95:** en producción el backend **no publica histograma** (`application.properties:232`, `percentiles-histogram.all=false`), así que hoy **no existe p95 real**; la alerta `HighLatencyP95` está dormida (`docs/deploy/monitoring.md`, «Nota de latencia»). La spec pide publicar solo `http.server.requests` con 8 buckets (`slo`), medido antes de activar (S2).
5. **Mensajería instancia→centro** (contrato para E67, sección 11): un buzón con id idempotente sobre el mismo canal, para que lo que cada instancia genera (feedback del dueño) llegue al centro aunque la instancia estuviera sin conexión.
6. Solo `PLATFORM_ADMIN` (con MFA) ve esto. El Director de un instituto nunca: los endpoints no existen en su instalación y, aunque existieran, no tiene el rol.
7. Plan: 6 rebanadas, ~17 días de trabajo (sección 9). Migraciones V635–V639 (las 5 del bloque reservado en #2535).
8. Dos preguntas para el dueño (sección 12); ninguna frena S1–S2.

## 1. Relevamiento: qué existe hoy (verificado en `origin/develop`, `ed905b2b`)

| Tema | ¿Existe? | Evidencia |
|---|---|---|
| Prometheus + Alertmanager + Grafana + node-exporter | **Sí**, perfil `monitoring`, obligatorio en producción (D2 de E59) | `deploy/monitoring/docker-compose.monitoring.yml` (servicios `prometheus`, `alertmanager`, `node-exporter`, `grafana`); `docs/deploy/monitoring.md` §2 |
| Prometheus scrapea `backend:8080/actuator/prometheus` cada 30 s con credencial dedicada; retención 30 d | **Sí** | `deploy/monitoring/prometheus/prometheus.yml:1-23`; compose `PROMETHEUS_RETENTION` |
| Grafana solo en `127.0.0.1:3001`, un dashboard «Resumen» de 11+ paneles | **Sí** | compose `GRAFANA_BIND`; `deploy/monitoring/grafana/dashboards/overview.json` |
| 21 reglas de alerta (con `Watchdog`): caída, latencia, 5xx, pool, disco, backup (3), dead-letter, facturación (2), jobs (6), outbox, circuit breaker | **Sí** | `deploy/monitoring/prometheus/alerts.yml:4-165` |
| Ruteo: `critical` al instante por Telegram, `warning` en resumen matutino 08:00–09:00, `Watchdog` a healthchecks.io | **Sí** (decisiones D1/D3 del dueño, 19-dic) | `docs/deploy/monitoring.md` «Canal de avisos»; `deploy/monitoring/alertmanager/entrypoint.sh` |
| `uptime-check` (contenedor liviano, siempre prendido) | **Sí** | compose `uptime-check`; no cubre «se cayó la máquina entera» (`monitoring.md` §1) |
| GlitchTip (errores), solo `127.0.0.1:8001`, sin mail | **Sí**, opcional | `deploy/glitchtip/docker-compose.glitchtip.yml` |
| Backup: `status.json` escrito por el host y montado **solo lectura** en el backend; `GET /backups/status` | **Sí** | `docker-compose.prod.yml:51`; `application.properties:299`; `B/platform/controller/BackupStatusController.java:21-27`; `B/platform/infrastructure/FileBackupStatusSource.java` |
| Actuator: expone `health,info,metrics,prometheus`; `health` sin detalle; `prometheus` con usuario propio; Caddy bloquea todo `/api/actuator/*` salvo `health` | **Sí** | `application.properties:206-244`; `frontend/Caddyfile:70-76` |
| Tags comunes `application` y `env` (`APP_ENV`) en todas las series | **Sí** | `application.properties:219-220` |
| **Histograma de latencia en producción** | **No** (solo en el perfil `perf`) | `application.properties:232`; `application-perf.properties:2-4` |
| Métricas propias: jobs (3 series, 47 jobs), outbox (`modulith.events.oldest.incomplete.seconds`, `modulith.events.dead.letter`), circuit breakers, `api.errors{status,code}`, `usecase.duration` | **Sí** | `B/shared/scheduling/*`, `B/shared/event/EventPublicationMetrics.java:25-30`, `B/shared/exception/ApiErrorCounter.java:7`, `B/shared/UseCaseMetricsAspect.java:26`, `docs/deploy/jobs-observability-audit.md` |
| Pool Hikari (`hikaricp_connections_*`) y JVM | **Sí**, métricas estándar de Spring Boot | alerta `DbPoolExhausted`, `alerts.yml:45-46` |
| Métricas de **Postgres** (conexiones, tamaño, consultas lentas) | **No** hay `postgres-exporter` | `docker-compose.monitoring.yml` no lo tiene |
| Métricas **por ruta** de los últimos minutos, o de **varias instancias** | **No**; cada Grafana ve solo la suya | Grafana por instancia, sin federación |
| Panel central de institutos (E56): registro, credencial hasheada, latido, módulos, pedidos de cambio | **Sí**, apagado por defecto | `V561__platform_institute_registry.sql`; `B/platform/controller/PlatformInstituteController.java:58-88`; `InstituteSyncController.java:26`; `application.properties:263-272`; `deploy/.env.example:525-545` |
| El latido es **saliente** de la instalación; la URL debe ser https salvo loopback | **Sí** | `B/platform/infrastructure/PanelHeartbeatClient.java` (`requireSecurePanelUri`) |
| Estado «Nunca conectó / Conectado / Sin conexión» a los 15 min | **Sí** | ADR 0005; `app.platform.panel.offline-after-minutes=15` |
| Tope de pedidos por IP al latido (capacidad 30, reposición 30/min) | **Sí** | `B/config/RequestRateLimitFilter.java:41,98`, `:55-56` |
| Pantallas del panel: `Institutos`, `InstitutoDetalle` (pestañas Módulos, Historial, Credencial), `ModulosPlataforma`, `PrimerDirector`, Backups, Auditoría | **Sí** | `frontend/src/features/platform/pages/*`, `frontend/src/routes/roleMenu.js:198` |
| Rol `PLATFORM_ADMIN` con MFA TOTP obligatorio en `prod` | **Sí** | ADR 0005; `app.mfa.platform-admin.required` |
| Concepto de **ambiente** (dev/prod) en el panel | **No** | `platform_institute` solo tiene nombre único y dirección web (`V561:1-9`) |
| DEV permanente en el mismo servidor, por la VPN, `COMPOSE_PROJECT_NAME` propio, sin monitoreo | **Sí** (decisión 20-dic, #2537) | `docs/deploy/analisis-entorno-dev.md`; `deploy/staging/docker-compose.staging.yml`; `docs/deploy/README.md` «Entorno de ensayo» |
| Aprovisionamiento de un instituto: `deploy/provision-institute.sh <slug> <dominio>` arma el `.env` con secretos; el instituto se **registra aparte** en `POST /platform/institutes`, que devuelve la credencial una sola vez | **Sí**, en dos pasos manuales | `deploy/provision-institute.sh:97-107`; `RegisteredInstituteResponse`; `deploy/.env.example:541-542` |
| Gráficos con Recharts y «Ver como tabla» | **Sí** | `frontend/src/components/charts/ChartFrame.jsx` (`Ver como tabla`/`Ver como gráfico`) |
| Hardware real de la PC servidor | **No registrado** | `analisis-entorno-dev.md` §7: pide `free -h`, `nproc`, `df -h` |

**Brechas que justifican la épica**: (1) nadie ve a la vez varias instancias ni los dos ambientes; (2) no hay p95; (3) no hay métricas de Postgres ni por ruta; (4) si cae la máquina entera nadie avisa salvo el latido externo opcional; (5) el panel conoce solo versión y módulos.

## 2. Qué se muestra y de dónde sale cada dato

El reporte lo arma **la instancia** (clase nueva `PanelMetricsReportBuilder`, hermana de `PanelHeartbeatReportBuilder`) a cada tick del latido. Ventana = tiempo desde el reporte anterior. Los conteos son **deltas de la ventana**, no acumulados: sobreviven reinicios (si el contador baja, la ventana se descarta y se marca `partial`).

### 2.1 Host (la PC servidor)

| Métrica | Fuente | Notas |
|---|---|---|
| CPU % del host | `/proc/stat`, delta entre dos lecturas | `/proc` es del host dentro de Docker salvo `lxcfs`; **no verificado en la PC**. En Docker Desktop mide la VM (igual que `DiskAlmostFull`, `monitoring.md`) |
| Carga 1 min, uptime del host | `/proc/loadavg`, `/proc/uptime` | |
| Memoria total y disponible | `/proc/meminfo` (`MemTotal`, `MemAvailable`) | |
| Disco total y libre | `FileStore` del volumen de datos montado (`statvfs`) | Mismo criterio que `DiskAlmostFull`: el disco donde viven los volúmenes |

**¿Hace falta node-exporter para el panel?** No. node-exporter queda para Grafana y la alerta `DiskAlmostFull`. Leer `/proc` evita acoplar el reporte al perfil `monitoring` (DEV no lo tiene). Si el archivo no se puede leer, el campo va `null` y el panel muestra «sin dato», **nunca verde**.
`hostLabel` (variable `PLATFORM_HOST_LABEL`, p. ej. `pc-servidor`) identifica el equipo: DEV y PROD en la misma PC comparten tarjeta de host y el panel lo avisa («servidor compartido con PROD»).

### 2.2 Base de datos

| Métrica | Fuente |
|---|---|
| Pool: activas, inactivas, pendientes, máximo | Micrometer `hikaricp.connections.{active,idle,pending,max}` |
| Conexiones de Postgres y máximo | `select count(*) from pg_stat_activity where datname = current_database()`; `show max_connections` |
| Tamaño de la base | `pg_database_size(current_database())` |
| Consulta activa más larga (ms) | `max(now() - query_start)` de `pg_stat_activity` con `state = 'active'` |
| Deadlocks y rollbacks de la ventana | delta de `pg_stat_database` |
| Estado del backup | `GetBackupStatusUseCase` (ya lee `status.json`): último éxito, última corrida OK, tamaño |
| Última migración Flyway | `select max(version::int) from flyway_schema_history where success` |

**«Consultas lentas»**: v1 muestra la consulta activa más larga y el conteo de `statement_timeout` (60 s, `application.properties:189`). Un ranking de consultas lentas necesita `pg_stat_statements`, que exige `shared_preload_libraries` en Postgres: **no verificado que esté activo** y es un cambio de infraestructura; queda fuera (sección 10).

### 2.3 Aplicación

| Métrica | Fuente | Definición |
|---|---|---|
| **Tráfico** | `http.server.requests` (conteo) | pedidos por segundo en la ventana |
| **Throughput** | idem | pedidos **resueltos sin error de servidor** (2xx+3xx+4xx) por minuto. Defino así porque Micrometer no mide bytes por pedido; la tabla del detalle muestra ambos |
| Errores 4xx y 5xx | `http.server.requests` por `status` | conteo y % de la ventana; **por ruta**: top 20 (cap) |
| Latencia p50/p95/p99 | histograma `slo` de `http.server.requests` (S2) | cuantil sobre los **deltas de buckets** de la ventana, en la propia instancia |
| Ruta normalizada | tag `uri` de Spring (plantilla `/students/{id}`) | ya viene sin ids; los 404 sin handler llegan como `NOT_FOUND`; **no se envían query strings ni ids** |
| Códigos de error de negocio | `api.errors{status,code}` | top 10 de la ventana |
| JVM | `jvm.memory.used/max{area=heap}`, `process.cpu.usage`, `process.uptime`, `jvm.threads.live` | |
| Reinicios | cambio de `process.uptime` hacia atrás entre reportes | el panel cuenta reinicios en 1 h |
| Jobs | `scheduled_job_*`: cantidad atrasados (misma regla que `ScheduledJobStale`) y fallando | `jobs.stale`, `jobs.staleCritical`, `jobs.failing` |
| Outbox | `modulith.events.oldest.incomplete.seconds`, `modulith.events.dead.letter` | |
| Circuit breakers abiertos | `resilience.circuitbreaker.state` | cantidad |
| Versión desplegada | `info.app.version`, `info.app.commit`, `info.app.built-at` | |

**Activar p95** (parte de S2, con compuerta de medición): `management.metrics.distribution.slo.http.server.requests=50ms,100ms,250ms,500ms,1s,2s,5s` (7 buckets + `+Inf`). Solo esa métrica, no `all`. El comentario del código estima ~2.500 series totales hoy (`application.properties:228-231`) y advierte que el histograma completo las multiplicaría por 20; con 8 buckets solo en `http.server.requests` el aumento es ×8 **de las series de esa métrica**, no del total. **No medido**: S2 empieza midiendo `/actuator/prometheus` en DEV antes y después, y no se activa en producción si el total supera 10.000 series. Efecto lateral deseado: la regla `HighLatencyP95` (`alerts.yml:28-31`) pasa a evaluarse sola.

### 2.4 Qué NO se envía nunca

Nombres, mails, ids de alumnos, cuerpos de pedidos, query strings, mensajes de excepción. La decisión D-484 (ADR 0005, decisión 4) dice que `PLATFORM_ADMIN` no accede a datos de alumnos; el reporte es **solo números y plantillas de ruta**. Un test de contrato falla si el reporte contiene un campo no listado (sección 8).

## 3. Arquitectura: comparación de opciones

Datos base: hoy hay **una PC servidor** con PROD y (decisión del 20-dic) DEV al lado, ambos vistos solo por Tailscale; modelo de venta con **infraestructura separada por instituto** (ADR 0005, decisión 1), así que los institutos nuevos pueden vivir en otras máquinas que **no son del dueño**. Lo que no cambia: el panel no debe abrir puertos en los institutos (ADR 0005, «Falta confirmar»).

| | **A. Backoffice consulta a cada instancia** (pull por actuator) | **B. Prometheus central** (remote-write o federación) + Grafana | **C+. Push por el latido extendido** (recomendada) | **D. Solo Grafana/Prometheus existentes** |
|---|---|---|---|---|
| **Seguridad** | **Peor.** Exige que cada instancia sea alcanzable desde el centro: abrir `/api/actuator/prometheus` (hoy bloqueado por Caddy, `Caddyfile:70-76`) o poner cada máquina en la VPN del dueño, y guardar una credencial `ACTUATOR_*` por instancia en el centro. Contradice «sin puertos abiertos en el instituto» | **Media.** Salida desde cada instancia, pero el receptor de remote-write de Prometheus **no autentica**: hace falta un proxy con credencial por instancia (Caddy `basic_auth` o token) que se administra **fuera** del modelo de credenciales de la app; revocar una instancia = editar el proxy. TLS obligatorio | **Mejor.** Mismo canal que ya existe: saliente, https obligatorio, credencial por instituto con hash en base, revocable desde la pantalla (`V561`), tope por IP. Nada nuevo expuesto en los institutos. En el centro solo `/platform-sync/*` debe ser alcanzable desde afuera | **Buena** (nada se expone) pero sin visión central: hay que entrar por túnel SSH/Tailscale a cada Grafana (`127.0.0.1:3001`) |
| **RAM/CPU en la PC servidor** | Casi 0 (el centro hace 1 pedido/min/instancia); pero no da métricas de host ni de Postgres sin exponer node-exporter y un exporter nuevo | **Alto.** Prometheus central + Grafana: Prometheus midió 18 MiB y Grafana 57 MiB **sin carga** (`monitoring.md`); con N instancias × ~2.500 series (estimado 3–5 KB por serie en memoria) son ~100–150 MB para 10 instancias, **no medido**. Más un `postgres-exporter` (~20 MB c/u, estimado) en cada instancia | **Ninguna imagen nueva.** Armar el reporte: leer Micrometer en memoria, 3 consultas livianas y 3 archivos de `/proc` por minuto; CPU despreciable (estimado, <0,1 %); se mide en S2 | 0 |
| **Multi-instituto** | Escala mal: un backoffice con N credenciales y N rutas de red | Natural con etiquetas `institute`/`environment`; el costo está en administrar el proxy y las series | Natural: ya es la tabla `platform_institute` (1 fila por instalación) | **No lo resuelve** |
| **Instancia caída** | Un scrape fallido no distingue «app caída» de «red caída» | `absent()`/`up==0` lo detecta; el remote-write bufferea ~2 h en su WAL y rellena al volver (**no verificado**) | Se ve **cuánto hace que no reporta** y el **último dato conocido** (qué pasaba justo antes). No distingue app caída de máquina caída; para eso están `uptime-check` y el latido externo existentes | Sin vista central |
| **Retención** | La que se programe | Prometheus central, 30 d por defecto, configurable | Reporte crudo 7 d + resumen por hora 13 meses (sección 4), configurable | 30 d por instancia (`PROMETHEUS_RETENTION`) |
| **Esfuerzo** (estimado) | ~9 días + abrir red | ~7 d infra y proxy + ~5 d de pantalla (Grafana embebido exige iframe y sesión; el panel igual necesita su UI y sus reglas) = ~12 d | **~17 d** con todo (incluye la mensajería de E67); la parte de métricas ~13 d | ~0,5 d (documentar accesos) |
| **Cobertura de lo pedido** | App sí; host y DB no; sin offline fiable | Todo, con más infraestructura | Todo lo de la sección 2 | No cumple «elegir ambiente e instituto» |

**Recomendación: C+.** Razones, en orden de peso:
1. **Es el único que respeta la restricción de red ya decidida** (instancia saliente, sin puertos en el instituto) y reutiliza credencial, revocación, rate limit y pantalla de institutos que ya existen. A y B obligan a administrar autenticación de red aparte.
2. **No agrega contenedores** en una PC cuyo hardware ni siquiera conocemos (`analisis-entorno-dev.md` §7) y que ya aloja PROD + DEV + monitoreo + GlitchTip (≈ 6–7 GB de topes, estimado).
3. Resuelve «instancia caída» con un dato explícito (último reporte) y sirve de **canal** para E67.
4. Lo que C+ no hace bien (consultas ad hoc, PromQL libre) lo cubre D: Grafana sigue ahí y el detalle de cada instancia enlaza a su guía de acceso.

**Qué se descarta y por qué**: A (expone lo que el ADR prohíbe exponer); B (infraestructura nueva y autenticación fuera del modelo de la app, a cambio de PromQL que el dueño no pidió); D solo (no cumple el pedido).
**Cuándo reconsiderar B**: con más de ~20 instancias o si el dueño quiere consultas libres entre institutos; el reporte de C+ no lo impide, porque Prometheus por instancia sigue funcionando.

### 3.1 Dónde corre el panel

El panel es **la misma app en «modo plataforma»** (`PLATFORM_PANEL_ENABLED=true`, ADR 0005). Por decisión del dueño (21-dic) **por ahora el panel se enciende en la instalación actual** (P1, opción (a)) y la división en varios institutos queda para más adelante. El alcance de E68 es el monitoreo completo de salud y métricas del instituto actual, con el selector de ambiente (PROD/DEV) y el interruptor de mantenimiento. El código es el mismo que serviría para un panel aparte en `admin.<dominio>`, así que mudarlo después no obliga a rehacer nada.

### 3.1b Varios institutos: diferido

La épica «varios institutos, cada uno con su dominio» (un stack por instituto, un bloque por dominio en el Caddy del puente; no multi-tenant de datos, ADR 0005 decisión 1) queda **fuera de E68** y sin fecha. Está presentada en el Artifact «Épica: varios institutos, cada uno con su dominio». El modelo de datos de E68 (`environment`, `host_label`, unicidad `(name, environment)`) ya admite más de un instituto, pero no se construye nada para ello.

### 3.2 Red y seguridad (resumen)

- Instancia → panel: HTTPS saliente a `PLATFORM_PANEL_URL`, `X-Institute-Credential`. Sin cambios en el protocolo de autenticación.
- **Brecha leída**: `PanelHeartbeatClient` rechaza `http` salvo `localhost`/`127.0.0.1`/`::1` (`requireSecurePanelUri`). DEV y PROD están en la misma PC y solo se ven por Tailscale (HTTP en la IP de Tailscale, `README.md` «Entorno de ensayo»), así que **DEV no podría reportar a un panel por `http://100.x.x.x`**. Dos salidas: (a) que el panel responda por HTTPS con el dominio público o `tailscale serve`; (b) permitir `http` solo hacia el rango `100.64.0.0/10` (WireGuard ya cifra ese tramo). Decido (b) como cambio mínimo y reversible en S1, con test; si el dueño prefiere (a) no hay que tocar código. **No verificado** que el contenedor DEV alcance la IP de Tailscale del host.
- En el panel, `/platform-sync/**` es el **único** tramo que debe ser alcanzable desde institutos remotos. `/platform/**` queda para `PLATFORM_ADMIN` con MFA y, por decisión del dueño (P2, 21-dic), **solo por la tailnet**; la vía está en 3.3.
- Nada de métricas en la LAN ni en internet: no se abre ningún puerto; `/api/actuator/*` sigue bloqueado por Caddy.
- El reporte viaja dentro del mismo cuerpo del latido; máximo 64 KB (validación `@Size`), JSON, sin campos libres de texto salvo `appVersion`, `lastMigration`, `hostLabel` y plantillas de ruta (largo ≤ 200, solo `[A-Za-z0-9/{}._-]`).

### 3.3 Backoffice solo por Tailscale: la vía real (P2)

**Decisión del dueño (21-dic):** `/platform/**` (la API del backoffice; no el latido `/platform-sync/**`) se abre solo por Tailscale; el dueño tiene la app en el celular.

**Por qué no alcanza «una regla de Caddy a `100.64.0.0/10`»** (salvedad leída en #2542, a confirmar en el puente):
- El tráfico público entra por el puente DonWeb y llega al servidor del instituto por el túnel. Si el Caddy del instituto no confía en el puente (`CADDY_TRUSTED_PROXIES` vale `127.0.0.1/32` por defecto, `frontend/Caddyfile:4`, `docker-compose.prod.yml:86`), `client_ip` es la IP Tailscale del puente (`100.96.190.111`) para **todo** el mundo, que está dentro de `100.64.0.0/10`: la regla dejaría pasar a todos (**falla abierta**).
- En el Caddy del puente el visitante tiene IP pública aunque tenga la VPN prendida, así que tampoco sirve filtrar ahí por IP.
- Si se agrega el puente a `CADDY_TRUSTED_PROXIES`, `client_ip` pasa a ser el de `X-Forwarded-For` y la regla funcionaría, pero depende de una configuración del puente que **no está en el repo** y, si se pierde, vuelve a fallar abierta.

**Principio de diseño:** la restricción tiene que **fallar cerrada** y no depender de ninguna IP: el dominio público **nunca** sirve `/api/platform/**`, y el backoffice solo existe en un lugar que solo se alcanza dentro de la tailnet.

| Opción | Cómo | Costo | Riesgo / límite |
|---|---|---|---|
| **V1 (recomendada)** `tailscale serve` en el servidor del instituto | El servidor publica `https://<nombre>.<tailnet>.ts.net` (certificado de Tailscale, HTTPS válido) y lo reenvía a un segundo sitio del Caddy del instituto, solo en `127.0.0.1:<puerto>`, que sirve el front y la API completos. El sitio público (`SITE_ADDRESS`, el que recibe al puente) responde **404 a `/api/platform/*`** (el patrón no toca `/api/platform-sync/*`). | Un comando `tailscale serve`, un bloque de Caddy, una variable `TAILNET_ORIGIN` en `CORS_ALLOWED_ORIGINS`/`FRONTEND_BASE_URL`; sin cambios en el puente; sin RAM extra | Un origen distinto: otra sesión y otras cookies; el dueño inicia sesión ahí. Google Sign-In no autoriza `*.ts.net` (usar contraseña + TOTP; **no verificado** el flujo del rol `PLATFORM_ADMIN`). Hay que validar los orígenes de CORS y de passkeys (`PASSKEY_ALLOWED_ORIGINS`, E65). |
| V2 `tailscale serve` en el puente | El puente (que ya está en la tailnet) publica el nombre y enruta por el túnel | Cambio en el puente, fuera del repo | Más pasos y más lugares donde fallar; el instituto vería otra vez la IP del puente. Se descarta. |
| V3 IP de la tailnet directa, puerto propio (patrón de DEV, E63) | `http://100.120.176.45:<puerto>` con `BIND_IP` | Casi nada | Sin HTTPS: con `Strict-Transport-Security` y cookies `Secure` el login no funciona bien; solo sirve para DEV. |
| V4 Regla `client_ip` + puente como proxy de confianza | Una regla en el Caddy del instituto | La más chica | Falla abierta si falta la confianza en el puente (arriba). Solo como segunda capa, nunca como la única. |

**Recomendación: V1, con V4 como segunda capa.** La capa que decide es «el dominio público no tiene la ruta»; la regla por IP no es necesaria y no se pide.

**Qué pasa con el MFA:** no se toca. La tailnet es una capa de red; el MFA TOTP de `PLATFORM_ADMIN` sigue obligatorio en `prod` (ADR 0005). Un login robado ya no alcanza sin un dispositivo de la tailnet, y un dispositivo de la tailnet sin login tampoco.

**Qué pasa con lo que ya funciona:** hoy `/platform/**` incluye `features`, `audit-log`, `event-dead-letters`, `institutes` y el alta del primer Director (E61). Todo eso pasa a abrirse solo por el nombre de la tailnet; el dueño necesita Tailscale prendido para administrar, y sin la VPN no hay backoffice (riesgo aceptado por el dueño). El latido de los institutos (`/api/platform-sync/**`) **no cambia**: sigue por el dominio público con la credencial `X-Institute-Credential`. El mantenimiento por SSH (`deploy/maintenance.sh`) no depende de esto.

**Mantenimiento y el bypass (hallazgo a verificar, afecta a S7):** `MAINTENANCE_BYPASS_IPS` por defecto incluye `100.64.0.0/10` (`frontend/Caddyfile:39,54`). Si el Caddy del instituto no confía en el puente, `client_ip` del público es `100.96.190.111` y el bypass dejaría pasar a **todos** durante un mantenimiento. Antes de S7 hay que comprobarlo con una prueba real (`maintenance.sh on` y abrir el dominio público sin VPN) y, si falla, poner la IP del puente en `CADDY_TRUSTED_PROXIES`.

**Verificación exigida:** (1) pedido a `https://<dominio público>/api/platform/institutes` → 404 con sesión de `PLATFORM_ADMIN` válida; (2) el mismo pedido por el nombre de la tailnet → 200 con sesión, 401 sin ella; (3) el latido desde DEV y PROD sigue entrando; (4) desde el celular con Tailscale prendido se puede iniciar sesión con TOTP. Una prueba de Caddy (`caddy adapt` o `caddy validate` en el CI de deploy) fija la regla del 404.

## 4. Modelo de datos (migraciones V635–V639 del bloque de #2535)

Antes de crear cada archivo: `scripts/next-migration.sh --check <n>` y reservar en #2535.

**Numeración real (21-dic, S1):** el bloque V635–V639 no se puede usar en orden: develop ya tenía V630 (E57) y Flyway corre sin `outOfOrder`, así que tomar V635 o V640 dejaría inservibles los números intermedios. Cada rebanada toma el próximo libre de `scripts/next-migration.sh` al abrir su PR; los nombres «V635…V640» de abajo identifican el contenido, no el número. S1 quedó en **V631** (`V631__platform_institute_environment.sql`), sin `report_interval_seconds`, que entra con S2 junto con la ingesta de `intervalSeconds`. S2a quedó en **V656** (`V656__platform_instance_sample.sql`): muestras con `sampled_at` de la instancia y unicidad `(institute_id, sampled_at)`, más `report_interval_seconds`; el resumen por hora entra con S2c. La unicidad quedó como índice único sobre `(lower(name), environment)`, en línea con la validación que ya ignoraba mayúsculas. Los nombres de columnas van en inglés; todas las instalaciones aplican todas las migraciones (el panel y el cliente comparten esquema); las tablas que solo usa el panel o solo el cliente quedan vacías en el otro modo.

**V635 — ambiente y host del instituto** (S1)

```sql
alter table platform_institute add column environment varchar(10) not null default 'PROD';
alter table platform_institute add constraint ck_platform_institute_environment check (environment in ('PROD', 'DEV'));
alter table platform_institute add column host_label varchar(60);
alter table platform_institute add column report_interval_seconds integer;
alter table platform_institute drop constraint uk_platform_institute_name;
alter table platform_institute add constraint uk_platform_institute_name_environment unique (name, environment);
```

Lo ya existente queda `PROD`. «Instituto» sigue siendo una fila por **instalación**: el mismo instituto en DEV y en PROD son dos filas con el mismo nombre y distinto `environment`, cada una con su credencial (no se comparte un secreto entre ambientes).

**V636 — muestras** (S2)

```sql
create table platform_instance_sample (
    id bigint generated by default as identity primary key,
    institute_id bigint not null references platform_institute,
    sampled_at timestamp(6) not null,
    window_seconds integer not null,
    partial boolean not null default false,
    host_cpu_percent numeric(5,2),
    host_load1 numeric(6,2),
    host_mem_total_bytes bigint,
    host_mem_available_bytes bigint,
    host_disk_total_bytes bigint,
    host_disk_free_bytes bigint,
    host_uptime_seconds bigint,
    jvm_heap_used_bytes bigint,
    jvm_heap_max_bytes bigint,
    process_cpu_percent numeric(5,2),
    process_uptime_seconds bigint,
    requests_total integer,
    requests_2xx integer,
    requests_3xx integer,
    requests_4xx integer,
    requests_5xx integer,
    latency_p50_ms integer,
    latency_p95_ms integer,
    latency_p99_ms integer,
    pool_active smallint,
    pool_max smallint,
    pool_pending smallint,
    db_size_bytes bigint,
    db_connections smallint,
    db_max_connections smallint,
    db_longest_query_ms bigint,
    backup_last_success_at timestamp(6),
    backup_last_run_ok boolean,
    outbox_oldest_seconds bigint,
    dead_letters integer,
    jobs_stale smallint,
    jobs_stale_critical smallint,
    jobs_failing smallint,
    circuits_open smallint,
    app_version varchar(60),
    last_migration integer,
    top_routes jsonb,
    top_error_codes jsonb
);

create index ix_platform_instance_sample_instance_time on platform_instance_sample (institute_id, sampled_at desc);

create table platform_instance_sample_hourly (
    institute_id bigint not null references platform_institute,
    hour_start timestamp(6) not null,
    samples integer not null,
    requests_total bigint not null,
    requests_4xx bigint not null,
    requests_5xx bigint not null,
    latency_p95_ms_max integer,
    host_cpu_percent_avg numeric(5,2),
    host_mem_available_bytes_min bigint,
    host_disk_free_bytes_min bigint,
    pool_active_max smallint,
    primary key (institute_id, hour_start)
);
```

Tamaño (**estimado**): ~400 B por fila → 1 reporte/min = ~0,6 MB/día/instancia → **~4 MB por semana** (retención cruda 7 d) y ~0,5 MB/año de resumen por hora. Con 10 instancias, ~40 MB. Un job (`@Scheduled` + `@SchedulerLock`, categoría «B») resume la hora vencida y borra lo crudo con más de 7 días; ya entra en las reglas genéricas de jobs de E59.
`top_routes` guarda hasta 20 objetos `{route, method, count, errors4xx, errors5xx, p95Ms}`; las rutas fuera del top se acumulan en `{route: "(otras)"}`.

**V637 — estado de salud y su historia** (S3)

```sql
create table platform_instance_health (
    institute_id bigint primary key references platform_institute,
    state varchar(10) not null,
    since timestamp(6) not null,
    evaluated_at timestamp(6) not null,
    reasons jsonb not null
);

create table platform_instance_health_event (
    id bigint generated by default as identity primary key,
    institute_id bigint not null references platform_institute,
    from_state varchar(10),
    to_state varchar(10) not null,
    at timestamp(6) not null,
    reasons jsonb not null
);

create index ix_platform_instance_health_event_instance_time on platform_instance_health_event (institute_id, at desc);
```

Estados: `OK`, `WARNING`, `CRITICAL`, `STALE`, `OFFLINE`, `NEVER` (nunca reportó). Las transiciones alimentan el historial y el «% de disponibilidad 30 d» del detalle.

**V638 — buzón de entrada del centro (E67)** (S6)

```sql
create table platform_inbound_message (
    id bigint generated by default as identity primary key,
    institute_id bigint not null references platform_institute,
    message_id uuid not null,
    type varchar(40) not null,
    schema_version smallint not null,
    created_at timestamp(6) not null,
    received_at timestamp(6) not null,
    status varchar(12) not null,
    payload jsonb not null,
    constraint uk_platform_inbound_message unique (institute_id, message_id)
);

create index ix_platform_inbound_message_type_status on platform_inbound_message (type, status, received_at desc);
```

**V639 — buzón de salida de la instancia (E67)** (S6)

```sql
create table platform_outbound_message (
    id bigint generated by default as identity primary key,
    message_id uuid not null,
    type varchar(40) not null,
    schema_version smallint not null,
    created_at timestamp(6) not null,
    payload jsonb not null,
    attempts integer not null default 0,
    next_attempt_at timestamp(6) not null,
    sent_at timestamp(6),
    last_error varchar(200),
    constraint uk_platform_outbound_message unique (message_id)
);

create index ix_platform_outbound_message_pending on platform_outbound_message (next_attempt_at) where sent_at is null;
```

Los datos propios de cada tipo de mensaje (p. ej. la tabla del feedback del dueño) son del bloque de E67 (V630–V634), no de este.

## 5. Semáforo y alertas

El panel evalúa el semáforo **al recibir cada reporte** (y cada minuto para detectar el silencio) y guarda el estado en `platform_instance_health`. Reglas mínimas; los umbrales viven en `application.properties` con prefijo `app.platform.health.*` (override por variable de entorno), no en la base (YAGNI hasta que haya un caso por instituto).

| Señal | Amarillo (`WARNING`) | Rojo (`CRITICAL`) | Relación con `alerts.yml` |
|---|---|---|---|
| Silencio (edad del último reporte) | > 3 × intervalo declarado (`STALE`) | > 15 min (`OFFLINE`, el umbral que ya existe) | Nueva (`PlatformInstanceOffline`) |
| 5xx / pedidos (5 min) | > 1 % | > 5 % sostenido 5 min | Existe `High5xxRate` (critical, 5 %) |
| p95 | > 1 s | > 2 s sostenido 10 min | Existe `HighLatencyP95` (warning, 2 s); queda dormida hasta S2 |
| 4xx / pedidos | > 25 % con > 0,1 pedidos/s | no se pinta rojo (error del cliente) | Nueva, solo informativa |
| CPU del host (promedio 10 min) | > 80 % | > 95 % | Nueva |
| Memoria disponible del host | < 15 % | < 7 % | Nueva |
| Disco libre | < 25 % | < 15 % | Existe `DiskAlmostFull` (critical, 15 %) |
| Heap de la JVM | > 85 % 10 min | > 95 % 5 min | Nueva |
| Pool de conexiones | ≥ 80 % | ≥ 90 % 5 min o pendientes > 0 sostenido | Existe `DbPoolExhausted` (warning, 90 %) |
| Conexiones de Postgres / máximo | > 80 % | > 95 % | Nueva |
| Consulta activa más larga | > 30 s | > 60 s (llegó al `statement_timeout`) | Nueva |
| Backup | última corrida fallida con éxito < 13 h | último éxito > 13 h | Existe `BackupMissing`/`BackupFailed` (critical, 13 h) |
| Dead-letter del outbox | — | > 0 | Existe `EventDeadLetterNotEmpty` (critical) |
| Outbox: publicación incompleta más vieja | > 15 min | > 1 h | Existe `OutboxOldestPublicationStuck` (warning, 1 h) |
| Jobs atrasados | cualquiera no crítico | cualquiera crítico (los 10 de D3) | Existen las 6 reglas de jobs |
| Circuit breakers abiertos | > 0 por 15 min | — | Existe `CircuitBreakerOpen` (warning) |
| Reinicios en 1 h | ≥ 2 | ≥ 4 (crashloop) | Nueva |

El estado de la instancia es el **peor** de sus señales; `reasons` lista cuáles (el tablero las muestra con texto, no solo color). **Un dato `null` no cuenta como verde**: la señal sin dato se lista como «sin dato» y, si es de host o de base, deja a la instancia como mínimo en amarillo tras 3 reportes seguidos.
Avisos: el panel publica `platform_instance_health_state{institute,environment}` (0/1/2/3) y `platform_instance_seconds_since_report{institute,environment}` como gauges de Micrometer (cardinalidad = cantidad de instancias). Dos reglas nuevas en `alerts.yml`, con test en `alerts_test.yml`: `PlatformInstanceOffline` (**critical**, `for: 5m`) y `PlatformInstanceDegraded` (**warning**). Así salen por el mismo Alertmanager y el mismo Telegram ya decididos (D1/D3). **El semáforo no cambia el ruteo**: lo que hoy es `warning` sigue yendo al resumen matutino aunque el panel lo pinte rojo.
**Si cae el panel mismo**: lo detectan `uptime-check` y el latido externo `Watchdog` (ya existentes; el segundo es opcional y lo activa el dueño, `monitoring.md`).

## 6. Permisos

- Todos los endpoints nuevos bajo `/platform/**` llevan `@PreAuthorize("hasRole('PLATFORM_ADMIN')")` y `@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")`. **No** se usa `permissionGate` como en `BackupStatusController` (que admite otros permisos): esta pantalla es solo del rol.
- `/platform-sync/**`: sin sesión, con `X-Institute-Credential`, tope por IP (existente). Se agrega `/platform-sync/messages` a `SecurityConfig` y al `RequestRateLimitFilter` (mismo limitador).
- El Director de un instituto: 403 en el panel y 404 en una instalación sin panel. Tests (sección 8).
- Todo cambio sigue auditado en `PlatformAuditLogController`; **ver** métricas no es un cambio y no se audita; sí se audita crear/revocar credencial (ya existe).

## 7. Endpoints (OpenAPI aditivo)

Todo es **aditivo**: ningún campo ni ruta existente cambia o se quita; `scripts/contract-diff.sh` no debe ver ruptura. Las instalaciones viejas siguen enviando latidos sin `metrics` y el panel las trata como «sin reporte de métricas» (estado `OK` solo por conexión, con aviso «versión sin reporte»).

**Existentes que se extienden**

- `POST /platform-sync/heartbeat`: el cuerpo suma `metrics` (opcional) y `intervalSeconds`; la respuesta no cambia (ya devuelve `pollIntervalSeconds`, el centro decide la cadencia).
- `GET /platform/institutes`: parámetro opcional `environment=PROD|DEV`; cada elemento suma `environment`, `hostLabel`, `health` (`state`, `since`, `reasons[]`) y `lastReportAt`.
- `POST /platform/institutes`: el cuerpo suma `environment` (por defecto `PROD`) y `hostLabel` opcional; `409` si ya existe `(name, environment)`.

**Nuevos** (rutas en inglés)

| Método y ruta | Para qué |
|---|---|
| `GET /platform/overview?environment=PROD` | conteos por estado y las instancias que requieren atención, para la franja del tablero |
| `GET /platform/institutes/{id}/health` | último reporte, estado, `reasons`, últimos eventos de estado, disponibilidad 7 y 30 d |
| `GET /platform/institutes/{id}/metrics?metric=requests&from=...&to=...&step=300` | serie temporal de una métrica (`requests`, `errors4xx`, `errors5xx`, `latencyP95`, `hostCpu`, `hostMemory`, `hostDisk`, `heap`, `pool`, `dbSize`, `dbConnections`); `step` en segundos, máximo 300 puntos; usa crudo hasta 7 d y resumen por hora después |
| `GET /platform/institutes/{id}/routes?from=...&to=...&sort=p95\|errors\|count&limit=20` | tabla por ruta normalizada |
| `POST /platform-sync/messages` | buzón instancia→centro (sección 11) |

Ejemplo de reporte dentro del latido (campos en inglés, sin comentarios):

```json
{
  "appVersion": "53",
  "intervalSeconds": 60,
  "modules": [],
  "metrics": {
    "windowSeconds": 60,
    "partial": false,
    "host": { "cpuPercent": 23.4, "load1": 0.7, "memTotalBytes": 17179869184, "memAvailableBytes": 9663676416, "diskTotalBytes": 512110190592, "diskFreeBytes": 301989888000, "uptimeSeconds": 1209600 },
    "jvm": { "heapUsedBytes": 402653184, "heapMaxBytes": 805306368, "processCpuPercent": 4.1, "uptimeSeconds": 86400 },
    "http": { "total": 412, "status2xx": 380, "status3xx": 6, "status4xx": 24, "status5xx": 2, "p50Ms": 18, "p95Ms": 240, "p99Ms": 610,
      "topRoutes": [ { "method": "GET", "route": "/students/{id}", "count": 96, "errors4xx": 3, "errors5xx": 0, "p95Ms": 180 } ] },
    "database": { "poolActive": 3, "poolMax": 20, "poolPending": 0, "sizeBytes": 734003200, "connections": 9, "maxConnections": 100, "longestQueryMs": 120, "backup": { "lastSuccessAt": "2026-12-21T03:12:00", "lastRunOk": true }, "lastMigration": 635 },
    "app": { "outboxOldestSeconds": 0, "deadLetters": 0, "jobsStale": 0, "jobsStaleCritical": 0, "jobsFailing": 0, "circuitsOpen": 0 }
  }
}
```

## 7b. Diseño y mockup

Mockup interactivo (Artifact, dirección B, claro/oscuro, responsive, con el rol Director viendo el 403): https://claude.ai/artifact/QKLN7qT8H6gKXb2HxLme9n . Pantallas: lista de «Institutos» con selector de ambiente y filtro de estado; detalle con pestañas **Salud** y **Métricas** (rango 1 h/24 h/7 d/30 d, «Ver como tabla», rutas normalizadas); instancia caída; alta con Ambiente y Servidor.
Revisado por `ux-advisor`: **APROBADO CON AJUSTES**, ajustes ya aplicados al mockup:
- Se quitó el selector «Cambiar a»: la otra instancia del mismo instituto se abre con un enlace «También registrado en …».
- Salud: 4 resúmenes con estado (Servidor, Base de datos, Aplicación, Backup) y el detalle en secciones plegables, abiertas solo si hay amarillo o rojo.
- Caída: una línea («Sin reporte hace N min; los datos son del último reporte») y la ayuda técnica plegada; las tarjetas pasan a «Sin dato actual», nunca «Bien».
- Filtro de estado reducido a Todos / Con atención / Sin conexión, con contadores **calculados sobre el ambiente elegido**.
- Gráficos: misma altura en gráfico y tabla; eje de CPU y memoria de 0 a 100 %.
- «Errores 4xx» con etiqueta «Informativo»; textos sin jerga.
Pendiente para la implementación (lo señaló el revisor y el mockup no lo muestra): estados cargando/error/vacío con `Skeleton`, `LoadErrorState` y `EmptyState`; filas con enlace real en `DataTable`; objetivos táctiles de 44 px; contraste AA medido. Sin aprobación del dueño sobre este diseño no se codifica pantalla (`docs/context/frontend.md`, «Flujo de diseño»); S1 (sin pantalla nueva salvo el selector y el alta) puede empezar con el diseño aprobado de esas dos piezas.

## 8. Pruebas exigidas

- Backend: ingesta idempotente por ventana; contador que baja → `partial`; cálculo del cuantil sobre deltas de buckets contra casos fijos; cada regla del semáforo con su umbral amarillo/rojo y el caso `null`; reporte viejo sin `metrics`; Director → 403 en cada endpoint nuevo; ArchUnit: el reporte no contiene campos fuera de la lista (test que enumera el record); `RequestRateLimitFilter` cubre `/platform-sync/messages`; migraciones con datos previos (`.target(`) como piden los tests de migración existentes.
- Frontend: `DataTable`, `ChartFrame`, estados vacío/carga/error/403 con MSW; accesibilidad (`*.a11y.test.jsx` como `PrimerDirector`); «Ver como tabla» en cada gráfico.
- Monitoreo: `promtool test rules` para las 2 reglas nuevas.
- Contrato: `contracts/openapi.json` y mocks MSW regenerados; oasdiff sin ruptura.

## 9. Plan de rebanadas verticales

Cada una es un PR contra `develop` con la etiqueta `(E68 …)`, backend + frontend de ese corte, CI local verde antes de abrirlo, y su mockup aprobado cuando toca pantalla (regla DC-34, `mockup-contrast`).

| # | Rebanada | Entrega visible | Migración | Días (est.) | Depende |
|---|---|---|---|---|---|
| S1 | **Ambiente e instancia**: `environment`/`hostLabel` en alta y listado; selector PROD/DEV en «Institutos»; permitir `http` hacia `100.64.0.0/10`; `provision-institute.sh` imprime el paso «registrar en el panel» | El dueño registra DEV y PROD del mismo instituto y los filtra | V635 | 2 | — |
| S2 | **Reporte de métricas**: `PanelMetricsReportBuilder` (host, JVM, HTTP, DB, backup, jobs), `slo` de latencia con medición previa, ingesta y guardado, resumen por hora y purga; bloque «Último reporte» en el detalle | Cifras reales en el detalle de una instancia (sin gráficos todavía) | V636 | 4 | S1 |
| S6 | **Mensajería instancia→centro** (contrato E67): buzón de salida con reintentos, `POST /platform-sync/messages`, buzón de entrada, métrica de pendientes | E67 puede enviar su feedback | V638, V639 | 3 | S1 (en paralelo con S2) |
| S3 | **Tablero de salud y semáforo**: motor de reglas, `platform_instance_health`, franja de resumen, columna «Estado» en la lista, historial de estados | Tablero con semáforo por ambiente | V637 | 3 | S2 |
| S5 | **Instancia caída y avisos**: estados `STALE`/`OFFLINE`, «último dato conocido», gauges y reglas `PlatformInstanceOffline`/`Degraded`, runbook | Se ve y se avisa una instancia caída | — | 1,5 | S3 |
| S8 | **Backoffice solo por la tailnet** (3.3): sitio del Caddy solo local, `tailscale serve`, 404 público a `/api/platform/*`, orígenes de CORS/passkeys, prueba de Caddy en el CI de deploy, runbook | `/platform/**` deja de abrirse por el dominio público | — | 2 | — (antes de exponer pantallas nuevas) |
| S7 | **Interruptor de mantenimiento por instituto** (sección 9b) | Botón «Poner en mantenimiento» en el detalle | V640 (a reservar) | 3 | S1 |
| S4 | **Detalle de métricas con rango**: `metrics` y `routes`, gráficos Recharts con «Ver como tabla», rango 1 h/24 h/7 d/30 d, tabla de rutas | Gráficos y top de rutas | — | 3,5 | S2, S3 |

Total **~19 días**. Orden recomendado de merge: S8 → S1 → S2 ‖ S6 → S3 → S5 → S4. **Entrega mínima útil: S8+S1+S2+S3** (~11 días): ya hay semáforo con cifras. S6 se adelanta si E67 la espera.
Cada rebanada deja la cadena de migraciones consistente y es desplegable sola: sin S2 el panel muestra «sin reporte de métricas».

## 9b. Interruptor de mantenimiento por instituto (S7, pedido del dueño 21-dic)

**Qué existe**: `deploy/maintenance.sh on|off|status` prende un archivo `ON` que Caddy lee en cada pedido (página 503 «Estamos actualizando el sistema», API con `MAINTENANCE_MODE`, bypass para VPN/servidor); `deploy.sh` y `rollback.sh` ya lo usan (`docs/deploy/README.md` «Modo mantenimiento», `frontend/Caddyfile:30-60`). Hoy solo se prende por SSH en cada servidor.
**Diseño**: el panel no puede llamar a la instancia (sin puertos entrantes), así que el interruptor viaja como el pedido de cambio de módulo: el panel guarda `desired_maintenance` (`on`/`off` + mensaje ≤ 300 caracteres + quién y cuándo) y la instancia lo recibe en la respuesta del siguiente latido (≤ 60 s), lo aplica escribiendo el archivo `ON` en una carpeta montada **lectura-escritura solo para esa carpeta** y lo informa en el latido siguiente (`maintenance.applied`). La pantalla muestra «Pidiendo… / Aplicado» y la auditoría registra el cambio con motivo.
**Reglas**: no pisa el mantenimiento que prendió `deploy.sh` (el archivo guarda quién lo puso: `OPERATOR` o `PANEL`; el panel solo apaga el suyo salvo «forzar»); si la instancia está caída el interruptor queda pendiente y se avisa; el panel en mantenimiento debe dejar pasar `/platform-sync/**`. Un interruptor, un lugar: en el detalle del instituto, junto al estado, con confirmación y mensaje opcional.
**Migración**: ninguna del bloque V635–V639 queda libre; piden **V640** (pedir reserva en #2535) para `platform_instance_maintenance` (`institute_id`, `desired`, `message`, `requested_by_id`, `requested_at`, `applied_at`, `source`).
**Esfuerzo**: ~3 días (backend 1,5, volumen/permiso y Caddy 0,5, pantalla 1). Depende de S1. **No verificado**: que el contenedor backend pueda escribir la carpeta sin romper el montaje de solo lectura que usa Caddy.

## 10. Fuera de alcance y límites conocidos

- Ranking de consultas lentas (`pg_stat_statements`) y `postgres-exporter`.
- Grafana embebido o PromQL libre en la pantalla (queda D como herramienta técnica).
- Umbrales por instituto editables desde la pantalla, y alta de usuarios con el rol de ver.
- Logs y errores: siguen en GlitchTip; el detalle solo enlaza.
- «Servidor caído» vs «app caída»: el panel no puede distinguirlos; para eso están `uptime-check` y el latido externo.
- Un instituto con la app vieja (sin `metrics`) no muestra cifras hasta actualizarse.
- Cadencia de 60 s propuesta para instancias monitoreadas: el centro la fija en `pollIntervalSeconds` de la respuesta; subirla reduce el detalle pero no rompe nada.

## 11. Contrato para E67: cómo llega al centro lo que genera cada instancia

E67 (feedback del dueño) genera datos **en cada instancia** que deben verse en el centro. Este es el contrato; E67 solo define el `type` y el `payload`.

**Canal**: el mismo del latido: HTTPS saliente de la instancia al panel, `X-Institute-Credential`, sin puertos abiertos en el instituto.

**Instancia (productor).** Un caso de uso de E67 escribe una fila en `platform_outbound_message` (V639) **en la misma transacción** que guarda su propio dato (patrón outbox: nunca se pierde un mensaje por una caída entre el guardado y el envío). Campos: `message_id` (UUID v4 generado en el alta; es la clave de idempotencia), `type` (p. ej. `FEEDBACK`), `schema_version`, `payload` (JSON). Un job `PanelOutboxSenderJob` corre en el tick del latido, con `@SchedulerLock`, y envía los pendientes en lotes.

```java
public class PlatformOutbox {
    public UUID enqueue(String type, int schemaVersion, JsonNode payload);
    public Optional<OutboxStatus> statusOf(UUID messageId);
}
```

**Envío**: `POST /platform-sync/messages`

```json
{
  "messages": [
    { "messageId": "6f1c2a9e-5d34-4a1b-9a60-0c1d6a3d7c11", "type": "FEEDBACK", "schemaVersion": 1, "createdAt": "2026-12-21T14:05:00", "payload": { "category": "IDEA", "text": "..." } }
  ]
}
```

Límites: hasta 20 mensajes y 512 KB por pedido; 64 KB por `payload` (E67 puede pedir hasta 256 KB si adjunta una captura; se valida acá). **Respuesta** (200 aunque algún mensaje se rechace):

```json
{
  "results": [
    { "messageId": "6f1c2a9e-5d34-4a1b-9a60-0c1d6a3d7c11", "status": "ACCEPTED" }
  ]
}
```

`status`: `ACCEPTED` (guardado), `DUPLICATE` (ya estaba por `(instituto, messageId)`; la instancia lo da por enviado), `REJECTED` con `reason` (`UNKNOWN_TYPE`, `TOO_LARGE`, `INVALID_SCHEMA`; la instancia **no reintenta** y lo marca con `last_error`).

**Garantías.** Al menos una vez, deduplicado en el centro = efectivamente una vez. **Sin orden garantizado** entre mensajes. Si la instancia está sin conexión o el panel caído, los mensajes quedan en `platform_outbound_message` y salen al volver (reintento con espera exponencial 1 min → 6 h; alerta si hay más de 5.000 pendientes o el más viejo supera 24 h). Latencia normal: un tick (60 s a 5 min).
**Centro (consumidor).** Guarda en `platform_inbound_message` (V638) con estado `NEW`; E67 lee por `type` y `status` y define sus pantallas y sus estados (`NEW/READ/ARCHIVED` es el mínimo; E67 puede ampliar). La identidad del remitente es la instancia (instituto + ambiente) autenticada por credencial, **no** un dato del payload.
**Privacidad.** El payload no debe llevar datos personales de alumnos (D-484). Si E67 necesita identificar a quien escribió, usa su rol o su nombre de pila **ya decidido por E67**, nunca el DNI ni el mail.
**Alta de un tipo nuevo**: registrar `type` y su validador en el centro (`PlatformMessageTypeRegistry`); un `type` no registrado se rechaza con `UNKNOWN_TYPE`, así una instancia más nueva que el centro no pierde mensajes silenciosamente: los ve «rechazado» y puede reenviarlos tras actualizar el centro.
**Respuesta del centro hacia la instancia** (p. ej. contestar el feedback): fuera de este contrato; el latido ya devuelve `desired`; si E67 la necesita, se suma un campo `notices` aditivo.

## 12. Preguntas al dueño

**P1 — ¿Dónde vive el panel central?** — **RESUELTA 21-dic: opción (a), en la instalación actual; la instalación aparte en `admin.*` se difiere con la épica de varios institutos.**
- **Contexto**: el panel es la misma app en modo plataforma; hoy no está definido en qué instalación se enciende `PLATFORM_PANEL_ENABLED`. La cuenta `PLATFORM_ADMIN` y sus MFA viven ahí.
- **Pregunta**: ¿el panel se enciende en la instalación PROD del primer instituto, o en una instalación propia aparte, sin datos de alumnos?
- **Opciones**: (a) en PROD del primer instituto: sin costo extra, pero la base del panel comparte servidor y base con datos de alumnos y, si esa instalación cae, se cae también la vista de todos; (b) instalación aparte «plataforma»: +~2,25 GB de tope de RAM (los límites de `docker-compose.prod.yml`, estimado) y un `.env` más, pero separa los datos (consistente con D-484) y un instituto caído no afecta al panel.
- **Recomiendo**: (b) cuando haya un segundo instituto o una máquina de otro cliente; mientras haya uno solo, (a). Fundamento: ADR 0005 decisión 1 (infraestructura separada, sin multi-tenant compartido) y 4 (`PLATFORM_ADMIN` no accede a datos de alumnos).
- **Mientras tanto**: la spec y S1–S2 no dependen de esto (mismo código); asumo (a) para desarrollar y probar con DEV reportando a PROD.

**P2 — ¿El backoffice se puede abrir solo desde la VPN?** — **RESUELTA 21-dic: sí, solo por Tailscale.** El diseño de la vía está en 3.3 (opción V1: `tailscale serve` y el dominio público sin `/api/platform/*`); el cambio se entrega en la rebanada S8.

## 13. Decisiones que tomé (con su porqué)

1. **C+ sobre B**: respeta «sin puertos en el instituto» y no suma contenedores; B queda como evolución si hay >20 instancias.
2. **El reporte lo arma la instancia leyendo `/proc`, no node-exporter**: DEV no tiene monitoreo y el panel no debe depender del perfil `monitoring`; node-exporter sigue para Grafana y alertas.
3. **Histograma solo para `http.server.requests` con 8 buckets y compuerta de 10.000 series**: es la única forma de tener p95 correcto agregable, sin el ×20 que el propio código advierte.
4. **Throughput = pedidos sin 5xx por minuto; tráfico = RPS**: Micrometer no mide bytes por pedido; documentado para poder cambiarlo.
5. **Una fila por instalación con `(name, environment)` único** en vez de un nuevo concepto de «instancia» con migración de credenciales y módulos: mínimo cambio, nada se rompe.
6. **Retención 7 d crudo + 13 meses por hora**, configurable: reversible con una variable.
7. **Los avisos reutilizan Alertmanager/Telegram (D1/D3)** con dos reglas nuevas; no se crea otro canal.
8. **Permitir `http` hacia `100.64.0.0/10` en el cliente del latido** (S1) para que DEV reporte por Tailscale; reversible.
9. **Mockups en Dirección B**, el único diseño vigente (`docs/context/design-system.md`, `frontend/src/theme/tokens.css`); `noLiteralBlur.test.js` prohíbe el desenfoque.
10. **Panel en la instalación actual por ahora; varios institutos y `admin.*` diferidos** por decisión del dueño (21-dic). Mudarlo después es cambiar dónde se enciende `PLATFORM_PANEL_ENABLED`.
11. **Backoffice solo por tailnet con V1 (`tailscale serve` + 404 público a `/api/platform/*`) y no con una regla por IP**: la regla por IP falla abierta si el Caddy no confía en el puente; la ausencia de la ruta en el dominio público falla cerrada (3.3).

## 14. Qué no se verificó

- Hardware y versión de Docker de la PC servidor; que `/proc` dentro del contenedor refleje el host (sin `lxcfs`); que DEV alcance la IP de Tailscale del host.
- El peso real de las series con los 8 buckets (S2 lo mide) y el costo de CPU del reporte.
- Que `Timer.takeSnapshot()` entregue buckets acumulados con `slo` y la ventana de 2 min de `expiry` no los pise: S2 lo prueba con un test antes de depender de él.
- Ningún comando de esta spec se ejecutó contra un backend corriendo; lo «leído» viene de `origin/develop` (`ed905b2b`) con `git show`, `grep` y lectura de archivos.
- Que el flujo de inicio de sesión de `PLATFORM_ADMIN` (contraseña + TOTP) funcione desde el origen `*.ts.net` (CORS, cookies, passkeys), la configuración real del Caddy del puente y que `CADDY_TRUSTED_PROXIES` incluya o no al puente en producción; si el bypass de mantenimiento deja pasar al público (3.3).
