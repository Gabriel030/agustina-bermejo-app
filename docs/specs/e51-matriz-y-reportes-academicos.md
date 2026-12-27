# E51 — Matriz de estados y sección de reportes académicos: remanente

Estado: **spec para revisión del dueño** (no hay código en este PR). Épica E51, issue #1965. Autor: sesión `sess-specs`, 21-dic-2026.
La issue es del 10-dic y la entrega A y B (matriz y su exportación) ya está en `develop`. Esta spec cubre solo lo que falta: los otros 24 tipos del catálogo.

## 0. Resumen

1. Hecho en `develop` (verificado con `git log origin/develop --grep E51` y leyendo `reports/domain/ReportType.java`): plantilla común de exportación con firmantes (#2050, #2110), firmantes por reporte (#2101), matriz de estados con backend y pantalla (#2118, #2127), índice por categoría y casilla «Reportes» en Firmantes (#2122), ajuste de la matriz al lienzo (#2331).
2. De los 25 tipos del catálogo, **solo `STATUS_MATRIX` figura disponible**. Los otros 24 se muestran «Próximamente».
3. Esta spec reparte el remanente así: Alumnos (C) y Situación académica / Inasistencias (D) son de E51; **las cantidades demográficas son de E39 S4** (decisión de la issue) y acá solo se enlazan.
4. Orden propuesto: primero los reportes de Alumnos que reutilizan el patrón de la matriz (S1–S3), después Inasistencias y Situación académica (S4–S6). Historial de becas y Sistema Federal de Títulos quedan bloqueados (ver sección 3).

## 1. Qué hay hoy (verificado)

| Pieza | Dónde | Estado |
|---|---|---|
| Catálogo de 25 tipos en 4 categorías | `reports/domain/ReportType.java`, `ReportCategory.java` | solo `STATUS_MATRIX` disponible |
| Exportador con plantilla | `reports/specialist/ReportExporter.java` (`ReportExportRequest(type, listing, fileBaseName, …)`) | listo, PDF y planilla |
| Firmantes por tipo | `ReportSignatoryResolver`, `ReportSignatorySettingWriter` | listo |
| Matriz | `GET /reports/status-matrix` y `/export`, permisos `reports.read_status_matrix` y `reports.export` | listo |
| Lectura de la matriz | `enrollment/api/StatusMatrixReader` | listo |
| Módulo `reports` | `allowedDependencies = shared, identity::*, graduation::api, enrollment::api` | no depende de `attendance` ni de `evaluation` |
| Asistencia por comisión | `attendance/usecase/record/GetCourseSectionAbsenceReport*`, `GetProgramSectionAbsenceReport*` | existe, sin `api` para `reports` |
| Egresables | `graduation/certificate/specialist/EligibleGraduateLister` | existe |
| Exportación de padrón | `identity/specialist/StudentExportReader` | existe (E39) |

## 2. Solapamientos declarados

- **E39 (#1950, PR #2658):** S4 hace el reporte demográfico (por carrera, año, sexo, tramo de edad); S5, rendimiento por materia. E51 **no** implementa `COUNT_BY_*` ni `SUBJECTS_PER_STUDENT_COUNT`. Hay que decidir si esos tipos del catálogo se habilitan desde E39 (Q1).
- **E47 (#1960, PR #2665):** define qué materias cuentan para egresar y para el promedio. `AVERAGES` y `GRADUATES` dependen de esa definición: S5 y S6 esperan a E47 o usan la regla vigente declarada en el encabezado (Q4).
- **E42 (#1953):** `INSTRUCTOR_ABSENCE_COUNT` es asistencia docente; sale en E42, no acá (Q2).
- **E50 (cohorte):** el filtro de cohorte de la matriz ya existe; los demás reportes lo reutilizan.
- **E64 (mapeo/resoluciones):** «materias del ciclo siguiente» y «sin cursar» deben leer el plan vigente del alumno, no el plan actual de la carrera. Se consume lo que ya publica `enrollment::api` y no se recalcula.
- **E57/E58 (billing):** «Historial de becas» exige leer `billing/discount`; `reports` no puede leer facturación. Bloqueado hasta que billing exponga una `api` (Q3).
- **E38 (legajo)** y **E43 (analítico):** comparten datos de egresados; `GRADUATES` reutiliza el lister de graduación, no uno nuevo.

## 3. Rebanadas

| # | Contenido | Tamaño | Migración estimada | Pantalla |
|---|---|---|---|---|
| S1 | **Nómina de alumnos** (`STUDENT_ROSTER`) y **alumnos regulares sin materias en curso** (`REGULAR_STUDENTS_NOT_ATTENDING`): filtros carrera, plan, cohorte, condición; exportación con plantilla | ≤90k | 0 | sin mockup nuevo: misma tabla y barra de la matriz |
| S2 | **Materias aprobadas**, **en curso** (con y sin calificaciones, PDF) y **cursando en el ciclo** (`APPROVED_SUBJECTS`, `CURRENT_SUBJECTS`, `CURRENT_SUBJECTS_WITH_GRADES`, `CYCLE_SUBJECTS_BY_STUDENT`) | ≤90k | 0 | sin mockup nuevo |
| S3 | **Materias del ciclo siguiente** (`NEXT_CYCLE_SUBJECTS`): solo con correlativas cumplidas, según el plan vigente del alumno | ≤80k | 0 | sin mockup nuevo |
| S4 | **Inasistencias**: planilla de asistencia y cantidad de inasistencias (`ATTENDANCE_SHEET`, `ABSENCE_COUNT`); requiere `attendance::api` y agregarla a `allowedDependencies` de `reports` | ≤90k | 0 | **mockup** (la planilla es una grilla distinta) |
| S5 | **Egresados** (`GRADUATES`) sobre `EligibleGraduateLister` | ≤70k | 0 | sin mockup nuevo |
| S6 | **Promedios** y **situación académica por materia** (`AVERAGES`, `STANDING_BY_SUBJECT`); la fórmula se imprime en el encabezado | ≤90k | 0–1 (si se guarda la política de promedio) | **mockup** de la situación por materia |

Total: 0–1 migraciones estimadas. Cada rebanada marca sus tipos como `available = true` en `ReportType` y agrega su permiso (`reports.read_<tipo>`) siguiendo el de la matriz. S1–S3 pueden ir en paralelo (archivos distintos salvo `ReportType`, que se serializa). Sin mockup: S1–S3, S5 (reusan la tabla, la barra de filtros y el menú de exportación de la matriz, componentes `DataTable`, `PageHeader`, `EmptyState`).

Bloqueados, no entran en estas rebanadas: `SCHOLARSHIP_HISTORY` (billing, Q3) y `FEDERAL_TITLES_SYSTEM` (formato oficial sin validar; la issue ya lo manda a una épica aparte).

## 4. Criterios de aceptación (Given-When-Then)

Rigen CA-1 a CA-15 de la issue; A y B están cumplidos. Los de C y D se reescriben por rebanada:

- **CA-R1 (S1)** Dado un plan y la condición «regular», cuando se genera la nómina, entonces hay una fila por alumno regular con la definición vigente de regular y el conteo coincide con el de la matriz para el mismo filtro.
- **CA-R2 (S1)** Dado «regulares sin materias en curso», cuando se genera, entonces no aparece ningún alumno con inscripción en curso en el ciclo actual, y con el motor de cobro apagado la condición de regular es la manual.
- **CA-R3 (S2)** Dado un alumno con varios intentos de una materia, cuando se lista «materias aprobadas», entonces la materia aparece una vez, con la nota y la fecha de la aprobación vigente.
- **CA-R4 (S2)** Dado «en curso con calificaciones», cuando una materia no tiene nota cargada, entonces la celda dice «Sin nota» y no queda vacía.
- **CA-R5 (S3)** Dado un alumno con una correlativa sin cumplir, cuando se genera «ciclo siguiente», entonces esa materia no aparece, y con un pase de plan (E64) se usa el plan asignado.
- **CA-R6 (S4)** Dada la planilla de una comisión, cuando se compara con el reporte de la comisión existente, entonces los porcentajes de inasistencia coinciden.
- **CA-R7 (S5)** Dado un egresado, cuando se genera «Egresados», entonces coincide con quienes cumplen el criterio de egreso y no se duplica por carrera.
- **CA-R8 (S6)** Dado «promedios», cuando se calcula, entonces excluye las materias fuera del promedio, el encabezado dice la fórmula y el redondeo usado, y el valor coincide con el del legajo.
- **CA-R9 (todas)** Dado un usuario sin el permiso del tipo, cuando llama a la pantalla o a la API, entonces recibe 403, y un Docente o un Alumno nunca ven el índice.
- **CA-R10 (todas)** Dada una exportación, cuando se realiza, entonces el archivo lleva logo, filtros, fecha y hora de emisión y los firmantes elegidos para ese tipo, y queda auditado quién y cuándo.
- **CA-R11 (todas)** Dado un listado de 500 alumnos, cuando se abre, entonces responde sin consultas por fila (consulta por lotes) y respeta el tope de filas de exportación de E39.
- **CA-R12 (todas)** Dado un tipo todavía sin implementar, cuando se abre el índice, entonces figura «Próximamente» y no es clicable.

## 5. Pantallas y mockups

Aprobado y en producción: índice, matriz, exportar y firmantes (mockup del 13-dic, `Vc5EncstRZSZNpdFjMCnYK`). Pantallas nuevas:
1. Listados de alumnos S1–S3 y egresados S5: la misma tabla y barra de la matriz; **sin mockup**, pasan `revision-pantalla` en el PR.
2. Planilla de inasistencias (S4) y situación académica por materia (S6): **mockup** en Dirección B con `mockup-direccion-b`, revisado por `ux-advisor`; versión móvil de la tabla ancha con primera columna fija.

## 6. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| Q1 | (a) E39 S4 marca disponibles los tipos `COUNT_BY_*` y E51 solo los enlaza | Recomendada |
| Q2 | (a) `INSTRUCTOR_ABSENCE_COUNT` sale en E42 | Recomendada |
| Q3 | (a) El historial de becas queda bloqueado hasta que billing exponga una `api` | Recomendada |
| Q4 | (b) Promedios y egresados usan la regla vigente con la fórmula impresa | Recomendada |
| Q5 | (a) El Preceptor ve los reportes de sus carreras según el permiso de la grilla | Gabriel |
| Q6 | (a) Se confirman el Representante legal como firmante, el logo de la plantilla de egreso y el filtro de condición con regulares por defecto; «Aprobación pendiente» propio también queda | Gabriel (los tres primeros); recomendada (el cuarto) |
| Q7 | (a) Primero S1–S3 | Recomendada |

## 7. Observabilidad y seguridad

Cada exportación se audita (quién, tipo de reporte, filtros, cantidad de filas). Los datos personales siguen gobernados por `identity.export_personal_data`. Los reportes agregados no devuelven datos individuales. Los nombres de archivo y los textos de celda escapan fórmulas de planilla (`=`, `+`, `-`, `@`). Sin cambios de contrato en lo ya publicado: los endpoints nuevos se agregan a `contracts/openapi.json`.
