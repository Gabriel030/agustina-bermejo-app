# Pedido 2272 — Calendario del Docente (`/me/calendar` con clases, mesas y plazos)

> Spec corta, funcional y técnica, sin código. Issue [#2272](https://github.com/Gabriel030/agustina-bermejo-app/issues/2272), rebanada backend de #2205 (decisión del dueño del 16-dic, P21); relacionado con #2188 (punto 8) y #2189 (punto 4); tracker #2130. DC-52 (11-dic) ya había dicho que el Docente tendría un calendario propio. Sesión `sess-specs2`, 23-dic-2026. Relevada contra `origin/develop` (`3cd0720d6`). Backend con **cambio de contrato aditivo** (ningún campo existente cambia).

## 1. Qué se pide

Que el Docente vea en el calendario sus **clases** (los horarios de las comisiones que dicta, sin feriados ni comisiones cerradas), las **mesas de examen que integra** y sus **plazos**, con la pantalla que ya usa el alumno. El alumno no cambia.

## 2. Relevamiento (verificado)

| Qué | Hoy | Evidencia |
|---|---|---|
| Endpoint | `GET /me/calendar` resuelve con `currentStudentService.findCurrentStudent()`; sin perfil de alumno responde `readEmpty` | `academicrecord/controller/MeCalendarFeedController.java:59-68` |
| Qué trae `readEmpty` | Desde E61 (`12cc90ceb`, #2593) trae los **feriados** del instituto para cualquier rol: el Docente hoy ve un calendario con solo feriados | `ReadMyCalendarService.readEmpty` → `StudentCalendarProvider.institutionEvents` |
| Fuentes de eventos | `ClassEventSource`, `ExamBoardEventSource`, `EvaluationEventSource`, `HolidayEventSource`, todas implementan `CalendarEventSource.eventsFor(CalendarQuery)`; el tipo del evento es `CLASS`, `HOLIDAY`, `EXAM_BOARD`, `DUE_DATE`, `ASSIGNMENT` o `EVALUATION` | `academicrecord/specialist/` |
| La consulta | `CalendarQuery(studentId, from, to, activeSections, holidays)`; `ClassEventSource` solo usa `activeSections` (comisión, tipo, período) y no el alumno | `ClassEventSource.eventsFor` |
| Comisiones del Docente | `GET /me/teaching-sections` devuelve `TeachingSectionResponse` con `slots`; el docente actual sale de `CurrentInstructorIdFinder.findCurrentInstructorId()` | `academicstructure/controller/MeTeachingSectionController.java`, `academicstructure/api/CurrentInstructorIdFinder.java` |
| Mesas del Docente | Las mesas guardan sus docentes en `ExamBoardInstructor`; `ExamBoardEventSource` lee solo por alumno (`StudentExamBoardReader.listForStudent`) | `evaluation/entity/ExamBoardInstructor.java` |
| Plazos del Docente | **No hay dato de plazos del Docente** en el código: `SectionEvaluationConfig` guarda fechas de entrega de TP (`tp1DueDate`…) que son del alumno; no existe una «fecha límite de configuración de evaluación» | `evaluation/entity/SectionEvaluationConfig.java`; `git grep -n -i deadline -- backend/src/main/java/com/red_escuela/backend/evaluation` sin resultados de plazos docentes |
| Feed `.ics` | El token del feed se rota por alumno (`rotateMyCalendarFeedToken`) | `MeCalendarFeedController.java:79-88` |
| Front | El ítem «Calendario» ya está en el menú de todos los roles y `/docente/calendario` lo espera `navModel.test.js`; la pantalla es `AlumnoCalendario` | `frontend/src/routes/roleMenu.js:10`, `frontend/src/features/workspace/pages/AlumnoCalendario.test.jsx:68` |

## 3. Diseño (PROPUESTA)

- El proveedor deja de estar atado al alumno: `MyCalendarProvider.eventsOf(studentId, …)` pasa a recibir un **dueño del calendario** (`CalendarOwner`: alumno o docente), y el controller elige el proveedor según quién está autenticado. El alumno sigue por el mismo camino; solo el docente suma un proveedor nuevo `InstructorCalendarProvider`.
- Clases: `InstructorCalendarProvider` arma `activeSections` con las comisiones activas que dicta (titular o adjunto) y reutiliza `ClassEventSource` **sin cambios**; así las clases canceladas y los feriados se tratan igual que para el alumno.
- Mesas: un lector nuevo en `evaluation/api` (`InstructorExamBoardReader`) devuelve las mesas donde figura el docente (`ExamBoardInstructor`); `ExamBoardEventSource` se parte en la parte de lectura (por alumno o por docente) y la de armado del evento, sin duplicar el armado.
- Fuentes que solo valen para alumnos (`EvaluationEventSource`, entregas) no se ejecutan para el docente.
- Plazos: no se inventan. Ver decisión 1.
- `hasActiveEnrollments` en la respuesta sigue significando «hay cursada activa»; para el docente vale `true` si dicta alguna comisión activa (la pantalla lo usa para el estado vacío).
- Sin migración. El rango máximo (`MAX_RANGE_DAYS`) y la cabecera `Cache-Control` privada no cambian.

## 4. Rebanadas

| Rebanada | Entrega | Tamaño | Migración | Pantalla |
|---|---|---|---|---|
| S1 | Proveedor del Docente con clases y mesas, `CalendarOwner`, tests de integración (Docente con y sin comisiones, mesas, adjunto, comisión cerrada, alumno sin cambios) y `scripts/contract-diff.sh` | ≤100k | 0 | — |
| S2 | Plazos del Docente, según decisión 1 | ≤60k | según decisión | — |
| S3 | Feed `.ics` del Docente, según decisión 2 | ≤60k | 1 posible (token por persona) | — |
| S4 | Frontend: `AlumnoCalendario` se reutiliza en `/docente/calendario` y «Ver calendario» en Próximos eventos del Inicio del Docente | ≤60k | 0 | Reutiliza la pantalla del Alumno: `revision-pantalla` (claro y oscuro, 1280 y 390); el mockup de DC-52 y del Inicio del Docente rige |

S4 depende de S1 y se puede hacer en paralelo con S2 y S3.

## 5. Criterios de aceptación

- **CA-1** Dado un Docente titular de una comisión con clases martes y jueves, cuando pide el calendario de un mes, entonces recibe un evento `CLASS` por cada martes y jueves del período que no sean feriado ni clase cancelada.
- **CA-2** Dado un Docente adjunto, cuando pide el calendario, entonces ve las clases de esa comisión igual que el titular.
- **CA-3** Dada una comisión cerrada o fuera de período, cuando el Docente pide el calendario, entonces no aparece ninguna clase de esa comisión.
- **CA-4** Dado un Docente que integra una mesa de examen, cuando pide el calendario de ese mes, entonces ve un evento `EXAM_BOARD` con la materia, la fecha y la hora; no ve mesas donde no figura.
- **CA-5** Dado un Docente sin comisiones ni mesas, cuando pide el calendario, entonces recibe los feriados y `hasActiveEnrollments` en `false`.
- **CA-6** Dado un alumno, cuando pide el calendario, entonces la respuesta es idéntica a la de antes del cambio (`scripts/contract-diff.sh` sin diferencias incompatibles y test de integración existente en verde).
- **CA-7** Dado un Docente, cuando pide el calendario de otra persona (parámetros o identificadores ajenos), entonces solo recibe el suyo: el servidor no acepta el id del docente del cliente.
- **CA-8** Dado un usuario con los dos perfiles (alumno y docente), cuando pide el calendario, entonces recibe los dos juntos, sin eventos duplicados (decisión 3).

## 6. Verificación

Backend: `backend/dev-test` con `MeCalendarIntegrationTest` y la clase nueva del Docente. Contrato: `scripts/contract-diff.sh`. Frontend (S4): `npx vitest run src/features/workspace`, lint y build.

## 7. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| 1 | (b) Sí se crea la fecha límite de carga de evaluaciones por período, cargada por Dirección | Gabriel |
| 2 | (b) El Docente no tiene feed `.ics` por ahora | Recomendada |
| 3 | (a) Quien es alumno y docente a la vez ve un solo calendario con los dos | Recomendada |

