# ADR 0003 — Eventos entre módulos con Transactional Outbox, sin broker externo

> Verificado: 2026-10-31, commit `cd1ede80`. Actualizado el 2026-12-19 con el job de reenvío, el dead-letter y su replay manual (E58 P1).

- **Estado:** aceptado (decisión tomada antes de este ADR; se implementó en la Fase M1 de la Épica 18; la fecha exacta de la decisión no está registrada en las fuentes)
- **Referencia:** ADR 0002 (los eventos son una de las tres superficies de un módulo).

## Por qué

Los módulos inferiores no pueden llamar hacia arriba y los efectos externos (mails, notificaciones) no deben perderse si el proceso cae después del commit. Se decidió no introducir un broker externo (Kafka, RabbitMQ): hay una sola aplicación por instituto y una sola base, y un broker sumaría infraestructura que operar en cada despliegue.

## Decisión

- Los eventos de dominio se publican con el **Event Publication Registry** de Spring Modulith (`spring-modulith-starter-jdbc`). El evento queda guardado en la tabla `event_publication` (migración V90) en la misma transacción que el cambio de negocio y se entrega después del commit, con reintento.
- Los consumidores usan `@ApplicationModuleListener` (asíncrono, transaccional, después del commit). Hoy lo usan los listeners del módulo `notification` (billing, comunicados, asistencia, avisos de cobranza, notas de crédito) y el envío de mails de `identity`.
- Configuración en `backend/src/main/resources/application.properties`: `spring.modulith.events.republish-outstanding-events-on-restart=true` (los eventos pendientes se reenvían al arrancar) y `spring.modulith.events.completion-mode=delete` (los completados se borran).
- **Job de reenvío** (`EventPublicationResubmissionJob`, cada 5 minutos, con ShedLock): cuenta un intento por corrida en `event_publication_attempt` (V171) para cada publicación incompleta con más de 5 minutos, reenvía las incompletas y borra los contadores de las completadas. Los intentos con el circuito de mail abierto no se cuentan para los listeners de mail. Si una publicación lleva más de 1 hora incompleta, loguea un error.
- **Dead-letter**: al llegar a `app.event-publication.resubmission.max-attempts` (100) intentos, `EventPublicationAttemptLedger` mueve la publicación a `event_publication_dead_letter` (V171) y deja de reintentarla. Hasta E58 P1 nadie la reenviaba ni había alerta.
- **Replay manual** (E58 P1, decisión del dueño del 2026-12-19, Q2): `GET /platform/event-dead-letters` lista las filas y `POST /platform/event-dead-letters/{publicationId}/replay` con `reason` de 5 a 500 caracteres devuelve la fila a `event_publication` con sus intentos en cero, para que el job la reenvíe en la corrida siguiente, y registra `EVENT_DEAD_LETTER_REPLAYED` en `audit_log`. Solo el administrador de plataforma (`/platform/**`): el Director no tiene acceso a esa ruta. No hay reenvío automático ni masivo.
- **Métrica y alerta**: el gauge `modulith.events.dead.letter` (`modulith_events_dead_letter` en Prometheus) cuenta las filas del dead-letter y la regla `EventDeadLetterNotEmpty` de `deploy/monitoring/prometheus/alerts.yml` salta con más de 0 durante 5 minutos. Junto con `modulith.events.incomplete` y `modulith.events.oldest.incomplete.seconds` cubre los eventos pendientes.
- Los eventos llevan ids y valores planos, nunca entidades (regla de ArchUnit `domainEventsCarryNoEntities`).
- Un `TaskDecorator` copia el MDC del hilo del request al hilo del listener (patrón Decorator).

## Consecuencias

- Entrega al menos una vez: los listeners deben ser idempotentes.
- Un evento en dead-letter es un efecto de negocio que no ocurrió (por ejemplo un mail o una notificación): hay que entender la causa antes de reenviar, porque si el listener sigue fallando (o si el tipo del evento fue renombrado, como en V527) la fila vuelve al dead-letter tras otros 100 intentos.
- Sin broker: no hay consumo desde otros procesos; si algún día hiciera falta, el registro de eventos es el punto donde se conectaría un publicador externo.

## Falta confirmar

- Fecha de la decisión original y quién la tomó (solo consta como "decisión ya tomada" en la Fase M1 del vault).
- Política de caché: la nota de memoria del proyecto dice "caché solo si hay medición"; no hay fuente en el vault, por eso no se incluye como decisión acá.
