# Runbook: probar cada alerta simulando la falla (E59 fase D)

Sirve para comprobar, con el servidor delante, que cada falla importante termina en un mensaje de Telegram (o en el resumen matutino) y no en silencio. Es la fase D de #2444. Las reglas viven en `deploy/monitoring/prometheus/alerts.yml`; el canal y el ruteo, en [monitoring.md](monitoring.md) (sección «Canal de avisos»).

**Estado de verificación: ningún comando de este documento se ejecutó contra un servidor.** La lógica de las reglas sí está probada sin servidor con `promtool test rules` (ver la sección 4); lo que este runbook agrega es la cadena completa Prometheus → Alertmanager → Telegram. Al ejecutarlo, anotar el resultado en la tabla de la sección 5.

## 0. Antes de empezar

- Hacerlo en una ventana acordada con el dueño y **sin alumnos usando el sistema**: varias pruebas paran servicios reales.
- Tener cargados en el `.env` del servidor `ALERT_TELEGRAM_BOT_TOKEN`, `ALERT_TELEGRAM_CHAT_ID` y, si se quiere probar el latido, `ALERT_WATCHDOG_URL`. Sin canal, Alertmanager solo escribe en su log y la prueba no demuestra nada.
- Prometheus y Alertmanager **no publican puertos** al host (solo Grafana, en `127.0.0.1:3001`). Se les habla por dentro del contenedor. Definir un atajo para los comandos de abajo:

```bash
DC="docker compose -f docker-compose.prod.yml -f deploy/backup/docker-compose.backup.yml -f deploy/monitoring/docker-compose.monitoring.yml --profile monitoring"
$DC exec prometheus wget -qO- http://localhost:9090/api/v1/alerts
$DC exec alertmanager wget -qO- http://localhost:9093/api/v2/alerts
```

- Qué mirar en cada prueba: el estado de la alerta (`pending` mientras corre el `for:`, después `firing`) con el primer comando, y el mensaje en Telegram.
- Reglas de ruteo que hay que recordar: `critical` sale al instante (espera 30 s) y avisa también al resolverse; `warning` **no sale al instante**, va en el resumen de la ventana `ALERT_DIGEST_START`–`ALERT_DIGEST_END` (08:00–09:00 por defecto). Para probar un `warning` sin esperar a la mañana, correr la ventana a la hora actual en el `.env` (`ALERT_DIGEST_START`/`ALERT_DIGEST_END`), reiniciar `alertmanager` y devolverla al terminar.

## 1. La cadena de aviso, sin romper nada

Estas tres pruebas no tocan ningún servicio y deberían hacerse primero: si fallan, ninguna otra prueba tiene sentido.

| Prueba | Cómo | Qué se espera |
|---|---|---|
| Aviso crítico | `$DC exec alertmanager wget -qO- --header 'Content-Type: application/json' --post-data '[{"labels":{"alertname":"PruebaRunbook","severity":"critical"},"annotations":{"summary":"Prueba del runbook E59"}}]' http://localhost:9093/api/v2/alerts` | Mensaje en Telegram unos 30 s después. A los pocos minutos, el de «resuelta» (la alerta sintética caduca sola). |
| Aviso en el resumen | Igual, con `"severity":"warning"` y la ventana del resumen corrida a la hora actual | Un solo mensaje agrupado dentro de la ventana. |
| Latido | `$DC logs alertmanager` y mirar el check de `ALERT_WATCHDOG_URL` en healthchecks.io | Un ping cada 5 min. Para probar que el silencio avisa: `$DC stop alertmanager`, esperar el período + gracia del check y confirmar que healthchecks.io avisa; después `$DC start alertmanager`. |

## 2. Simulaciones reales (una a una; revertir antes de pasar a la siguiente)

| Alerta | Cómo simular | Tiempo hasta `firing` | Revertir |
|---|---|---|---|
| `BackendDown` (critical) | `docker compose -f docker-compose.prod.yml stop backend` | 2 min de `for:`. El `uptime-check` avisa CAÍDA tras 3 chequeos fallidos (unos 90 s) y RECUPERADO al volver. | `docker compose -f docker-compose.prod.yml start backend` |
| `BackupFailed` (critical) | Escribir la métrica en el volumen que lee node-exporter: `$DC exec backup sh -c "printf 'backup_last_run_success 0\nbackup_last_success_timestamp_seconds %s\n' \$(date +%s) > /metrics/backup.prom"` | Inmediata (sin `for:`). | Correr un backup real: `$DC exec backup /opt/backup/backup.sh` (reescribe `backup.prom`). |
| `BackupMissing` (critical) | Igual, pero con la marca de hace 14 horas: `date -d '14 hours ago' +%s` en lugar de `date +%s` y `backup_last_run_success 1` | 5 min. | El mismo backup real. |
| `RestoreTestStale` (critical, llega con #2646) | `$DC exec backup sh -c "printf 'restore_test_last_success_timestamp_seconds %s\n' \$(date -d '9 days ago' +%s) > /metrics/restore-test.prom"` | 5 min. | `$DC exec backup /opt/backup/restore-test.sh` (o `--record PASSED` si los dumps están cifrados). |
| `EventDeadLetterNotEmpty` (critical) | En un entorno de prueba, insertar una fila en `event_publication_dead_letter` con los datos de una publicación cualquiera (columnas en la migración `V171`). **No hacerlo en producción con datos reales**: usar el overlay de staging. | 5 min. | Borrar la fila (o reenviarla con el endpoint de dead-letter, que exige motivo). |
| `CriticalScheduledJobFailing` (critical) | Parar la base: `docker compose -f docker-compose.prod.yml stop postgres`. `EventPublicationResubmissionJob` corre cada 5 min y es uno de los 10 críticos: su excepción incrementa `scheduled_job_failures_total`. Esperar una corrida (hasta 5 min). Efecto colateral esperado y útil: el `uptime-check` también avisa CAÍDA porque el health incluye la base. | Sin `for:`: aparece en la evaluación siguiente a la falla. | `start postgres`; confirmar que el backend vuelve a `healthy` y que la alerta se resuelve. |
| `ScheduledJobItemsFailing` (warning) | No hay forma segura de forzar un fallo por ítem en producción. Se prueba con `promtool` (sección 4) y, si hace falta ver el aviso real, en staging. | — | — |
| Certificado por vencer (aviso del `uptime-check`, llega con #2646) | Poner `UPTIME_CERT_HOST=<dominio>:443` y `UPTIME_CERT_WARN_DAYS=36500` en el `.env` y recrear `uptime-check`: cualquier certificado «vence en menos de 36500 días». | Al arrancar el contenedor (después, una vez por día). | Devolver `UPTIME_CERT_WARN_DAYS` a 14 y recrear. |
| Fallo del DDNS (llega con #2646) | Con el perfil `ddns` activo, poner `DDNS_UPDATE_URL` en una URL inválida y `DDNS_INTERVAL_SECONDS=10` y recrear `ddns`: a los 3 fallos seguidos avisa. | Unos 30 s. | Restaurar las dos variables y recrear `ddns`; avisa «DDNS RECUPERADO». |
| `MpWebhookBacklog` (critical, llega con #2647) | En staging, insertar en `mp_webhook_received_event` una fila con `processing_status = 'RECEIVED'` y `received_at` de hace 2 horas. | 10 min. | Borrar la fila. |

## 3. Qué hacer si una prueba no avisa

1. ¿La alerta llegó a `firing` en Prometheus (`/api/v1/alerts`)? Si no, el problema está en la regla o en la métrica: ver `$DC exec prometheus wget -qO- 'http://localhost:9090/api/v1/query?query=<expr>'`.
2. ¿Está en Alertmanager (`/api/v2/alerts`)? Si no, Prometheus no llega a Alertmanager.
3. ¿Está pero no sale el mensaje? Es un `warning` fuera de la ventana del resumen, o el canal no está configurado: `$DC logs alertmanager`.
4. Una regla por job usa `exported_job`, no `job` (ver «Jobs programados» en monitoring.md).

## 4. Lo que se prueba sin servidor

La lógica de cada regla (umbrales, `for:`, etiquetas, textos) está cubierta con series simuladas en `deploy/monitoring/prometheus/alerts_test.yml`:

```bash
docker run --rm --entrypoint promtool -v "$PWD/deploy/monitoring/prometheus:/p:ro" prom/prometheus:v2.55.1 check rules /p/alerts.yml
docker run --rm --entrypoint promtool -v "$PWD/deploy/monitoring/prometheus:/p:ro" prom/prometheus:v2.55.1 test rules /p/alerts_test.yml
```

Quedan solo con esa prueba (no se simulan en el servidor porque requieren dañar algo real): `High5xxRate`, `HighLatency`, `HighLatencyP95`, `DbPoolExhausted`, `DiskAlmostFull`, `BillingInvariantViolated`, `BillingInvariantCheckFailing`, `OutboxOldestPublicationStuck`, `CircuitBreakerOpen`, `ScheduledJobStale`, `CriticalScheduledJobStale` y `ScheduledJobsMetricsAbsent`.

## 5. Registro de la prueba

Completar una fila por prueba ejecutada. Dejar «no probada» si se salteó.

| Fecha | Prueba | Resultado (llegó el aviso, cuánto tardó) | Quién |
|---|---|---|---|
| | Aviso crítico sintético | | |
| | Aviso en el resumen | | |
| | Latido (silencio de Alertmanager) | | |
| | `BackendDown` | | |
| | `BackupFailed` y `BackupMissing` | | |
| | `RestoreTestStale` | | |
| | `EventDeadLetterNotEmpty` | | |
| | `FeedbackAttachmentUploadStuck` | | |
| | `CriticalScheduledJobFailing` | | |
| | Certificado por vencer | | |
| | Fallo del DDNS | | |
| | `MpWebhookBacklog` | | |
