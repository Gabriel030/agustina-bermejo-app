# E41 — Comunicación: mensajería interna y seguimiento de entrega por email

Estado: **spec para revisión del dueño** (no hay código nuevo). Issue [#1952](https://github.com/Gabriel030/agustina-bermejo-app/issues/1952). Sesión `sess-specs`, 21-dic-2026. Relevado contra `origin/develop` (`64766da66`). El issue y el comentario del 11-dic ya traían criterios, opciones técnicas y decisiones; esta spec las pone al día con lo que se mergeó desde entonces y define el resto.

## 1. Qué hay hoy (verificado)

- **C (seguimiento de correo): ya está hecho en gran parte.**
  - `5450fe580` (#2048): seguimiento de entrega de Brevo por **consulta periódica** (job cada 5 min, `BrevoEmailDeliveryEventFeed`), sin webhook y sin migración: la instalación objetivo es un servidor local sin entrada desde internet (decisión técnica del 11-dic).
  - `61a72c1af` (#2057) y `245ca399a` (#2117): estado de entrega por destinatario en el detalle de la difusión (E41-C2) y su documentación (`docs/context/backend.md:476`).
  - `DeliveryStatus` ya contiene `QUEUED, SENT, SENT_SIMULATED, DELIVERED, READ, SUPPRESSED, DEFERRED, DISCARDED, FAILED`; `EmailDeliveryEventType` conoce rebotes.
  - **Pendiente de C:** C3 («omitir direcciones con rebote duro en envíos siguientes e informarlo», CA-19) y la **columna «Entrega» con su mockup** en la pantalla de la difusión (CA-16, CA-21): no hay evidencia de que el front la consuma (a verificar al planificar).
- **A, B, D, E (chat): nada.** `git grep -il "SseEmitter\|WebSocket\|conversation" -- backend/src/main/java` sin resultados; no hay rutas de mensajes ni bandeja; sigue habiendo solo avisos (con lectura confirmada) y difusiones (`announcement/`, `notification/`).
- **Módulos prendibles por instituto:** `FeatureCode` hoy tiene `BILLING, FISCAL_INVOICING, ANALYTICS, PAYMENT_METHOD_*, BILLING_NOTIFICATIONS, EXTERNAL_BILLING, CRM`. **El chat requiere un `FeatureCode.CHAT`** (y, si Q1 = a, un interruptor interno para el chat entre alumnos); no está.
- Último Flyway en `origin/develop`: V673.

## 2. Solapamientos

- **E68 / E67 (plataforma y feedback):** la «mensajería instancia→central» de E68 (`type=FEEDBACK`, buzón idempotente) es un canal **técnico** entre instalación y central, no el chat de personas. No se reusa ni se toca; se declara para que nadie confunda las dos «mensajerías».
- **E37 (aula):** deja la mensajería del aula afuera; E41 tampoco la cubre. Sin conflicto.
- **E38-D (legajo):** el bloque de comunicaciones de la ficha necesita el registro por destinatario; ya existe para difusiones (C2). D usa ese registro y lo extiende con mensajes de chat cuando A exista.
- **E42 (asistencia y libro de temas):** puede querer «avisar al alumno de una inasistencia»; sigue siendo aviso, no chat. Sin cambios.
- **E40 (embudo):** los correos a prospectos usan difusiones; C aplica por igual.
- **E56 / ADR 0005 (módulos por instituto):** la regla CA-31/32 (apagado = inexistente, sin borrar datos) sigue el patrón de `FeatureCode` + `FeatureSnapshot`.
- **E65 / E61 (identidad):** SSE necesita revalidar el token al reconectar (CA-11); coordinar con quien toque la validación de sesión.

## 3. Rebanadas

| Rebanada | Entrega | Tamaño | Migración estimada | Pantalla / mockup |
|---|---|---|---|---|
| S1 (C3) | Rebote duro: tabla de direcciones suprimidas, el envío las omite y las informa (CA-19), retención de eventos 12 meses (Q3) | ≤70k | 1 | Sin pantalla propia |
| S2 (C front) | Columna «Entrega» con filtro por estado y contadores en la difusión (CA-16, 20, 21) | ≤60k | 0 | **Mockup** |
| S3 (A-base) | Módulo `FeatureCode.CHAT`; modelo de conversaciones y mensajes (id creciente por conversación, clave de idempotencia), leído/no leído, API por polling corto como degradación, permisos de «quién puede escribir a quién» | ≤100k | 2–3 (conversación, mensaje, participante, ajustes) + permisos | Sin pantalla |
| S4 (A-vivo) | Aviso en vivo por **SSE** sobre S3 (Q1: opción 2 del comentario del 11-dic), `Last-Event-ID`, cierre al perder permiso; ajuste de Caddy (`flush_interval -1`, sin `encode` en `text/event-stream`) | ≤100k | 0 | Sin pantalla |
| S5 (A-front) | Lista de chats y conversación, celular primero; «Leído», «no enviado, reintentar», aviso sin conexión | ≤100k | 0 | **Mockup** |
| S6 (adjuntos) | Adjuntos con tope y firma real del archivo (Q7) | ≤70k | 1 | Dentro del mockup de S5 |
| S7 (B) | Hilo por comisión, distinto de «Enviar aviso» | ≤80k | 0–1 | **Mockup** |
| S8 (D) | Línea de tiempo unificada en la ficha (depende de E38) | ≤60k | 0 | Con E38 |
| S9 (E) | Chat entre alumnos: interruptor, bloqueo, denuncia, moderación | ≤100k | 1–2 | **Mockup**; solo si Q8 lo habilita |
| S10 | Configuración: horario de atención, «solo respuestas», interruptor entre alumnos | ≤60k | 0–1 | **Mockup** (en E48 si existe) |

Orden recomendado: S1 → S2 en paralelo con S3 → S4 → S5 → S6 → S7 → S10 → S8 → S9. Total estimado: 6–9 migraciones. Prioridad frente a el resto de la serie: DC-51 deja estas funciones después de gestión y facturación.

## 4. Criterios de aceptación (Given-When-Then)

Rigen CA-1 a CA-32 del issue #1952 por rebanada (S1: CA-19, 20; S2: CA-16, 20, 21; S3+S4+S5: CA-1 a 11 y CA-24 a 26; S7: CA-12 a 15; S8: CA-22, 23; S9: CA-27 a 30; módulo: CA-31, 32; CA-17 y 18 del evento repetido y del aviso sin credencial **no aplican** porque C es por consulta periódica, no webhook). Se agregan:

- **CA-33** Dado el correo con rebote duro, cuando se arma el siguiente envío, entonces la dirección se omite, el resumen de la difusión dice cuántas se omitieron y por qué, y el estado de ese destinatario es `SUPPRESSED` con motivo en castellano.
- **CA-34** Dado el chat con S3 sin S4 (SSE caído o desactivado), cuando una persona manda un mensaje, entonces el otro lo ve a más tardar en el siguiente ciclo de consulta corta (≤10 s) y no se pierde ni se duplica.
- **CA-35** Dado un usuario con dos pestañas abiertas, cuando abre la conversación en una, entonces el contador de no leídos baja en las dos.
- **CA-36** Dado el módulo CHAT apagado para el instituto, cuando se llama a `/conversations`, entonces responde como inexistente (igual que CA-31) y la tabla de mensajes no se toca.
- **CA-37** Dados 200 usuarios conectados simultáneamente, cuando se envía un mensaje, entonces la latencia p95 de entrega por SSE es ≤3 s en la prueba de carga de S4 (se mide antes de mergear; CA-7).
- **CA-38** Dado un menor de 18 años, cuando el chat entre alumnos está prendido, entonces el comportamiento sigue Q8 (por defecto: no puede iniciar ni recibir chats de otros alumnos).

## 5. Pantallas y mockups

Mockup obligatorio (Artifact, `mockup-direccion-b`, `ux-advisor`, aprobación de Gabriel): lista/conversación (S5), columna de entrega (S2), hilo de comisión (S7), configuración (S10) y, si se hace, moderación (S9). Pantallas hermanas: `features/announcements` (avisos y lectura confirmada), el detalle de la difusión, `features/notifications`. Componentes: `DataTable` para la columna de entrega, `EmptyState`, `PageHeader`; la conversación es un componente nuevo (se registra en `docs/context/components.md`). Móvil 390 px y PWA primero para el alumno.

## 6. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| Q1 | (a) SSE + POST con consulta corta de respaldo | Recomendada |
| Q2 | (a) No se mide si abrieron el correo: solo entregado o rebotado | Recomendada |
| Q3 | (a) Retención: vínculo y 5 años, eventos de correo 12 meses (validar con abogado) | Recomendada |
| Q4 | (a) Dirección lee conversaciones solo con motivo registrado y auditado | Gabriel |
| Q5 | (a) Avisos y mensajes de comisión separados | Recomendada |
| Q6 | (b) Quien entra o sale de una comisión ve solo su período | Recomendada |
| Q7 | (c) Sin adjuntos al principio; PDF e imágenes de 5 MB después | Recomendada |
| Q8 | (b) Los menores de 18 no chatean con alumnos; el chat entre alumnos tiene su propio interruptor | Gabriel |
| Q9 | (a) El chat es un módulo (`FeatureCode.CHAT`) que se prende por instituto | Gabriel |
| Q10 | (a) Entra después de las épicas de gestión académica (DC-51) | Recomendada |

## 7. Observabilidad y seguridad

Cada conexión SSE y cada mensaje con métrica (`chat_messages_sent`, `chat_sse_connections`) con enum local de tags; los eventos de entrega de correo se retienen según Q3; el contenido de los mensajes nunca va a logs ni a Sentry; el acceso de Dirección con motivo se audita (quién, cuándo, motivo); adjuntos con tipo real por firma (`UploadedFileSignature`) y nombre generado.
