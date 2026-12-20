# E64 — Cohortes, resoluciones y cambio de plan de estudios

Estado: **spec para revisión del dueño** (no hay código). Épica E64, issue #2530. Autor: sesión `e64-resoluciones-spec`, 20-dic-2026.
Toca el corazón académico (plan, correlatividades, aprobaciones, egreso, deuda): no se implementa nada hasta que el dueño responda las preguntas de la sección 13 o acepte los defaults.

## 0. Resumen en 12 líneas

1. Una carrera está atada a una **resolución** (define materias y correlatividades). Una resolución nueva = un **plan nuevo** de la carrera.
2. Cada cohorte nace atada a un plan y tiene una **fecha esperada de egreso** (fin del año calendario `año de ingreso + duración nominal`).
3. Mientras no exista una resolución más nueva, el alumno sigue en la suya aunque tarde 10 años. No hay años de gracia.
4. Si existe una resolución más nueva vigente y la fecha esperada de egreso de su cohorte ya pasó, el alumno **pasa automáticamente** al plan vigente (job idempotente, auditado).
5. Lo aprobado **se conserva siempre** y sin efecto retroactivo; nunca se borra ni se reescribe una aprobación.
6. Lo que falta se evalúa con el plan nuevo: lo agregado es obligatorio, lo quitado o reemplazado deja de exigirse, las correlatividades son las nuevas.
7. Las cohortes que ingresan desde la vigencia de la nueva resolución nacen en ella.
8. La pieza nueva central es un **mapeo materia-vieja → materia-nueva** (igual, reemplazada, eliminada, agregada) que el director completa y confirma **antes** de activar la resolución.
9. El pase se registra en un **historial** (alumno ↔ plan, con un renglón por materia: conservada / exigible / ya no exigible / nueva obligatoria) y es corregible por ADMIN.
10. Hoy el sistema ya tiene plan versionado y plan por inscripción, pero **no tiene** resolución como entidad, fecha de egreso de cohorte, mapeo entre planes ni ningún mecanismo de pase (sección 1).
11. Facturación (apagada) no se toca; el impacto queda anotado en la sección 7.
12. Hay 7 preguntas para el dueño (sección 13), cada una con un default seguro y reversible.

## 1. Qué existe hoy y qué no (verificado en `origin/develop`, commit `83bddc67`)

Rutas relativas a `backend/src/main/java/com/red_escuela/backend/` salvo que se indique.

| Tema | ¿Existe? | Evidencia |
|---|---|---|
| Plan de estudios versionado por carrera | **Sí** | `academicstructure/entity/CurriculumPlan.java:35-74` (`program_id`, `version_number`, `status` DRAFT/ACTIVE/EXPIRED, `valid_from`, `valid_until`, `graduation_deadline`, totales). Migración `V490__curriculum_plan_versioned.sql:1-17`. Un solo plan ACTIVE por carrera: `V490:36` (índice único parcial). |
| Materias y correlatividades por plan | **Sí** | `ProgramSubject` lleva `plan_id` (`entity/ProgramSubject.java:26-29`), único `(plan_id, subject_id)` (`V490:37`). Correlativas entre `ProgramSubject` del mismo plan: `entity/ProgramSubjectPrerequisite.java:31-48` (tipo de requisito y `min_grade`). |
| Crear versión nueva copiando la anterior | **Sí** | `service/CurriculumPlanService.java:107-153` (`copy.setSubject(entry.getSubject())`: **la misma `Subject` se reutiliza entre planes**; copia correlativas, correlativas simultáneas y títulos intermedios). |
| Activar plan nuevo y vencer el anterior | **Sí** | `CurriculumPlanService.java:171-190` (`activate` vence al anterior con `previousExpiresOn` y `previousGraduationDeadline`). |
| Plan por cohorte y por inscripción | **Sí** | `V495__enrollment_and_cohort_plan.sql:1-25`; `ProgramCohort.plan` (`entity/ProgramCohort.java:34-36`), `ProgramEnrollment.plan` (`enrollment/entity/ProgramEnrollment.java`, `plan_id not null`). La cohorte toma el plan vigente al crearse: `academicstructure/api/ProgramCohortRecorder.java:44`. |
| El progreso, la matriz y las correlativas se evalúan con el plan de la inscripción | **Sí** | `enrollment/api/ProgramProgressReader.java:46-48`, `StatusMatrixReader.java:53,64`, `ProgramPrerequisiteEvaluator.java:51,57`. |
| **Resolución como entidad** (número, fecha, estado, documento) | **No** | Solo hay texto libre `resolution` en títulos intermedios (`CurriculumPlanIntermediateTitle.java:49`) y `resolution_number` en equivalencias externas (`V460__subject_equivalence.sql:11`). `curriculum_plan` no tiene número de resolución. |
| **Fecha de egreso esperada de la cohorte** | **No** | `ProgramCohort` solo tiene `admission_start/end` y `cursada_start` (`ProgramCohort.java:45-52`). `ProgramEnrollment.entry_year` existe (`V242`, `ProgramEnrollment.java` campo `entryYear`) pero es un entero importado/informativo (`HistoricalEnrollmentRecorder.java:168`) y solo se usa como filtro de reportes (`StatusMatrixReader.java:117`). |
| Vencimiento de plan con efecto sobre alumnos existentes | **Parcial: modelado pero no aplicado** | `CurriculumPlan.allowsExistingStudentsToContinue` (`CurriculumPlan.java:171-176`) y `CurriculumPlanFinder.java:35` **no tienen ningún llamador en código productivo** (solo tests: `CurriculumPlanVersioningIT.java:225-296`). `graduation_deadline` es hoy una fecha dura que, además, **contradice** la regla del dueño (sin años de gracia, «aunque tarde 10 años»). |
| **Pase de un alumno a otro plan** | **No** | Nada reasigna `ProgramEnrollment.plan` (los únicos `setPlan` son altas: `ProgramCohortRecorder.java:44`, `HistoricalProgramRecorder.java:132`, `ProgramSubjectService.java:126`). |
| **Mapeo de materias entre planes** (igual, reemplazada, eliminada, agregada) | **No** | Solo implícito: dos planes comparten `Subject`. No hay forma de decir «la materia X del plan viejo la reemplaza la Y». |
| Equivalencias | **Sí, pero de otro tipo** | `enrollment/entity/SubjectEquivalence.java` + `V460`: reconocimiento de una materia cursada **en otra institución**, por inscripción y por `subject_id`; `ApprovalSource` solo tiene `COURSEWORK` y `EQUIVALENCE` (`enrollment/api/ApprovalSource.java`). No sirve para el pase interno entre planes y no debe mezclarse con él. |
| Historial de aprobaciones que sobreviva al cambio de plan | **Parcial** | Las aprobaciones de cursada y las equivalencias se guardan por inscripción y por `Subject`, así que **no se pierden** al cambiar `plan_id`. Pero **toda la lectura filtra por las materias del plan actual**: `ProgramProgressReader.java:116-121` (`listApprovedSubjectsWithSource` solo devuelve aprobadas que están en el plan) y `ApprovedSubjectGradesReader.java:44-58`. Una materia aprobada y luego quitada del plan **desaparecería** de constancias, créditos y matriz (riesgo directo contra el punto 1 de la regla). |
| Egreso | **Sí** | `ProgramEnrollment.complete` (`ProgramEnrollment.java`), `ProgramProgressReader.calculateProgress` (`:43-79`), `hasOnlyFinalExamsLeft` (`:81-101`), candidatos a egreso `enrollment/api/GraduationCandidateFinder.java`, módulo `graduation/`. Todo evalúa contra `enrollment.plan`. |
| Deuda y egreso/constancias | **Sí** | Sonda de deuda vencida `graduation/certificate/regular/specialist/OverdueDebtProbe` usada en `ApprovedSubjectsEligibilityFactsReader.java:49` (solo en modo `FULL` de facturación), excepción de deuda `graduation/debtexception/`. |
| Alertas de riesgo | **Sí** | `analytics/specialist/CombinedRiskLister.java:50` (señal de mora solo en `BillingMode.FULL`), `enrollment/api/StudentAcademicSignalsView` (materias desaprobadas, sin actividad). No hay señal de «atraso respecto de la cohorte». |
| «Promoción» | **Ambigua** | En el repo «promoción» es (a) descuento de cohorte en facturación (`billing/discount/domain/CohortPromotion*.java`) y (b) régimen de materia promocional (`SubjectRecurrence`, DC-54 en `docs/cell/decisions.md:91`). **No encontré registrada** la decisión «la deuda hace perder la promoción» (grep en `docs/billing/decision-registry.md` y `docs/cell/decisions.md`). Ver pregunta P5. |
| Job programado con lock | **Sí (patrón)** | `academicstructure/service/AdoptStartedCurriculumPlanTotalsJob.java:26-27` (`@Scheduled` + `@SchedulerLock`). |
| Reloj controlable en tests | **Sí** | `shared/time/MutableClock` (usado en `CalendarFeedSecurityIT.java:343,431`); los servicios inyectan `Clock` (`CurriculumPlanService` usa `LocalDate.now(clock)`). |
| Reingreso de un alumno que se fue y vuelve | **No encontrado** | `ProgramEnrollmentStatus` tiene `ENROLLED/PAUSED/COMPLETED/WITHDRAWN`, pero no hay flujo de pausar/reactivar una inscripción de carrera (grep). El caso hoy se resuelve con baja y nueva inscripción en otra cohorte (`docs/context/test-users.md:71`, `esteban.rojas`). Ver pregunta P1. |

Conclusión: la base (plan versionado + `plan_id` por inscripción + materias compartidas entre planes) **ya resuelve** la mitad difícil — las aprobaciones por `Subject` sobreviven a cambiar de plan. Falta: la resolución como dato, el egreso esperado, el mapeo, el motor de «qué falta», el pase y la lectura histórica que no filtre por el plan actual.

## 2. Decisiones del dueño y supuestos de esta spec

Decididas por el dueño (no se reabren): el pase es **automático**; **no hay años de gracia** fijos.

Supuestos que asumo y que solo cambio si el dueño dice otra cosa (todos reversibles; los que tocan notas, egreso o datos existentes están en la sección 13):

- «Resolución más nueva» = el plan ACTIVE de la carrera cuya `valid_from` ya llegó (hay un único ACTIVE por carrera: `V490:36`). Un plan en DRAFT o con `valid_from` futura no dispara pases.
- Una resolución = un plan por carrera (una resolución puede cubrir varias carreras: una fila de resolución, varios planes).
- Los **identificadores** del código nuevo van en inglés; los textos que ve el usuario, en castellano (regla del repo).

## 3. Modelo de datos propuesto

Migraciones nuevas: `scripts/next-migration.sh` hoy da **598**; el número se revalida con `--check` justo antes de mergear cada rebanada. Todas son aditivas (columnas nuevas nulables → backfill → `not null` con `not valid` + `validate`, como hizo `V490/V491/V495`).

### 3.1 `academic_resolution` (nueva)

| Columna | Tipo | Nota |
|---|---|---|
| `id` | bigint identity | |
| `number` | varchar(100) not null | «Resolución 1234/2020». Única por emisor (`unique (issuer, number)`). |
| `issuer` | varchar(120) not null | Quién la emite (ministerio, dirección provincial, consejo). |
| `issued_on` | date not null | Fecha del acto administrativo. |
| `effective_from` | date not null | Desde cuándo rige para **ingresantes**. Es la `valid_from` de su(s) plan(es). |
| `status` | varchar(20) | `DRAFT` / `CURRENT` / `SUPERSEDED` (derivado del estado de sus planes; se guarda para listarla rápido). |
| `document_id` | bigint null | Archivo escaneado (reutiliza el almacenamiento de documentos existente). |
| `notes` | varchar(500) null | |

`curriculum_plan` gana `resolution_id bigint` (FK; nulable al principio, `not null` después del backfill de la sección 9). Una resolución → N planes (uno por carrera). **Alternativa más simple descartada:** poner `resolution_number` y `resolution_date` directo en `curriculum_plan`; se pierde la posibilidad de que una resolución cubra varias carreras y de adjuntar el acto una sola vez.

`CurriculumPlan.valid_from/valid_until/status` se mantienen: ya modelan la vigencia. `graduation_deadline` queda **deprecado** (regla R14).

### 3.2 Cohorte con egreso esperado

`program_cohort` gana:

- `expected_graduation_on date` (no null tras backfill). Se calcula al crear la cohorte con la regla **R3** y no se recalcula salvo corrección manual de ADMIN (se registra en auditoría).
- `plan_id` ya existe (`V495`); sigue siendo el plan de origen e inmutable para la cohorte salvo la regla R9.

`program_enrollment` gana `expected_graduation_on date`, copiada de la cohorte al inscribir (las inscripciones importadas sin cohorte la calculan con `entry_year`: sección 9). Se copia (no se lee de la cohorte) porque el alumno puede cambiar de cohorte y porque el dato debe quedar congelado en el historial.

### 3.3 `curriculum_plan_subject_mapping` (nueva): materia vieja → materia nueva

Una fila por par de planes consecutivos de una misma carrera (`from_plan_id` → `to_plan_id`, ambos de la misma carrera, `to_plan` posterior a `from_plan`):

| Columna | Tipo | Nota |
|---|---|---|
| `from_plan_id`, `to_plan_id` | bigint not null | |
| `from_subject_id` | bigint null | Null si el tipo es `ADDED`. |
| `to_subject_id` | bigint null | Null si el tipo es `REMOVED`. |
| `kind` | varchar(10) not null | `SAME`, `REPLACED`, `REMOVED`, `ADDED`. |
| `approval_transfer` | boolean not null default false | Solo para `REPLACED`: si aprobar la vieja da por aprobada la nueva (default propuesto: `true`, pregunta P3). |
| `confirmed_by_id`, `confirmed_at` | | Quién del equipo directivo la confirmó. |

Reglas de integridad: por `(from_plan_id, to_plan_id)` cada `ProgramSubject` del plan viejo aparece **exactamente una vez** como `from` (`SAME`, `REPLACED` o `REMOVED`) y cada `ProgramSubject` del plan nuevo aparece **exactamente una vez** como `to` (`SAME`, `REPLACED` o `ADDED`). `SAME` exige que `from_subject_id = to_subject_id` (la `Subject` es la misma: es lo que ya hace `copyEntries`). Una vieja puede ser reemplazada por varias nuevas y varias viejas por una nueva (filas múltiples); el `approval_transfer` se aplica por fila.

**Generación asistida:** al crear un plan DRAFT con `createDraftFrom` (`CurriculumPlanService.java:107`), el sistema precalcula el mapeo comparando por `subject_id`: misma `Subject` en ambos → `SAME`; solo en el viejo → `REMOVED` (propuesto); solo en el nuevo → `ADDED` (propuesto). El director convierte pares `REMOVED`+`ADDED` en `REPLACED` cuando corresponde. **La activación del plan se rechaza** (error nuevo `CURRICULUM_PLAN_MAPPING_INCOMPLETE`) si hay un plan anterior y el mapeo no está completo y confirmado: porque activar dispara pases automáticos y no se debe pasar a nadie con un mapeo adivinado.

### 3.4 Vínculo alumno–plan con historial: `enrollment_plan_transition` y `enrollment_plan_transition_item`

`program_enrollment.plan_id` sigue siendo el plan **actual** (el resto del sistema lo lee tal cual, sin cambios). El historial es:

`enrollment_plan_transition` (una fila por pase):

| Columna | Nota |
|---|---|
| `id`, `program_enrollment_id` | |
| `from_plan_id`, `to_plan_id` | Plan de origen y destino (puede saltar planes: R10). |
| `kind` | `AUTOMATIC`, `MANUAL_BY_ADMIN`, `COHORT_REPOINT` (R9), `IMPORT_BACKFILL`. |
| `reason` | `EXPECTED_GRADUATION_PASSED` / texto libre del ADMIN. |
| `trigger_date` | Fecha lógica (del reloj) a la que se evaluó. |
| `happened_at`, `actor_person_id` | `actor` es `null` en el job (se audita como `SYSTEM`). |
| `status` | `APPLIED` / `REVERTED`. |
| `reverted_by_transition_id` | Cadena de correcciones (la reversión es otra fila, no un borrado). |
| `idempotency_key` | `(program_enrollment_id, from_plan_id, to_plan_id)` único con `status = 'APPLIED'`. |

`enrollment_plan_transition_item` (un renglón por materia relevante, **es el registro de «qué se conservó y qué se exigió»**):

| Columna | Nota |
|---|---|
| `transition_id`, `subject_id` | |
| `outcome` | `KEPT_APPROVED`, `TRANSFERRED_APPROVAL`, `STILL_REQUIRED`, `NEWLY_REQUIRED`, `NO_LONGER_REQUIRED`, `KEPT_OUT_OF_PLAN` (aprobada y ya no está en el plan). |
| `source_subject_id` | La materia vieja de la que viene la aprobación transferida. |
| `approval_source`, `approved_on`, `grade` | Copia de la aprobación **de origen** (nota y fecha originales, nunca re-calculadas). |
| `legacy_prerequisites` | boolean: ver R12 (derecho adquirido de cursada en curso). |

La **aprobación original nunca se toca**: ni las filas de cursada (`SubjectSectionEnrollment`) ni las de `subject_equivalence`. El `item` es una foto, y la lectura de «aprobadas» pasa a unir: cursada ∪ equivalencia externa ∪ `TRANSFERRED_APPROVAL` ∪ `KEPT_OUT_OF_PLAN` (R4). `ApprovalSource` gana `PLAN_TRANSFER`.

### 3.5 Auditoría y outbox

Acciones nuevas en `shared/audit/AuditAction.java` (+ migración del check `ck_audit_log_action`, como hizo `V460`): `RESOLUTION_CREATED`, `RESOLUTION_UPDATED`, `PLAN_MAPPING_CONFIRMED`, `ENROLLMENT_PLAN_TRANSITIONED`, `ENROLLMENT_PLAN_TRANSITION_REVERTED`, `COHORT_EXPECTED_GRADUATION_CHANGED`, `PLAN_TRANSITION_DEFERRED`. Eventos de dominio (por outbox, ADR 0003): `EnrollmentPlanTransitionedEvent` (lo consumen notificaciones y analítica). Cualquier ampliación del catálogo de errores se refleja en `docs/api/error-catalog.md` y el front (`describeError`).

## 4. Reglas de dominio (R1…R16)

Notación: «hoy» es `LocalDate.now(clock)` (siempre con `Clock` inyectado, nunca `LocalDate.now()`).

**R1 — Resolución vigente de una carrera.** Es la del plan ACTIVE cuya `valid_from <= hoy`. Si el plan ACTIVE tiene `valid_from` futura, la vigente sigue siendo la anterior (EXPIRED con `valid_until >= hoy`).

**R2 — Ingreso.** Toda inscripción nueva nace en el plan de su cohorte; la cohorte nace en el plan vigente a su `cursada_start` (si hay un plan con `valid_from <= cursada_start` más nuevo que el de la cohorte, aplica R9). Hoy el código ya usa «el vigente al crear» (`ProgramCohortRecorder.java:44`); R2 lo ajusta a «vigente a la fecha de inicio de cursada».

**R3 — Egreso esperado de la cohorte.** `expected_graduation_on = 31 de diciembre de (año de cursada_start + total_years del plan de la cohorte)`. Ejemplo del dueño: cohorte 2020-1C, 3 años → `2023-12-31`. Aplica igual a la cohorte de 2.º cuatrimestre (2020-2C, 3 años → `2023-12-31`). `total_years` nulo → no se calcula, la cohorte queda sin vencimiento y **nunca pasa** (se avisa como faltante en `CohortReadiness`). Es un dato informativo y de disparo; por sí solo no cambia nada del alumno.

**R4 — Lo aprobado se conserva siempre.** Ninguna operación de E64 borra, modifica ni oculta una aprobación (cursada con final aprobado, promoción, equivalencia externa). Toda lectura de «materias aprobadas» incluye las aprobadas **aunque su materia ya no esté en el plan actual** (`KEPT_OUT_OF_PLAN`), marcadas «Aprobada (fuera del plan actual)». Esto corrige el filtro de `ProgramProgressReader.java:116-121`.

**R5 — Sin efecto retroactivo.** El pase no reescribe fechas, notas ni condiciones de lo ya aprobado, ni reabre cursadas cerradas, ni invalida mesas ya rendidas. Una correlativa nueva exige cosas **hacia adelante**: no invalida una cursada que el alumno ya tenía aprobada o regular (ver R12).

**R6 — Disparo del pase (único predicado).** Un alumno es pasable a la resolución vigente `V` si y solo si se cumplen todas:
1. su inscripción está en estado `ENROLLED` o `PAUSED` (no `COMPLETED` ni `WITHDRAWN`);
2. su `plan` actual es **anterior** a `V` (misma carrera, `version_number` menor);
3. `hoy > expected_graduation_on` de su inscripción;
4. no está en un caso de exclusión de R11 (egreso en curso, mesa pendiente) ni de R13 (100 % completo).

Se evalúa: (a) por el job diario, (b) al activar un plan nuevo (para todos los atrasados ya existentes), (c) cuando una inscripción pasa de `PAUSED` a `ENROLLED` o se crea una inscripción de reingreso (P1). El job y los eventos usan **el mismo servicio de dominio** (`PlanTransitionEligibility`), sin duplicar el predicado.

**R7 — El pase.** Se calcula el plan destino (la vigente, saltando planes intermedios: R10), se arma el resultado de la sección 5 (un renglón por materia relevante), se guarda `enrollment_plan_transition` + items, se actualiza `program_enrollment.plan_id` y se publica el evento. Todo en una transacción, con `findByIdForUpdate` sobre la inscripción (mismo patrón que `CurriculumPlanService`).

**R8 — Qué se evalúa con el plan nuevo.** Después del pase: el progreso, la matriz, las correlativas, el egreso y las alertas leen `enrollment.plan` (ya lo hacen); por lo tanto, las materias no aprobadas se evalúan con las correlativas, créditos y obligatoriedad del plan nuevo. Los créditos requeridos son los de `plan.totalCreditsRequired` nuevo; los créditos aprobados suman cada aprobación según la `ProgramSubject` del plan **actual** (una `KEPT_OUT_OF_PLAN` no suma créditos al plan nuevo, pero se muestra: pregunta P4 solo si el dueño quiere que sume).

**R9 — Cohorte que cambia de resolución a mitad de año / cohorte creada antes de la vigencia.** El plan de la cohorte decide por `cursada_start`:
- `cursada_start >= valid_from` del plan nuevo → la cohorte **debe** estar en el nuevo. Si fue creada antes con el plan viejo y todavía no empezó la cursada, un job de «reubicación» la pasa al plan nuevo, junto con sus inscripciones (`kind = COHORT_REPOINT`, sin items porque no hay aprobaciones) y avisa a dirección. Si la cursada ya empezó, la cohorte cae en el caso siguiente y no se toca.
- `cursada_start < valid_from` → la cohorte sigue en el plan viejo hasta fin de año esperado (R3/R6), **aunque la resolución nueva entre en vigencia en el medio del año**. Nunca se parte una cohorte en dos planes dentro de la misma cursada.
Una cohorte no cambia de `plan_id` por otra vía (se bloquea con `CurriculumPlanLockedException`-like en la edición).

**R10 — Dos o más cambios de resolución seguidos.** El pase va **directo al plan vigente**, no escalón por escalón. El resultado compone los mapeos de la cadena `plan actual → … → vigente` en orden (A→B, luego B→C): una aprobación transferida en un escalón puede transferirse de nuevo en el siguiente; una `REMOVED` en el escalón intermedio que reaparece como `ADDED` más adelante es `NEWLY_REQUIRED` salvo que haya aprobación propia. Si el alumno ya había pasado a B y luego sale C, el pase a C parte de su plan actual (B) y sus renglones previos siguen en el historial. La idempotencia se cuida por `(enrollment, from_plan, to_plan)`.

**R11 — Egreso en curso y mesas pendientes.** El pase se **posterga** (no se cancela; se registra `PLAN_TRANSITION_DEFERRED` una sola vez por motivo y se reintenta al día siguiente) si el alumno tiene:
- una solicitud de egreso/título abierta (módulo `graduation`, `GraduationRequest`), o
- una inscripción a mesa de final cuya mesa **no cerró el acta** (mesas con fecha futura o sin acta).
Las inscripciones a mesa y finales ya rendidos **nunca** se anulan por el pase. Postergar es seguro porque el predicado R6 sigue verdadero mañana. Tope de postergación: si pasan 90 días corridos con la misma causa, el job lo reporta a dirección (no fuerza el pase).

**R12 — Cursada en curso al momento del pase (derecho adquirido).** Para cada materia que el alumno tiene cursando o regular (con inscripción a comisión vigente o regularidad vigente) al día del pase, el renglón `STILL_REQUIRED` lleva `legacy_prerequisites = true`: para **esa materia** (cursada y su final/regularidad actual) se siguen aplicando las correlativas del plan **viejo** hasta que la regularidad venza o la apruebe. Evita que una correlativa nueva deje sin final a quien ya cursó. Las **inscripciones nuevas** a otras materias usan solo las correlativas nuevas.

**R13 — Alumno que ya cumple el 100 % de su plan.** Si al evaluar R6 el alumno ya cumple todos los requisitos de su plan actual (`calculateProgress` completo o `hasOnlyFinalExamsLeft` sin finales pendientes que sean más que trámite; créditos y obligatorias aprobadas), **no se pasa**: la reforma no puede dejar incompleto a quien ya completó. Decisión mía, sujeta a P2.

**R14 — `graduation_deadline` deja de usarse como corte.** La columna y `allowsExistingStudentsToContinue` hoy no se aplican en producción (sección 1) y contradicen «aunque tarde 10 años». Se mantienen por compatibilidad de datos, se ocultan en la edición del plan y no participan de ningún cálculo de E64. Ver P6.

**R15 — Reversibilidad y corrección.** El ADMIN puede revertir un pase (`status = REVERTED`, se restaura el `plan_id` anterior) o forzar uno manual (`MANUAL_BY_ADMIN`), siempre con motivo obligatorio. Revertir no borra el item: genera la fila de reversión. Un pase `REVERTED` queda en el historial y el job **no** lo vuelve a aplicar mientras exista una marca de «no pasar» (`plan_transition_blocked_until` en la inscripción, fijada por la reversión; se limpia al activar otro plan o por decisión de ADMIN).

**R16 — Inscripciones importadas y datos faltantes.** Si una inscripción no tiene `expected_graduation_on` calculable (sin `entry_year` ni cohorte, o carrera sin `total_years`), el job la **salta** y la lista en el reporte de datos faltantes; nunca la pasa por defecto.

### 4.1 Casos límite, uno por uno

| Caso | Resultado esperado |
|---|---|
| Alumno vuelve tras 10 años, hay resolución nueva | Pasa (R6). Su aprobado de hace 10 años se conserva (R4); lo que no tenga mapeo `SAME`/`REPLACED con transfer` se vuelve exigible según el plan nuevo. |
| Alumno tarda 10 años y **no** hay resolución nueva | No pasa nada (R6.2 falla). |
| Materia aprobada que luego fue eliminada | `KEPT_OUT_OF_PLAN`: se muestra aprobada, no se exige ni suma créditos al plan nuevo (R4, R8). |
| Materia nueva que exige una correlativa que el alumno ya aprobó | Queda habilitada desde el pase: la evaluación de correlativas es por `Subject` aprobada (ej. aprobó Matemática 1, que antes no tenía correlativa propia: ahora habilita Matemática 2). Sin acto manual. |
| Materia nueva que exige correlativa que el alumno **no** aprobó | Es `NEWLY_REQUIRED` y queda bloqueada hasta cumplir la correlativa, como para cualquier alumno. |
| Materia reemplazada con `approval_transfer = true` y vieja aprobada | `TRANSFERRED_APPROVAL`: la nueva figura aprobada con nota y fecha de origen, fuente `PLAN_TRANSFER`. Con `false`: la nueva es `NEWLY_REQUIRED` y la vieja `KEPT_OUT_OF_PLAN`. |
| Materia reemplazada, vieja **no** aprobada | La vieja pasa a `NO_LONGER_REQUIRED`; la nueva `NEWLY_REQUIRED`. |
| Dos resoluciones nuevas seguidas antes del pase | Un solo pase al plan vigente componiendo mapeos (R10). |
| Alumno con egreso en curso | Se posterga (R11). |
| Alumno con final rendido hoy y acta aún abierta | Se posterga hasta el cierre del acta (R11). |
| Cohorte que cambia de resolución a mitad de año | R9: por `cursada_start`; nunca se parte una cursada. |
| Cursa una materia del plan viejo que el nuevo elimina | Puede terminarla: queda `STILL_REQUIRED` con `legacy_prerequisites` solo hasta aprobarla o vencer su regularidad; si la aprueba pasa a `KEPT_OUT_OF_PLAN`. |
| Alumno `WITHDRAWN` o `COMPLETED` | No se pasa jamás (R6.1). |
| Alumno `PAUSED` con la cohorte vencida | Se pasa igual (R6.1 incluye `PAUSED`); el pase no lo reactiva. |
| El job corre dos veces el mismo día / se reinicia a mitad | Idempotente por `idempotency_key` (R7, sección 6.2). |
| Plan nuevo activado con mapeo incompleto | Se rechaza la activación (sección 3.3). |
| Reloj retrocede (corrección de fecha de cohorte) | Un pase aplicado no se deshace solo; solo ADMIN lo revierte (R15). |

## 5. Motor «qué le falta a este alumno según su resolución»

Servicio de dominio `PendingCurriculumEvaluator` (módulo `enrollment`, expone un puerto `api`), puro y sin efectos: recibe `programEnrollmentId` (y opcionalmente un plan destino para simular) y devuelve, para cada materia relevante, **uno** de estos estados:

| Estado (inglés) | Texto al usuario | Condición |
|---|---|---|
| `APPROVED` | Aprobada | Aprobada por cursada o equivalencia externa y presente en el plan evaluado. |
| `KEPT_APPROVED` / `TRANSFERRED` | Conservada / Aprobada por cambio de plan | Aprobación conservada o transferida por mapeo (con la materia de origen). |
| `KEPT_OUT_OF_PLAN` | Aprobada (fuera del plan actual) | Aprobada y ya no está en el plan. No se exige. |
| `REQUIRED` | Pendiente | Está en el plan y es obligatoria (o electiva de un grupo no cumplido) y no está aprobada. |
| `NEWLY_REQUIRED` | Nueva obligatoria | Agregada por el plan nuevo y no aprobada. Se destaca en pantallas. |
| `NO_LONGER_REQUIRED` | Ya no se exige | Estaba en el plan anterior, no está en el actual (eliminada o reemplazada sin transferencia) y no la aprobó. |
| `BLOCKED` / `ENABLED` | Bloqueada / Habilitada | Calificador ortogonal de `REQUIRED`/`NEWLY_REQUIRED`: según correlativas del plan evaluado (con `legacy_prerequisites` por R12). |

Modos: **vigente** (lo que falta hoy con el plan actual de la inscripción) y **simulación** (qué le faltaría si pasara a la resolución `V`: se usa para la vista previa del pase, la notificación y la pantalla de dirección). Es la misma función; la simulación solo cambia el plan.

Reutiliza `ProgramPrerequisiteEvaluator`, `ProgramProgressReader`, `StatusMatrixReader` y `ApprovedSubjectGradesReader`, extendiéndolos con la unión de R4. **No** se duplica la lógica de correlativas.

## 6. Proceso automático de pase

### 6.1 Job

`EnrollmentPlanTransitionJob` en el módulo `enrollment` (la inscripción es la dueña de `plan_id`; consulta `academicstructure` por puertos `api`), con el patrón de `AdoptStartedCurriculumPlanTotalsJob.java:26-27`: `@Scheduled(cron = "0 30 1 * * *", zone = "${app.timezone}")` + `@SchedulerLock` (`lockAtMostFor = PT2H`). Cada ejecución:
1. lista carreras con un plan vigente más nuevo que el de alguna inscripción activa;
2. por inscripción candidata, **una transacción propia** (el fallo de una no frena a las demás) con bloqueo de fila;
3. calcula R6; si es pasable, aplica R7; si R11 lo posterga, registra y sigue;
4. cierra con un resumen: `applied`, `deferred`, `skippedMissingData`, `failed`.

Hay además un **gatillo de activación**: al activar un plan (`CurriculumPlanService.activate`) se publica `CurriculumPlanActivatedEvent`; un listener lanza la misma lógica para esa carrera (con el mismo lock lógico por carrera) sin esperar al cron. Más una pantalla/endpoint de **vista previa** previa a la activación (sección 11).

### 6.2 Idempotencia y auditoría

- `idempotency_key` único `(program_enrollment_id, from_plan_id, to_plan_id) where status = 'APPLIED'`: correr dos veces no duplica; el segundo intento es un no-op.
- Cada pase deja: fila `enrollment_plan_transition`, items, `audit_log` (`ENROLLMENT_PLAN_TRANSITIONED`, actor `SYSTEM`) y el evento. El resumen de cada corrida queda en el log de aplicación con el conteo (sin datos personales).
- Un pase fallido hace rollback completo de esa inscripción y se reintenta mañana; tras 3 fallos seguidos se avisa a dirección.

### 6.3 Notificaciones

- **Alumno**: aviso de «Tu carrera pasó a la Resolución N: estas son las materias que se conservan y las que se agregan» (un solo aviso por pase; usa el `EnrollmentPlanTransitionedEvent` y el sistema de avisos existente; el cuerpo lista los renglones `NEWLY_REQUIRED`, `TRANSFERRED` y `NO_LONGER_REQUIRED`).
- **Dirección** (Director y Administrativo): resumen diario si hubo pases o postergaciones, con enlace a la lista.
- No se envían datos de otros alumnos; el contenido nunca incluye montos ni deuda.

### 6.4 Corrección manual (ADMIN)

Acciones por inscripción: **forzar pase** a un plan dado, **revertir un pase**, **reasignar un renglón** (marcar `approval_transfer` puntual para un alumno con motivo). Cada acción exige motivo, queda en el historial y en `audit_log`, y no puede borrar aprobaciones (R4). Permisos en la sección 8.

## 7. Efecto en deuda, «promoción» y facturación

- **Deuda y egreso.** El pase **no cambia** la deuda de nadie ni la condonación de excepciones (`graduation/debtexception`). Las constancias y el egreso siguen bloqueados por deuda en modo `FULL` como hoy (`ApprovedSubjectsEligibilityFactsReader.java:49`). Una materia `NEWLY_REQUIRED` **retrasa** el egreso aunque no haya deuda: la constancia de «materias aprobadas» lista aprobadas por R4, y el título exige el plan vigente cumplido.
- **Promoción.** Decisión vigente según el encargo: «la deuda hace perder la promoción». No encontré esa decisión escrita (sección 1). **Propuesta de interpretación:** el pase de plan **no concede ni quita** promoción de cohorte (descuento) ni régimen promocional de materia; cambiar de plan no interrumpe una promoción en curso salvo que ya la hubiera perdido por deuda con la regla existente. Un alumno pasado a otro plan **conserva** su `StudentDiscount` y su cohorte original (la cohorte de ingreso no cambia por el pase; solo cambia el plan de la inscripción). Se deja como pregunta P5 por tocar dinero.
- **Facturación (APAGADA, no se toca).** Impacto anotado para cuando se prenda: (a) la plantilla de cobro depende de `ProgramYearBillingTemplate` por carrera y año, no del plan (`ProgramEnrollment.currentBillingTemplateId`); un pase **no** debe cambiarla ni reemitir cuotas; (b) si el plan nuevo agrega materias/años extra, la facturación seguirá la plantilla de la cohorte original: hay que decidir si un alumno atrasado paga cuotas extra, un tema comercial a **no** resolver en E64 (queda como pregunta futura al encender billing); (c) los puertos `enrollment → billing` existentes (`EnrollmentBillingTemplateChangePort`) no se usan en E64. Cero cambios en `billing/**` en todas las rebanadas.
- **Modo de facturación.** El job y las pantallas deben funcionar con `BillingMode.OFF` (hoy): no leen deuda ni cuotas para decidir el pase (la deuda no es condición del pase). Lo único que lee billing es la señal de riesgo (sección siguiente), ya protegida por `BillingMode.FULL` (`CombinedRiskLister.java:50`).
- **Alertas de riesgo.** Nueva señal académica «Fuera de plazo de cohorte» (`hoy > expected_graduation_on` sin egresar) en `StudentAcademicSignalsView`/`CombinedRiskLister`, sin depender de billing; y la pantalla de alertas distingue «pasable a resolución N» de «ya pasó».

## 8. Permisos y auditoría

Roles reales del repo (ADR 0007): Director, Administrativo, ADMIN (soporte/técnico), Preceptor, Docente, Alumno.

| Acción | Quién |
|---|---|
| Ver resoluciones, planes, mapeos | Director, Administrativo, ADMIN; Preceptor solo lectura |
| Crear/editar resolución, completar y **confirmar el mapeo**, activar plan | **Director** (Administrativo solo prepara el borrador; confirma y activa el Director) |
| Ver historial de pases y vista previa | Director, Administrativo, ADMIN; Preceptor de su cohorte |
| **Forzar / revertir pase, reasignar renglón, corregir `expected_graduation_on`** | **ADMIN** (con motivo obligatorio y doble registro en historial y `audit_log`) |
| Ver «mi plan y mi pase» | Alumno (solo el propio; sin datos de otros) |
| Ejecutar el job a pedido (`dry run` y real) | ADMIN |

Autorización con el mecanismo existente de `@PreAuthorize` por controller; acciones de ADMIN con `@Operation` documentado y entradas en el catálogo de políticas (`PolicyCatalogTest`). Todo lo nuevo auditado con las acciones de 3.5. Los pases del job no tienen actor humano: `actor = SYSTEM`.

## 9. Datos históricos a migrar

Migraciones (todas con script de verificación previo en `pre-migration-checks.sql` donde corresponda):

1. **Resoluciones iniciales.** `V490` creó un plan v1 por carrera con `valid_from = current_date` (la fecha de ese deploy, **no** la histórica: `V490:17-20`). Backfill: una `academic_resolution` por plan existente con `number = 'SIN-DATOS-<programId>-v<version>'` (marcada «pendiente de carga») y `effective_from = valid_from`. **Acción de dirección** (no automática): cargar el número y la fecha real; hasta entonces el sistema funciona, solo muestra «Resolución sin cargar».
2. **Planes históricos con `valid_from` incorrecta.** Si la fecha de v1 es la del deploy, los alumnos ingresados antes parecen haber entrado «antes de la vigencia». R6 **no usa** `valid_from` del plan de origen, solo del destino, así que no los afecta; se corrige igual desde pantalla (R2/R9 usan `valid_from` para cohortes **nuevas**).
3. **`expected_graduation_on` de cohortes e inscripciones existentes.** Cohorte: R3 con `cursada_start` y `total_years` de su plan. Inscripción: copia de la cohorte; sin cohorte, `entry_year + total_years` con corte 31/12; sin ninguno de los dos, nulo (R16). Se genera un **reporte previo** (hoja de dirección) con cuántos alumnos quedarían pasables **si** hubiera un plan más nuevo, antes de activar cualquier plan.
4. **Mapeo para planes ya existentes.** Si en producción ya hay dos planes de una carrera (EXPIRED + ACTIVE), se generan los mapeos asistidos y quedan **sin confirmar**; el job **no** pasa a nadie hasta que el Director confirme (sección 3.3). Esto evita un pase masivo sorpresa el día del deploy.
5. **Historial inicial.** Cada inscripción activa recibe una fila `IMPORT_BACKFILL` con su plan actual (sin items), para tener «desde cuándo está en este plan».
6. **Primer deploy sin pases.** El job se despliega **deshabilitado** (`app.plan-transition.enabled=false`) y se prende cuando dirección confirmó mapeos y revisó el reporte del punto 3.

## 10. Casos de test (con reloj controlable)

Todos con `MutableClock` (`shared/time`), `Testcontainers` y datos construidos con los builders existentes; nombres en inglés. Unidades de dominio en `enrollment`/`academicstructure`; ITs para el job y la activación.

**Unitarios (dominio puro)**
- `expectedGraduationIsEndOfYearOfEntryPlusTotalYears` (2020-1C, 3 años → 2023-12-31; 2020-2C → 2023-12-31).
- `noPlanNewerThanCurrentMeansNeverEligibleEvenAfterTenYears`.
- `eligibleOnlyAfterExpectedGraduationDayPasses` (31/12 sí no, 01/01 sí).
- `completedOrWithdrawnEnrollmentIsNeverEligible`.
- `pausedEnrollmentIsEligibleButStaysPaused`.
- `fullyCompleteStudentIsNotMoved` (R13).
- `sameSubjectKeepsApprovalAndGrade`, `replacedWithTransferGrantsApprovalWithOriginGradeAndDate`, `replacedWithoutTransferRequiresNewSubject`, `removedApprovedSubjectIsKeptOutOfPlan`, `removedNotApprovedBecomesNoLongerRequired`, `addedSubjectIsNewlyRequired`.
- `newPrerequisiteIsSatisfiedByAlreadyApprovedSubject` (Matemática 1 → habilita Matemática 2).
- `twoConsecutiveResolutionsComposeMappingsInOrder` y `transferredApprovalCanTransferAgain`.
- `legacyPrerequisitesApplyOnlyToSubjectsInProgress` (R12).
- `mappingMustCoverEveryOldAndNewSubjectExactlyOnce`.

**Integración (Spring + Postgres)**
- `activationWithIncompleteMappingIsRejected`.
- `activationTriggersPassOnlyForStudentsPastExpectedGraduation` (alumnos de 3 cohortes con reloj en 2024-01-01).
- `jobRunTwiceProducesOneTransitionPerEnrollment` y `jobResumesAfterPartialFailureWithoutDuplicates`.
- `failedEnrollmentDoesNotStopTheRest`.
- `transitionKeepsAllApprovalRowsUntouched` (comparación fila a fila antes/después).
- `approvedSubjectsReaderIncludesKeptOutOfPlan` (constancia lista la materia eliminada).
- `pendingGraduationRequestDefersTransitionAndRetriesDaily`; `openExamBoardDefersUntilActaClosed`; `deferralReportedAfterNinetyDays`.
- `cohortCreatedBeforeNewResolutionIsRepointedWhenCursadaStartsAfterIt` y `cohortAlreadyStartedKeepsOldPlanMidYear` (R9).
- `adminForcedTransitionRequiresReasonAndIsAudited`, `adminRevertRestoresPlanAndBlocksJobUntilCleared`, `preceptorCannotForceTransition`.
- `studentSeesOnlyOwnTransition` (autorización).
- `billingModeOffDoesNotAffectTransition` y `transitionDoesNotChangeBillingTemplateOrDiscounts`.
- `enrollmentWithoutExpectedGraduationIsSkippedAndReported` (R16).
- `legacyBackfillDoesNotPassAnyoneBeforeMappingsAreConfirmed`.
- Regresiones: `CurriculumPlanVersioningIT`, matriz de estado y egreso existentes siguen verdes; ArchUnit/Modulith sin nuevas violaciones.

## 11. Pantallas necesarias (listadas, sin diseñar)

El diseño va **después**, con `ux-advisor` y mockups como Artifact (`mockup-direccion-b`). No se codifica ninguna sin mockup aprobado. Antes de diseñar: revisar pantallas hermanas y `docs/context/ui-criterios.md`.

1. **Resoluciones** (Director/Administrativo): lista, alta/edición, adjuntar documento, planes asociados.
2. **Plan de estudios → Mapeo con el plan anterior** (Director): tabla vieja ↔ nueva con tipo, `approval_transfer`, estado de confirmación, advertencias.
3. **Vista previa de impacto antes de activar** (Director): cuántos alumnos pasarían, cuántos se postergan, cuántos con datos faltantes, renglones nuevos obligatorios promedio, detalle por cohorte.
4. **Cohortes**: columna/campo «Egreso esperado» y su etiqueta de estado (en plazo / vencida); en la alta de cohorte, plan y egreso esperado visibles.
5. **Alumno → Plan y trayectoria** (Director/Administrativo/Preceptor): resolución actual, historial de pases, tabla de materias con los estados de la sección 5.
6. **Alumno (portal): «Mi plan»**: aviso del pase y lista de materias conservadas / nuevas obligatorias / ya no exigidas.
7. **Corrección manual** (ADMIN): forzar/revertir pase, reasignar renglón, con motivo.
8. **Panel de pases** (Director/Administrativo/ADMIN): corridas del job, aplicados, postergados, datos faltantes, errores; botón «ejecutar en simulación».
9. **Matriz de estado y alertas**: nueva columna/filtro «plan» y señal «fuera de plazo de cohorte» (extensión de pantallas existentes; se actualiza el manual de ayuda de cada pantalla tocada según `workflow.md` §5).

## 12. Plan de rebanadas verticales

Estimación en días de trabajo de una sesión con revisión (rango); `D` = dependencia. Orden de merge = orden numérico.

| # | Rebanada | Contenido | Est. | D |
|---|---|---|---|---|
| S1 | **Resolución como dato** | `academic_resolution`, `curriculum_plan.resolution_id`, backfill, CRUD backend, errores y auditoría; pantalla 1 | 3–4 | — |
| S2 | **Cohorte con egreso esperado** | R3, columnas en cohorte e inscripción, backfill, ajuste R2, reporte previo de impacto; pantalla 4 | 3 | S1 |
| S3 | **Mapeo entre planes** | tabla `curriculum_plan_subject_mapping`, generación asistida en `createDraftFrom`, validaciones, bloqueo de activación; pantalla 2 | 4–5 | S1 |
| S4 | **Lectura que conserva (R4)** | `PLAN_TRANSFER`, `KEPT_OUT_OF_PLAN`, unión de aprobadas en progreso/matriz/constancias; **sin pases todavía** (cierra el hueco `ProgramProgressReader.java:116`) | 3–4 | — (puede ir en paralelo a S1) |
| S5 | **Motor `PendingCurriculumEvaluator`** | estados de la sección 5, modo vigente y simulación, R12 | 4–5 | S3, S4 |
| S6 | **Pase automático** | transición + items, `PlanTransitionEligibility` (R6, R11, R13, R16), job + lock + feature flag, gatillo de activación, auditoría, evento | 5–6 | S2, S3, S5 |
| S7 | **Avisos y alertas** | notificación al alumno y a dirección, señal «fuera de plazo de cohorte»; pantallas 6 y 9 | 3 | S6 |
| S8 | **Trayectoria y panel de pases** | pantallas 3, 5, 8 | 4 | S6 |
| S9 | **Corrección manual ADMIN** | forzar/revertir/reasignar, marca de no pasar, pantalla 7 | 3 | S6 |
| S10 | **Reubicación de cohortes (R9) y encendido** | job de reubicación, reporte de verificación, activación del flag en producción, runbook | 2–3 | S6 |

Camino crítico: S1 → S3 → S5 → S6 (≈ 16–20 días). Paralelizable: S4 con S1/S2. La rebanada con mayor riesgo es S6 (toca `plan_id` de alumnos reales): sale **con el flag apagado** y se prende en S10 solo tras la revisión de dirección. Cada rebanada pasa por el flujo de la célula (plan, contrato OpenAPI si hay endpoints, revisión independiente) y lleva etiqueta `(E64 …)` en el PR.

## 13. Preguntas abiertas para el dueño

Solo las que son decisión suya (dinero, notas, egreso, cambio de significado de datos). Cada una tiene un default que se aplica **mientras tanto**, reversible.

**P1 — ¿Quién es el alumno que «vuelve»?**
- *Contexto:* hoy no hay reingreso a una inscripción pausada; el regreso se resuelve con baja y nueva inscripción en otra cohorte (`docs/context/test-users.md:71`). La regla del dueño habla del alumno que «cursó 2 años y volvió a los 10».
- *Pregunta:* cuando un alumno vuelve después de años, ¿se reactiva su inscripción original (conserva todo y pasa de plan si corresponde) o se crea una inscripción nueva que hereda lo aprobado?
- *Opciones:* (A) reactivar la inscripción original (`PAUSED/WITHDRAWN → ENROLLED`) y evaluar el pase; (B) nueva inscripción en la cohorte vigente que **importa** las aprobaciones de la anterior como `PLAN_TRANSFER`/`EQUIVALENCE` interna.
- *Recomiendo:* A, porque conserva una sola historia y evita copiar aprobaciones (R4) sin riesgo de duplicarlas.
- *Mientras tanto:* el pase solo corre sobre inscripciones `ENROLLED/PAUSED`; el reingreso queda fuera de S1–S9 (se diseña después de la respuesta).

**P2 — ¿Se pasa a un alumno que ya cumplió el 100 % de su plan pero no se recibió?**
- *Contexto:* un atrasado al que solo le falta el trámite de título quedaría con materias nuevas exigibles si se lo pasa (R13).
- *Pregunta:* ¿se lo pasa igual o se lo deja recibirse en su resolución?
- *Opciones:* (A) no pasar a quien ya cumplió todo (se recibe con su resolución); (B) pasar siempre.
- *Recomiendo:* A, porque exigirle materias nuevas a quien ya completó su plan es retroactivo en la práctica y choca con el punto 1 de la regla.
- *Mientras tanto:* se implementa R13 (opción A).

**P3 — Cuando una materia es reemplazada, ¿aprobar la vieja da por aprobada la nueva?**
- *Contexto:* la regla dice que las reemplazadas «dejan de exigirse» pero no dice si la nueva se da por aprobada.
- *Pregunta:* ¿el director decide por cada reemplazo (`approval_transfer`) o hay una regla general?
- *Opciones:* (A) lo decide el director materia por materia al armar el mapeo; (B) siempre se transfiere; (C) nunca se transfiere.
- *Recomiendo:* A con default «transfiere» (`true`), porque cada reforma es distinta y no transferir obliga a recursar lo ya aprobado.
- *Mientras tanto:* A con `approval_transfer = true` precargado en `REPLACED`; el director lo confirma o cambia antes de activar.

**P4 — ¿Una materia aprobada que ya no está en el plan suma créditos?**
- *Contexto:* afecta cuánto falta para egresar (R8).
- *Pregunta:* ¿las aprobadas fuera del plan suman al total de créditos del plan nuevo?
- *Opciones:* (A) no suman, solo se muestran; (B) suman como créditos libres hasta un tope; (C) suman solo si el mapeo lo indica.
- *Recomiendo:* A, porque el título se otorga con el plan completo vigente y B/C requieren reglas de tope no definidas.
- *Mientras tanto:* A.

**P5 — «La deuda hace perder la promoción» y el cambio de plan.**
- *Contexto:* el encargo cita esa decisión, pero no la encontré escrita; «promoción» es a la vez descuento de cohorte y régimen promocional de materia.
- *Pregunta:* ¿cuál de las dos es, y el pase de plan debe dejar la promoción como está?
- *Opciones:* (A) el pase no toca ninguna promoción; (B) un alumno pasado a otro plan deja de ser elegible a promociones de cohorte nuevas.
- *Recomiendo:* A, porque el pase es un acto administrativo y no una decisión comercial del alumno.
- *Mientras tanto:* A; billing está apagado y no se toca.

**P6 — `graduation_deadline` (fecha límite de egreso del plan).**
- *Contexto:* existe en la base pero **nunca se aplicó** (`CurriculumPlan.java:171` sin llamadores) y contradice «aunque tarde 10 años».
- *Pregunta:* ¿se elimina el concepto?
- *Opciones:* (A) se ignora y se oculta, la columna queda; (B) se elimina de la base y de la pantalla.
- *Recomiendo:* A, porque es reversible y no pierde datos ya cargados.
- *Mientras tanto:* A.

**P7 — Egreso esperado: ¿«fin de año» de ingreso + duración, para ambos cuatrimestres?**
- *Contexto:* el ejemplo del dueño (2020, 1.er cuatrimestre, 3 años → fin de 2023).
- *Pregunta:* ¿una cohorte de 2.º cuatrimestre también vence a fin del mismo año?
- *Opciones:* (A) 31/12 de `ingreso + años`, igual para ambos; (B) fin del cuatrimestre correspondiente (1.er: julio; 2.º: diciembre).
- *Recomiendo:* A, porque es lo que dijo el dueño y evita pases en mitad del año académico.
- *Mientras tanto:* A.

## 14. Decisiones que tomé (criterio propio, con su porqué)

1. **Una resolución puede cubrir varias carreras** (tabla aparte `academic_resolution` con N planes): costo mínimo y evita duplicar el acto administrativo. Revertir a columnas en `curriculum_plan` es trivial.
2. **Se reutiliza el plan versionado existente** en lugar de modelar «versión» nueva: ya tiene `valid_from`, `valid_until`, ACTIVE único y copia de correlativas (`V490`, `CurriculumPlanService.java:107`).
3. **El historial de pases es tabla propia** y `program_enrollment.plan_id` sigue siendo «el actual»: así ningún lector existente cambia.
4. **La activación del plan exige mapeo completo y confirmado**: evita pases masivos con datos adivinados; es el control principal de seguridad.
5. **El pase se posterga, no se cancela**, ante egreso en curso o mesa abierta (R11), con alarma a los 90 días.
6. **Derecho adquirido de cursada en curso** (R12): sin esto una correlativa nueva puede dejar sin final a alguien que ya cursó.
7. **El job sale apagado** (`app.plan-transition.enabled=false`) y se prende en S10 tras la revisión de dirección: la regla es automática, pero el primer pase no.
8. **`graduation_deadline` queda ignorado** (R14) en vez de reinterpretarlo.
9. **No se tocó nada de facturación**; el impacto quedó anotado (sección 7).
10. **Las equivalencias externas (`SubjectEquivalence`) no se reutilizan** para el pase interno: son otro concepto (otra institución, resolución externa); se agrega `PLAN_TRANSFER` como fuente.

Revertir cualquiera de estas decisiones se resuelve en esta misma spec, antes de implementar.
