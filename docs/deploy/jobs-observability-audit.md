# Auditoría de observabilidad de jobs y schedulers (E59 fase A)

Informe de la fase A de la épica E59 (issue #2444). **Solo documentación**: no se tocó código, migraciones ni configuración. Fuente: `origin/develop` al 19-dic-2026, leída con `git grep` y `git show`. Nada de esto se ejecutó contra un backend corriendo: lo que dice «✅» es «el código lo hace», no «lo vi en un Prometheus real» (ver la sección «Qué no pude verificar»).

## 1. Resumen

| Dato | Valor |
|---|---|
| Métodos `@Scheduled` | **51** |
| …con `@SchedulerLock` (los ve el aspecto de métricas) | **47** |
| …barridos en memoria por instancia, sin lock y sin métrica | **4** (limitadores de rate; impacto bajo) |
| Reglas en `alerts.yml` sobre jobs, outbox o mails | **0** (hay 9 reglas: backend caído, latencia, 5xx, pool, disco y 3 de backup) |
| Paneles de Grafana sobre jobs, outbox o mails | **0** (el dashboard `overview.json` tiene 8 paneles de infraestructura y HTTP) |
| Jobs de nivel crítico (C) sin alerta | **10** (de 10) |
| Jobs sin métrica **y** sin alerta | **4** (los barridos) |
| Jobs con métrica pero sin alerta | **47** |
| Consumidores del outbox (`@ApplicationModuleListener`) | **133** |

**Conclusión principal: la brecha no es de métricas, es de alertas y de visibilidad.** Ya existe `ScheduledJobFailureAspect` (`backend/src/main/java/com/red_escuela/backend/shared/scheduling/ScheduledJobFailureAspect.java`) que mide cada `@Scheduled` + `@SchedulerLock` y publica tres métricas por job. Ninguna regla de `alerts.yml` las usa, así que hoy un job que deja de correr no avisa a nadie. Documentado en `docs/context/overload-protection.md` (sección «Señales de fallo»), que incluso sugiere una regla que nunca se cargó.

## 2. Qué existe hoy

**Métricas estándar de jobs** (código: `ScheduledJobFailureAspect`, `ScheduledJobRunRecorder`, `ScheduledJobFailureCounter`). Nombres Micrometer y su forma esperada en Prometheus (**forma esperada, no verificada contra `/actuator/prometheus`**):

| Micrometer | Prometheus | Qué es |
|---|---|---|
| `scheduled.job.last.success.epoch.seconds{job}` | `scheduled_job_last_success_epoch_seconds` | última corrida exitosa (gauge) |
| `scheduled.job.duration{job,outcome}` | `scheduled_job_duration_seconds_count/_sum/_max` | duración por `success`/`failure` |
| `scheduled.job.failures{job,cause}` | `scheduled_job_failures_total` | fallos (también lo incrementan 8 jobs de envío a mano) |

El label `job` es el nombre simple de la clase. Limitaciones del diseño actual:

1. **El gauge de última corrida no existe hasta el primer éxito desde que arrancó la JVM.** Tras un reinicio o deploy, un job diario de las 03:00 no tiene serie hasta la madrugada siguiente: una regla `time() - …` no ve nada y una `absent()` ingenua dispara en falso. La regla tiene que contemplarlo (ver sección 6).
2. **No hay umbral por job en las métricas**: cada regla necesitaría conocer la frecuencia de cada job.
3. **No hay atraso (backlog)**: nada dice «hay N cosas pendientes o la más vieja tiene X horas», salvo el outbox (`modulith.events.incomplete`, `modulith.events.oldest.incomplete.seconds`, en `EventPublicationMetrics`), que tampoco tiene regla ni panel.
4. **El aspecto solo ve excepciones que salen del método.** Un job que atrapa los fallos por ítem y sigue (siete lo hacen, ver ⚠ abajo) queda como «éxito».
5. Un `ERROR` en el log (`log.error("Fallo la ejecucion programada job=…")`) existe, pero **no encontré integración de Sentry/GlitchTip con el log** (ni appender en `application.properties` ni en `pom.xml`): no asumir que llega a GlitchTip. No verificado.

**Alertas** (`deploy/monitoring/prometheus/alerts.yml`, 9 reglas): `BackendDown`, `HighLatency`, `HighLatencyP95`, `High5xxRate`, `DbPoolExhausted`, `DiskAlmostFull`, `BackupMissing`, `BackupFailed`, `BackupMetricsAbsent`. **Alertmanager solo tiene receptores webhook y Telegram** (`deploy/monitoring/alertmanager/entrypoint.sh`); no hay mail.

**Dónde se ve**: Grafana (`127.0.0.1:3001`, solo con el perfil `monitoring`), Prometheus (consulta manual), GlitchTip (`127.0.0.1:8001`, túnel SSH, **sin mail**: las invitaciones y avisos salen en el log del contenedor), logs de Docker. El único aviso activo por defecto es `uptime-check` (caída del `/actuator/health`). **El perfil `monitoring` es opcional**: si no se levanta, no hay ninguna alerta de Prometheus.

## 3. Tabla por job (`@Scheduled`)

Niveles: **C** = crítico (plata, envíos, outbox); **A** = alto (afecta alumnos, seguridad o retención); **B** = bajo (limpieza, recordatorio).
«Métrica estándar» = las tres de la sección 2. «Alerta» = regla en `alerts.yml`. «Se ve en» = dónde miraría alguien hoy. Todos usan `${app.timezone}`. ⚠ = el job atrapa fallos por ítem y sigue, así que el aspecto lo ve como éxito (por conteo de `catch` en la clase; **la lógica de cada `catch` no se revisó** y es parte de la fase C).

| Job y clase (archivo:línea) | Frecuencia | Qué hace | ¿Métrica? (última corrida / duración / errores / atraso) | ¿Alerta? | Se ve en | Si falla en silencio | Nivel | Brecha ❌ y corrección mínima |
|---|---|---|---|---|---|---|---|---|
| `CalendarFeedRateLimiter` `backend/…/academicrecord/specialist/CalendarFeedRateLimiter.java:85` | cada 10 min | barre entradas ociosas del limitador del feed de calendario (memoria) | ❌ ninguna (sin `@SchedulerLock`, el aspecto no la ve) | ❌ | logs | crece la memoria de a poco; sin impacto funcional | **B** | B: sin métrica; no vale el costo |
| `AdoptStartedCurriculumPlanTotalsJob` `backend/…/academicstructure/service/AdoptStartedCurriculumPlanTotalsJob.java:26` | diario 00:01 | adopta los totales de los planes de estudio ya iniciados | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | avance de carrera con totales desalineados | **B** | regla genérica |
| `HolidaysMissingForNextYearReminderJob` `backend/…/academicstructure/service/HolidaysMissingForNextYearReminderJob.java:40` | diario 08:00 | avisa si faltan los feriados del año próximo | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | calendario sin feriados: vencimientos y clases mal calculados | **B** | regla genérica |
| `TermEndHousekeepingJob` `backend/…/academicstructure/service/TermEndHousekeepingJob.java:36` | diario 09:15 | limpia aperturas excepcionales vencidas y desactiva períodos pasada la gracia | ✅ estándar ⚠ traga fallos por ítem | ❌ | Prometheus (consulta manual); sin panel | períodos quedan abiertos: se cargan notas fuera de término | **A** | regla genérica + contador de ítems fallidos |
| `ScheduledAnnouncementDispatchJob` `backend/…/announcement/specialist/ScheduledAnnouncementDispatchJob.java:49` | cada 5 min | publica los avisos programados que ya vencen | ✅ estándar + propia | ❌ | Prometheus (consulta manual); sin panel | los avisos no salen a su hora y nadie lo ve | **A** | regla genérica + regla sobre `scheduled_job_failures_total` |
| `AnnualUpfrontDeadlineNoticeJob` `backend/…/billing/annualupfront/service/AnnualUpfrontDeadlineNoticeJob.java:18` | cada hora | planifica avisos de vencimiento del pago anual adelantado | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | alumnos sin aviso, más mora | **A** | regla genérica |
| `ExpireAuthorizationRequestsJob` `backend/…/billing/authorization/service/ExpireAuthorizationRequestsJob.java:18` | diario 00:15 | vence solicitudes de autorización pendientes | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | solicitudes quedan abiertas | **B** | regla genérica |
| `ActivateDueConfigurationVersionsJob` `backend/…/billing/configuration/service/ActivateDueConfigurationVersionsJob.java:18` | diario 00:05 | activa versiones de configuración de facturación que vencen hoy | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | se factura con la configuración vieja | **C** | regla genérica |
| `ExpireDueDebtBlockExceptionsJob` `backend/…/billing/debtblock/service/ExpireDueDebtBlockExceptionsJob.java:19` | diario 00:25 | vence excepciones del bloqueo por deuda | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | alumnos siguen exceptuados del bloqueo | **A** | regla genérica |
| `AdmissionApplicationExpiryJob` `backend/…/billing/note/service/AdmissionApplicationExpiryJob.java:31` | diario 00:20 | vence solicitudes aprobadas cuya admisión cerró sin pago | ✅ estándar ⚠ traga fallos por ítem | ❌ | Prometheus (consulta manual); sin panel | cupos retenidos por quien no pagó | **A** | regla genérica + contador de ítems fallidos |
| `IdempotencyRecordCleanupJob` `backend/…/billing/payment/service/IdempotencyRecordCleanupJob.java:18` | diario 03:30 | borra registros de idempotencia vencidos | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | crece la tabla | **B** | regla genérica |
| `MpWebhookReceivedEventReprocessingJob` `backend/…/billing/payment/service/MpWebhookReceivedEventReprocessingJob.java:18` | cada 10 min | reprocesa notificaciones de Mercado Pago recibidas y no procesadas | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | pagos cobrados en MP que no se reflejan en la cuenta del alumno | **C** | regla genérica + gauge de atraso |
| `OverdueReceiptReviewAlertJob` `backend/…/billing/payment/service/OverdueReceiptReviewAlertJob.java:18` | diario 09:00 | alerta comprobantes de pago con revisión vencida | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | comprobantes sin revisar, alumno en mora injusta | **A** | regla genérica |
| `ActivateDuePriceVersionsJob` `backend/…/billing/pricing/service/ActivateDuePriceVersionsJob.java:18` | diario 00:05 | activa versiones de precio vigentes hoy (ya cuenta activadas/fallidas) | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | se factura con el precio viejo | **C** | regla genérica |
| `DraftInvoicesAwaitingReviewAlertJob` `backend/…/billing/run/operation/DraftInvoicesAwaitingReviewAlertJob.java:27` | diario 06:00 | alerta corridas con borradores de factura sin revisar | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | facturas sin emitir sin que nadie lo sepa | **A** | regla genérica |
| `FailedInvoiceRetryJob` `backend/…/billing/run/operation/FailedInvoiceRetryJob.java:21` | cada 30 min, 6–21 h | reintenta ítems fallidos de la corrida mensual | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | facturas fallidas no se reintentan | **C** | regla genérica + gauge de atraso |
| `MissedBillingRunAlertJob` `backend/…/billing/run/operation/MissedBillingRunAlertJob.java:27` | diario 06:00 | vigilante: avisa si la corrida nocturna de hoy no se completó | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | se pierde el aviso de que NightlyBillingJob no corrió | **C** | regla genérica |
| `MissedMonthlyInvoiceRunAlertJob` `backend/…/billing/run/operation/MissedMonthlyInvoiceRunAlertJob.java:27` | diario 06:00 | vigilante: avisa si la corrida mensual no corrió | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | se pierde el aviso de que no se facturó el mes | **C** | regla genérica |
| `MonthlyInvoiceIssuanceJob` `backend/…/billing/run/operation/MonthlyInvoiceIssuanceJob.java:23` | día 1 de cada mes 04:00 | emite las facturas mensuales el día de emisión | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | no se factura el mes | **C** | regla genérica |
| `MonthlyInvoiceSimulationJob` `backend/…/billing/run/operation/MonthlyInvoiceSimulationJob.java:29` | día 25 de cada mes 04:00 | simula la corrida del mes siguiente | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | no se detectan problemas antes de emitir | **B** | regla genérica |
| `NightlyBillingJob` `backend/…/billing/run/operation/NightlyBillingJob.java:28` | diario 03:00 | corrida nocturna: recargos por mora, snapshot de cobranzas, recordatorios | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | mora sin recargo y recordatorios sin salir | **C** | regla genérica |
| `RequestRateLimitFilter` `backend/…/config/RequestRateLimitFilter.java:119` | cada 10 min | barre clientes ociosos del limitador de requests (memoria) | ❌ ninguna (sin `@SchedulerLock`, el aspecto no la ve) | ❌ | logs | crece la memoria de a poco | **B** | B: sin métrica; no vale el costo |
| `AdmissionEnrollmentStalledJob` `backend/…/enrollment/service/AdmissionEnrollmentStalledJob.java:15` | cada 10 min | avisa a Secretaría de inscripciones estancadas | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | trámites parados sin aviso | **B** | regla genérica |
| `CourseEnrollmentWaitlistExpiryJob` `backend/…/enrollment/service/CourseEnrollmentWaitlistExpiryJob.java:27` | diario 08:00 | vence listas de espera de cursos | ✅ estándar ⚠ traga fallos por ítem | ❌ | Prometheus (consulta manual); sin panel | cupos bloqueados | **A** | regla genérica + contador de ítems fallidos |
| `PendingApplicationExpiryJob` `backend/…/enrollment/service/PendingApplicationExpiryJob.java:33` | diario 08:30 | vence solicitudes de carrera pendientes | ✅ estándar ⚠ traga fallos por ítem | ❌ | Prometheus (consulta manual); sin panel | solicitudes viejas acumuladas | **B** | regla genérica + contador de ítems fallidos |
| `WaitlistExpiryJob` `backend/…/enrollment/service/WaitlistExpiryJob.java:29` | diario 08:15 | vence listas de espera de materias y avisa | ✅ estándar ⚠ traga fallos por ítem | ❌ | Prometheus (consulta manual); sin panel | cupos bloqueados, sin aviso a la lista | **A** | regla genérica + contador de ítems fallidos |
| `ClosureConfirmationReminderJob` `backend/…/evaluation/specialist/ClosureConfirmationReminderJob.java:65` | diario 08:30 | recuerda confirmar cierres de comisión | ✅ estándar ⚠ traga fallos por ítem | ❌ | Prometheus (consulta manual); sin panel | cierres sin confirmar | **A** | regla genérica + contador de ítems fallidos |
| `ExpireApprovalPendingPromotionsJob` `backend/…/evaluation/specialist/ExpireApprovalPendingPromotionsJob.java:36` | diario 03:20 | vence promociones pendientes de aprobación | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | promociones quedan abiertas | **A** | regla genérica |
| `SectionEvaluationConfigReminderJob` `backend/…/evaluation/specialist/SectionEvaluationConfigReminderJob.java:43` | diario 08:00 | recuerda configurar la evaluación de cada comisión | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | comisiones sin evaluación configurada | **B** | regla genérica |
| `TermEndEscalationJob` `backend/…/evaluation/specialist/TermEndEscalationJob.java:65` | diario 09:00 | escala períodos terminados sin cierre | ✅ estándar ⚠ traga fallos por ítem | ❌ | Prometheus (consulta manual); sin panel | períodos sin cerrar, sin escalar a Dirección | **A** | regla genérica + contador de ítems fallidos |
| `ExpireApprovedSubjectsCertificatesJob` `backend/…/graduation/certificate/approvedsubjects/specialist/ExpireApprovedSubjectsCertificatesJob.java:16` | diario 03:25 | vence constancias de materias aprobadas | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | una constancia vencida sigue verificándose como válida | **A** | regla genérica |
| `ExpireCertificateExceptionsJob` `backend/…/graduation/certificate/regular/specialist/ExpireCertificateExceptionsJob.java:16` | diario 03:30 | vence excepciones de constancia | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | excepciones que no vencen | **A** | regla genérica |
| `ExpireRegularCertificatesJob` `backend/…/graduation/certificate/regular/specialist/ExpireRegularCertificatesJob.java:16` | diario 03:15 | vence constancias de alumno regular | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | una constancia vencida sigue verificándose como válida | **A** | regla genérica |
| `LoginRateLimiter` `backend/…/identity/infrastructure/LoginRateLimiter.java:88` | cada 10 min | barre clientes ociosos del limitador de login (memoria) | ❌ ninguna (sin `@SchedulerLock`, el aspecto no la ve) | ❌ | logs | crece la memoria de a poco | **B** | B: sin métrica; no vale el costo |
| `MfaRateLimiter` `backend/…/identity/infrastructure/MfaRateLimiter.java:28` | cada 10 min | barre entradas ociosas del limitador de MFA (memoria) | ❌ ninguna (sin `@SchedulerLock`, el aspecto no la ve) | ❌ | logs | crece la memoria de a poco | **B** | B: sin métrica; no vale el costo |
| `PreceptorCoverageExpiryJob` `backend/…/identity/service/PreceptorCoverageExpiryJob.java:16` | diario 06:15 | vence coberturas temporales de Preceptor | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | acceso de Preceptor que no se corta (seguridad) | **A** | regla genérica |
| `IdentityDataRetentionJob` `backend/…/identity/specialist/IdentityDataRetentionJob.java:33` | diario 03:40 | borra tokens, intentos de login y datos de identidad vencidos | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | incumple la retención de datos personales, crece la base | **A** | regla genérica |
| `BroadcastRecipientPurgeJob` `backend/…/notification/broadcast/lifecycle/specialist/BroadcastRecipientPurgeJob.java:48` | diario 03:40 | purga destinatarios de envíos masivos viejos | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | retención de datos de contacto incumplida | **B** | regla genérica |
| `BroadcastEmailDispatchJob` `backend/…/notification/broadcast/specialist/BroadcastEmailDispatchJob.java:69` | cada minuto | envía los mails masivos | ✅ estándar + propia | ❌ | Prometheus (consulta manual); sin panel | envíos masivos detenidos | **A** | regla genérica + regla sobre `scheduled_job_failures_total` |
| `BroadcastWhatsAppDispatchJob` `backend/…/notification/broadcast/specialist/BroadcastWhatsAppDispatchJob.java:53` | cada minuto | envía los WhatsApp masivos | ✅ estándar + propia | ❌ | Prometheus (consulta manual); sin panel | envíos masivos detenidos | **A** | regla genérica + regla sobre `scheduled_job_failures_total` |
| `AnnouncementEmailDispatchJob` `backend/…/notification/delivery/specialist/AnnouncementEmailDispatchJob.java:41` | cada minuto | envía por mail los avisos | ✅ estándar + propia | ❌ | Prometheus (consulta manual); sin panel | avisos que no llegan por mail | **A** | regla genérica + regla sobre `scheduled_job_failures_total` |
| `EmailDeliveryDispatchJob` `backend/…/notification/delivery/specialist/EmailDeliveryDispatchJob.java:51` | cada 10 min, 9–11 h, lun–vie | despacha mails de notificaciones planificados (franja 9–11 h) | ✅ estándar + propia | ❌ | Prometheus (consulta manual); sin panel | notificaciones, recordatorios de pago y mails operativos sin salir | **C** | regla genérica + regla sobre `scheduled_job_failures_total` + gauge de atraso |
| `EmailDeliveryStatusScheduler` `backend/…/notification/delivery/specialist/EmailDeliveryStatusScheduler.java:26` | cada 5 min | actualiza el estado de entrega de mails | ✅ estándar + propia | ❌ | Prometheus (consulta manual); sin panel | estados desactualizados, rebotes sin ver | **B** | regla genérica + regla sobre `scheduled_job_failures_total` |
| `WhatsAppDeliveryStatusScheduler` `backend/…/notification/delivery/specialist/WhatsAppDeliveryStatusScheduler.java:26` | cada 5 min | actualiza el estado de entrega de WhatsApp | ✅ estándar + propia | ❌ | Prometheus (consulta manual); sin panel | estados desactualizados | **B** | regla genérica + regla sobre `scheduled_job_failures_total` |
| `InvitationWaveDispatchJob` `backend/…/notification/invitation/specialist/InvitationWaveDispatchJob.java:56` | cada minuto | envía oleadas de invitaciones | ✅ estándar + propia | ❌ | Prometheus (consulta manual); sin panel | invitaciones que no salen | **A** | regla genérica + regla sobre `scheduled_job_failures_total` |
| `NotificationDataRetentionJob` `backend/…/notification/specialist/NotificationDataRetentionJob.java:45` | diario 03:50 | borra notificaciones y entregas vencidas | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | crece la base, retención incumplida | **B** | regla genérica |
| `PanelSyncJob` `backend/…/platform/specialist/PanelSyncJob.java:18` | cada 30 s | sincroniza con el panel de plataforma (tick de 30 s) | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | estado del instituto sin sincronizar (no verificado el alcance) | **A** | regla genérica |
| `AuditLogArchiveJob` `backend/…/shared/audit/service/AuditLogArchiveJob.java:39` | diario 03:35 | mueve auditoría vieja a la tabla de archivo | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | audit_log crece, sin pérdida de datos | **B** | regla genérica |
| `AuditLogRetentionJob` `backend/…/shared/audit/service/AuditLogRetentionJob.java:33` | diario 03:50 | borra auditoría vencida (audit_log y archivo) | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | retención legal incumplida, crece la base | **B** | regla genérica |
| `EventPublicationResubmissionJob` `backend/…/shared/event/EventPublicationResubmissionJob.java:42` | cada 5 min | reenvía publicaciones de eventos incompletas (outbox) y mueve agotadas a dead-letter | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | los 133 consumidores del outbox dejan de recuperarse | **C** | regla genérica + gauge de atraso |
| `ProcessedEffectRetentionJob` `backend/…/shared/event/service/ProcessedEffectRetentionJob.java:33` | diario 03:45 | borra efectos procesados vencidos (idempotencia de consumidores) | ✅ estándar | ❌ | Prometheus (consulta manual); sin panel | crece la tabla | **B** | regla genérica |

Rutas relativas a `backend/src/main/java/com/red_escuela/backend/`. Atraso (backlog): **ningún job lo emite**; se lista en la brecha solo para los de nivel C con cola.
Nota: `NightlyBillingJob` ejecuta `CollectionsDailySnapshotStep` (tiene `@SchedulerLock` propio pero no `@Scheduled`; publica `billing.reporting.snapshot.last_date`). `MissedBillingRunAlertJob` y `MissedMonthlyInvoiceRunAlertJob` ya vigilan la facturación, pero **si ellos mismos no corren, nadie lo nota**: son el eslabón que más necesita la regla genérica.

## 4. Lo que corre solo y no es `@Scheduled`

| Qué | Dónde | ¿Métrica? | ¿Alerta? | Se ve en | Si falla en silencio | Brecha ❌ y corrección mínima |
|---|---|---|---|---|---|---|
| **Outbox / eventos** (Spring Modulith `event_publication`, 133 `@ApplicationModuleListener`) | `shared/event/EventPublicationMetrics.java`, `EventPublicationResubmissionJob.java` | ✅ `modulith.events.incomplete`, `modulith.events.oldest.incomplete.seconds` (gauges) | ❌ | solo `log.error` si hay publicaciones incompletas más de 1 h | notificaciones, mails de identidad y efectos entre módulos quedan sin ejecutar; los agotados pasan a dead-letter sin aviso | regla sobre `modulith_events_oldest_incomplete_seconds > 3600` y sobre `modulith_events_incomplete`; panel; **métrica de dead-letter: no encontré** |
| **Mail** (Brevo, circuito `mail`) | `shared/resilience/CircuitBreaker.java` | ✅ `resilience.circuitbreaker.state/calls/rejected`, `resilience.bulkhead.rejected` | ❌ | Prometheus manual | mails no salen (verificación de cuenta, recordatorios); el health no incluye el mail a propósito | regla `resilience_circuitbreaker_state` abierto > 15 min; panel |
| **Backups** | `deploy/backup/scripts/*.sh`, cron del contenedor `backup` (`0 */4 * * *`) | ✅ `backup_last_run_success`, `backup_last_success_timestamp_seconds`, `backup_last_size_bytes` (archivo `.prom` para node-exporter) | ✅ `BackupMissing`, `BackupFailed`, `BackupMetricsAbsent` + aviso propio por `ALERT_*` | Grafana («Horas desde el último backup») | cubierto | — |
| **Prueba de restauración semanal** (domingo 05:00) y chequeo de frescura (09:30) | `deploy/backup/scripts/restore-test.sh`, `check-freshness.sh` | ❌ no encontré métrica del resultado | ❌ solo `notify` por `ALERT_*` | log del contenedor | un backup que no se puede restaurar parece sano | métrica `restore_test_last_success_timestamp_seconds` + regla > 8 días |
| **Renovación del certificado** | Caddy (automático, Let's Encrypt HTTP-01) | ❌ Caddy no expone métricas en esta configuración (no verificado) | ❌ | `docker compose logs caddy` | sitio con certificado vencido, alumnos ven error de seguridad | monitor externo con vencimiento de SSL (gratis) o chequeo `openssl` en `uptime-check` |
| **DDNS** (deSEC) | `deploy/ddns/update.sh` (bucle) | ❌ | ❌ no hay aviso ante fallo | log | la IP cambia y el dominio apunta a la anterior: sitio inaccesible desde afuera (el `uptime-check` interno no lo ve) | monitor externo; el ping de latido de `UPTIME_HEARTBEAT_URL` cubre solo si el servidor cae |
| **uptime-check** | `deploy/monitoring/uptime-check/check.sh` | n/a | ✅ aviso CAÍDA/RECUPERADO | canal `ALERT_*` | si cae la máquina no avisa nadie (documentado) | latido externo (`UPTIME_HEARTBEAT_URL`) a configurar |
| **GlitchTip** (errores) | `deploy/glitchtip/…` | n/a | ❌ sin mail, solo interfaz | túnel SSH | los errores existen pero nadie los mira | ver sección 5 |
| **Importaciones** (`dataimport`) | `backend/…/dataimport` | no hay job automático: se disparan a mano (no encontré `@Scheduled` ni `@Async` ahí) | n/a | n/a | n/a | sin brecha de scheduler |
| **Rotación / retención del audit_log** | `AuditLogArchiveJob` (03:35), `AuditLogRetentionJob` (03:50) | ✅ estándar | ❌ | — | la tabla crece | cubiertos por la regla genérica |
| **Panel de plataforma** | `PanelSyncJob` (cada 30 s) | ✅ estándar | ❌ | — | instituto sin sincronizar con el panel | cubierto por la regla genérica |

## 5. Dónde voy a ver las alertas

**La decisión del canal es del dueño; acá solo hay opciones.** Contexto: servidor propio de un instituto pequeño, sin guardia 24 h; quien mira es una o dos personas, con el celular.

| Opción | Costo | Cómo encaja con lo que ya hay | Ventajas | Riesgos |
|---|---|---|---|---|
| **A. Alertmanager → Telegram** | gratis | **ya soportado** (`ALERT_TELEGRAM_BOT_TOKEN`, `entrypoint.sh`) | push inmediato al celular, sin dependencia de mail, configuración de minutos | requiere cuenta/bot de Telegram del instituto; el token es secreto; Telegram es un tercero |
| **B. Alertmanager → mail por SMTP de Brevo** | plan gratuito de Brevo (hoy ~300 mails/día; **no verificado**, confirmar en su sitio) | el backend ya usa Brevo, pero **el entrypoint de Alertmanager no genera receptor `email_configs`** (hay que agregarlo) | llega a la casilla institucional | si el problema es el mail, la alerta no sale; se lee tarde; credenciales SMTP en el servidor |
| **C. Alertmanager → webhook** (ntfy, Discord, Slack) | gratis | ya soportado (`ALERT_WEBHOOK_URL`) | flexible | un servicio más para elegir y mantener |
| **D. Grafana alerting** | gratis | Grafana ya está, pero solo en `127.0.0.1` y duplica reglas de `alerts.yml` | UI para armar reglas | dos lugares con reglas; Grafana no se expone; se ve solo con túnel |
| **E. GlitchTip** | gratis (ya está) | errores de excepciones, sin mail (`EMAIL_BACKEND` consola) | detalle de stack traces | **no sirve para «el job no corrió»**; hoy nadie recibe aviso; habría que abrir SMTP o mirar por túnel |
| **F. Latido externo** (healthchecks.io o similar) | gratis (plan básico) | `UPTIME_HEARTBEAT_URL` ya existe | avisa si el servidor entero cae, cosa que ningún canal interno puede | no cubre jobs individuales |

**Recomendación (a decidir por el dueño): A + F, y B como respaldo opcional.** Porque (1) A ya está implementada y no requiere código; (2) los jobs fallan de a uno y de madrugada: hace falta un push, no un mail que se lea al otro día; (3) F cubre el único caso que Alertmanager no puede (se cae el servidor entero, que el propio `monitoring.md` reconoce); (4) E no detecta ausencia de corrida y D duplica reglas. Tradeoff: Telegram es un tercero ajeno al servidor; por eso el dueño puede preferir B.

## 6. Propuesta de métrica estándar y test que la obligue

**Hecho que cambia la propuesta original:** el aspecto ya existe y cubre los 47 jobs con lock. No hay que escribir un decorador nuevo: hay que **completarlo**, para no multiplicar nombres (`job_last_success_timestamp` etc. duplicaría `scheduled_job_*`). Propuesta mínima:

1. **Inicializar el gauge de última corrida al arrancar** (con el instante de arranque) para todos los `@Scheduled` con lock, así nunca falta la serie y la regla no necesita `absent()`.
2. **Publicar el intervalo esperado** `scheduled.job.expected.interval.seconds{job}` (calculado del cron o el `fixedDelay`, p. ej. con `CronExpression` de Spring). Con eso **una sola regla genérica** cubre los 47 jobs: «hace más de 2 intervalos + margen que no corre».
3. **Contador de ítems** `scheduled.job.items{job,result}` para los jobs ⚠ que atrapan por ítem, y reutilizar `ScheduledJobFailureCounter` (ya lo hacen 8 jobs de envío; ojo: `EmailDeliveryStatusScheduler` registra bajo `EmailDeliveryStatusJob`, otro nombre que su clase).
4. **Gauge de atraso opcional** `scheduled.job.backlog.seconds{job}` solo para los de nivel C con cola (mails, webhooks de Mercado Pago, reintentos de facturas, outbox).
5. **Reglas** (en `alerts.yml`, fase C): `ScheduledJobStale` (genérica), `ScheduledJobFailing` (`increase(scheduled_job_failures_total[…]) > 0`, con severidad por nivel), más las de outbox y circuito de mail de la sección 4.

**Test arquitectónico.** Ya existe `ScheduledJobCoverageTest` (exige `@SchedulerLock` en todo `@Scheduled`, con 4 excepciones declaradas). Extenderlo con:

- un test que verifique que el aspecto **cubre** todo `@Scheduled` con lock (si alguien cambia el pointcut y deja jobs afuera, falla);
- un test de contexto que invoque cada job por su proxy con un colaborador que falle y compruebe que existen las tres métricas;
- exigir que las excepciones a la regla tengan un motivo escrito en el propio test y que la lista no crezca sin pasar por revisión;
- una regla de revisión (no automatizable de forma confiable por ArchUnit): un `catch` dentro de un job debe incrementar `scheduled.job.items` o relanzar.

## 7. Plan de implementación (fase C) en paquetes chicos

Cada paquete ≤100k tokens; ninguno comparte archivos con otro que corra en paralelo.

| # | Paquete | Archivos que toca | Depende de | Riesgo |
|---|---|---|---|---|
| C1 | Aspecto completo: gauge inicializado, intervalo esperado, contador de ítems, tests | `backend/…/shared/scheduling/*` y sus tests | — | bajo (código nuevo y aislado; ojo cardinalidad: 47 jobs) |
| C2 | Reglas genéricas de jobs + sección en `monitoring.md` + `promtool check rules` | `deploy/monitoring/prometheus/alerts.yml`, `docs/deploy/monitoring.md` | C1 (nombres de métricas) | bajo; riesgo de falsos positivos tras reinicio si C1 no está |
| C3 | Reglas de outbox y circuito de mail | `alerts.yml` | C2 (mismo archivo: **en serie**) | bajo |
| C4 | Panel «Jobs y colas» en Grafana | `deploy/monitoring/grafana/dashboards/overview.json` | C1 | bajo |
| C5 | Contador de ítems en los 7 jobs ⚠ (y revisar si reintentan) | clases de `academicstructure`, `enrollment`, `evaluation`, `billing/note` | C1 | **medio**: toca lógica de negocio; PRs por módulo |
| C6 | Backups y certificado: métrica de restore-test, chequeo de vencimiento de certificado, aviso de DDNS | `deploy/backup/scripts/*`, `deploy/monitoring/uptime-check/*`, `deploy/ddns/update.sh` | — (paralelo a C1) | medio: scripts de servidor, difíciles de probar sin Docker real |
| C7 | Gauges de atraso de los jobs C con cola | clases de mail, Mercado Pago y facturación | C1 | medio |
| C8 | Test arquitectónico extendido | `ScheduledJobCoverageTest` y afines | C1, C5 | bajo |
| C9 | Canal elegido en Alertmanager (receptor, variables, doc) | `deploy/monitoring/alertmanager/entrypoint.sh`, `deploy/.env.example`, `docker-compose.monitoring.yml` | **decisión D1** | bajo/medio |
| D | Prueba de cada alerta simulando la falla | runbook en `docs/deploy/` | C2–C9 | requiere servidor; ventana del dueño |

Orden sugerido: C1 → (C2, C4, C6 en paralelo) → C3 → C5, C7 → C8 → C9 → D.

## 8. Decisiones del dueño

**D1. Canal de aviso.**
- *Contexto:* hoy ninguna alerta de jobs existe y Alertmanager solo envía a webhook o Telegram.
- *Pregunta:* ¿por dónde quiere recibir los avisos?
- *Opciones:* A Telegram; B mail por Brevo; A + B; C webhook (ntfy/Discord); solo mirar Grafana a mano.
- *Recomiendo A + latido externo (F)* porque A ya está implementado (`entrypoint.sh`), llega al celular de madrugada, y el latido cubre la caída del servidor.
- *Mientras tanto:* nada se activa; las reglas de C2 se escriben pero el canal queda vacío (Alertmanager sin receptor real).

**D2. ¿El perfil `monitoring` es obligatorio en producción?**
- *Contexto:* es opcional; sin él no hay Prometheus ni alertas de ningún tipo.
- *Pregunta:* ¿se exige levantarlo en el servidor real?
- *Opciones:* obligatorio; opcional como hoy.
- *Recomiendo obligatorio* porque todo E59 depende de él y el costo es 3 contenedores (recursos no medidos en este informe).
- *Mientras tanto:* queda opcional y la doc lo marca como requisito de E59.

**D3. Horario y severidad.**
- *Contexto:* hay jobs de madrugada; un aviso a las 03:00 no se atiende.
- *Pregunta:* ¿qué se avisa al instante y qué se junta en un resumen matutino?
- *Opciones:* C y seguridad al instante, resto en resumen diario; todo al instante.
- *Recomiendo lo primero* porque los 10 jobs C son los de plata y envíos (tabla de la sección 3) y el resto es limpieza.
- *Mientras tanto:* severidad `critical` para nivel C y `warning` para el resto, sin silenciar horarios.

**D4. GlitchTip con mail.**
- *Contexto:* hoy no envía mails; los errores solo se ven por túnel SSH.
- *Pregunta:* ¿se habilita SMTP (Brevo) en GlitchTip?
- *Opciones:* sí; no, solo túnel.
- *Recomiendo no por ahora* porque no detecta jobs que no corren y los avisos de errores del backend ya llegan por métricas; revisar si el volumen lo pide.
- *Mientras tanto:* sigue sin mail.

**D5. Certificado y DDNS.**
- *Contexto:* ni la renovación de Let's Encrypt ni el DDNS tienen aviso.
- *Pregunta:* ¿se contrata un monitor externo gratuito (UptimeRobot, Better Stack) con aviso de vencimiento de SSL?
- *Opciones:* monitor externo; chequeo propio dentro del servidor; nada.
- *Recomiendo monitor externo* porque el propio `monitoring.md` ya lo recomienda y es lo único que ve el sitio como lo ve un alumno.
- *Mientras tanto:* nada; queda como riesgo anotado.

## 9. Qué no pude verificar

- **Nada se ejecutó**: no corrí el backend ni Prometheus; los nombres Prometheus de la sección 2 salen de la convención de Micrometer, no de `/actuator/prometheus`.
- Si la métrica de última corrida se actualiza cuando ShedLock no obtiene el lock (orden aspecto vs. ShedLock): con una sola instancia no importa; no revisé el orden.
- La lógica de los `catch` de los 7 jobs ⚠ (solo conté ocurrencias) y si los 8 jobs de envío registran fallos con el mismo nombre que su clase.
- Que Sentry/GlitchTip reciba los `log.error` de los jobs: no encontré la integración; puede estar configurada por fuera.
- Que Caddy no exponga métricas del certificado; ausencia de métrica de dead-letter del outbox; que `dataimport` no tenga ejecución automática (solo busqué `@Scheduled` y `@Async`).
- Costos y límites de Brevo, Telegram y healthchecks: de memoria, confirmar antes de decidir.
- El dashboard `overview.json` lo leí por sus títulos y expresiones; no lo abrí en Grafana.
