# E46 — Tope de deuda para inscribirse a mesas de examen

Estado: **spec para revisión del dueño** (no hay código nuevo). Toca **plata** (política de deuda de billing): lo que se implemente queda abierto y verde para revisión de Gabriel. Issue [#1959](https://github.com/Gabriel030/agustina-bermejo-app/issues/1959). Sesión `sess-specs`, 21-dic-2026. Relevado contra `origin/develop` (`64766da66`). **Hallazgo principal: A y C del issue ya están implementadas y con decisiones registradas; lo que queda es la rebanada B (aviso previo) y tres puntos que el dueño dejó fuera «por ahora» en D-551.**

## 1. Estado real (verificado)

| Pieza del issue | Estado | Evidencia |
|---|---|---|
| A. Bloqueo con tope configurable | **Hecho** (backend y front) | `90facf0df` (#1994), `b6b514e21` (#2022), `ec39b539d` (#2024); decisiones D-548 y D-549; `DebtBlockSettingRequest/Response`, `Subject.java` y `SubjectDebtBlockFields.jsx` (por materia: regla general / tope propio / nunca bloquea) |
| C. Excepciones (habilitaciones) | **Hecho**, con una decisión que reemplaza a la del issue | `237a59bcb` (#2032) lista quién otorgó y revocó; D-550 (hasta revocar) fue reemplazada por **D-559** (`9a954c934`, #2105): vencen con el período (`termId`, `expiresAt`), las aprueba el Director, job diario las marca vencidas |
| Inscripción a cursos con pago | **Hecho** | `af75c2844` (#2033), D-552 y D-553 |
| B. Aviso previo al alumno y botón deshabilitado | **No hecho, diferido por decisión** | D-551 (`decision-registry.md:527`): «fuera de alcance por ahora: aviso previo, tope por monto y quién ve los montos al rechazar» |
| Tope por monto | **No hecho, diferido** (D-551); el tope es una **cantidad de documentos vencidos** (D-549) | — |

Último Flyway en `origin/develop`: V673. Regla vigente (D-548): solo con facturación en modo `FULL`; con apagada o en solo registro nunca bloquea; por defecto, hay que no tener nada vencido (regla general con tope 0), una por contexto (materias y mesas finales); se aplica igual si anota el alumno o el personal; no quita inscripciones ya hechas. Un comprobante de transferencia en revisión **no** destraba (D-549).

## 2. Solapamientos

- **E47 (reglas configurables de materias y mesas, #1960):** comparte el asistente y la configuración por materia; E47 agregará más «condiciones para rendir» y ya hay un bloque `SubjectDebtBlockFields` en el mismo asistente. El aviso previo de B debe poder mostrar **cualquier** motivo de bloqueo de inscripción (deuda, correlativas, documentación), no solo deuda: se coordina un único «motivo de bloqueo» estructurado, para no hacer dos avisos.
- **E38 (legajo digital):** su cabecera muestra deuda vencida y documentación pendiente; B y la cabecera deben leer el mismo cálculo de deuda (`StudentDebtSummariesQuery` / el guard de E46), no dos.
- **E57-F (CRM de cobranza) y E58 (reversas):** la deuda que cuenta es la misma que ve la cobranza; una anulación (E58) que deja de ser deuda destraba sola al alumno. Verificar que el aviso previo se recalcule al abrir.
- **E48 (centro de configuración):** la regla general (Dirección) es configuración del instituto; E48 la enlaza, no la duplica.
- **E44 (reglas comerciales):** los descuentos cambian el monto vencido, no su carácter de vencido; sin solapamiento funcional.
- **E64:** las habilitaciones por período usan el `termId` vigente; si E64 cambia el calendario de períodos, `expiresAt` se recalcula de la fecha de fin del período, no se guarda copiada.

## 3. Rebanadas

| Rebanada | Entrega | Tamaño | Migración estimada | Pantalla / mockup |
|---|---|---|---|---|
| S1 (B backend) | `GET /me/exam-boards/registration-eligibility` o campo equivalente: dice si el alumno puede anotarse y, si no, el motivo estructurado (`DEBT`, más los que ya valida `ExamBoardRegistrationManager`), cantidad de documentos vencidos y vencimiento de una excepción si la hay | ≤80k | 0 | — |
| S2 (B front) | Aviso en la pantalla de mesas del alumno, botón de inscripción deshabilitado con explicación y acceso a Pagos (CA-10, 11, 13) | ≤80k | 0 | **Mockup** |
| S3 (visibilidad) | Qué ve el Preceptor al rechazar: «No puede inscribirse por deuda pendiente» sin cantidades (CA-13) | ≤50k | 0 | Ajuste de mensajes; sin pantalla nueva |
| S4 (opcional, Q2) | Tope por monto en pesos además de por cantidad (decisión nueva en el registro) | ≤90k | 1 | **Mockup** (campo en el alta de regla) |
| S5 (verificación) | Pruebas de los CA del issue que no tienen test evidente (CA-5, CA-7, CA-8, CA-12) | ≤40k | 0 | — |

S1 → S2; S3 y S5 independientes. Total: 0–1 migración.

## 4. Criterios de aceptación (Given-When-Then)

Rigen CA-1 a CA-9 (A) y CA-14 a CA-18 (C) del issue en lo que D-548, D-549 y D-559 no modifican; donde difieren, **vale el registro**: CA-12 (comprobante en revisión) es «no destraba» (D-549) y CA-14/16/18 se leen con la vigencia por período (D-559). Para B, se reformulan y agregan:

- **CA-10'** Dado un alumno bloqueado por deuda, cuando abre las mesas, entonces ve el aviso «No podés anotarte: tenés N comprobantes vencidos» con un acceso a Pagos, el botón deshabilitado con el motivo, y un alumno sin deuda no ve ningún aviso extra.
- **CA-11'** Dado que regulariza (pago acreditado), cuando vuelve a la pantalla, entonces puede anotarse sin intervención de nadie.
- **CA-13'** Dado un Preceptor que anota a un alumno bloqueado, cuando recibe el rechazo, entonces ve «No puede inscribirse por deuda pendiente» y a quién derivarlo, sin cantidades ni importes.
- **CA-19** Dada una excepción vigente en el período de la mesa, cuando el alumno abre mesas de **otro** período, entonces ve el bloqueo normal y no el de la excepción.
- **CA-20** Dado un alumno con un comprobante de transferencia subido y sin revisar, cuando abre mesas, entonces el aviso dice «Tu pago está en revisión: se destraba cuando se apruebe» (alineado con D-549).
- **CA-21** Dada la facturación en `OFF` o `MIRROR`, cuando el alumno abre mesas, entonces no ve aviso de deuda y el endpoint responde «puede anotarse» (D-546).
- **CA-22** Dada una carga con 500 alumnos inscribiéndose, cuando se consulta la elegibilidad, entonces la deuda se resuelve por consulta agrupada (`StudentDebtSummariesQuery`) y no una consulta por alumno.

## 5. Pantallas

S2 con mockup (Artifact, `mockup-direccion-b`, `ux-advisor`, aprobación de Gabriel). Pantallas hermanas: la de mesas del alumno existente, el aviso de mora del alumno y `ReadOnlyNotice` / `InfoTip` de los componentes existentes (`docs/context/components.md`); estados vacío, carga y error según P1–P20; móvil 390 px y PWA.

## 6. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| Q1 | (a) El aviso previo al alumno entra ahora (S1 y S2) | Gabriel |
| Q2 | (a) El tope es solo por cantidad de cuotas, sin tope por monto | Gabriel |
| Q3 | (a) Ven los montos al rechazar el alumno, Dirección y Administrativo | Recomendada |
| Q4 | El alumno ve cantidad y monto; el personal sin permiso de ver montos ve solo la cantidad | Gabriel |
| Q5 | (a) El motivo de bloqueo se hace estructurado y común con E47 | Recomendada |
| Q6 | (a) E46 se marca cerrada tras S1–S3 | Recomendada |

## 7. Observabilidad y seguridad

Cada rechazo por deuda cuenta en una métrica con enum local de tags (`context`: materias o mesas; `actor`: alumno o personal); la excepción vencida y su job diario auditan sin actor (D-559); los montos nunca se devuelven al Preceptor ni a roles sin permiso de ver deuda; cualquier decisión nueva va al registro de billing (`docs/billing/decision-registry.md`) en el mismo PR.
