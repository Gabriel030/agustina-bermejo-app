# E64 — Cohortes, resoluciones y cambio de plan de estudios (pase controlado con mapeo)

Estado: **spec para revisión del dueño** (no hay código). Épica E64, issue #2530. Autor: sesión `e64-resoluciones-spec`, 20-dic-2026. **Rev. 2 (20-dic): el pase ya no es automático.**
Toca el corazón académico (plan, correlatividades, aprobaciones, egreso): no se implementa nada hasta que el dueño responda las preguntas de la sección 13 o acepte los defaults.

## 0. Resumen

1. Una carrera está atada a una **resolución** (define materias y correlatividades). Una resolución nueva = un **plan nuevo** de la carrera. Publicarla **no mueve a nadie**.
2. Cada cohorte nace atada a un plan y tiene una **fecha esperada de egreso** (informativa: sirve para detectar atrasados, no dispara nada).
3. Mientras un alumno esté asignado a una resolución, el motor «qué le falta» se ejecuta contra ella, aunque tarde 10 años. **Solo cambia con un pase confirmado por ADMIN.**
4. Para pasar a alguien hace falta un **mapeo materia→materia publicado** entre las dos resoluciones (igual, equivalente, reemplazada, eliminada, agregada), con borrador, validación de consistencia, versión y auditoría. **Sin mapeo publicado no se puede pasar a nadie.**
5. Workflow: **(a)** cargar la resolución nueva → **(b)** mapear y publicar el mapeo → **(c)** vista previa de alumnos afectados (listado y conteo por categoría) → **(d)** revisión → **(e)** aplicar por lote o alumno por alumno, con ADMIN confirmando; reversible, corregible y con historial. **Nada se aplica solo.**
6. Lo ya aprobado **se conserva siempre**, sin efecto retroactivo y sin perder rastro. Lo agregado es exigible para recibirse; lo quitado o reemplazado deja de exigirse; cambian las correlatividades.
7. Las cohortes que ingresan **después de publicar** la resolución nueva entran directo en ella.
8. Hay 11 casos borde obligatorios (sección 4.2), detectados por el estado real de cada alumno y materia, con opciones para ADMIN y recomendación.
9. Hoy ya existen plan versionado y plan por inscripción; **no existen** resolución como entidad, egreso esperado, mapeo, ni flujo de pase (sección 1).
10. Facturación (apagada) no se toca; el impacto está en la sección 7.
11. Preguntas abiertas: sección 13.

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
| **Pase de un alumno a otro plan (y su flujo con vista previa)** | **No** | Nada reasigna `ProgramEnrollment.plan` (los únicos `setPlan` son altas: `ProgramCohortRecorder.java:44`, `HistoricalProgramRecorder.java:132`, `ProgramSubjectService.java:126`). |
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

| Regularidad y finales (reglas vigentes que usa el pase) | **Sí** | Regularidad: estado `REGULAR` de la cursada (`enrollment/entity/EnrollmentStatus.java`), se alcanza con los parciales aprobados (`evaluation/policy/RegularityPolicy.java:36-62`). Vence según la materia: `Subject.regularity_validity_years` (nulo = no vence), contado desde el fin del período de la cursada (`Subject.java:206-217`, `SubjectSectionEnrollment.java:99-103`); con la regularidad vencida no se puede rendir (`FinalExamEligibilityResolver.java:23`). Intentos de final: `Subject.max_final_exam_attempts` por materia, **default 1** (`Subject.java:26,48`); agotados sin aprobar, la cursada pasa a `FAILED` (`RegularityPolicy.java:55-62`) y no se puede anotar a otra mesa (`ExamBoardRegistrationManager.java:143-148`). **No existe** una regla «más de un año sin rendir»: solo vence por `regularity_validity_years`. |
| Dispensa de correlativas | **Sí** | `PrerequisiteOutcome.WAIVED` (`enrollment/api/PrerequisiteOutcome.java`) y `CurriculumProgressView.prerequisitesWaived`: ya hay un mecanismo para eximir una correlativa a un alumno puntual. |

Conclusión: la base (plan versionado + `plan_id` por inscripción + materias compartidas entre planes) **ya resuelve** la mitad difícil — las aprobaciones por `Subject` sobreviven a cambiar de plan. Falta: la resolución como dato, el egreso esperado (ahora solo informativo), el **mapeo publicado**, el **flujo de pase controlado** con vista previa de afectados, el motor de «qué falta» sobre aprobadas de planes anteriores y la lectura histórica que no filtre por el plan actual.

## 2. Decisiones del dueño y supuestos

Del dueño (no se reabren):
- **Pase controlado, no automático** (20-dic, cambia la decisión anterior de «pase automático»): «tiene que ser algo que se mapea; hace falta una instancia de MAPEO materia→materia entre una resolución y otra para garantizar consistencia, y un WORKFLOW para hacer ese match, ver qué alumnos quedan afectados y qué pasa con cada uno». (Transmitido por otra sesión de Claude; confirmar con el dueño, ver P8.)
- No hay años de gracia fijos: mientras no haya resolución más nueva (publicada y con pase confirmado) no pasa nada, aunque el alumno tarde 10 años.
- Respuestas del dueño en la sesión de preguntas (20-dic): **P1** reingreso = reactivar la inscripción original mientras la carrera siga vigente (caso borde); **P2** quien cumplió todas las cursadas y solo le falta un final **no se pasa**; quien no aplicó para recibirse y venció el plazo **sí se pasa**, con reporte/aviso y posibilidad de volver a la resolución anterior; **P3** el director decide por cada reemplazo si se transfiere la aprobación; **P4** una aprobada fuera del plan no suma créditos; **P5** el pase no toca ninguna promoción.
- Aún sin aclarar: **P6** «se mantiene» (fecha límite de egreso del plan) y **P7** «fin de su cuatrimestre» (egreso esperado) — ver sección 13.

Supuestos míos (reversibles):
- «Resolución más nueva» = plan ACTIVE de la carrera con `valid_from <= hoy` (único por carrera: `V490:36`). Una resolución puede cubrir varias carreras (un plan por carrera).
- Los identificadores del código nuevo van en inglés; los textos al usuario, en castellano.
- «ADMIN» = el rol que el dueño nombra para mapear y aplicar pases. No pude confirmar en el repo cómo se llama hoy ese rol (los controllers de planes usan la configuración de seguridad central); la spec lo trata como «ADMIN» y se define en P9.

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

`CurriculumPlan.valid_from/valid_until/status` se mantienen: ya modelan la vigencia. `graduation_deadline` queda sin efecto hasta aclarar P6 (regla R16).

### 3.2 Cohorte con egreso esperado

`program_cohort` gana:

- `expected_graduation_on date` (no null tras backfill). Se calcula al crear la cohorte con la regla **R3** y no se recalcula salvo corrección manual de ADMIN (se registra en auditoría). **Es solo informativo**: marca «fuera de plazo» y alimenta la vista previa, pero no cambia el plan de nadie.
- `plan_id` ya existe (`V495`); es el plan de origen y solo cambia por la regla R15 (reubicación explícita de una cohorte sin cursada iniciada).

`program_enrollment` gana `expected_graduation_on date`, copiada de la cohorte al inscribir (las inscripciones importadas sin cohorte la calculan con `entry_year`: sección 9). Se copia (no se lee de la cohorte) porque el alumno puede cambiar de cohorte y porque el dato debe quedar congelado en el historial.

### 3.3 Mapeo entre resoluciones: `curriculum_plan_mapping` y `curriculum_plan_mapping_item`

El mapeo es una **entidad versionada** entre dos planes consecutivos de una misma carrera (`from_plan_id` → `to_plan_id`).

`curriculum_plan_mapping`:

| Columna | Nota |
|---|---|
| `id`, `from_plan_id`, `to_plan_id` | Ambos de la misma carrera; `to_plan` posterior. |
| `version` | 1, 2, 3… Cada publicación crea una versión nueva; una publicada **no se edita** (se hace otro borrador). |
| `status` | `DRAFT` / `PUBLISHED` / `SUPERSEDED`. Un solo `PUBLISHED` por par de planes (índice único parcial). |
| `published_by_id`, `published_at`, `validation_snapshot` | Quién y cuándo publicó, y el informe de validación que pasó (texto/JSON). |

`curriculum_plan_mapping_item` (una fila por materia vieja o nueva):

| Columna | Nota |
|---|---|
| `mapping_id`, `from_subject_id` (nulo si `ADDED`), `to_subject_id` (nulo si `REMOVED`) | |
| `kind` | `SAME` (misma `Subject` en ambos planes), `EQUIVALENT` (otra materia con el mismo contenido: la aprobación pasa siempre), `REPLACED` (reemplazada por otra u otras: la aprobación pasa solo si `approval_transfer`), `REMOVED`, `ADDED`. |
| `approval_transfer` | Solo `REPLACED`. Lo decide el director/ADMIN por cada reemplazo (P3); precargado en `true`. |
| `carry_regularity` | Si una cursada **regular sin final** de la vieja se convierte en regular de la nueva: `true` por defecto en `SAME`/`EQUIVALENT`, `false` en `REPLACED`. |
| `notes` | Texto libre. |

**Borrador asistido.** Al crear el plan DRAFT (`CurriculumPlanService.java:107`) se precarga el mapeo comparando por `subject_id`: misma `Subject` en ambos → `SAME`; solo en la vieja → `REMOVED` (propuesto); solo en la nueva → `ADDED` (propuesto). ADMIN convierte pares `REMOVED`+`ADDED` en `EQUIVALENT` o `REPLACED`.

**Validación de consistencia (bloquea publicar).**
1. Cada materia del plan viejo aparece exactamente una vez como origen, y cada materia del plan nuevo exactamente una vez como destino (una vieja puede mapear a varias nuevas y viceversa con filas múltiples).
2. **Ninguna materia aprobada queda sin destino definido:** se cruza el mapeo con las aprobaciones reales de los alumnos asignados al plan viejo; toda materia con al menos una aprobación debe tener tipo explícito (no «propuesto»). Una aprobada con destino `REMOVED` exige una confirmación explícita («se conserva en el historial, no cuenta»).
3. `SAME` exige `from_subject_id = to_subject_id`; `EQUIVALENT`/`REPLACED` exigen origen y destino.
4. **Correlatividades coherentes:** el plan nuevo no tiene ciclos (ya lo valida `CircularPrerequisiteException`); toda correlativa del plan nuevo apunta a materias del plan nuevo; se **lista** cada diferencia de correlativas entre materias `SAME`/`EQUIVALENT` (agregada, quitada, nota mínima distinta) para que ADMIN la reconozca; las correlativas que apuntan a materias `ADDED` se marcan como advertencia.
5. Totales (créditos, años) del plan nuevo definidos.
Si falla algo bloqueante, `CURRICULUM_PLAN_MAPPING_INVALID` con la lista; sin mapeo `PUBLISHED`, cualquier intento de pase responde `PLAN_MAPPING_NOT_PUBLISHED`.

**Publicar el mapeo no mueve a nadie.** Habilita únicamente la vista previa y el pase.

### 3.4 Asignación alumno–resolución, lotes de pase e historial

`program_enrollment.plan_id` sigue siendo «la resolución a la que está asignado el alumno» y el resto del sistema lo lee tal cual. **Solo lo modifica un pase confirmado** (R6).

`plan_transition_batch` (un lote de revisión y aplicación):

| Columna | Nota |
|---|---|
| `id`, `from_plan_id`, `to_plan_id`, `mapping_id` | El lote queda atado a una **versión publicada** del mapeo. |
| `status` | `DRAFT` → `PREVIEWED` → `IN_REVIEW` → `APPLYING` → `APPLIED` / `CANCELLED`. |
| `created_by_id`, `created_at`, `previewed_at`, `closed_at`, `notes` | |

`plan_transition_candidate` (una fila por alumno afectado, generada en la vista previa):

| Columna | Nota |
|---|---|
| `batch_id`, `program_enrollment_id` | |
| `categories` | Conjunto de categorías (sección 4.2), con la **principal** destacada. |
| `facts_snapshot` | Hechos detectados (estado de cada materia, mesas, trámites) y su huella (`facts_hash`). |
| `recommendation` | `APPLY` / `POSTPONE` / `EXCLUDE` (la del sistema, con motivo). |
| `decision` | `PENDING` / `APPLY` / `POSTPONE` / `EXCLUDE`, con `decided_by_id`, `decided_at`, `decision_reason`. |
| `result` | `APPLIED` / `FAILED` / `SKIPPED_STALE` / nulo. |

`enrollment_plan_transition` (historial, una fila por pase efectivo) y `enrollment_plan_transition_item` (un renglón por materia relevante, el registro de «qué se conservó y qué se exigió»):

| Columna (transition) | Nota |
|---|---|
| `program_enrollment_id`, `from_plan_id`, `to_plan_id`, `mapping_id`, `batch_id` (nulo si individual) | |
| `kind` | `BATCH`, `INDIVIDUAL`, `REVERT`, `COHORT_REPOINT`, `IMPORT_BACKFILL`. |
| `reason`, `actor_person_id` (siempre humano), `happened_at`, `status` (`APPLIED`/`REVERTED`), `reverted_by_transition_id` | La reversión es otra fila, no un borrado. |
| `idempotency_key` | Único `(program_enrollment_id, from_plan_id, to_plan_id)` con `status = 'APPLIED'`. |

| Columna (item) | Nota |
|---|---|
| `transition_id`, `subject_id`, `source_subject_id` | |
| `outcome` | `KEPT_APPROVED`, `TRANSFERRED_APPROVAL`, `STILL_REQUIRED`, `NEWLY_REQUIRED`, `NO_LONGER_REQUIRED`, `KEPT_OUT_OF_PLAN`, `REGULARITY_CARRIED`, `LEGACY_FINAL_ALLOWED`. |
| `approval_source`, `approved_on`, `grade` | Copia de la aprobación **de origen** (nota y fecha originales). |
| `legacy_prerequisites` | Boolean (R12). |

La **aprobación original nunca se toca** (ni la cursada ni `subject_equivalence`); el item es una foto. La lectura de «aprobadas» une cursada ∪ equivalencia externa ∪ `TRANSFERRED_APPROVAL` ∪ `KEPT_OUT_OF_PLAN` (R4). `ApprovalSource` gana `PLAN_TRANSFER`.

### 3.5 Auditoría y outbox

Acciones nuevas en `shared/audit/AuditAction.java` (+ migración del check `ck_audit_log_action`, como hizo `V460`): `RESOLUTION_CREATED`, `RESOLUTION_UPDATED`, `PLAN_MAPPING_PUBLISHED`, `PLAN_TRANSITION_BATCH_PREVIEWED`, `PLAN_TRANSITION_BATCH_APPLIED`, `ENROLLMENT_PLAN_TRANSITIONED`, `ENROLLMENT_PLAN_TRANSITION_REVERTED`, `COHORT_EXPECTED_GRADUATION_CHANGED`, `PLAN_TRANSITION_POSTPONED`. Eventos de dominio (por outbox, ADR 0003): `EnrollmentPlanTransitionedEvent` (lo consumen notificaciones y analítica). Cualquier ampliación del catálogo de errores se refleja en `docs/api/error-catalog.md` y el front (`describeError`).

## 4. Reglas de dominio (R1…R18)

«Hoy» es `LocalDate.now(clock)` (siempre con `Clock` inyectado).

**R1 — Resolución vigente de una carrera.** Es la del plan ACTIVE con `valid_from <= hoy`. Un plan DRAFT o con `valid_from` futura no es vigente.

**R2 — Ingreso.** Toda inscripción nueva nace en el plan de su cohorte, y la cohorte nace en el plan vigente a su `cursada_start`. Las cohortes que ingresan **después de publicar** la resolución nueva entran directo en ella, sin pase ni mapeo. Hoy el código usa «el vigente al crear» (`ProgramCohortRecorder.java:44`); R2 lo ajusta a «vigente al inicio de cursada».

**R3 — Egreso esperado de la cohorte (informativo).** Fecha de fin de la cohorte según su duración nominal (regla exacta pendiente: P7). No cambia el plan de nadie: solo alimenta la categoría «fuera de plazo» y las alertas.

**R4 — Lo aprobado se conserva siempre.** Ninguna operación de E64 borra, modifica ni oculta una aprobación (cursada con final aprobado, promoción, equivalencia externa). Toda lectura de «materias aprobadas» incluye las aprobadas **aunque ya no estén en el plan actual** (`KEPT_OUT_OF_PLAN`, «Aprobada (fuera del plan actual)»). Corrige el filtro de `ProgramProgressReader.java:116-121`.

**R5 — Sin efecto retroactivo.** El pase no reescribe fechas, notas ni condiciones de lo aprobado, ni reabre cursadas cerradas, ni invalida mesas rendidas. Una correlativa nueva se exige **hacia adelante**, nunca sobre una aprobación que el alumno ya tiene.

**R6 — Nada se aplica solo.** Ningún job, evento ni activación de plan modifica `program_enrollment.plan_id`. Solo lo hace una acción humana de ADMIN confirmando un lote o un alumno (`actor_person_id` obligatorio). Los jobs permitidos son **de solo lectura**: refrescar conteos de la vista previa y avisar a dirección que hay alumnos pendientes de revisar.

**R7 — Sin mapeo publicado no se pasa a nadie.** Crear lote, vista previa y aplicar exigen un mapeo `PUBLISHED` entre `from_plan` y `to_plan` (`PLAN_MAPPING_NOT_PUBLISHED`). Cambiar el mapeo después de publicado requiere una versión nueva; los lotes ya aplicados quedan atados a la versión con la que se aplicaron.

**R8 — Quiénes son candidatos.** Las inscripciones `ENROLLED` o `PAUSED` asignadas a `from_plan`. `WITHDRAWN` y `COMPLETED` no son candidatos (ver caso «baja o reinscripto»). La vista previa puede filtrar por cohorte, año de ingreso y categoría.

**R9 — Vista previa de afectados.** Para cada candidato se ejecuta el motor de la sección 5 en **modo simulación** contra `to_plan` con el mapeo publicado, y se detectan los casos de 4.2. El resultado es un listado con conteo por categoría y el detalle por alumno (qué se conserva, qué pasa a exigible, qué deja de exigirse, qué nuevas obligatorias), con la recomendación del sistema. La vista previa **no escribe** nada fuera de las tablas del lote.

**R10 — Revisión y confirmación.** ADMIN decide por categoría o por alumno (`APPLY` / `POSTPONE` / `EXCLUDE`, con motivo si se aparta de la recomendación). Aplicar exige un paso de confirmación explícito que muestra los conteos finales. Se puede aplicar **por lote** (todos los `APPLY`) o **alumno por alumno**.

**R11 — Aplicación y revalidación.** Cada alumno se aplica en su propia transacción (con bloqueo de fila, como `CurriculumPlanService`). Antes de aplicar se recalcula la huella de hechos del alumno: si cambió desde la vista previa (nueva nota, mesa, trámite, baja) el candidato queda `SKIPPED_STALE` y vuelve a revisión; no se aplica con datos viejos. Es idempotente por `idempotency_key`: repetir el lote no duplica pases. El fallo de un alumno no frena al resto.

**R12 — Cursadas y finales en curso (derecho adquirido).** Para materias con cursada vigente, regular sin final o final pendiente de mesa, el item lleva `legacy_prerequisites = true` o `LEGACY_FINAL_ALLOWED`: esa materia (su final o regularidad actual) se rige por las correlativas y el plan **viejos** hasta aprobarla o vencer su regularidad. Las inscripciones nuevas a otras materias usan solo lo nuevo.

**R13 — Reversible y corregible.** ADMIN puede revertir un pase individual o un lote entero (`REVERT`: restaura `plan_id`, deja el historial y marca los renglones), siempre con motivo. Puede también corregir un renglón puntual (p. ej. forzar o quitar `approval_transfer` solo para un alumno). Nada borra aprobaciones. Tras revertir, el alumno queda excluido del siguiente lote de ese par de planes hasta que ADMIN lo habilite.

**R14 — Dos o más resoluciones seguidas.** El pase puede ir a la vigente saltando planes intermedios: se componen los mapeos publicados de la cadena en orden (A→B, luego B→C); una aprobación transferida en un escalón puede transferirse en el siguiente. Si falta un mapeo publicado en algún escalón, no se puede saltar: ADMIN pasa escalón por escalón.

**R15 — Cohortes.** La cohorte decide por `cursada_start`. Una cohorte creada con el plan viejo cuya cursada todavía **no empezó** puede reubicarse al plan nuevo con una acción explícita de ADMIN (con vista previa; no tiene aprobaciones, `kind = COHORT_REPOINT`). Una cohorte con cursada iniciada **nunca** cambia de plan por la resolución nueva: sus alumnos se pasan, si corresponde, individualmente por el flujo. No se parte una cohorte a mitad de año de forma automática.

**R16 — `graduation_deadline`.** El campo y `allowsExistingStudentsToContinue` no se aplican hoy en producción (sección 1). Hasta aclarar P6 no se usan como corte en ningún cálculo de E64.

**R17 — Reingreso.** El alumno que vuelve se reactiva en su inscripción original **mientras la carrera siga vigente** (decisión del dueño, P1; hoy no existe esa acción, ver sección 1). Al reactivarse queda marcado «reingreso» y aparece en la próxima vista previa, o en una vista previa individual, para que ADMIN decida su pase. Si su carrera ya no está vigente, el reingreso va por otra vía (caso borde, a definir con dirección: P10).

**R18 — Datos faltantes.** Un candidato sin datos para evaluarse (sin `expected_graduation_on`, sin cursadas legibles, mapeo sin cubrirlo) se lista como `DATOS_FALTANTES` y **no se puede aplicar** hasta corregirlo.

### 4.1 Cómo se evalúa a cada alumno después del pase

Se ejecuta el mismo motor de la sección 5 contra `program_enrollment.plan_id`. Antes del pase y de la confirmación, el alumno sigue **100 % bajo su resolución anterior**: el motor, las correlativas, el progreso y el egreso no cambian por el solo hecho de publicar una resolución o un mapeo.

### 4.2 Casos borde obligatorios (por estado real de cada alumno y materia)

Para cada caso: **qué detecta el sistema**, **qué puede hacer ADMIN** y **recomiendo**. Las reglas de regularidad y finales son las vigentes del repo (sección 1), no inventadas.

| # | Caso | Qué detecta el sistema | Opciones de ADMIN | Recomiendo |
|---|---|---|---|---|
| 1 | **Cursada aprobada (parciales aprobados) sin final rendido** | Cursada en estado `REGULAR` con regularidad no vencida (`EnrollmentStatus.REGULAR`, `RegularityPolicy.java:36-62`) y sin final aprobado. | (a) Pasar y **llevar la regularidad** al destino si el mapeo es `SAME`/`EQUIVALENT` (`carry_regularity`); (b) pasar y dejar rendir el final del plan viejo hasta que venza la regularidad (`LEGACY_FINAL_ALLOWED`); (c) postergar al alumno hasta que rinda. | (a) en `SAME`/`EQUIVALENT`; (b) en `REPLACED`/`REMOVED`; (c) si el alumno tiene todas las cursadas y solo le faltan finales (dueño, P2). |
| 2 | **Finales agotados** | Cursada en `FAILED` por intentos agotados: `Subject.max_final_exam_attempts` (default 1, **por materia**, no «3» global) y `RegularityPolicy.java:55-62`; el sistema impide anotarse a otra mesa (`ExamBoardRegistrationManager.java:143-148`). | (a) Pasar: la materia queda `STILL_REQUIRED`/`NEWLY_REQUIRED` y se cursa de nuevo con el plan nuevo (nuevo conteo de intentos, como hoy); (b) postergar; (c) excluir. | (a): un fallo cerrado no se «arrastra»; no se pierde la historia del fallo (item `STILL_REQUIRED` con referencia). No invento un cuarto llamado ni excepciones. |
| 3 | **Más de un año sin rendir** | **No existe regla propia.** Solo vence la regularidad por `Subject.regularity_validity_years` (`Subject.java:206-217`); sin ese valor no vence. | Igual que el caso 4 si venció; si no venció no hay nada que hacer. | Aplicar solo la regla vigente. Si el dueño quiere «un año sin rendir» como regla nueva, es **decisión suya** (P11). |
| 4 | **Regularidad vencida** | `isRegularityExpiredOn(hoy)` verdadero (`SubjectSectionEnrollment.java:99-103`); `FinalExamEligibilityResolver.java:23` ya bloquea el final. | (a) Pasar: la materia queda exigible (no se lleva regularidad); (b) excluir. | (a); es informativo, no bloquea el pase. |
| 5 | **Materia en curso al momento del pase** | Inscripción a comisión con estado `ENROLLED`/`IN_PROGRESS` (`EnrollmentStatus.attending()`) en un período abierto. | (a) Postergar hasta el cierre del período; (b) pasar ya y mantener la cursada con `legacy_prerequisites` hasta cerrarla. | (a): programar el lote **entre cuatrimestres**; (b) solo como excepción con motivo. |
| 6 | **Final pendiente de mesa** | Inscripción a una mesa de final (`ExamBoard`) con acta sin cerrar. | (a) Postergar hasta el cierre del acta; (b) pasar con `LEGACY_FINAL_ALLOWED`. | (a). Las mesas rendidas y las inscripciones vigentes **nunca** se anulan por el pase. |
| 7 | **Aprobada cuyo destino es «eliminada»** | Aprobación (cursada o equivalencia) de una materia con ítem `REMOVED`. | Ninguna acción: es informativa. | Se conserva (`KEPT_OUT_OF_PLAN`): figura en el historial y en las constancias como aprobada, **no cuenta** para créditos ni egreso del plan nuevo (P4). |
| 8 | **Materia cursada en la vieja con equivalente en la nueva que exige otra correlativa** | La materia destino tiene correlativas que el alumno no cumple (`ProgramPrerequisiteEvaluator`), y el origen está aprobada o regular. | (a) Transferir igual (la aprobación no se re-evalúa: R5); (b) para regular/en curso, `legacy_prerequisites`; (c) **dispensar** la correlativa para este alumno con el mecanismo `WAIVED` existente, con motivo; (d) excluir. | (a) para aprobadas; (b) para regulares y en curso; (c) solo con motivo escrito. |
| 9 | **Alumno con egreso/certificado en trámite** | Solicitud de egreso/título abierta (módulo `graduation`) o inscripción `COMPLETED`. | (a) Excluir/postergar hasta cerrar el trámite; (b) forzar con motivo (no recomendado). | (a). Un alumno que ya completó su plan se recibe con él. |
| 10 | **Alumno de baja o reinscripto** | Inscripción `WITHDRAWN`, o el alumno tiene una inscripción nueva (otra cohorte) además de la vieja. | La `WITHDRAWN` **no es candidata**. Si hay inscripción nueva, ya está en la resolución de su cohorte. Si vuelve (P1): reactivar la original y pasarla por el flujo. | No pasar bajas; mostrar el aviso «tiene otra inscripción» para evitar duplicados. |
| 11 | **Alumno que cumplió todas las cursadas y solo le falta algún final / alumno fuera de plazo que no aplicó para recibirse** | (A) Todas las obligatorias con cursada regular o aprobada y pendientes solo finales. (B) `hoy > expected_graduation_on`, sin egreso en trámite. | (A) excluir (queda «protegido»); (B) candidato recomendado a pase. En ambos, **aviso/reporte** a dirección y reversión si hubo error (R13). | (A) no pasar; (B) pasar tras revisión (decisión del dueño, P2). |

### 4.3 Categorías de la vista previa

Principal (la más restrictiva) + etiquetas: `SIN_CAMBIOS`, `CON_MATERIAS_NUEVAS`, `CON_REEMPLAZOS`, `CON_APROBADAS_ELIMINADAS`, `CON_REGULAR_SIN_FINAL`, `CON_CURSADA_EN_CURSO`, `CON_FINAL_PENDIENTE_DE_MESA`, `EGRESO_EN_TRAMITE` (bloquea), `PROTEGIDO_FALTA_FINAL`, `FUERA_DE_PLAZO`, `REINGRESO`, `DATOS_FALTANTES` (bloquea). Cada categoría muestra el conteo y la lista filtrable.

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

Modos: **vigente** (lo que falta hoy con el plan al que el alumno está asignado, que solo cambia con un pase confirmado) y **simulación** (qué le faltaría si pasara al plan destino con el mapeo publicado: alimenta la vista previa de afectados y la pantalla de revisión). Es la misma función; la simulación solo cambia el plan y no escribe nada.

Reutiliza `ProgramPrerequisiteEvaluator`, `ProgramProgressReader`, `StatusMatrixReader` y `ApprovedSubjectGradesReader`, extendiéndolos con la unión de R4. **No** se duplica la lógica de correlativas.

## 6. Workflow de pase controlado

Todo lo de esta sección ocurre por pantallas y acciones de ADMIN; **no hay proceso automático que cambie planes** (R6).

| Paso | Qué pasa | Quién | Qué queda |
|---|---|---|---|
| (a) **Cargar la resolución nueva** | Se crea la resolución (número, fecha, documento) y su plan DRAFT copiando el anterior (`createDraftFrom`). Se completan materias y correlativas del plan nuevo. | ADMIN | `academic_resolution`, plan DRAFT |
| (b) **Mapear** | Se completa el borrador de mapeo (tipos, `approval_transfer`, `carry_regularity`), se valida (3.3) y se **publica** la versión. Se puede activar el plan para ingresantes (R2) sin pasar a nadie. | ADMIN | Mapeo `PUBLISHED` v1, auditoría `PLAN_MAPPING_PUBLISHED` |
| (c) **Vista previa de afectados** | Se crea un lote para el par de planes; el sistema evalúa a cada candidato en simulación (R9) y detecta los casos de 4.2. Se muestra listado y conteo por categoría, con el efecto sobre cada alumno. Se puede recalcular cuantas veces haga falta. | ADMIN (Director/Administrativo: lectura) | Lote `PREVIEWED` con candidatos |
| (d) **Revisión** | ADMIN revisa categoría por categoría y alumno por alumno; acepta o cambia la recomendación (`APPLY`/`POSTPONE`/`EXCLUDE`) con motivo. Se pueden exportar el listado y el detalle para dirección. | ADMIN, con dirección | Decisiones registradas |
| (e) **Aplicar** | Confirmación explícita; se aplica **por lote** o **alumno por alumno** (R10, R11). Cada pase escribe historial e items, actualiza `plan_id`, publica el evento y avisa al alumno. | ADMIN | `enrollment_plan_transition` + items, auditoría, notificación |
| (f) **Corregir / revertir** | Revertir un pase o un lote, o corregir un renglón (R13), con motivo. | ADMIN | Fila `REVERT`, historial completo |

**Reglas del flujo.** Un lote no puede aplicarse sin pasar por (c) y (d). Aplicar revalida cada alumno (R11); los que cambiaron desde la vista previa vuelven a revisión. Los pendientes quedan en el lote hasta cerrarlo o cancelarlo; el panel muestra cuántos faltan decidir. Sin mapeo publicado el flujo no avanza de (b).

**Notificaciones.** Al alumno, una vez por pase: «Tu carrera pasó a la Resolución N: se conservan estas materias, se agregan estas y estas dejan de exigirse» (sin datos de otros alumnos, sin deuda ni montos). A dirección: aviso de «hay N alumnos pendientes de revisar» (job de solo lectura) y resumen al aplicar un lote.

**Alumnos que dejan de estar en un lote.** Un alumno `POSTPONE` queda en el lote o pasa al siguiente lote del mismo par de planes; no hay vencimiento automático.

## 7. Efecto en deuda, «promoción» y facturación

- **Deuda y egreso.** El pase **no cambia** la deuda de nadie ni la condonación de excepciones (`graduation/debtexception`). Las constancias y el egreso siguen bloqueados por deuda en modo `FULL` como hoy (`ApprovedSubjectsEligibilityFactsReader.java:49`). Una materia `NEWLY_REQUIRED` **retrasa** el egreso aunque no haya deuda: la constancia de «materias aprobadas» lista aprobadas por R4, y el título exige el plan vigente cumplido.
- **Promoción.** Decisión vigente según el encargo: «la deuda hace perder la promoción». No encontré esa decisión escrita (sección 1). **Propuesta de interpretación:** el pase de plan **no concede ni quita** promoción de cohorte (descuento) ni régimen promocional de materia; cambiar de plan no interrumpe una promoción en curso salvo que ya la hubiera perdido por deuda con la regla existente. Un alumno pasado a otro plan **conserva** su `StudentDiscount` y su cohorte original (la cohorte de ingreso no cambia por el pase; solo cambia el plan de la inscripción). Se deja como pregunta P5 por tocar dinero.
- **Facturación (APAGADA, no se toca).** Impacto anotado para cuando se prenda: (a) la plantilla de cobro depende de `ProgramYearBillingTemplate` por carrera y año, no del plan (`ProgramEnrollment.currentBillingTemplateId`); un pase **no** debe cambiarla ni reemitir cuotas; (b) si el plan nuevo agrega materias/años extra, la facturación seguirá la plantilla de la cohorte original: hay que decidir si un alumno atrasado paga cuotas extra, un tema comercial a **no** resolver en E64 (queda como pregunta futura al encender billing); (c) los puertos `enrollment → billing` existentes (`EnrollmentBillingTemplateChangePort`) no se usan en E64. Cero cambios en `billing/**` en todas las rebanadas.
- **Modo de facturación.** El flujo debe funcionar con `BillingMode.OFF` (hoy): no lee deuda ni cuotas para decidir el pase (la deuda no es condición del pase ni de la vista previa). Lo único que lee billing es la señal de riesgo (sección siguiente), ya protegida por `BillingMode.FULL` (`CombinedRiskLister.java:50`).
- **Alertas de riesgo.** Nueva señal académica «Fuera de plazo de cohorte» (`hoy > expected_graduation_on` sin egresar) en `StudentAcademicSignalsView`/`CombinedRiskLister`, sin depender de billing; y la pantalla de alertas distingue «pasable a resolución N» de «ya pasó».

## 8. Permisos y auditoría

Roles del repo (ADR 0007): Director, Administrativo, Preceptor, Docente, Alumno, más «ADMIN» (el dueño lo nombra para mapear y aplicar; definición exacta en P9).

| Acción | Quién |
|---|---|
| Crear/editar resolución y plan DRAFT | ADMIN |
| Editar y **publicar el mapeo** | ADMIN (el Director ve el borrador y el informe de validación) |
| Crear lote, ver vista previa, decidir, **aplicar, revertir, corregir renglón** | **ADMIN** (motivo obligatorio cuando corresponde) |
| Ver resoluciones, mapeos, lotes y su historial | Director, Administrativo, ADMIN; Preceptor solo los alumnos de su cohorte |
| Ver «mi plan y mi pase» | Alumno (solo el propio) |
| Corregir `expected_graduation_on` de una cohorte | ADMIN, con motivo |

Autorización con `@PreAuthorize` por controller; entradas en el catálogo de políticas (`PolicyCatalogTest`). Toda acción de escritura deja `audit_log` (3.5) con actor humano. Un Preceptor o Docente que intenta aplicar un pase recibe 403; el Alumno nunca ve datos de otros.

## 9. Datos históricos a migrar

Migraciones (todas con script de verificación previo en `pre-migration-checks.sql` donde corresponda):

1. **Resoluciones iniciales.** `V490` creó un plan v1 por carrera con `valid_from = current_date` (la fecha de ese deploy, **no** la histórica: `V490:17-20`). Backfill: una `academic_resolution` por plan existente con `number = 'SIN-DATOS-<programId>-v<version>'` (marcada «pendiente de carga») y `effective_from = valid_from`. **Acción de dirección** (no automática): cargar el número y la fecha real; hasta entonces el sistema funciona, solo muestra «Resolución sin cargar».
2. **Planes históricos con `valid_from` incorrecta.** Si la fecha de v1 es la del deploy, los alumnos ingresados antes parecen haber entrado «antes de la vigencia». El flujo de pase **no usa** `valid_from` del plan de origen, solo el mapeo y el plan destino, así que no los afecta; se corrige igual desde pantalla (R2/R9 usan `valid_from` para cohortes **nuevas**).
3. **`expected_graduation_on` de cohortes e inscripciones existentes.** Cohorte: R3 con `cursada_start` y `total_years` de su plan. Inscripción: copia de la cohorte; sin cohorte, `entry_year + total_years` con el criterio de P7; sin ninguno de los dos, nulo (R18). Se genera un **reporte previo** (hoja de dirección) con cuántos alumnos quedarían pasables **si** hubiera un plan más nuevo, antes de activar cualquier plan.
4. **Mapeo para planes ya existentes.** Si en producción ya hay dos planes de una carrera (EXPIRED + ACTIVE), se generan los borradores de mapeo asistidos y quedan en `DRAFT`: no se publica ninguno ni se crea lote hasta que ADMIN lo decida. No hay pase masivo sorpresa el día del deploy porque nada se aplica solo.
5. **Historial inicial.** Cada inscripción activa recibe una fila `IMPORT_BACKFILL` con su plan actual (sin items), para tener «desde cuándo está en este plan».
6. **Primer deploy sin pases.** El deploy no cambia el plan de nadie. La función de aplicar lotes sale detrás de una bandera (`app.plan-transition.apply-enabled=false`) que se prende cuando ADMIN y dirección revisaron un lote de prueba en modo vista previa.

## 10. Casos de test (con reloj controlable)

`MutableClock` (`shared/time`), Testcontainers y los builders existentes; nombres en inglés.

**Unitarios (dominio puro)**
- Mapeo: `everyOldAndNewSubjectAppearsExactlyOnce`, `approvedSubjectWithoutDefinedDestinationBlocksPublication`, `removedApprovedSubjectRequiresExplicitAcknowledgement`, `prerequisiteDiffBetweenSameSubjectsIsListed`, `publishedMappingIsImmutableAndNewVersionSupersedesIt`.
- Motor: `sameSubjectKeepsApprovalAndGrade`, `equivalentTransfersApproval`, `replacedTransfersOnlyWhenFlagged`, `removedApprovedIsKeptOutOfPlan`, `removedNotApprovedIsNoLongerRequired`, `addedIsNewlyRequired`, `newPrerequisiteIsSatisfiedByApprovedSubject` (Matemática 1 → habilita Matemática 2), `simulationDoesNotWrite`.
- Casos 4.2: `regularWithoutFinalCarriesRegularityWhenSameOrEquivalent`, `exhaustedFinalAttemptsAreNotCarried` (usa `max_final_exam_attempts`), `expiredRegularityIsNotCarried` (con `regularity_validity_years` y reloj), `noRuleOfOneYearWithoutExam`, `inProgressSubjectKeepsLegacyPrerequisites`, `pendingExamBoardIsDetected`, `completedWithOnlyFinalsLeftIsProtected`, `outOfTermAndNotApplyingIsRecommendedToPass`.
- `twoResolutionsComposeMappingsInOrder` y `missingMiddleMappingBlocksSkipping`.

**Integración (Spring + Postgres)**
- `noPlanChangesWithoutAdminConfirmation` (publicar resolución, activar plan, publicar mapeo y crear vista previa dejan todos los `plan_id` iguales).
- `transitionWithoutPublishedMappingIsRejected`.
- `previewCountsMatchCandidatesPerCategory` y `previewWritesNothingOutsideBatchTables`.
- `applyRevalidatesAndSkipsStaleCandidates`, `applyBatchTwiceProducesOneTransitionPerEnrollment`, `failedEnrollmentDoesNotStopTheBatch`.
- `transitionKeepsAllApprovalRowsUntouched` (fila a fila antes/después) y `approvedSubjectsReaderIncludesKeptOutOfPlan`.
- `revertRestoresPlanAndKeepsHistory` y `revertedStudentIsExcludedFromNextBatchUntilEnabled`.
- `graduationRequestInProgressBlocksCandidate`, `withdrawnEnrollmentIsNotCandidate`, `reactivatedEnrollmentAppearsAsReentryCandidate`.
- `cohortThatStartedKeepsPlanAndNewCohortEntersNewResolution`, `unstartedCohortCanBeRepointedExplicitly`.
- Autorización: `preceptorCannotApplyTransition`, `studentSeesOnlyOwnTransition`, `onlyAdminPublishesMapping`.
- `billingModeOffDoesNotAffectPreviewOrApply` y `transitionDoesNotChangeBillingTemplateOrDiscounts`.
- Regresiones: `CurriculumPlanVersioningIT`, matriz de estado y egreso existentes verdes; ArchUnit/Modulith sin violaciones nuevas.

## 11. Pantallas necesarias (listadas, sin diseñar)

El diseño va **después**, con `ux-advisor` y mockups como Artifact (`mockup-direccion-b`); no se codifica ninguna sin mockup aprobado. Antes: revisar pantallas hermanas y `docs/context/ui-criterios.md`.

1. **Resoluciones** (ADMIN): lista, alta/edición, documento adjunto, planes asociados.
2. **Mapeo entre resoluciones** (ADMIN): tabla materia vieja ↔ nueva con tipo, `approval_transfer`, `carry_regularity`, estado de validación (errores y advertencias), versiones y publicar.
3. **Vista previa de afectados** (ADMIN; lectura Director/Administrativo): conteo por categoría, listado filtrable (cohorte, año de ingreso, categoría), detalle por alumno (conservadas / nuevas obligatorias / ya no exigidas / casos 4.2) y exportación.
4. **Revisión y aplicación del lote** (ADMIN): decisión por categoría y por alumno con motivo, confirmación final con conteos, aplicar por lote o individual, reintentar fallidos.
5. **Historial y corrección** (ADMIN): pases por alumno y por lote, revertir, corregir un renglón.
6. **Cohortes**: «Egreso esperado» y etiqueta de plazo; acción «reubicar cohorte» (R15).
7. **Alumno → Plan y trayectoria** (Director/Administrativo/Preceptor): resolución asignada, historial de pases, materias con los estados de la sección 5.
8. **Portal del alumno: «Mi plan»**: aviso del pase y lista de materias conservadas / nuevas / ya no exigidas.
9. **Matriz de estado y alertas** (extensión): columna/filtro de plan y señal «fuera de plazo de cohorte»; la ayuda de cada pantalla tocada se actualiza (`workflow.md` §5).

## 12. Plan de rebanadas verticales

Estimación en días de una sesión con revisión; `D` = dependencia. Orden de merge = orden numérico. El **mapeo** y la **vista previa de afectados** son las primeras rebanadas.

| # | Rebanada | Contenido | Est. | D |
|---|---|---|---|---|
| S1 | **Resolución como dato** | `academic_resolution`, `curriculum_plan.resolution_id`, backfill, CRUD, errores y auditoría; pantalla 1 | 3–4 | — |
| S2 | **Mapeo entre resoluciones** | tablas de mapeo y versiones, borrador asistido, validación (3.3), publicar, auditoría; pantalla 2 | 5–6 | S1 |
| S3 | **Lectura que conserva (R4)** | `PLAN_TRANSFER`, `KEPT_OUT_OF_PLAN`, unión de aprobadas en progreso/matriz/constancias; sin pases (cierra el hueco `ProgramProgressReader.java:116`) | 3–4 | — (paralela a S1/S2) |
| S4 | **Motor en simulación + vista previa de afectados** | `PendingCurriculumEvaluator` (vigente y simulación), detección de los 11 casos y categorías, lote y candidatos; pantalla 3 | 6–7 | S2, S3 |
| S5 | **Revisión y aplicación** | decisiones, revalidación, aplicar por lote/individual, historial e items, evento y aviso al alumno; pantallas 4 y 8 | 5–6 | S4 |
| S6 | **Revertir y corregir** | reversión de pase/lote, corrección de renglón, exclusión posterior; pantalla 5 | 3 | S5 |
| S7 | **Cohortes con egreso esperado y reubicación** | R3, columnas, backfill, R2 ajustado, reubicación explícita (R15); pantalla 6 | 3–4 | S1 |
| S8 | **Trayectoria, alertas y reingreso** | pantallas 7 y 9, señal «fuera de plazo», acción de reingreso (R17, según P1/P10) | 4 | S5 |
| S9 | **Encendido** | bandera `apply-enabled`, lote de prueba en vista previa, runbook | 1–2 | S5 |

Camino crítico: S1 → S2 → S4 → S5 (≈ 19–23 días). Paralelizable: S3, S7. La de mayor riesgo es S5 (cambia `plan_id` de alumnos reales): sale con la bandera apagada y se prende en S9 tras una prueba con vista previa. Cada rebanada pasa por el flujo de la célula (plan, contrato OpenAPI si hay endpoints, revisión independiente) y lleva la etiqueta `(E64 …)` en el PR.

## 13. Preguntas abiertas para el dueño

Solo decisiones suyas. Cada una trae su default, que se aplica mientras tanto.

**Ya respondidas (20-dic):** P1 reingreso (reactivar la original mientras la carrera siga vigente), P2 (no pasar a quien solo le falta un final; sí a quien no aplicó y venció el plazo, con aviso y reversión), P3 (el director decide por reemplazo), P4 (no suma créditos), P5 (no toca promociones). Están integradas en las secciones 2 y 4.

**P6 — `graduation_deadline` («se mantiene»).**
- *Contexto:* la fecha límite de egreso del plan existe en la base pero nunca se aplicó (`CurriculumPlan.java:171`); la respuesta fue «se mantiene».
- *Pregunta:* ¿se mantiene como corte duro (el alumno pierde el plan al vencer) o solo se conserva el dato?
- *Opciones:* (A) solo el dato, sin efecto; (B) corte duro: pasado el plazo el alumno ya no puede continuar en ese plan.
- *Recomiendo:* A, porque B contradice «aunque tarde 10 años» y dejaría alumnos sin plan sin pasar por el flujo.
- *Mientras tanto:* A (R16).

**P7 — Egreso esperado («fin de su cuatrimestre»).**
- *Contexto:* el ejemplo era 2020, 1.er cuatrimestre, 3 años → fin de 2023; la respuesta fue «fin de su cuatrimestre».
- *Pregunta:* ¿la cohorte de 1.er cuatrimestre vence a mediados de 2023 y la de 2.º a fin de 2023?
- *Opciones:* (A) sí, fin del cuatrimestre correspondiente al tomar la fecha de fin real del período en el calendario; (B) 31/12 para ambas.
- *Recomiendo:* A, porque es lo que respondió el dueño; solo informativo, así que se corrige sin riesgo.
- *Mientras tanto:* A, tomando el fin del período del calendario del sistema.

**P8 — Confirmar el cambio a pase controlado.**
- *Contexto:* otra sesión transmitió que el dueño cambió «automático» por «mapeo + workflow». La decisión anterior se había dado por cerrada.
- *Pregunta:* ¿confirmás que ningún pase es automático, ni siquiera para quienes están fuera de plazo?
- *Opciones:* (A) confirmado, todo pase por ADMIN; (B) automático para «fuera de plazo» y manual para el resto.
- *Recomiendo:* A, porque es lo último que dijo el dueño y el mapeo publicado es la garantía de consistencia.
- *Mientras tanto:* A (esta revisión).

**P9 — Quién es «ADMIN».**
- *Contexto:* el dueño habla de ADMIN para mapear y aplicar; la spec anterior lo repartía entre Director y soporte.
- *Pregunta:* ¿quién mapea y aplica pases: Director, Administrativo o un ADMIN técnico? ¿Hace falta una segunda firma del Director para aplicar?
- *Opciones:* (A) solo ADMIN; (B) ADMIN prepara y el Director aprueba el lote; (C) Director aplica.
- *Recomiendo:* B, porque cambia el plan de alumnos reales y deja dos pares de ojos.
- *Mientras tanto:* A, con permisos centralizados fáciles de ampliar.

**P10 — Reingreso con carrera ya no vigente.**
- *Contexto:* P1 cubre «mientras siga vigente la carrera»; no está dicho qué pasa si ya no se dicta.
- *Pregunta:* ¿qué se hace en ese caso borde?
- *Opciones:* (A) se reactiva igual y ADMIN decide el pase; (B) se inscribe en la carrera sucesora importando lo aprobado.
- *Recomiendo:* A, porque no inventa una carrera sucesora que hoy no existe en el sistema.
- *Mientras tanto:* queda fuera de S1–S7; se diseña con dirección.

**P11 — «Más de un año sin rendir».**
- *Contexto:* el repo no tiene esa regla; la regularidad vence solo por `Subject.regularity_validity_years` y los intentos de final por `max_final_exam_attempts` (default 1).
- *Pregunta:* ¿es una regla nueva que se quiere o alcanza con las vigentes?
- *Opciones:* (A) alcanzan las vigentes; (B) regla nueva por materia o global.
- *Recomiendo:* A, porque tocar el vencimiento de regularidad afecta notas y cursadas fuera de E64.
- *Mientras tanto:* A.

## 14. Decisiones que tomé (criterio propio, con su porqué)

1. **Nada automático:** ningún job ni evento escribe `plan_id` (R6); los únicos procesos de fondo son de solo lectura. Es lo que pidió el dueño y reduce el riesgo del cambio.
2. **Mapeo como entidad versionada y publicada** (borrador → publicado → reemplazado), con validación bloqueante; es la garantía de consistencia.
3. **Cinco tipos de mapeo** (`SAME`, `EQUIVALENT`, `REPLACED`, `REMOVED`, `ADDED`): el dueño pidió «igual, equivalente, reemplazada, eliminada, agregada». `EQUIVALENT` transfiere siempre; `REPLACED` solo con `approval_transfer` decidido por ADMIN (P3).
4. **Lote con vista previa y revalidación al aplicar**, por si el estado del alumno cambia entre revisar y confirmar.
5. **Reglas de regularidad y finales tomadas del repo** (sección 1), sin inventar: aclaré que «3 llamados» es `max_final_exam_attempts` por materia (default 1) y que «más de un año sin rendir» no existe (P11).
6. **Derecho adquirido** (R12): lo en curso, regular sin final o con mesa pendiente se rige por lo viejo hasta cerrarse.
7. **Postergar antes que forzar** ante trámite de egreso, mesa abierta o cursada en curso.
8. **Reversión por pase o lote** con historial; nada borra aprobaciones.
9. **Mapeo y vista previa como primeras rebanadas** (S2 y S4); aplicar sale con bandera apagada.
10. **No se tocó facturación** y el flujo no lee deuda.
11. Las equivalencias externas (`SubjectEquivalence`) no se reutilizan para el pase interno; se agrega `PLAN_TRANSFER`.

Revertir cualquiera de estas decisiones se resuelve en esta spec antes de implementar.
