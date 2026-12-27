# E64 — Cohortes, resoluciones y cambio de plan de estudios (pase controlado con mapeo)

Estado: **spec para revisión del dueño** (no hay código). Épica E64, issue #2530. Autor: sesión `e64-resoluciones-spec`, 20-dic-2026. **Rev. 3 (20-dic): pase controlado, con dos firmas, egreso por duración de la carrera y seed + E2E.**
Toca el corazón académico (plan, correlatividades, aprobaciones, egreso): no se implementa nada hasta que el dueño responda las preguntas de la sección 13 o acepte los defaults.

## 0. Resumen

1. Una carrera está atada a una **resolución** (define materias y correlatividades). Una resolución nueva = un **plan nuevo** de la carrera. Publicarla **no mueve a nadie**.
2. Cada cohorte nace atada a un plan y tiene una **fecha esperada de egreso** (informativa: sirve para detectar atrasados, no dispara nada).
3. Mientras un alumno esté asignado a una resolución, el motor «qué le falta» se ejecuta contra ella, aunque tarde 10 años. **Solo cambia con un pase aprobado por el Director.**
4. Para pasar a alguien hace falta un **mapeo materia→materia publicado** entre las dos resoluciones (igual, equivalente, reemplazada, eliminada, agregada), con borrador, validación de consistencia, versión y auditoría. **Sin mapeo publicado no se puede pasar a nadie.**
5. Workflow: **(a)** cargar la resolución nueva → **(b)** mapear y publicar el mapeo → **(c)** vista previa de alumnos afectados (listado y conteo por categoría) → **(d)** revisión → **(e)** aplicar por lote o alumno por alumno, con dos firmas (preparación y aprobación del Director); reversible, corregible y con historial. **Nada se aplica solo.**
6. Lo ya aprobado **se conserva siempre**, sin efecto retroactivo y sin perder rastro. Lo agregado es exigible para recibirse; lo quitado o reemplazado deja de exigirse; cambian las correlatividades.
7. Las cohortes que ingresan **después de publicar** la resolución nueva entran directo en ella.
8. Hay 11 casos borde obligatorios (sección 4.2), detectados por el estado real de cada alumno y materia, con opciones para la revisión y recomendación.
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
| **Duración de la carrera en meses** | **No: solo años enteros** | `Program.totalYears` (`entity/Program.java:53-54`), obligatorio y entero en el alta (`dto/CreateProgramRequest.java:16`); `curriculum_plan.total_years` lo copia (`V490:10`). Una carrera de 2 años y medio **no se puede expresar** hoy: falta un campo aditivo `total_months` (sección 3.2). |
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
| Seed de demo y E2E | **Sí (infraestructura)** | Pasos `DemoSeedStep` con `order()` bajo `@Profile("demo")` (`demo/DemoSeedStep.java`, `demo/DemoClockConfig.java`: reloj de demo `DemoClock`), Playwright en `e2e/` con `playwright.demo.config.js` y `DemoSystemTestApplication` (`e2e/README.md`). El seed actual falla por fechas fijas de 2026 (hay otra sesión arreglándolo): el seed de E64 usa fechas **relativas al reloj**. |
| Job programado con lock | **Sí (patrón)** | `academicstructure/service/AdoptStartedCurriculumPlanTotalsJob.java:26-27` (`@Scheduled` + `@SchedulerLock`). |
| Reloj controlable en tests | **Sí** | `shared/time/MutableClock` (usado en `CalendarFeedSecurityIT.java:343,431`); los servicios inyectan `Clock` (`CurriculumPlanService` usa `LocalDate.now(clock)`). |
| Reingreso de un alumno que se fue y vuelve | **No encontrado** | `ProgramEnrollmentStatus` tiene `ENROLLED/PAUSED/COMPLETED/WITHDRAWN`, pero no hay flujo de pausar/reactivar una inscripción de carrera (grep). El caso hoy se resuelve con baja y nueva inscripción en otra cohorte (`docs/context/test-users.md:71`, `esteban.rojas`). Ver pregunta P1. |

| Regularidad y finales (reglas vigentes que usa el pase) | **Sí** | Regularidad: estado `REGULAR` de la cursada (`enrollment/entity/EnrollmentStatus.java`), se alcanza con los parciales aprobados (`evaluation/policy/RegularityPolicy.java:36-62`). Vence según la materia: `Subject.regularity_validity_years` (nulo = no vence), contado desde el fin del período de la cursada (`Subject.java:206-217`, `SubjectSectionEnrollment.java:99-103`); con la regularidad vencida no se puede rendir (`FinalExamEligibilityResolver.java:23`). Intentos de final: `Subject.max_final_exam_attempts` por materia, **default 1** (`Subject.java:26,48`); agotados sin aprobar, la cursada pasa a `FAILED` (`RegularityPolicy.java:55-62`) y no se puede anotar a otra mesa (`ExamBoardRegistrationManager.java:143-148`). **No existe** una regla «más de un año sin rendir»: solo vence por `regularity_validity_years`. |
| **Detalle programático por materia** (unidades, temas, objetivos, bibliografía) | **No existe** | `Subject` solo tiene `name`, `code` y un texto libre `description` (`entity/Subject.java:32-39`) más horas, régimen y regularidad. El «Temario» que muestra la pantalla de un **curso** (`frontend/.../CursoDetalle.jsx:244`) es la lista de sus módulos: `CourseSubject` con nombre, año, período y carga semanal (`entity/CourseSubject.java:29-47`, `api/CourseModuleView.java`), **sin temas ni unidades**. Lo que se recordaba como «ya lo teníamos» es eso, y es de cursos, no de materias. |
| Dispensa de correlativas | **Sí** | `PrerequisiteOutcome.WAIVED` (`enrollment/api/PrerequisiteOutcome.java`) y `CurriculumProgressView.prerequisitesWaived`: ya hay un mecanismo para eximir una correlativa a un alumno puntual. |

Conclusión: la base (plan versionado + `plan_id` por inscripción + materias compartidas entre planes) **ya resuelve** la mitad difícil — las aprobaciones por `Subject` sobreviven a cambiar de plan. Falta: la resolución como dato, el egreso esperado (ahora solo informativo), el **mapeo publicado**, el **flujo de pase controlado** con vista previa de afectados, el motor de «qué falta» sobre aprobadas de planes anteriores y la lectura histórica que no filtre por el plan actual.

## 2. Decisiones del dueño y supuestos

Del dueño (no se reabren):
- **Ningún pase es automático** (P8, confirmado 20-dic): mapeo publicado + workflow con vista previa y revisión.
- **Dos firmas** (P9): un rol de **preparación** mapea y arma el lote; el **Director** aprueba para aplicar. El dueño quiere que en la UI el rol DIRECTOR se muestre como «ADMIN» (épica E61, solo la etiqueta; el código sigue `DIRECTOR`). **Ambigüedad de nombres:** esta spec **no usa «ADMIN» como rol**; define permisos (sección 8) y los asigna a roles reales. Donde diga «Director» es el rol `DIRECTOR`, aunque la UI lo rotule «ADMIN».
- **P6:** `graduation_deadline` es **solo un dato**, sin corte duro.
- **P7:** el fin de una cohorte **no es fijo por cuatrimestre**: depende de la **duración de la carrera** definida al crearla (puede ser de 2 años y medio y terminar a mitad de año). Egreso esperado = inicio de la cohorte + duración (R3).
- **P11:** alcanzan las reglas vigentes de regularidad y llamados; **no** se crea la regla «un año sin rendir».
- **P10:** si el alumno reingresa y su carrera **ya no está vigente**, se inscribe de nuevo en la carrera nueva; puede ver el historial de lo que hizo, pero **no se solapa** con la nueva (R17).
- **P12:** las materias deben tener **detalle programático** (los cursos son texto más libre); estructura propuesta en 3.7, a refinar con las dos resoluciones reales que el dueño descargó.
- **P13:** el chequeo previo **advierte** (no bloquea); la resolución o carrera puede modificarse hasta el final; **bloquea solo la cantidad de créditos** si faltan materias para alcanzar los créditos requeridos.
- **P14:** toda inscripción importada **debe traer año de cohorte y resolución**, sin supuestos.
- **P15:** el detalle programático se carga **completo en el sistema** (incluido el texto largo de contenidos y de evaluación); el PDF de la resolución queda como respaldo en `document_id`, no como sustituto.
- Respuestas anteriores: **P1** reingreso = reactivar la original mientras la carrera siga vigente; **P2** quien cumplió todas las cursadas y solo le falta un final **no se pasa**, quien no aplicó para recibirse y venció el plazo **sí se pasa** (siempre por el flujo), con aviso y reversión; **P3** decide el director por reemplazo; **P4** una aprobada fuera del plan no suma créditos; **P5** el pase no toca promociones.
- No hay años de gracia fijos.

Del dueño, 21-dic (registradas en `docs/cell/decisions.md`):
- **DC-97:** la resolución que se muestra es la del **plan de la inscripción** del alumno, no la de su cohorte, y se ve en todos los lugares donde hoy aparece la cohorte (padrón con columna y filtro, ficha, «Mis carreras», matriz y su exportación, acta de cierre, retención; en comisión, asistencia, notas y cierre como marca «otra resolución»). Rebanada propia **S12**, en paralelo a S3 y S4.
- **DC-98:** el cambio de plan individual existente (`POST /program-enrollments/{id}/plan-change`) se unifica en el pase: un cambio individual es un **pase de un solo alumno** con mapeo publicado, firma del Director, historial y aviso. La acción vieja se reemplaza en S5.
- **DC-99:** la vista previa propone por defecto **solo a los fuera de plazo** (`hoy > expected_graduation_on`, sin egreso en trámite); el resto termina con su resolución salvo que se lo agregue a mano con motivo. El workflow se muestra como una sola línea de pasos (Stepper horizontal) con los dos tramos.
- **DC-100:** el Director firma **dos veces**: firma 1, publica o devuelve con observaciones el plan y el mapeo que envía Administración (una vez por resolución); firma 2, aprueba y aplica cada lote. Al cerrar cada período, un job de solo lectura arma o actualiza un **lote sugerido** en vista previa con los alumnos fuera de plazo cuya carrera tiene una resolución más nueva con mapeo publicado, y avisa a Administración y al Director; nunca aplica.

Supuestos míos (reversibles):
- «Resolución más nueva» = plan ACTIVE con `valid_from <= hoy` (único por carrera: `V490:36`). Una resolución puede cubrir varias carreras.
- Los identificadores del código nuevo van en inglés; los textos al usuario, en castellano.

## 3. Modelo de datos propuesto

Migraciones nuevas: sin reservas por bloque (DC-92): cada rebanada toma el número de `scripts/next-migration.sh` justo antes de mergear (tabla en 9.1) y lo revalida con `scripts/next-migration.sh --check` justo antes de mergear cada rebanada. Todas son aditivas (columnas nuevas nulables → backfill → `not null` con `not valid` + `validate`, como hizo `V490/V491/V495`).

### 3.1 `academic_resolution` (nueva)

| Columna | Tipo | Nota |
|---|---|---|
| `id` | bigint identity | |
| `number` | varchar(100) not null | «Resolución 1234/2020». Única por emisor (`unique (issuer, number)`). |
| `issuer` | varchar(120) not null | Quién la emite (ministerio, dirección provincial, consejo). |
| `issued_on` | date not null | Fecha del acto administrativo. |
| `effective_from` | date not null | Desde cuándo rige para **ingresantes**. Es la `valid_from` de su(s) plan(es). |
| `status` | — | `DRAFT` / `CURRENT` / `SUPERSEDED`. **No se guarda:** se deriva al leer del estado de sus planes (S1), para que nunca quede desactualizado. |
| `document_id` | bigint null | Archivo escaneado (reutiliza el almacenamiento de documentos existente). **Queda fuera de S1:** la columna se agrega cuando se implemente la carga del archivo. |
| `notes` | varchar(500) null | |
| `transition_clause` | text null | Lo que la resolución dice de quienes ya cursan (p. ej. «finalizarán sus estudios por dicho diseño»). Informativo; se muestra en la vista previa. |
| `supersedes_resolution_id` | bigint null | La resolución que deroga. Informativo. |
| `rectifies_resolution_id` | bigint null | Si es una rectificatoria: la resolución cuyo anexo corrige. No crea plan nuevo (3.7). |

`curriculum_plan` gana `resolution_id bigint` (FK; nulable al principio, `not null` después del backfill de la sección 9). Una resolución → N planes (uno por carrera). **Alternativa más simple descartada:** poner `resolution_number` y `resolution_date` directo en `curriculum_plan`; se pierde la posibilidad de que una resolución cubra varias carreras y de adjuntar el acto una sola vez.

`CurriculumPlan.valid_from/valid_until/status` se mantienen: ya modelan la vigencia. `graduation_deadline` queda sin efecto hasta aclarar P6 (regla R16).

### 3.2 Cohorte con egreso esperado

`program_cohort` gana:

- `expected_graduation_on date` (no null tras backfill). Se calcula al crear la cohorte con la regla **R3** y no se recalcula salvo corrección manual con permiso de aprobación (se registra en auditoría). **Es solo informativo**: marca «fuera de plazo» y alimenta la vista previa, pero no cambia el plan de nadie.
- `plan_id` ya existe (`V495`); es el plan de origen y solo cambia por la regla R15 (reubicación explícita de una cohorte sin cursada iniciada).

`program` y `curriculum_plan` ganan **`total_months integer`** (aditivo, nulable). Backfill: `total_years * 12`. Pasa a ser la duración que se usa para el egreso esperado; `total_years` se conserva (año curricular máximo, `Program.java:112`) y se mantiene coherente (`total_years = ceil(total_months / 12)`). El alta y edición de carrera y de plan piden la duración en meses (con ayuda en años y cuatrimestres: 30 meses = «2 años y medio»).

`program_enrollment` gana `expected_graduation_on date`, copiada de la cohorte al inscribir (las inscripciones importadas sin cohorte la calculan con `entry_year`: sección 9). Se copia (no se lee de la cohorte) porque el alumno puede cambiar de cohorte y porque el dato debe quedar congelado en el historial.

### 3.3 Mapeo entre resoluciones: `curriculum_plan_mapping` y `curriculum_plan_mapping_item`

El mapeo es una **entidad versionada** entre dos planes consecutivos de una misma carrera (`from_plan_id` → `to_plan_id`). **Consecutivos** quiere decir que `from_plan` es la versión inmediatamente anterior a `to_plan` dentro de la carrera (v1→v2, v2→v3; nunca v1→v3): lo verifica el servicio y responde `CURRICULUM_PLAN_MAPPING_PLANS_MISMATCH`. Para llegar a una resolución más nueva se componen los mapeos de la cadena (R14). Al copiar un plan en un borrador nuevo, el borrador de mapeo se arma desde la versión inmediatamente anterior al borrador, aunque se haya copiado otra.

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
| `approval_transfer` | Solo `REPLACED`. Lo decide quien prepara el mapeo y lo confirma el Director al aprobar, por cada reemplazo (P3); precargado en `true`. |
| `carry_regularity` | Si una cursada **regular sin final** de la vieja se convierte en regular de la nueva: `true` por defecto en `SAME`/`EQUIVALENT`, `false` en `REPLACED`, `REMOVED` y `ADDED`. En la API es opcional: si no llega, se aplica el valor por defecto del tipo (lo mismo con `approval_transfer`, que por defecto es `true` en `REPLACED`). |
| `merge_rule` | `ALL` o `ANY`, nulo si no hay fusión. **Fusión N→1 (DC-96):** cuando una materia nueva recibe la aprobación de dos o más materias de origen (filas `SAME`, `EQUIVALENT` o `REPLACED` con `approval_transfer = true` hacia el mismo destino), quien mapea elige por grupo si la nueva exige que estén aprobadas **todas** (`ALL`) las de origen o **alcanza con una** (`ANY`). Todas las filas del grupo llevan la misma regla; con un solo origen la regla debe ser nula. |
| `notes` | Texto libre. |

**Borrador asistido.** Al crear el plan DRAFT (`CurriculumPlanService.java:107`) se precarga el mapeo comparando por `subject_id`: misma `Subject` en ambos → `SAME`; solo en la vieja → `REMOVED` (propuesto); solo en la nueva → `ADDED` (propuesto). Preparación convierte pares `REMOVED`+`ADDED` en `EQUIVALENT` o `REPLACED`.

**Validación de consistencia (bloquea publicar).**
1. Cada materia del plan viejo aparece al menos una vez como origen, y cada materia del plan nuevo al menos una vez como destino (una vieja puede mapear a varias nuevas y viceversa con filas múltiples). Dos filas idénticas (mismo origen, destino y tipo) son `DUPLICATE_ROW`; una misma materia como `REMOVED` y como `ADDED` a la vez es `SUBJECT_REMOVED_AND_ADDED`; la fusión N→1 exige la regla `merge_rule` coherente (`MERGE_RULE_MISSING`, `MERGE_RULE_INCONSISTENT`, `MERGE_RULE_UNEXPECTED`). Solo cuentan las materias **activas** de cada plan.
2. **Ninguna materia aprobada queda sin destino definido:** se cruza el mapeo con las aprobaciones reales de los alumnos asignados al plan viejo; toda materia con al menos una aprobación, regularidad o cursada en curso debe tener tipo explícito (no «propuesto»). Una aprobada con destino `REMOVED` exige una confirmación explícita («se conserva en el historial y no cuenta para el plan nuevo»). La respuesta informa `approvedStudentCount` y `regularStudentCount` por fila. Al refrescar las propuestas se descartan **todas** las filas propuestas y se regeneran; solo se conservan las confirmadas que siguen aplicando.
3. `SAME` exige `from_subject_id = to_subject_id`; `EQUIVALENT`/`REPLACED` exigen origen y destino.
4. **Correlatividades coherentes:** el plan nuevo no tiene ciclos (ya lo valida `CircularPrerequisiteException`); toda correlativa del plan nuevo apunta a materias del plan nuevo; se **lista** cada diferencia de correlativas entre filas que transfieren la aprobación (`SAME`, `EQUIVALENT` y `REPLACED` con `approval_transfer`): agregada, quitada o nota mínima distinta, traduciendo la correlativa a **todos** los destinos de la materia de origen (1→N); las correlativas que apuntan a materias `ADDED` y las que se descartan porque su materia quedó `REMOVED` (`PREREQUISITE_DROPPED`) se marcan como advertencia. Cada fila `SAME`/`EQUIVALENT` expone además `changes` (campo, antes, después) con lo que cambió entre los planes.
5. Totales (créditos, años) del plan nuevo definidos, y **créditos suficientes**: las materias del plan nuevo deben poder alcanzar `total_credits_required` (3.6). Es el único bloqueo del chequeo previo; el resto son advertencias.
**Mapeo publicado desactualizado:** al leer un mapeo `PUBLISHED` se recalcula la cobertura contra los planes actuales y se expone `outdated = true` si falta una materia de origen o de destino (el mapeo publicado no se modifica: se arma una versión nueva). Si falla algo bloqueante, `CURRICULUM_PLAN_MAPPING_INVALID` con la lista; sin mapeo `PUBLISHED`, cualquier intento de pase responde `PLAN_MAPPING_NOT_PUBLISHED`.

**Publicar el mapeo no mueve a nadie.** Habilita únicamente la vista previa y el pase.

### 3.4 Asignación alumno–resolución, lotes de pase e historial

`program_enrollment.plan_id` sigue siendo «la resolución a la que está asignado el alumno» y el resto del sistema lo lee tal cual. **Solo lo modifica un pase confirmado** (R6).

`plan_transition_batch` (un lote de revisión y aplicación):

| Columna | Nota |
|---|---|
| `id`, `from_plan_id`, `to_plan_id`, `mapping_id` | El lote queda atado a una **versión publicada** del mapeo. |
| `status` | `DRAFT` → `PREVIEWED` → `IN_REVIEW` → `SUBMITTED` (enviado a aprobación) → `APPROVED` → `APPLYING` → `APPLIED` / `CANCELLED`. Un cambio en las decisiones después de `SUBMITTED` devuelve el lote a `IN_REVIEW`. |
| `submitted_by_id`, `submitted_at`, `approved_by_id`, `approved_at` | **Dos firmas:** `approved_by_id` debe ser distinto de `submitted_by_id` y tener permiso de aprobación (`PLAN_TRANSITION_NOT_SEGREGATED` si coinciden). |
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

### 3.6 Preparación de la resolución: chequeo previo de materias

Antes de mapear, la resolución (plan en borrador) pasa un **chequeo previo** que **advierte** (P13) y evita empezar el workflow para tener que cancelarlo. El plan y la resolución **se pueden seguir modificando** (agregar materias, cambiar créditos) hasta activarlos; el borrador se guarda y se retoma.

**Advertencias (no bloquean):**
1. **Materias nuevas.** Toda materia del plan nuevo que no exista en el catálogo se lista como «hay que crearla», con acceso directo para crearla (pasa por su aprobación: `SubjectStatus` `DRAFT` → `PENDING_APPROVAL` → `ACTIVE`) y volver al **mismo borrador**.
2. **Materias que se repiten con datos distintos.** El chequeo informa cada campo cambiado respecto de la versión anterior con su valor antes y después (`SUBJECT_YEAR_CHANGED`, `SUBJECT_TERM_CHANGED`, `SUBJECT_RECURRENCE_CHANGED`, `SUBJECT_CREDITS_CHANGED`, `SUBJECT_CATEGORY_CHANGED`), los correquisitos agregados o quitados (`COREQUISITE_ADDED`/`COREQUISITE_REMOVED`) y avisa `SUBJECT_PERIOD_MISMATCH` si una materia figura como anual en el plan y su período en el catálogo no lo es; no sugiere crear otra materia por esos cambios. La materia guarda horas semanales, régimen de evaluación, intentos de final y vigencia de regularidad (`Subject.java:47-54,206-217`) y es **compartida por todos los planes que la usan**; cambiar esos datos cambiaría también el plan viejo, y el sistema ya **bloquea** cambiar horas, modo de nota o intentos de una materia activa que tuvo comisiones (`Subject.isCriticalFieldsChangeBlocked`, `Subject.java:155-161`). Si el plan nuevo necesita otras horas u otro régimen, hace falta una materia nueva (nombre y código únicos: `Subject.java:32-36`), mapeada como `EQUIVALENT` o `REPLACED`. El chequeo avisa «esto cambia horas/evaluación: ¿es la misma materia o una nueva?».
3. **Temario o programa distinto.** El detalle programático vive **por materia y se versiona** (3.7): un temario distinto se resuelve con **versión nueva de la materia** (clon con código nuevo) que carga su programa propio o asocia el de otra materia. Si además cambian horas o régimen, vale el punto 2.
4. **Materias sin detalle programático** en el plan nuevo (aviso, hasta que se cargue).

**Bloqueo (único): créditos.** Activar el plan (`POST /curriculum-plans/{id}/activate`) responde 409 `CURRICULUM_PLAN_CREDITS_INSUFFICIENT` con cuántos créditos faltan cuando el plan tiene `total_credits_required` definido y sus materias activas no lo alcanzan; si el plan no tiene créditos requeridos definidos no se bloquea, para no romper planes existentes. La suma de créditos de las materias obligatorias y de los grupos electivos del plan debe poder alcanzar `total_credits_required`; si **faltan materias** para llegar, **no se puede publicar el mapeo ni activar el plan** (`CURRICULUM_PLAN_CREDITS_INSUFFICIENT`, con el detalle de cuántos créditos faltan). Es el mismo criterio que usa `ProgramProgressReader.java:59` para el egreso.

### 3.7 Detalle programático por materia (estructura validada con dos resoluciones reales)

**Fuentes (20-dic):** Res. 854/16 de Tecnicatura Superior en Enfermería (Anexo Único, 2016) y Res. 5308/24 de Tecnicatura Superior en Radiología, con su rectificatoria Res. 1369/25 y anexos (2024-2025). Son dos formatos distintos, y la estructura sale de lo que tienen en común más lo propio de cada uno.

**Qué traen las resoluciones por materia**

| Rubro | Enfermería 854/16 | Radiología 5308/24 |
|---|---|---|
| Agrupador | «Campo de formación» (general, fundamento, específica, práctica profesionalizante) | «Trayecto» (A, B, C…), que integra una o más «unidades curriculares» |
| Carga horaria | Horas por materia (32, 64, 96, 128) | Horas reloj **anuales** y **módulos por semana** (p. ej. 128 h y 4 módulos) |
| Alcances / síntesis | «Alcances de los contenidos» | «Síntesis introductoria» |
| Logros | «Expectativas de logro» (lista) | «Capacidades profesionales» (lista) |
| Contenidos | Párrafos con un título en negrita seguido de los temas, en prosa | «Contenidos mínimos»: párrafos con título y temas separados por puntos |
| Otros rubros | — | Prácticas profesionalizantes en entornos formativos, referenciales para la evaluación, entorno de aprendizaje, perfil docente |
| Correlativas | Tabla aparte: «para cursar» exige la cursada del correlativo; «para rendir final» exige su final aprobado | No las vi (hace falta revisar el resto del anexo) |

**Lo que cambia respecto de la propuesta anterior.** Los contenidos **no vienen como lista de temas sueltos** sino como bloques con título y prosa; forzar «unidad → tema» obligaría a cortar el texto a mano. Por eso el tema pasa a ser opcional y la unidad lleva un texto.

**Dónde vive (corregido el 23-dic según la decisión de Gabriel del 21-dic, noche, sobre programa propio o asociado).** Por **materia** (`subject`), no por plan ni por resolución: dos materias pueden llamarse igual y tener distinto programa, y lo que las distingue es el código. El programa tiene identidad propia, `syllabus`, y **versiones** (`syllabus_version`); la materia apunta a un `syllabus` con `subject.syllabus_id`. Ese apuntador es el que hace que un programa sea **propio** (la materia lo creó: `syllabus.origin_kind`/`origin_id` la nombran) o **asociado** (la materia apunta al `syllabus` creado por otra materia o versión de materia). **Asociar es referencia, no copia**: si el origen publica una versión nueva, todas las materias asociadas la ven; solo el origen edita. El alumno se evalúa con el programa de la materia que cursó o de la materia a la que pasó (R12, pase); no hay que fijar nada más porque cada materia ya apunta a su programa.

Tablas: `syllabus` (identidad, origen, auditoría de alta) y `syllabus_version` (la que sigue; hijos `syllabus_learning_outcome`, `syllabus_unit`, `syllabus_topic` y `syllabus_reference`). Esto reemplaza los nombres `program_subject_syllabus`, `program_subject_unit`, `program_subject_topic` y `program_subject_reference` de la primera versión de esta sección; la estructura de campos no cambia.

`syllabus_version` (N por `syllabus`; los campos de abajo son de cada versión):

| Campo | Nota |
|---|---|
| `syllabus_id`, `version_number`, `status` | Único por (`syllabus_id`, `version_number`). Estados `DRAFT` (editable, como máximo uno por `syllabus`) y `PUBLISHED` (inmutable). La versión vigente es la `PUBLISHED` de mayor número. |
| `derived_from_version_id` | La versión de la que se copió (`createDraftFrom`); informativo. |
| `formation_group` | Campo de formación o trayecto, texto libre más un orden. Es el agrupador de ambas resoluciones. |
| `introduction` | «Alcances» o «síntesis introductoria». |
| `learning_outcomes` | Lista ordenada: «expectativas de logro» o «capacidades profesionales». |
| `professional_practice` | Prácticas profesionalizantes en entornos formativos (texto, opcional). |
| `evaluation_references` | Referenciales para la evaluación (texto, opcional). |
| `learning_environment` | Entorno de aprendizaje (texto, opcional). |
| `teaching_profile` | Perfil docente (texto, opcional). |
| `resolution_hours`, `weekly_modules` | Carga que fija la resolución: horas y módulos por semana. Informativas; las horas operativas siguen en `Subject` (advertencia 2 de 3.6) y el régimen anual/cuatrimestral en `Subject.periodType`. |
| `bibliography` | Texto o lista (`program_subject_reference`, tipo básica/complementaria). Ninguna de las dos resoluciones que vi la trae por materia, por eso es opcional. |
| `published_at`, `updated_by_id`, `updated_at` | Cambios auditados. |

`syllabus_unit` (N por versión): `ordinal`, `title` (el título en negrita de la resolución), `content` (el texto completo del bloque) y, **opcional**, `syllabus_topic` (`ordinal`, `text`) si el instituto quiere desglosar. La comparación entre planes se hace por título y texto, sin exigir temas.

**Carga completa (P15).** Todos los rubros de la tabla se guardan en el sistema como texto estructurado, también los largos (contenidos, evaluación, entorno): así se pueden buscar, comparar entre planes y mostrar en el catálogo sin abrir el PDF. El PDF escaneado sigue colgado de la resolución (`document_id`) como respaldo. **Alcance de S11:** pantalla de carga por materia (un campo por rubro, con pegado de texto); **no** incluye importar el PDF automáticamente. Cargar el programa de las carreras existentes es una tarea de dirección posterior al desarrollo; la advertencia del chequeo previo marca qué materias quedan sin programa.

**Reglas.**
- Cada materia obligatoria de un plan que se activa debe tener programa (propio o asociado, con una versión `PUBLISHED`): advertencia en el chequeo previo, no bloqueo (P13).
- Una versión `PUBLISHED` es de solo lectura. Para cambiarla, `SyllabusVersion.createDraftFrom(vigente)` copia todos los rubros, unidades y temas a un borrador con el número siguiente; publicar el borrador lo vuelve vigente y deja las anteriores como historial consultable. Una rectificatoria (punto 3 de abajo) es una versión nueva del mismo `syllabus`, no una materia ni un plan nuevos.
- Solo edita (crea borrador, guarda, publica) la materia origen. Las materias que lo tienen asociado lo ven en solo lectura; la pantalla muestra cuántas materias lo comparten antes de publicar.
- Una materia puede **dejar de asociar** y cargar uno propio; el propio nace vacío o como `createDraftFrom` de la versión vigente del asociado, a elección. Las asociaciones solo van entre materias de carrera; los cursos asocian entre cursos (3.8).
- Se asocia el `syllabus`, nunca una materia: no hay ciclos posibles y borrar o reemplazar la materia origen no deja huérfanas a las demás.
- Catálogo y detalle de la materia devuelven la versión vigente (`syllabus` con su origen y si es propio o asociado); el historial de versiones es otro endpoint.
- **Correlativas:** el modelo actual ya distingue `RequirementType.APPROVED` y `PASSED_COURSEWORK` (`ProgramSubjectPrerequisite.java:41-42`), que equivalen a «para rendir final» y «para cursar» de la resolución. No hace falta cambiarlo.
- Los cursos **sí** tienen detalle programático versionado (3.8, DC-180); ya no quedan solo con la lista de módulos.

**Qué muestran estas resoluciones sobre el flujo (y se agrega a 3.1)**
1. **Cláusula de transición.** Enfermería 854/16, art. 3: quienes iniciaron por el diseño anterior «finalizarán sus estudios por dicho diseño»; Radiología lo dice en sus considerandos («derechos adquiridos»). Es la base de R12 y de P8: el pase no es obligatorio. `academic_resolution` guarda esa cláusula como texto (`transition_clause`) y se muestra en la vista previa del lote.
2. **Derogación.** Ambas derogan la anterior (art. 1°). Se guarda `supersedes_resolution_id` (informativo; la vigencia real la fijan los planes).
3. **Rectificatoria.** Radiología 1369/25 deja sin efecto el anexo de la 5308/24 y lo reemplaza por uno corregido, **sin cambiar de resolución ni de plan**. Se modela como `rectifies_resolution_id` más un **nuevo `version` del programa** (no un plan nuevo): corregir el programa no dispara ningún pase.
4. **Duración.** Enfermería: 3 años y 2148 horas. Confirma `total_months` y que las horas totales del plan son un dato propio de la resolución (`resolution_hours` por materia, suma por plan).

### 3.8 Detalle programático de cursos (cambio de alcance del 23-dic, DC-180)

La spec decía que los cursos quedaban con un temario más libre. Hoy ese temario es solo la lista de módulos (`course_subject`), sin contenidos; los cursos pasan a llevar el **mismo detalle programático versionado** que las materias de carrera. No se crea una estructura aparte: **`syllabus`, `syllabus_version` y sus hijos (3.7) se reusan sin cambios**; solo cambia quién los referencia.

- **Quién apunta.** `course_subject.syllabus_id` (nullable, FK a `syllabus`), igual que `subject.syllabus_id`. La unidad que lleva programa es el `course_subject` (el módulo o materia del curso), no el `course`. `syllabus.origin_kind` toma el valor `SUBJECT` o `COURSE_SUBJECT`.
- **Rubros.** Los mismos de 3.7. Un curso suele completar solo `introduction`, `learning_outcomes`, unidades con `title` y `content`, `evaluation_references` y `bibliography`; los demás rubros (formación, carga de la resolución, prácticas profesionalizantes) quedan vacíos y no son obligatorios. No hay rubros distintos para cursos.
- **Versionado y asociación.** Idénticos: `DRAFT` único por programa, `PUBLISHED` inmutable, `createDraftFrom` para una versión nueva, historial consultable, asociación por referencia entre `course_subject`. Un curso que se dicta de nuevo con otro temario publica una versión nueva del mismo programa; si el temario cambia tanto que es otro módulo, se crea el `course_subject` nuevo con programa propio.
- **Qué hay que migrar.** Nada: hoy el temario de un curso es solo la lista de sus `course_subject` (nombre, año, régimen; `GET /courses/{id}/subjects`), sin texto de contenidos (`git grep` sobre `CourseSubject.java` y `Course.java`). La columna `syllabus_id` nace nula y un módulo sin programa se sigue mostrando por su nombre, como hoy.
- **Ruteo y permisos.** Los mismos endpoints con el prefijo de curso (`/course-subjects/{id}/syllabus…`) y el mismo permiso de gestión de la oferta de cursos; lectura en el catálogo público del curso y en el detalle del alumno.
- **Mismo orden de entrega.** S11 entrega primero el modelo y los endpoints de materia y de módulo de curso juntos (mismo código de dominio); la pantalla de materia va con el mockup de E64 y la de curso con su propio mockup, que reusa el editor de programa de la materia.

## 4. Reglas de dominio (R1…R18)

«Hoy» es `LocalDate.now(clock)` (siempre con `Clock` inyectado).

**R1 — Resolución vigente de una carrera.** Es la del plan ACTIVE con `valid_from <= hoy`. Un plan DRAFT o con `valid_from` futura no es vigente.

**R2 — Ingreso.** Toda inscripción nueva nace en el plan de su cohorte, y la cohorte nace en el plan vigente a su `cursada_start`. Las cohortes que ingresan **después de publicar** la resolución nueva entran directo en ella, sin pase ni mapeo. Hoy el código usa «el vigente al crear» (`ProgramCohortRecorder.java:44`); R2 lo ajusta a «vigente al inicio de cursada».

**R3 — Egreso esperado de la cohorte (informativo).** `expected_graduation_on = cursada_start + duración de la carrera en meses − 1 día`. La duración es la definida al crear la carrera, y **puede terminar a mitad de año** (p. ej. una carrera de 2 años y medio: 30 meses; cohorte que empieza el 1-mar-2020 → 31-ago-2022). Ya **no** es «fin de año de ingreso + años» (reemplaza el supuesto anterior). No cambia el plan de nadie: solo alimenta la categoría «fuera de plazo» y las alertas.

**R4 — Lo aprobado se conserva siempre.** Ninguna operación de E64 borra, modifica ni oculta una aprobación (cursada con final aprobado, promoción, equivalencia externa). Toda lectura de «materias aprobadas» incluye las aprobadas **aunque ya no estén en el plan actual** (`KEPT_OUT_OF_PLAN`, «Aprobada (fuera del plan actual)»). Corrige el filtro de `ProgramProgressReader.java:116-121`.

**R5 — Sin efecto retroactivo.** El pase no reescribe fechas, notas ni condiciones de lo aprobado, ni reabre cursadas cerradas, ni invalida mesas rendidas. Una correlativa nueva se exige **hacia adelante**, nunca sobre una aprobación que el alumno ya tiene.

**R6 — Nada se aplica solo.** Ningún job, evento ni activación de plan modifica `program_enrollment.plan_id`. Solo lo hace una acción humana con permiso de aprobación, sobre un lote o un alumno ya aprobado (`actor_person_id` obligatorio). Los jobs permitidos son **de solo lectura**: refrescar conteos de la vista previa y avisar a dirección que hay alumnos pendientes de revisar.

**R7 — Sin mapeo publicado no se pasa a nadie.** Crear lote, vista previa y aplicar exigen un mapeo `PUBLISHED` entre `from_plan` y `to_plan` (`PLAN_MAPPING_NOT_PUBLISHED`). Cambiar el mapeo después de publicado requiere una versión nueva; los lotes ya aplicados quedan atados a la versión con la que se aplicaron.

**R8 — Quiénes son candidatos.** Las inscripciones `ENROLLED` o `PAUSED` asignadas a `from_plan`. `WITHDRAWN` y `COMPLETED` no son candidatos (ver caso «baja o reinscripto»). La vista previa puede filtrar por cohorte, año de ingreso y categoría.

**R9 — Vista previa de afectados.** Para cada candidato se ejecuta el motor de la sección 5 en **modo simulación** contra `to_plan` con el mapeo publicado, y se detectan los casos de 4.2. El resultado es un listado con conteo por categoría y el detalle por alumno (qué se conserva, qué pasa a exigible, qué deja de exigirse, qué nuevas obligatorias), con la recomendación del sistema. La vista previa **no escribe** nada fuera de las tablas del lote.

**R10 — Revisión, envío y aprobación.** Preparación decide por categoría o por alumno (`APPLY` / `POSTPONE` / `EXCLUDE`, con motivo si se aparta de la recomendación). Aplicar exige un paso de confirmación explícito que muestra los conteos finales. Se puede aplicar **por lote** (todos los `APPLY`) o **alumno por alumno**.

**R11 — Aplicación y revalidación.** Cada alumno se aplica en su propia transacción (con bloqueo de fila, como `CurriculumPlanService`). Antes de aplicar se recalcula la huella de hechos del alumno: si cambió desde la vista previa (nueva nota, mesa, trámite, baja) el candidato queda `SKIPPED_STALE` y vuelve a revisión; no se aplica con datos viejos. Es idempotente por `idempotency_key`: repetir el lote no duplica pases. El fallo de un alumno no frena al resto.

**R12 — Cursadas y finales en curso (derecho adquirido).** Para materias con cursada vigente, regular sin final o final pendiente de mesa, el item lleva `legacy_prerequisites = true` o `LEGACY_FINAL_ALLOWED`: esa materia (su final o regularidad actual) se rige por las correlativas y el plan **viejos** hasta aprobarla o vencer su regularidad. Las inscripciones nuevas a otras materias usan solo lo nuevo.

**R13 — Reversible y corregible.** El Director (`apply`) puede revertir un pase individual o un lote entero (`REVERT`: restaura `plan_id`, deja el historial y marca los renglones), siempre con motivo. Puede también corregir un renglón puntual (p. ej. forzar o quitar `approval_transfer` solo para un alumno). Nada borra aprobaciones. Tras revertir, el alumno queda excluido del siguiente lote de ese par de planes hasta que el Director lo habilite.

**R14 — Dos o más resoluciones seguidas.** El pase puede ir a la vigente saltando planes intermedios: se componen los mapeos publicados de la cadena en orden (A→B, luego B→C); una aprobación transferida en un escalón puede transferirse en el siguiente. Si falta un mapeo publicado en algún escalón, no se puede saltar: se pasa escalón por escalón.

**R15 — Cohortes.** La cohorte decide por `cursada_start`. Una cohorte creada con el plan viejo cuya cursada todavía **no empezó** puede reubicarse al plan nuevo con una acción explícita con permiso de aprobación (con vista previa; no tiene aprobaciones, `kind = COHORT_REPOINT`). Una cohorte con cursada iniciada **nunca** cambia de plan por la resolución nueva: sus alumnos se pasan, si corresponde, individualmente por el flujo. No se parte una cohorte a mitad de año de forma automática.

**R16 — `graduation_deadline`.** El campo y `allowsExistingStudentsToContinue` no se aplican hoy en producción (sección 1). Hasta aclarar P6 no se usan como corte en ningún cálculo de E64.

**R17 — Reingreso.** Dos caminos según la carrera:
- **Carrera vigente:** el alumno se reactiva en su inscripción original (P1). Queda marcado «reingreso» y aparece en la próxima vista previa, o en una individual, para que Preparación lo proponga y el Director decida su pase.
- **Carrera ya no vigente (P10):** **no se reactiva**; el alumno se inscribe de nuevo en la carrera nueva (su resolución vigente, como cualquier ingresante, R2). La inscripción vieja queda cerrada y **visible como historial de solo lectura** (qué cursó, qué aprobó) en su trayectoria, pero **no se solapa** con la nueva: no cuenta para el progreso, los créditos ni la matriz de la carrera nueva, y nunca es candidata a un lote de pase. Si dirección quiere reconocerle materias, se hace por el mecanismo existente de equivalencias (`SubjectEquivalence`, `V460`) con resolución y motivo.

**R18 — Datos faltantes e importaciones.** Toda inscripción **importada debe traer año de cohorte y resolución** (P14): la importación rechaza la fila (con motivo) si faltan, y no se asume ninguna fecha. Una inscripción ya existente sin cohorte o sin resolución (anterior a esta regla) se lista como `DATOS_FALTANTES` hasta que dirección la complete. Un candidato sin datos para evaluarse (sin `expected_graduation_on`, sin cursadas legibles, mapeo sin cubrirlo) se lista como `DATOS_FALTANTES` y **no se puede aplicar** hasta corregirlo.

**R19 — Vigencia y alcance del pase (decisión del 21-dic).** La resolución tiene una fecha de vigencia, `academic_resolution.effective_from` (la `valid_from` de sus planes). Los alumnos afectados se determinan **comparando contra esa fecha**, nunca contra la fecha de carga de la resolución ni contra «hoy». La fecha del alumno que se compara es **el inicio de su cohorte** (`program_cohort.cursada_start`), porque es la misma que R2 y R15 usan para asignar plan: una cohorte con `cursada_start >= effective_from` ya nace en la resolución nueva y no es afectada; una con `cursada_start < effective_from` es candidata al pase. Si la inscripción no tiene cohorte (importadas), se usa el 1.º de marzo de `entry_year` (R18); si tampoco hay año, es `DATOS_FALTANTES` y bloquea. No se usa `program_enrollment.enrollment_date` (es la fecha de carga o de alta administrativa y puede ser posterior al ingreso real). **La vigencia no puede ser anterior a la fecha de emisión** (`effective_from >= issued_on`, decisión DC-108): una fecha anterior es error de validación al guardar, con un mensaje claro en el formulario («La vigencia no puede ser anterior a la fecha de emisión»). No hay resoluciones con efecto retroactivo.

### 4.1 Cómo se evalúa a cada alumno después del pase

Se ejecuta el mismo motor de la sección 5 contra `program_enrollment.plan_id`. Antes del pase y de la confirmación, el alumno sigue **100 % bajo su resolución anterior**: el motor, las correlativas, el progreso y el egreso no cambian por el solo hecho de publicar una resolución o un mapeo.

### 4.2 Casos borde obligatorios (por estado real de cada alumno y materia)

Para cada caso: **qué detecta el sistema**, **qué opciones hay en la revisión** y **recomiendo**. Las reglas de regularidad y finales son las vigentes del repo (sección 1), no inventadas.

| # | Caso | Qué detecta el sistema | Opciones en la revisión | Recomiendo |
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

## 6. Workflow de pase controlado (dos firmas)

Todo ocurre por pantallas y acciones de personas con permiso; **no hay proceso automático que cambie planes** (R6). **Preparación** = permisos `academicstructure.resolution_manage` y `academicstructure.resolution_map`; **Aprobación** = `academicstructure.resolution_apply` (sección 8).

| Paso | Qué pasa | Quién | Qué queda |
|---|---|---|---|
| (a) **Cargar la resolución** | Se crea la resolución y su plan en borrador (copia del anterior). Se completan materias y correlativas. Corre el **chequeo previo** (3.6): advierte de materias nuevas por crear, materias con datos distintos y programas sin cargar (3.7); solo bloquea si los créditos no alcanzan. El borrador se guarda y se retoma. | Preparación | `academic_resolution`, plan DRAFT, lista de pendientes |
| (b) **Mapear** | Se completa el mapeo (tipos, `approval_transfer`, `carry_regularity`), se valida (3.3) y se **publica** la versión. Se puede activar el plan para ingresantes (R2) sin pasar a nadie. | Preparación | Mapeo `PUBLISHED` v1, auditoría |
| (c) **Vista previa de afectados** | Se crea el lote; cada candidato se evalúa en simulación y se detectan los casos de 4.2. Listado y conteo por categoría, con el efecto en cada alumno. Recalculable. | Preparación (el Director puede mirar) | Lote `PREVIEWED` |
| (d) **Revisión** | Se revisa por categoría y por alumno; se acepta o cambia la recomendación (`APPLY`/`POSTPONE`/`EXCLUDE`) con motivo. Exportable. | Preparación, con dirección | Decisiones registradas |
| (d2) **Envío a aprobación** | La preparación envía el lote con un resumen (conteos, excepciones, advertencias). | Preparación | Lote `SUBMITTED`, `submitted_by_id` |
| (e) **Aprobación y aplicación** | El **Director** revisa el resumen, puede devolver el lote o aprobarlo, y aplica **por lote** o **alumno por alumno** (R10, R11). Cada pase escribe historial e items, actualiza `plan_id`, publica el evento y avisa al alumno. | **Director** (`apply`) | Lote `APPROVED` → `APPLIED`, `enrollment_plan_transition` + items |
| (f) **Corregir / revertir** | Revertir un pase o un lote, o corregir un renglón (R13), con motivo. | Director | Fila `REVERT`, historial completo |

**Reglas del flujo.** Un lote no se aplica sin (c), (d) y (d2). Quien prepara **no** puede aprobar el mismo lote (dos firmas distintas). Aplicar revalida cada alumno (R11): los que cambiaron desde la vista previa vuelven a revisión. Los pendientes quedan en el lote hasta cerrarlo o cancelarlo. Sin mapeo publicado el flujo no avanza de (b).

**Notificaciones.** Al alumno, una vez por pase: «Tu carrera pasó a la Resolución N: se conservan estas materias, se agregan estas y estas dejan de exigirse» (sin datos de otros alumnos, sin deuda ni montos). Al Director: «lote enviado a aprobación»; a Preparación: «lote aprobado/devuelto» (jobs de solo lectura).

**Alumnos que dejan de estar en un lote.** Un alumno `POSTPONE` queda en el lote o pasa al siguiente lote del mismo par de planes; no hay vencimiento automático.

## 7. Efecto en deuda, «promoción» y facturación

- **Deuda y egreso.** El pase **no cambia** la deuda de nadie ni la condonación de excepciones (`graduation/debtexception`). Las constancias y el egreso siguen bloqueados por deuda en modo `FULL` como hoy (`ApprovedSubjectsEligibilityFactsReader.java:49`). Una materia `NEWLY_REQUIRED` **retrasa** el egreso aunque no haya deuda: la constancia de «materias aprobadas» lista aprobadas por R4, y el título exige el plan vigente cumplido.
- **Promoción.** Decisión vigente según el encargo: «la deuda hace perder la promoción». No encontré esa decisión escrita (sección 1). **Propuesta de interpretación:** el pase de plan **no concede ni quita** promoción de cohorte (descuento) ni régimen promocional de materia; cambiar de plan no interrumpe una promoción en curso salvo que ya la hubiera perdido por deuda con la regla existente. Un alumno pasado a otro plan **conserva** su `StudentDiscount` y su cohorte original (la cohorte de ingreso no cambia por el pase; solo cambia el plan de la inscripción). Se deja como pregunta P5 por tocar dinero.
- **Facturación (APAGADA, no se toca).** Impacto anotado para cuando se prenda: (a) la plantilla de cobro depende de `ProgramYearBillingTemplate` por carrera y año, no del plan (`ProgramEnrollment.currentBillingTemplateId`); un pase **no** debe cambiarla ni reemitir cuotas; (b) si el plan nuevo agrega materias/años extra, la facturación seguirá la plantilla de la cohorte original: hay que decidir si un alumno atrasado paga cuotas extra, un tema comercial a **no** resolver en E64 (queda como pregunta futura al encender billing); (c) los puertos `enrollment → billing` existentes (`EnrollmentBillingTemplateChangePort`) no se usan en E64. Cero cambios en `billing/**` en todas las rebanadas.
- **Modo de facturación.** El flujo debe funcionar con `BillingMode.OFF` (hoy): no lee deuda ni cuotas para decidir el pase (la deuda no es condición del pase ni de la vista previa). Lo único que lee billing es la señal de riesgo (sección siguiente), ya protegida por `BillingMode.FULL` (`CombinedRiskLister.java:50`).
- **Alertas de riesgo.** Nueva señal académica «Fuera de plazo de cohorte» (`hoy > expected_graduation_on` sin egresar) en `StudentAcademicSignalsView`/`CombinedRiskLister`, sin depender de billing; y la pantalla de alertas distingue «pasable a resolución N» de «ya pasó».

## 8. Permisos y auditoría

Roles reales del repo: Director, Subdirector, Administrativo, Preceptor, Docente, Alumno (el módulo `approvals` ya trata Director y Subdirector, `approvals/package-info.java`). **Ambigüedad de nombres (E61):** la UI puede rotular al rol `DIRECTOR` como «ADMIN»; la spec habla de permisos y de `DIRECTOR` como rol de código.

| Permiso | Qué habilita | Se asigna a |
|---|---|---|
| `academicstructure.resolution_view` | Ver resoluciones, mapeos, lotes e historial | Director, Subdirector, Administrativo; Preceptor solo los alumnos de su cohorte |
| `academicstructure.resolution_manage` | Crear/editar resolución y plan en borrador, correr el chequeo previo | Administrativo, Subdirector |
| `academicstructure.resolution_map` | Editar y **publicar el mapeo**, crear lote, vista previa, decidir y **enviar a aprobación** | Administrativo y Director (el Subdirector lo hereda del Administrativo, `RoleInheritance.java`, como en S1) |
| `academicstructure.resolution_apply` | **Aprobar y aplicar** un lote o un alumno, revertir, corregir renglón, reubicar cohorte, corregir `expected_graduation_on` | **Director** |
| (propio) | Ver «mi plan y mi pase» | Alumno, solo el propio |

**Dos firmas:** `submitted_by_id` (con `map`) ≠ `approved_by_id` (con `apply`); si un mismo usuario tuviera ambos permisos, igual no puede aprobar lo que preparó. Autorización con `@PreAuthorize` por controller; entradas en el catálogo de políticas (`PolicyCatalogTest`). Toda escritura deja `audit_log` (3.5) con actor humano; un Preceptor o Docente que intenta aplicar recibe 403; el Alumno nunca ve datos de otros. Si el repo no tiene aún un sistema de permisos por código, estos nombres se implementan como políticas sobre roles; el mapa permiso→rol queda en un solo lugar para poder cambiarlo.

## 9. Datos históricos a migrar

Migraciones (todas con script de verificación previo en `pre-migration-checks.sql` donde corresponda):

1. **Resoluciones iniciales.** `V490` creó un plan v1 por carrera con `valid_from = current_date` (la fecha de ese deploy, **no** la histórica: `V490:17-20`). Backfill: una `academic_resolution` por plan existente con `number = 'SIN-DATOS-<programId>-v<version>'` (marcada «pendiente de carga») y `effective_from = valid_from`. **Acción de dirección** (no automática): cargar el número y la fecha real; hasta entonces el sistema funciona, solo muestra «Resolución sin cargar».
2. **Planes históricos con `valid_from` incorrecta.** Si la fecha de v1 es la del deploy, los alumnos ingresados antes parecen haber entrado «antes de la vigencia». El flujo de pase **no usa** `valid_from` del plan de origen, solo el mapeo y el plan destino, así que no los afecta; se corrige igual desde pantalla (R2/R9 usan `valid_from` para cohortes **nuevas**).
3. **`expected_graduation_on` de cohortes e inscripciones existentes.** Cohorte: R3 con `cursada_start` y `total_months` de su plan (backfill `total_years * 12`). Inscripción: copia de la cohorte; **sin cohorte no se calcula ni se supone nada** (R18): queda `DATOS_FALTANTES` para que dirección cargue cohorte y resolución. Las importaciones nuevas exigen ambos datos (coordinar con el formato de importación de E63). Se genera un **reporte previo** (hoja de dirección) con cuántos alumnos quedarían pasables **si** hubiera un plan más nuevo, antes de activar cualquier plan.
4. **Mapeo para planes ya existentes.** Si en producción ya hay dos planes de una carrera (EXPIRED + ACTIVE), se generan los borradores de mapeo asistidos y quedan en `DRAFT`: no se publica ninguno ni se crea lote hasta que Preparación lo decida. No hay pase masivo sorpresa el día del deploy porque nada se aplica solo.
5. **Historial inicial.** Cada inscripción activa recibe una fila `IMPORT_BACKFILL` con su plan actual (sin items), para tener «desde cuándo está en este plan».
6. **Primer deploy sin pases.** El deploy no cambia el plan de nadie. La función de aplicar lotes sale detrás de una bandera (`app.plan-transition.apply-enabled=false`) que se prende cuando Preparación y el Director revisaron un lote de prueba en modo vista previa.

### 9.1 Migraciones Flyway

Desde la DC-92 no hay reservas por bloque: cada rebanada toma el número de `scripts/next-migration.sh` justo antes de mergear y lo revalida con `--check <n>`. La columna «Número» de las rebanadas pendientes queda «a asignar». Los números son estrictamente crecientes y no se reutilizan; un número ya mergeado no se edita. Todas son aditivas (columna nulable → backfill → `not null`/`validate` en el mismo archivo cuando el backfill es seguro).

| Número | Rebanada | Contenido | Notas |
|---|---|---|---|
| V628 | S1 | `academic_resolution`, `curriculum_plan.resolution_id` (nulable, con FK validada) y backfill con una resolución «SIN DATOS» por plan | Hecha en S1 |
| V629 | S1 | Acciones de auditoría `RESOLUTION_CREATED`/`RESOLUTION_UPDATED`, tipo de entidad `ACADEMIC_RESOLUTION` y permisos `academicstructure.resolution_view`/`manage` (módulo `academic`, para ADMINISTRATIVO) | Hecha en S1. **Desvío de la spec:** `resolution_id` queda **nulable** (no `not null`) porque los planes se crean por varios caminos, incluidos scripts SQL de test; el servicio asigna siempre una resolución, y el `not null` se difiere a S4. |
| V660 | S2 | `curriculum_plan_mapping` y `curriculum_plan_mapping_item`, índices únicos parciales de un `PUBLISHED` y un `DRAFT` por par, forma de cada fila por tipo y `merge_rule` (`ALL`/`ANY`) en CHECK | Tomado con `next-migration.sh` el 21-dic (develop llega a V656) |
| V661 | S2 | Acción `PLAN_MAPPING_PUBLISHED`, tipo de entidad `CURRICULUM_PLAN_MAPPING` y permiso `academicstructure.resolution_map` (Administrativo y Director) | |
| a asignar | S4 | `plan_transition_batch` y `plan_transition_candidate` (estados con `SUBMITTED`/`APPROVED`, firmas) y acción `PLAN_TRANSITION_BATCH_PREVIEWED` | |
| a asignar | S5 | `enrollment_plan_transition` y `enrollment_plan_transition_item`, índice de idempotencia, backfill `IMPORT_BACKFILL` de inscripciones activas, acciones `PLAN_TRANSITION_BATCH_APPLIED`, `ENROLLMENT_PLAN_TRANSITIONED`, `PLAN_TRANSITION_POSTPONED` | |
| a asignar | S6 | Marca de exclusión posterior a una reversión en `program_enrollment` y acción `ENROLLMENT_PLAN_TRANSITION_REVERTED` | |
| a asignar | S7 | `total_months` nulable en `program` y `curriculum_plan`, backfill `total_years * 12` | |
| a asignar | S7 | `expected_graduation_on` en `program_cohort` y `program_enrollment`, backfill con R3 y P14, `validate` y acción `COHORT_EXPECTED_GRADUATION_CHANGED` | |
| a asignar | S11 | `syllabus`, `syllabus_version`, `syllabus_learning_outcome`, `syllabus_unit`, `syllabus_topic`, `syllabus_reference`, `subject.syllabus_id` y `course_subject.syllabus_id` (3.7 y 3.8), con auditoría de cambios y migración del temario libre de los cursos | Estructura validada con las resoluciones de Enfermería y Radiología (3.7); carga completa en el sistema (P15) |
| a asignar | S11/S8 | Reserva: ajuste de la estructura de programa tras validarla, o la marca de reingreso de S8 si hiciera falta | |

**Sin migración:** S8 (el reingreso reutiliza los estados existentes; ver la última fila de 9.1), S3 (lectura que conserva: `ApprovalSource.PLAN_TRANSFER` es un enum de código, no una columna), S9 (el seed es código del perfil `demo`, no Flyway) y S10 (bandera de configuración). Si hicieran falta más de 10 números, se piden comentando en #2535 antes de crear el archivo. Los PRs de otras épicas que entren a `develop` antes no cambian este bloque; si una migración de E64 llegara a `develop` con un número menor que uno ya usado, se renumera dentro del bloque.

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

### 10.1 Seed de demo y pruebas de punta a punta (E2E)

**Seed** `DemoPlanTransitionSeedStep` (`DemoSeedStep` con `order()` propio, `@Profile("demo")`; no corre en producción ni toca la base real). Es idempotente y usa **fechas relativas al reloj** (`DemoClock`), nunca fechas fijas: todas las fechas se derivan de «hoy» del reloj (p. ej. inicio de cohorte = hoy − N meses). Siembra una carrera de duración definida en meses (30 meses, para ejercitar R3), una **resolución vigente** (plan A) y una **resolución nueva** (plan B) con su **mapeo publicado** y alumnos en estas situaciones:

| # | Situación | Qué debe verificarse |
|---|---|---|
| 1 | Alumno **al día** | No cambia nada al publicarse la resolución nueva ni al aplicar el lote (`plan_id`, aprobadas y «qué le falta» idénticos) |
| 2 | Alumnos **nuevos** que ingresan después | Entran directo en B, sin pase |
| 3 | Atrasado al que le reconocen casi todo | Queda con una materia adicional obligatoria (`NEWLY_REQUIRED`) |
| 4 | Aprobadas que en B ya no sirven | `KEPT_OUT_OF_PLAN`: se conservan en el historial, no cuentan |
| 5 | Aprobada que B reemplaza por otra | El Director decide si se transfiere (`approval_transfer`); ambos caminos probados |
| 6 | Correlatividades que cambian | Matemática 1 ahora habilita Matemática 2 |
| 7 | Cursada aprobada, parciales aprobados, **sin final** | Regularidad llevada o final del plan viejo, según el mapeo |
| 8 | **Intentos de final agotados** (según `max_final_exam_attempts` de la materia) | No se arrastra; la materia vuelve a exigible |
| 9 | Le falta **solo un final** | **No se pasa** (protegido) |
| 10 | Materia **en curso** | Recomendación de postergar; `legacy_prerequisites` si se aplica |
| 11 | **Egreso en trámite** | Bloqueado (`EGRESO_EN_TRAMITE`) |
| 12 | **De baja que reingresa** | Reactivada la original; aparece como `REINGRESO` en la vista previa |

(El caso «más de un año sin rendir» **no** se siembra: no es regla del sistema, P11.)

**E2E (Playwright, `e2e/specs/demo`, config `playwright.demo.config.js`)** — un spec `plan-transition.spec.js` con el flujo completo: cargar resolución (chequeo previo) → mapear y publicar → vista previa con **conteos por categoría** → revisión → envío a aprobación por Preparación → **aprobación del Director** (usuario distinto) → aplicar → verificar historial, el motor «qué le falta» de cada alumno y que los **no afectados quedan idénticos** → **revertir un caso** y verificar. Cada test crea sus propios datos por API (convención de `e2e/README.md`) y se puede repetir sin depender de un estado previo. Más pruebas negativas: aplicar sin mapeo publicado, aprobar el propio lote, Preceptor intentando aplicar.

**ITs de backend con reloj controlable** (`MutableClock`): cada situación 1–12 como IT del motor y del lote, incluida la revalidación (un alumno cambia entre la vista previa y la aplicación) y `egreso esperado = inicio + duración` para 30, 36 y 24 meses.

**Aporte de cada rebanada al seed y a los tests** (el seed crece de a poco, no se arma al final): S1 siembra resolución A y B; S2 el mapeo publicado y el chequeo previo; S3 las aprobadas conservadas (situaciones 4, 6); S4 los 12 alumnos y la vista previa; S5 la aprobación y aplicación; S6 la reversión; S7 las cohortes por duración (situación 2); S8 trayectoria y reingreso (12); S9 el spec E2E completo y el runbook.

## 11. Pantallas necesarias (listadas, sin diseñar)

El diseño va **después**, con `ux-advisor` y mockups como Artifact (`mockup-direccion-b`); no se codifica ninguna sin mockup aprobado. Antes: revisar pantallas hermanas y `docs/context/ui-criterios.md`.

0. **Chequeo previo de la resolución** (Preparación): advertencias (materias nuevas por crear, datos distintos, sin programa) y el bloqueo por créditos insuficientes, con acceso directo a crear la materia y volver al mismo borrador.
0b. **Programa de la materia en la resolución** (Preparación): unidades y temas ordenados, carga horaria, objetivos y bibliografía (3.7).
1. **Resoluciones** (Preparación): lista, alta/edición, documento adjunto, planes asociados.
2. **Mapeo entre resoluciones** (Preparación): tabla materia vieja ↔ nueva con tipo, `approval_transfer`, `carry_regularity`, estado de validación (errores y advertencias), versiones y publicar.
3. **Vista previa de afectados** (Preparación; lectura Director): conteo por categoría, listado filtrable (cohorte, año de ingreso, categoría), detalle por alumno (conservadas / nuevas obligatorias / ya no exigidas / casos 4.2) y exportación.
4. **Revisión, envío y aprobación del lote** (Preparación revisa y envía; Director aprueba y aplica): decisión por categoría y por alumno con motivo, confirmación final con conteos, aplicar por lote o individual, reintentar fallidos.
5. **Historial y corrección** (Director): pases por alumno y por lote, revertir, corregir un renglón.
6. **Cohortes**: «Egreso esperado» y etiqueta de plazo; acción «reubicar cohorte» (R15).
7. **Alumno → Plan y trayectoria** (Director/Administrativo/Preceptor): resolución asignada, historial de pases, materias con los estados de la sección 5.
8. **Portal del alumno: «Mi plan»**: aviso del pase y lista de materias conservadas / nuevas / ya no exigidas.
9. **Matriz de estado y alertas** (extensión): columna/filtro de plan y señal «fuera de plazo de cohorte»; la ayuda de cada pantalla tocada se actualiza (`workflow.md` §5).

## 12. Plan de rebanadas verticales

Estimación en días de una sesión con revisión; `D` = dependencia. Orden de merge = orden numérico. El **mapeo** y la **vista previa de afectados** son las primeras rebanadas. **Cada rebanada aporta su parte del seed de demo y de los tests** (10.1); no se deja para el final. Las estimaciones ya incluyen esa parte (+0,5 a 1 día por rebanada).

| # | Rebanada | Contenido | Est. | D |
|---|---|---|---|---|
| S1 | **Resolución como dato** | `academic_resolution`, `curriculum_plan.resolution_id`, backfill, CRUD, permisos `manage`/`view`, errores y auditoría; pantalla 1; seed: resolución A y B | 4–5 | — |
| S2 | **Mapeo y chequeo previo (backend)** | tablas de mapeo y versiones, borrador asistido, validación (3.3) con fusión N→1 (`merge_rule`, DC-96), chequeo previo de materias (3.6), publicar, `outdated`, bloqueo de activación por créditos, permiso `map`; seed: dos resoluciones de la misma carrera con un cambio real de plan y el mapeo publicado | 5–6 | S1 |
| S2b | **Mapeo y chequeo previo (pantallas)** | pantallas 0 y 2 sobre la API de S2, con mockup aprobado antes de programar (DC-96: la grilla de años y cuatrimestres con marcas de lo que cambió, y el mapeo pregunta solo lo que no se deduce) | 1–2 | S2 |
| S2c | **Firma 1: aprobación de la resolución** | estado `SUBMITTED` del mapeo, enviar al Director, publicar o devolver con observaciones (solo Director), auditoría; hasta S2c el mapeo lo publica quien tiene `resolution_map` (nada lo consume antes de S4) (DC-100) | 2–3 | S2 |
| S3 | **Lectura que conserva (R4)** | `PLAN_TRANSFER`, `KEPT_OUT_OF_PLAN`, unión de aprobadas en progreso/matriz/constancias; sin pases (cierra el hueco `ProgramProgressReader.java:116`); seed: situaciones 4 y 6 | 4–5 | — (paralela a S1/S2) |
| S4 | **Motor en simulación + vista previa** | candidatos por defecto: fuera de plazo (DC-99); job de cierre de período que arma el lote sugerido y avisa (DC-100); `PendingCurriculumEvaluator` (vigente y simulación), detección de los 12 casos y categorías, lote y candidatos; pantalla 3; seed: los 12 alumnos | 7–8 | S2, S3 |
| S5 | **Envío, aprobación y aplicación (dos firmas)** | pase de un solo alumno que reemplaza `plan-change` (DC-98); decisiones, `SUBMITTED`/`APPROVED`, permiso `apply`, separación de funciones, revalidación, aplicar por lote/individual, historial e items, evento y aviso; pantallas 4 y 8; IT de situaciones 1–12 | 6–7 | S4 |
| S6 | **Revertir y corregir** | reversión de pase/lote, corrección de renglón, exclusión posterior; pantalla 5 | 3–4 | S5 |
| S7 | **Duración de carrera y cohortes** | `total_months` en carrera y plan (backfill), alta/edición de carrera en meses, R3, columnas en cohorte e inscripción, R2 ajustado, reubicación (R15); pantalla 6; seed: carrera de 30 meses y nuevos ingresantes | 4–5 | S1 |
| S8 | **Trayectoria, alertas y reingreso** | pantallas 7 y 9, señal «fuera de plazo», acción de reingreso (R17, P1/P10) | 4–5 | S5 |
| S9 | **Seed completo y E2E de punta a punta** | `DemoPlanTransitionSeedStep` terminado con fechas relativas, spec Playwright del flujo completo (10.1), pruebas negativas, ITs con reloj controlable que faltan | 4–5 | S5, S6 |
| S11 | **Detalle programático por materia y por curso** | `syllabus` y `syllabus_version` con unidades y temas, versionado, carga completa (P15), copia con `createDraftFrom`, programa propio o asociado, lectura en el catálogo, también para módulos de curso (3.8, DC-180); pantalla de carga por materia (mockup E64, bloque «Programa») y por curso (mockup propio); campos de resolución (`transition_clause`, `supersedes_resolution_id`, `rectifies_resolution_id`) en S1; seed: programa de las materias de la demo; **estructura ya validada con las dos resoluciones (3.7)** | 7–9 | S1 (antes de S2 conviene tener la estructura validada) |
| S12 | **La resolución a la vista** | especialista `PlanResolutionFinder` en `academicstructure.api`; resolución del plan de la inscripción en padrón (columna y filtro), ficha, «Mis carreras», matriz y exportación, acta de cierre, retención; marca «otra resolución» en comisión, asistencia, notas y cierre (DC-97); sin migración | 5–6 | S1 |
| S10 | **Encendido** | bandera `apply-enabled`, lote de prueba en vista previa en el ambiente real, runbook | 1–2 | S9 |

Camino crítico: S1 → S2 → S4 → S5 → S9 (≈ 27–32 días). Paralelizable: S3, S7 y S11. La de mayor riesgo es S5 (cambia `plan_id` de alumnos reales): sale con la bandera apagada y se prende en S10 tras el E2E verde. Cada rebanada pasa por el flujo de la célula (plan, contrato OpenAPI si hay endpoints, revisión independiente) y lleva `(E64 …)` en el PR. El seed no debe depender del reloj real: hay otra sesión arreglando el seed actual por fechas fijas; S1 se coordina con ese arreglo antes de agregar pasos.

## 13. Preguntas abiertas para el dueño

**Ya respondidas (20-dic) e integradas:** P1 reingreso, P2 (no pasar a quien solo le falta un final), P3 (decide el director por reemplazo), P4 (no suma créditos), P5 (no toca promociones), **P6** (solo dato, sin corte), **P7** (egreso = inicio + duración de la carrera), **P8** (ningún pase automático), **P9** (dos firmas: preparación y aprobación del Director; el rótulo «ADMIN» de la UI no cambia los permisos), **P11** (alcanzan las reglas vigentes).

**Ya respondidas en la última ronda (20-dic) e integradas:** **P10** (reingreso con carrera no vigente: nueva inscripción en la carrera nueva, historial sin solape; R17), **P12** (las materias llevan detalle programático; estructura en 3.7, rebanada S11), **P13** (el chequeo advierte; bloquea solo la falta de créditos; 3.6), **P14** (toda inscripción importada trae cohorte y resolución; R18), **P15** (el programa se carga completo en el sistema, 3.7).

**Sin preguntas abiertas.** La P15 (alcance de la carga del programa) se respondió el 21-dic: se carga **todo en el sistema**, no se adjunta el PDF en su lugar.

## 14. Decisiones que tomé (criterio propio, con su porqué)

1. **Nada automático:** ningún job ni evento escribe `plan_id` (R6); los procesos de fondo son de solo lectura. Es lo que confirmó el dueño (P8).
2. **Permisos, no roles:** `academicstructure.resolution_view/manage/map/apply`. Evita la ambigüedad del rótulo «ADMIN» (E61) y permite cambiar quién hace qué sin tocar el flujo.
3. **Dos firmas con separación de funciones:** el que prepara no puede aprobar su lote, aunque tenga ambos permisos.
4. **Mapeo versionado y publicado**, con validación bloqueante; cinco tipos (`SAME`, `EQUIVALENT`, `REPLACED`, `REMOVED`, `ADDED`).
5. **Chequeo previo de materias** antes de mapear (3.6): **advierte**, y solo bloquea la falta de créditos (P13), con el borrador guardado. Se apoya en reglas reales: la materia es compartida entre planes y el sistema ya bloquea cambiar horas/intentos de una materia activa con comisiones.
6. **Egreso esperado = inicio + duración en meses − 1 día**, con `total_months` aditivo (backfill `total_years*12`): hoy la carrera solo guarda años enteros. Cambia el ejemplo anterior (2020-1C, 3 años da feb-2023, no dic-2023).
7. **Reglas de regularidad y finales tomadas del repo** (sección 1); no se agrega «un año sin rendir» (P11).
8. **Lote con revalidación al aplicar**; postergar antes que forzar; derecho adquirido para lo en curso (R12).
9. **Seed y E2E por rebanada** y no al final; el seed usa el reloj de demo y fechas relativas, solo en perfil `demo`.
10. **Facturación sin tocar**; el flujo no lee deuda.
11. Las equivalencias externas (`SubjectEquivalence`) no se reutilizan para el pase interno; se agrega `PLAN_TRANSFER`.
12. **Programa por materia y versionado** (corregido el 23-dic según la decisión de Gabriel del 21-dic, noche): vive en un `syllabus` al que apunta `Subject`, ya no por plan; dos materias con el mismo nombre difieren por código y por programa, y un temario nuevo es una versión nueva de la materia (3.7).
13. **Reingreso a carrera no vigente = inscripción nueva**; la vieja queda como historial que no suma a la nueva (R17).
14. **Programa completo en el sistema** (P15): sin importador de PDF en S11; la carga es manual por materia y no bloquea la activación del plan.
15. **Los cursos reusan la misma estructura de programa** (3.8, DC-180): evita un segundo modelo de unidades y versiones; el temario libre actual pasa a ser la versión 1.

Revertir cualquiera de estas decisiones se resuelve en esta spec antes de implementar.
