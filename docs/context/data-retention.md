# Retención de datos operativos

Jobs nocturnos con ShedLock que borran datos operativos viejos en lotes. Nunca tocan datos académicos ni de facturación.

| Job | Hora | Qué borra |
|---|---|---|
| `IdentityDataRetentionJob` | 03:40 | `refresh_token` (incluidos los rotados), `password_reset_token` y `email_verification_token` vencidos (`expires_at < ahora`); `login_attempt` con más de 12 meses |
| `NotificationDataRetentionJob` | 03:50 | `notification_delivery` en estado terminal (`SENT`, `SENT_SIMULATED`, `SUPPRESSED`, `DISCARDED`, `FAILED`) con `scheduled_for` de más de 12 meses; `notification` de más de 12 meses |
| `ProcessedEffectRetentionJob` | 03:45 | `processed_effect` (deduplicación de efectos de eventos) con `processed_at` de más de 6 meses |
| `FeedbackDataRetentionJob` | 03:55 | Feedback del instituto (`feedback_submission`): a los 30 días de `SENT` (`sent_at`) o de `REJECTED`/`EXPIRED` (`created_at`, no hay fecha de cierre) borra del disco y de `feedback_attachment` las imágenes y vacía `title`, `detail`, `client_context` y `recent_errors` dejando la fila mínima con `purged_at`. Corre en toda instalación, no toca `PENDING` y no reprocesa filas ya purgadas |
| `PlatformFeedbackRetentionJob` | 04:10 | Feedback de la central (`platform_feedback`, solo con `app.platform.panel.enabled`): a los 12 meses del paso a `RESOLVED` (`status_changed_at`) borra la fila, sus notas y sus imágenes (filas y archivos), incluidos nombre y mail del remitente. Si no está en `RESOLVED` (nunca se resolvió o se reabrió) cuenta 12 meses desde `received_at` |

## Qué se conserva

- `audit_log` (registro de auditoría general): `AuditLogArchiveJob` (03:35) mueve a `audit_log_archive`, sin perder filas y por lotes, las entradas con más de `app.audit.archive.months` meses (variable `AUDIT_ARCHIVE_MONTHS`, default 12, mínimo 1; se apaga con `AUDIT_ARCHIVE_ENABLED=false`). `GET /audit-log` lee solo `audit_log`, así que lo archivado deja de verse ahí (pregunta abierta a Gabriel). `audit_log_archive` se purga a los 24 meses (decisión de Gabriel, 18-nov): `AuditLogRetentionJob` (03:50, solo si `AUDIT_RETENTION_ENABLED=true`, apagado por defecto; `AUDIT_RETENTION_MONTHS` default 24, mínimo 1) borra las filas con más de ese plazo de `audit_log` y de `audit_log_archive`. Resumen: 12 meses en `audit_log`, luego `audit_log_archive` hasta 24 meses, después se purga.
- Comunicaciones masivas (`broadcast_recipient`): a los 12 meses de completado o cancelado el envío, `BroadcastRecipientPurgeJob` (03:40) BORRA las filas de `broadcast_recipient` de esos envíos (`app.broadcast.retention.months`, estricto: el día exacto no borra); es la única retención de destinatarios, no hay anonimización previa. Registra `BROADCAST_RECIPIENTS_PURGED` con la cantidad borrada. Solo borra envíos con totales congelados, así que el registro del envío conserva sus totales aunque no queden destinatarios. Al completarse o cancelarse el envío, `broadcast` congela sus totales (enviados, fallidos, excluidos con desglose por motivo, descartados) para que el registro no dependa de las filas de destinatarios.
- Entregas `QUEUED` y `DEFERRED`: siguen en curso, no se borran nunca por antigüedad.
- Notificaciones sin leer que tienen `related_entity_id` (hay un trámite pendiente: al resolverlo el sistema las borra solo): no se borran. Sí se borran las leídas y las sin leer sin trámite asociado.
- Entregas de la categoría `COLLECTION_REMINDER`: 36 meses (no 12), porque el tablero de recordatorios de cobranza permite ventanas de hasta 36 meses (`MonthWindow.MAXIMUM_MONTHS`) y leería datos truncados.
- No hay clave foránea entre `notification` y `notification_delivery` (se relacionan por `dedup_key`, sin FK): el job borra primero entregas y después notificaciones. Los tokens rotados se borran al vencer; el hijo de un token borrado queda con `parent_id` nulo (`on delete set null`).

## Cómo ajustar los plazos

Propiedades `app.retention.*` (variable de entorno entre paréntesis), con valores por defecto:

| Propiedad | Defecto |
|---|---|
| `app.retention.enabled` (`RETENTION_ENABLED`) | `true`. Con `false` ningún job borra (también los de feedback) |
| `app.retention.login-attempt-months` (`RETENTION_LOGIN_ATTEMPT_MONTHS`) | 12 |
| `app.retention.notification-months` (`RETENTION_NOTIFICATION_MONTHS`) | 12 |
| `app.retention.notification-delivery-months` (`RETENTION_NOTIFICATION_DELIVERY_MONTHS`) | 12 |
| `app.retention.collection-reminder-delivery-months` (`RETENTION_COLLECTION_REMINDER_DELIVERY_MONTHS`) | 36 |
| `app.retention.processed-effect-months` (`RETENTION_PROCESSED_EFFECT_MONTHS`) | 6 |
| `app.retention.mp-webhook-event-months` (`RETENTION_MP_WEBHOOK_EVENT_MONTHS`) | 24 |
| `app.retention.batch-size` (`RETENTION_BATCH_SIZE`) | 1000 filas por transacción |
| `app.retention.max-batches-per-run` (`RETENTION_MAX_BATCHES_PER_RUN`) | 1000 lotes por tabla y corrida |
| `app.feedback.retention.enabled` (`FEEDBACK_RETENTION_ENABLED`) | `true`. Con `false` ninguno de los dos jobs de feedback borra |
| `app.feedback.retention.institute-days` (`FEEDBACK_RETENTION_INSTITUTE_DAYS`) | 30 |
| `app.feedback.retention.central-months` (`FEEDBACK_RETENTION_CENTRAL_MONTHS`) | 12 |

Valores menores a 1 hacen fallar el arranque. Para acortar el plazo de las entregas de cobranza por debajo de 36 meses hay que reducir también `MonthWindow.MAXIMUM_MONTHS`.

## Feedback (Épica 67)

El plazo del instituto es inclusivo: un envío con exactamente 30 días de antigüedad ya se purga. Los rechazados y vencidos cuentan desde `created_at` porque el modelo no guarda cuándo pasaron a ese estado (vencen a los 14 días de creados, así que se purgan entre 16 y 30 días después de quedar en ese estado). Los jobs procesan por lotes (`app.retention.batch-size`, `app.retention.max-batches-per-run`) con una transacción por fila; un archivo que ya no está en el disco no frena la purga. Cada corrida registra en el log solo la cantidad purgada, sin textos ni datos del remitente. El borrado de archivos ocurre después del commit.

## Observabilidad

Contador Micrometer `retention.rows.deleted` (tag `table`) y un log por tabla con la cantidad de filas, sin datos personales. Los índices que sostienen el borrado por rango están en la migración V216.
