# Monitoreo mínimo

Todo en `deploy/monitoring/`, solo Docker. Hay dos niveles:

1. **Por defecto, siempre**: el servicio `uptime-check`. Liviano, un solo contenedor.
2. **Perfil `monitoring`**: Prometheus + Alertmanager + Grafana + node-exporter, ya provisionados. **Obligatorio en producción** (decisión D2 de E59, 19-dic-2026): sin él no hay métricas ni alertas de jobs, outbox, backups ni disco.

```
docker compose -f docker-compose.prod.yml -f deploy/backup/docker-compose.backup.yml -f deploy/monitoring/docker-compose.monitoring.yml up -d uptime-check
docker compose ... --profile monitoring up -d
```

## 1. uptime-check (alerta de caída)

Consulta `UPTIME_URL` (default `http://backend:8080/actuator/health`, ver más abajo) cada 30 s. Avisa **CAÍDA** cuando falla 3 veces seguidas y **RECUPERADO** cuando vuelve a responder. El health del backend no incluye el mail a propósito (ver `application.properties`), así que un problema de SMTP no genera falsas alarmas.

**Certificado.** Con `UPTIME_CERT_HOST=host:443` (el nombre público del sitio) también lee el certificado que sirve ese host una vez por día (`UPTIME_CERT_CHECK_EVERY_SECONDS`, default 86400) y avisa **CERTIFICADO POR VENCER** si vence en menos de `UPTIME_CERT_WARN_DAYS` días (default 14), o **CERTIFICADO: no se pudo leer** si el host no responde TLS. Vacío (default) lo desactiva. Caddy renueva solo; este aviso existe para el caso en que la renovación falle en silencio (E59 C6).

**Limitación que hay que conocer**: corre en la misma máquina que el sistema. Si cae la máquina entera, nadie avisa. Para eso hay dos mecanismos externos, ambos gratuitos y recomendados:

- `UPTIME_HEARTBEAT_URL`: en cada chequeo exitoso hace un ping a un servicio externo tipo healthchecks.io; si los pings dejan de llegar, el servicio avisa. Cubre "se cayó el servidor".
- Un monitor externo (UptimeRobot, Better Stack) apuntando a la URL pública. Cubre también red, DNS y certificados.

## 2. Perfil `monitoring`

| Servicio | Para qué | Notas |
|---|---|---|
| prometheus | Scrapea `/actuator/prometheus` cada 30 s con las credenciales `ACTUATOR_USER` / `ACTUATOR_PASSWORD` (las mismas del backend) y evalúa las reglas de `prometheus/alerts.yml` | Retención `PROMETHEUS_RETENTION` (30d) |
| alertmanager | Envía las alertas por webhook / Telegram | Se agrupan y repiten cada 4 h |
| node-exporter | Disco del host y lee las métricas del backup | Monta `/` del host solo lectura |
| grafana | Dashboard "Agustina Bermejo - Resumen" ya cargado | Solo en `127.0.0.1:3001` (`GRAFANA_BIND`); exponerlo públicamente requiere ponerlo detrás del proxy con HTTPS |

Reglas de alerta: caída del backend, latencia, errores 5xx (> 5 % durante 5 min), pool de conexiones al 90 %, disco libre < 15 %, backup con más de 13 h, última corrida de backup fallida ausencia de métricas de backup y eventos en dead-letter (`EventDeadLetterNotEmpty`: reenviarlos con `POST /platform/event-dead-letters/{publicationId}/replay`, ver ADR 0003).

Nota de latencia: en producción el backend no publica histogramas (`percentiles-histogram.all=false`, por cardinalidad), así que no se puede calcular un p95 real. La alerta `HighLatency` usa el promedio (> 1 s durante 10 min); `HighLatencyP95` queda lista y se activa sola si algún día se habilita el histograma de `http.server.requests` (como ya hace el perfil `perf`).

Nota de disco: se mide el sistema de archivos raíz del host, que es donde Docker guarda por defecto los volúmenes de Postgres y de backups. Si se usa un disco aparte, agregar su punto de montaje en `alerts.yml`. En Docker Desktop (Mac/Windows) mide la VM, no el equipo.

## Canal de avisos, resumen matutino y latido (E59 C9)

Decisiones del dueño (19-dic-2026, #2444): **D1** canal = Telegram + latido externo; **D3** los 10 jobs críticos avisan al instante y el resto va en un resumen matutino; **D4** GlitchTip sin mail; **D5** sin monitor externo de sitio ni de certificado por ahora.

**Ruteo** (generado por `deploy/monitoring/alertmanager/entrypoint.sh`):

| Alertas | Receptor | Cuándo sale |
|---|---|---|
| `severity=critical` (backend caído, 5xx, disco, backup, dead-letter, los 10 jobs críticos) | `critical` (Telegram y/o webhook) | al instante: espera 30 s, repite cada 4 h mientras siga activa; avisa también al resolverse |
| `severity=warning` | `digest` (mismos canales) | **un solo mensaje agrupado** dentro de la ventana `ALERT_DIGEST_START`–`ALERT_DIGEST_END` (por defecto 08:00–09:00, `ALERT_DIGEST_TIMEZONE` = `America/Argentina/Buenos_Aires`); fuera de la ventana Alertmanager los retiene (`active_time_intervals`) y repite cada 24 h; no avisa resoluciones |
| `Watchdog` | `heartbeat` (`ALERT_WATCHDOG_URL`) | cada 5 min; sin URL se descarta |

Un `warning` que aparece y se resuelve entre ventanas **no llega al resumen** (Alertmanager no guarda las resueltas): el resumen informa lo que sigue activo a la mañana. Los jobs críticos no dependen de eso: salen como `critical`.

**Activar Telegram** (lo hace el dueño en el servidor; no se guarda ningún token en el repo):
1. En Telegram, hablar con `@BotFather`, crear un bot y copiar el token.
2. Crear el grupo o chat de avisos, agregar el bot y escribir un mensaje; el `chat_id` se lee con `https://api.telegram.org/bot<TOKEN>/getUpdates` (en grupos es un número negativo).
3. En el `.env` del servidor: `ALERT_TELEGRAM_BOT_TOKEN=<token>` y `ALERT_TELEGRAM_CHAT_ID=<id>`. Son las mismas variables que usan `backup` y `uptime-check`.
4. `docker compose ... --profile monitoring up -d alertmanager` y mirar `docker compose logs alertmanager`: sin canal configurado imprime `WARNING: no hay ALERT_WEBHOOK_URL ni Telegram configurados`.

**Latido externo (regla `Watchdog`).** Prometheus mantiene siempre activa la alerta `Watchdog` y Alertmanager la manda cada 5 min a `ALERT_WATCHDOG_URL`. Si el monitor externo deja de recibirla, es que se cayó el servidor, Prometheus o Alertmanager, cosa que ningún aviso interno puede decir. Sin contratar nada de pago:
1. Crear una cuenta gratuita en healthchecks.io y un check con período 10 min y gracia 10 min (los valores de planes gratuitos hay que confirmarlos en su sitio; no los verifiqué).
2. Copiar la URL de ping del check a `ALERT_WATCHDOG_URL` en el `.env` del servidor y reiniciar `alertmanager`. Vacía (el valor por defecto), no se envía nada.
3. Configurar en healthchecks.io a dónde avisa (su integración de Telegram o mail). `UPTIME_HEARTBEAT_URL` y `BACKUP_HEARTBEAT_URL` son checks aparte: conviene uno por cada uno.

**Lo que D5 dejó sin cubrir.** No hay monitor externo del sitio ni del certificado: si Caddy no renueva el certificado de Let's Encrypt o el DDNS (`deploy/ddns/update.sh`) falla y el dominio apunta a una IP vieja, el sitio queda inaccesible desde afuera y **nadie recibe aviso** (el `uptime-check` interno y el latido solo ven que el servidor está vivo). Riesgo aceptado hasta que el dueño decida otra cosa; `docker compose logs caddy` y el log del contenedor `ddns` son lo único que lo muestra.

**Recursos de los 3 contenedores** (medidos con `docker stats` en un sandbox, 75 s después de arrancar, con 1 solo target falso y las 12 reglas de esta rama cargadas; **sin carga real ni el backend**, así que son un piso, no una cifra de producción): Prometheus 18 MiB, Alertmanager 15,5 MiB, Grafana 57 MiB; CPU menor a 0,2 % cada uno. Con la retención de 30 d de `PROMETHEUS_RETENTION` Prometheus crece con la cantidad de series (47 jobs × 3 series de jobs más las HTTP): medirlo en el servidor tras una semana.

## Jobs programados (E59)

El backend publica, por cada `@Scheduled` con `@SchedulerLock` (47 jobs), tres series que usan las reglas del grupo `agustina-bermejo-jobs` de `deploy/monitoring/prometheus/alerts.yml`:

| Serie | Qué es |
|---|---|
| `scheduled_job_last_success_epoch_seconds` | última corrida exitosa; arranca con el instante de arranque del backend, así que nunca falta tras un deploy |
| `scheduled_job_expected_interval_seconds` | la mayor brecha entre corridas que implica el cron o el `fixedDelay` del job |
| `scheduled_job_failures_total` y `scheduled_job_items_total{result}` | fallos del job y fallos por ítem (los jobs que atrapan por ítem y siguen) |
| `scheduled_job_backlog_seconds` | atraso: antigüedad en segundos del ítem pendiente más viejo, solo para los jobs con cola (`MpWebhookReceivedEventReprocessingJob`, `FailedInvoiceRetryJob`, `EmailDeliveryDispatchJob`, `EventPublicationResubmissionJob`); `0` con la cola vacía y `NaN` si la consulta falla (E59 C7) |

**El nombre del job está en `exported_job`, no en `job`.** El `job` de Micrometer choca con el `job="backend"` del scrape, y Prometheus renombra el de la métrica. Verificado con un Prometheus 2.55.1 real: `scheduled_job_expected_interval_seconds{exported_job="NightlyBillingJob",job="backend",...}`. Toda consulta o panel por job se filtra por `exported_job`.

| Regla | Severidad | Cuándo salta |
|---|---|---|
| `CriticalScheduledJobStale` | `critical` | un job crítico no termina bien hace más de 1,25 × su intervalo esperado + 15 min (10 min sostenido) |
| `ScheduledJobStale` | `warning` | lo mismo para el resto de los jobs |
| `CriticalScheduledJobFailing` | `critical` | un job crítico lanzó una excepción en los últimos 10 min |
| `ScheduledJobFailing` | `warning` | el resto, en la última hora |
| `ScheduledJobItemsFailing` | `warning` | un job que atrapa por ítem salteó registros en la última hora |
| `ScheduledJobsMetricsAbsent` | `warning` | el backend responde pero no publica las series de jobs |
| `MpWebhookBacklog` | `critical` | el webhook de Mercado Pago más viejo sin procesar supera 1 h (10 min sostenido) |
| `FailedInvoiceRetryBacklog` | `warning` | un reintento de emisión mensual lleva vencido más de 1 día |
| `EmailDeliveryBacklog` | `warning` | un mail de cobranza lleva más de 4 días sin enviarse (el despacho solo corre en días hábiles de 9 a 12 h) |
| `OutboxOldestPublicationStuck` | `warning` | la publicación de eventos incompleta más vieja (`modulith_events_oldest_incomplete_seconds`) supera 1 h durante 15 min |
| `CircuitBreakerOpen` | `warning` | un circuito (`mail`, Mercado Pago) lleva más de 15 min abierto |

**Los 10 jobs críticos** (D3, plata y envíos): `ActivateDueConfigurationVersionsJob`, `ActivateDuePriceVersionsJob`, `EmailDeliveryDispatchJob`, `EventPublicationResubmissionJob`, `FailedInvoiceRetryJob`, `MissedBillingRunAlertJob`, `MissedMonthlyInvoiceRunAlertJob`, `MonthlyInvoiceIssuanceJob`, `MpWebhookReceivedEventReprocessingJob`, `NightlyBillingJob`. La lista está escrita como expresión regular en las reglas `Critical*` (críticas, con `=~`) y en las `!~` de las otras: al sumar un job crítico se cambia en las cuatro. Todo lo demás es `warning`.

Las publicaciones que agotan reintentos y pasan a dead-letter las avisa `EventDeadLetterNotEmpty` (E58, `critical`); `OutboxOldestPublicationStuck` es el aviso previo, mientras todavía se reintentan.

Las imágenes de feedback que no llegan a la central las avisa `FeedbackAttachmentUploadStuck` (E67 S4, `warning`): la más vieja pendiente supera 24 h (`feedback_attachment_upload_oldest_seconds`). Junto con `feedback_attachment_upload_pending`, `feedback_submission_rejected_total{reason}` y `feedback_submission_expired_total` se diagnostica el envío; no hay reintento manual de un feedback rechazado o vencido.

Limitaciones conocidas: un job que corre una vez por mes se detecta tarde por la regla de atraso (31 d × 1,25); para facturación mensual lo vigila además `MissedMonthlyInvoiceRunAlertJob`. Un contador de Micrometer nace en el primer fallo y `increase()` no lo ve; por eso las reglas de fallos agregan «la serie es nueva en la ventana».

Para probar cada alerta con el servidor delante (simulando la falla y viendo llegar el aviso): [runbook-prueba-de-alertas.md](runbook-prueba-de-alertas.md).

Probar las reglas sin servidor (hay tests con series simuladas en `deploy/monitoring/prometheus/alerts_test.yml`):

```bash
docker run --rm --entrypoint promtool -v "$PWD/deploy/monitoring/prometheus:/p:ro" prom/prometheus:v2.55.1 check rules /p/alerts.yml
docker run --rm --entrypoint promtool -v "$PWD/deploy/monitoring/prometheus:/p:ro" prom/prometheus:v2.55.1 test rules /p/alerts_test.yml
```

## Healthchecks de los servicios

Todos los servicios tienen healthcheck: `postgres` (`pg_isready`) y `backend` (`HEALTHCHECK` del Dockerfile contra `/actuator/health`) ya vienen en `docker-compose.prod.yml` y su Dockerfile, y los de `backup`, `uptime-check`, `prometheus`, `alertmanager`, `node-exporter` y `grafana` en los compose de este paquete. `docker compose ps` muestra `healthy` o `unhealthy`.

## Dónde corre el chequeo y qué URL usar

`uptime-check` corre dentro de la red Docker, así que por defecto usa la URL interna `http://backend:8080/actuator/health` (comprueba el backend, no el proxy). Caddy publica `/api/actuator/health` (el resto de `/api/actuator/*` queda bloqueado), por lo que un monitor **externo** debe apuntar a `https://<dominio>/api/actuator/health`; ese sí cubre Caddy, DNS y certificado. Para que `uptime-check` pase por Caddy: `UPTIME_URL=http://caddy/api/actuator/health` (solo con `SITE_ADDRESS=:80`; con dominio Caddy redirige a HTTPS).

## Qué hacer ante una caída

1. Mirar el aviso: dice qué URL falló y desde cuándo.
2. `docker compose ps` para ver qué contenedor está `unhealthy` o parado, y `docker compose logs --tail 200 backend postgres`.
3. Causas habituales: disco lleno (`df -h`, ver alerta DiskAlmostFull), Postgres caído o sin conexiones (alerta DbPoolExhausted), memoria (`docker stats`), un release reciente (volver a la imagen anterior).
4. Reiniciar solo el servicio afectado: `docker compose restart backend`.
5. Si la base está corrupta o se perdieron datos: runbook de restauración en `backup-and-restore.md`.
6. Confirmar el aviso **RECUPERADO** y anotar la causa.

## Qué hacer cuando el panel marca una instancia caída (E68)

El panel evalúa cada minuto cuánto hace que cada instancia no reporta. Pasa a **Reporte atrasado** (`STALE`) con más de 3 veces su intervalo declarado (60 s si no declaró uno) y a **Sin conexión** (`OFFLINE`) con más de 15 minutos. La alerta `PlatformInstanceOffline` (critical, `for: 5m`) sale por el mismo Alertmanager y Telegram; `PlatformInstanceDegraded` (warning, `for: 10m`) avisa cuando el estado es Atención o Crítico. Los gauges `platform_instance_health_state` y `platform_instance_seconds_since_report` llevan las etiquetas `institute` y `environment`.

1. Abrir el detalle de la instancia en el panel: la pestaña Salud muestra desde cuándo no reporta y el último dato conocido (nunca se pinta como «Bien»).
2. Distinguir si cayó la instancia o el camino hasta el panel: la PC del instituto se ve por Tailscale (`tailscale status`) y con `docker compose ps` en su servidor.
3. Si la instancia está viva y no reporta: revisar `docker compose logs --tail 200 backend` buscando fallas del cliente del panel, y que la credencial no haya sido regenerada o revocada (Institutos, Regenerar credencial).
4. Si no está viva: seguir «Qué hacer ante una caída» más arriba.
5. Una instancia que nunca reportó figura como **Nunca reportó**: falta cargar la credencial en su `.env`.
6. Al volver a reportar, el estado se recalcula solo y queda en el historial de estados.

## Variables nuevas (ya incorporadas a `deploy/.env.example`)

| Variable | Default | Descripción |
|---|---|---|
| `UPTIME_URL` | `http://backend:8080/actuator/health` | URL a chequear |
| `UPTIME_INTERVAL_SECONDS` | `30` | Cada cuánto |
| `UPTIME_FAILURES_BEFORE_ALERT` | `3` | Fallos seguidos antes de avisar |
| `UPTIME_TIMEOUT_SECONDS` | `5` | Timeout de cada chequeo |
| `UPTIME_HEARTBEAT_URL` | vacío | Ping externo en cada chequeo exitoso |
| `UPTIME_CERT_HOST` / `UPTIME_CERT_WARN_DAYS` | vacío / `14` | Host:puerto cuyo certificado se vigila y días de aviso previo |
| `ACTUATOR_USER` / `ACTUATOR_PASSWORD` | vacío | Obligatorias con el perfil `monitoring` (ya existen para el backend) |
| `BACKEND_METRICS_TARGET` | `backend:8080` | host:puerto del backend para Prometheus |
| `PROMETHEUS_RETENTION` | `30d` | Retención de métricas |
| `GRAFANA_ADMIN_USER` / `GRAFANA_ADMIN_PASSWORD` | `admin` / `admin` | **Cambiar la contraseña** |
| `GRAFANA_BIND` | `127.0.0.1:3001` | Dirección publicada de Grafana |
| `ALERT_*` | | Compartidas con backup, ver `backup-and-restore.md` |
| `ALERT_WATCHDOG_URL` | vacío | URL de ping del latido externo (secreta) |
| `ALERT_DIGEST_START` / `ALERT_DIGEST_END` | `08:00` / `09:00` | Ventana del resumen matutino de avisos `warning` |
| `ALERT_DIGEST_TIMEZONE` | `America/Argentina/Buenos_Aires` | Zona horaria de esa ventana |

## Qué se probó y qué no

`docker compose config` (solo y combinado) y la lógica de CAÍDA del uptime-check se ejecutaron. **No se levantó** el perfil `monitoring` completo (Prometheus/Alertmanager/Grafana) pero las 9 reglas sí pasan `promtool check rules`; no se probó la entrega real a Telegram o webhook: probar tras el primer despliegue con `docker compose --profile monitoring up -d` y `curl localhost:9090/api/v1/rules`.
