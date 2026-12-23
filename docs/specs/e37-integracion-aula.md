# E37 — Integración app de gestión ↔ aula (SIS ↔ LMS)

Estado: **spec para revisión del dueño** (no hay código). Issue [#1949](https://github.com/Gabriel030/agustina-bermejo-app/issues/1949). Sesión `sess-specs`, 21-dic-2026. Relevado contra `origin/develop` (`64766da66`). Esta spec reordena y actualiza el cuerpo del issue, que ya traía contexto, rebanadas y decisiones; lo nuevo de acá está en las secciones 1 (cambios desde el 10-dic), 2 (solapamientos) y 6 (preguntas).

## 1. Qué cambió desde el issue (10-dic) y qué se verificó hoy

- **Facturación ya no está congelada.** DC-51 (11-dic, `docs/cell/decisions.md:88`) reemplaza a DC-01 en billing. El criterio «sin billing no hay mora» sigue valiendo, pero solo porque billing es un add-on (ADR 0005): con el módulo apagado el estado de pago se informa `UNKNOWN`. Con billing encendido, la mora es real y D/G la usan. DC-51 además pone el aula **después** de la gestión académica y el motor de facturación: el orden de entrega (Q7) importa.
- DC-50 (10-dic, `decisions.md:87`) está mergeado: el reparto app = personas, matrícula y cobros / aula = aprendizaje ya es decisión registrada, no propuesta.
- `git grep -il moodle -- backend frontend contracts` sigue sin resultados: no hay nada de integración.
- No existe `service_client` ni autenticación de máquina para terceros. Lo más parecido es la credencial por instituto del panel (`platform/infrastructure/PanelHeartbeatClient.java`, `platform/controller/InstituteSyncController.java`, cabecera `X-Institute-Credential`): es **instancia → central**, no sirve para un tercero que lee datos del instituto.
- Siguen existiendo los eventos que D traduce: `ProgramApplicationApprovedEvent`, `SubjectSectionChangedEvent`, `GradesPublishedEvent`, `AttendanceStatusChangedEvent`; `ProgramEnrollmentConfirmedEvent` **no existe** (D lo agrega o lo deriva).
- Reusables: `GetEnrollmentPaymentStandingUseCase` (billing/collections), `KeyedRateLimiter` (shared/ratelimit), `MpWebhookSignatureVerifier` como precedente de verificación de firma.
- ADR: el último es 0008; el contrato de A llevaría el próximo libre (se confirma con `ls docs/adr` al implementar).
- Último Flyway en `origin/develop`: V673. Las migraciones de abajo son **estimadas**; el número real sale de `scripts/next-migration.sh` y de #2535.

## 2. Solapamientos con otras épicas

- **E68 (backoffice de plataforma):** E68 ya resolvió el patrón «la instancia llama a la central con credencial propia, HTTPS, sin puertos entrantes». E37 es el sentido inverso: un tercero (el aula) llama al instituto y el instituto llama al aula. **No reusar** `X-Institute-Credential`; sí reusar el criterio (secreto solo como hash, rotación con ventana, tope por IP/cliente). Sin conflicto de archivos: E37 toca `identity/serviceclient/` y `notification/aulasync/`, E68 `platform/`.
- **E65 (passkeys) y E61 (identidad):** la rebanada F (SSO, el aula como cliente OIDC de la app) toca `identity/` y `SecurityConfig`, los mismos archivos que E65. F queda **propuesta y al final de la cola**; si Q4 = (a) conviene que entre después de E65 para no pelear `SecurityConfig`.
- **E42 (asistencia, libro de temas):** E trae asistencia a clase en vivo desde el aula como **propuesta**. No debe escribir en `attendance` oficial: la confirma el docente con la pantalla de E42, no con una nueva. Hay que coordinar que la propuesta se pueda mostrar en esa pantalla (Q9).
- **E49 (circuito de publicación de notas):** E37-E deja las notas del aula como propuesta; quien las vuelve oficiales es el circuito de E49 (autorización y bandeja). Sin E49 la «pantalla para aceptar propuestas» de Q8 sería una pantalla paralela. Recomendación: E37-E espera a E49 para el lado docente.
- **E57 / E58 (CRM de cobranza, reversas):** la mora que viaja al aula sale de las reglas existentes (`EnrollmentSuspensionRule`, `ReminderSuspensionRule`); E37 solo **lee** el estado, no agrega reglas ni toca los comandos de cobranza de E57-F. Si E58 reversa una suspensión, el aviso de «regularizado» debe salir también (CA-19).
- **E40 y E64:** sin solapamiento funcional. E64 (cohortes y resoluciones) puede cambiar qué es una «comisión» estable; el id estable de A debe ser el de la sección de la app, no uno derivado de la resolución.

## 3. Alcance y rebanadas

A (contrato) → B (credencial de sistema) → C (lectura en bloque), D (avisos salientes), E (resultados desde el aula) en paralelo → G (pantalla de sincronización, depende de D). F (SSO) independiente y propuesta. H1–H5 viven en `Gabriel030/aula-fundacion` y no se implementan acá. Fuera de alcance: cobros o Mercado Pago en el aula, publicar notas oficiales solas, cambios en billing y sus permisos, código del aula, LTI/xAPI, varios institutos en una instalación.

| Rebanada | Entrega | Tamaño | Migración estimada | Pantalla |
|---|---|---|---|---|
| S1 (A) | `docs/integrations/aula-contract.md`, ADR, paths nuevos en `contracts/openapi.json` (`x-internal-integration`) | ≤60k | — | — |
| S2 (B) | Cliente de servicio: token opaco con hash, scopes, rotación, revocación, auditoría, tope por cliente | ≤90k | 1 (`service_client`) | — |
| S3 (C) | `/integration/sections/{kind}/{id}/enrollments`, `/integration/payment-standing` (lote), `/integration/sections?updatedSince` | ≤80k | — | — |
| S4 (D) | `AulaEventPublisher`, tabla `outbound_event`, HMAC-SHA256, reintentos con backoff, `FAILED` reintentable | ≤100k | 1 (`outbound_event`) | — |
| S5 (E) | `POST /integration/results` idempotente; guarda `aula_result` como propuesta | ≤90k | 1 (`aula_result`) | — |
| S6 (G) | «Sincronización con el aula»: lista, filtros, «Reintentar»; permiso `integration.manage_sync` | ≤80k | 1 (permiso) | **Sí, necesita mockup** |
| S7 (F) | Proveedor OIDC mínimo (PROPUESTA; solo si Q4 = a) | ≤90k | 0–1 | No |

Total estimado: 4–5 migraciones. Los detalles de archivos permitidos, fuera de alcance y comandos de verificación por rebanada están en el issue #1949 («Notas técnicas por rebanada») y siguen vigentes; esta spec no los duplica.

## 4. Criterios de aceptación (Given-When-Then)

Se conservan CA-1 a CA-31 del issue, agrupados por rebanada (S1: CA-1 a 3; S2: 4 a 8; S3: 9 a 13; S4: 14 a 19; S7: 24 a 26; S5: 20 a 23; S6: 27 a 31). Se **agregan** los siguientes, que el issue no cubría:

- **CA-32** Dado billing apagado, cuando el aula pide el estado de pago de un lote, entonces cada ítem vuelve `UNKNOWN` y la respuesta es 200, nunca `UP_TO_DATE`.
- **CA-33** Dado un alumno con dos inscripciones (carrera y curso), cuando se pide su estado en lote, entonces cada `enrollmentId` responde por separado.
- **CA-34** Dado un envío de resultados con asistencia, cuando llega, entonces no modifica ningún registro oficial de `attendance` ni dispara `AttendanceStatusChangedEvent`.
- **CA-35** Dado el panel «Sincronización con el aula» abierto por Administrativo, cuando el secreto o el destino están sin configurar, entonces muestra el aviso «Integración sin configurar» y no una lista vacía engañosa.
- **CA-36** Dado un evento saliente con la tabla `outbound_event` llena de pendientes, cuando se reinicia la app, entonces se retoman en orden por `next_attempt_at` sin duplicar el `eventId`.

## 5. Pantallas y mockups

Solo S6 (y S5-docente si Q8 = (a), ver E49). Pasa por `mockup-direccion-b`, `ux-advisor` y aprobación de Gabriel antes de codificar. Estructura sugerida: pantalla hermana de «Reintentos» de billing o del panel de E68, con `DataTable`, `EmptyState`, filtro segmentado por estado y `StickyActionBar` móvil a 390 px.

## 6. Preguntas abiertas para Gabriel

Se conservan las 8 decisiones del issue (con su recomendación) numeradas y se suman dos.

| # | Pregunta | Opciones | Recomendación | Frena |
|---|---|---|---|---|
| Q1 | ¿Qué es una comisión en el aula? | (a) un curso por comisión; (b) un curso por materia con un grupo por comisión | (a): matrícula, notas y asistencia son por comisión | S1–S5 |
| Q2 | ¿Qué le pasa en el aula a quien está en mora y desde cuándo? | (a) no ve el curso; (b) ve contenidos pero no entrega ni rinde; (c) no entra | (b), con los plazos de suspensión de la app | S4, S6 |
| Q3 | ¿Quién crea los usuarios del aula? | (a) la app al confirmar la matrícula; (b) el alumno se registra y se vincula | (a) | S1, S4 |
| Q4 | ¿Cómo entra la gente al aula? | (a) con la cuenta de la app (OIDC); (b) Google en las dos; (c) dos claves | (b) si todos usan Google; (a) a largo plazo | S7 |
| Q5 | ¿Las notas del aula son oficiales? | (a) se publican solas; (b) propuesta hasta que el docente publique | (b) | S5 |
| Q6 | ¿Un aula por instituto? | (a) una por instalación; (b) compartida | (a) | S1, S2 |
| Q7 | Orden de entrega frente a DC-51 (el aula va después de gestión y facturación) | (a) app→aula primero, después aula→app; (b) todo junto; (c) diferir toda la épica | (a), recién cuando E41–E49 prioritarios estén | S2–S5 |
| Q8 | ¿La pantalla docente para aceptar propuestas de notas? | (a) rebanada nueva con S5; (b) reusar la bandeja de E49 | (b): evita dos circuitos de aprobación | S5 |
| Q9 | ¿La asistencia del aula (clase en vivo) entra solo como propuesta visible en la pantalla de E42, o se descarta en esta épica? | (a) propuesta; (b) fuera de alcance | (a), con CA-34 | S5 |
| Q10 | ¿Quién administra el secreto y el destino del aula? | (a) variable de entorno por instalación; (b) pantalla de configuración (cae en E48) | (a) hasta que E48 exista | S4, S6 |

Si Q1 o Q3 bloquean toda la spec: con (a) en ambas se puede arrancar S1 hoy; con (b) hay que agregar un paso de vinculación (alta del usuario Moodle desde el alumno) que hoy no está en ninguna rebanada y suma ≈80k tokens.

## 7. Observabilidad y seguridad (resumen)

Auditoría por llamada (cliente, ruta, resultado) sin secreto; el secreto solo existe como hash irreversible; las firmas salientes usan HMAC-SHA256 con `X-Event-Id`, `X-Event-Timestamp`, `X-Signature`; métricas Micrometer de entregas (`aula_sync_delivered`, `_failed`, `_pending`) con enum local de tags; datos personales limitados a los del contrato S1; nunca tokens en logs.
