# Mapa pantalla → complejidad (Épica 32 / 32-G)

Cruza las 21 pantallas y los 6 endpoints de `perf/budget.json` con la variable de tamaño que domina su costo y la complejidad de lo que cargan. Reutiliza `perf/complexity-report.md` (backend), `perf/complexity-report-front.md` (front) y `perf/e31/report.md` (peticiones por pantalla); no mide nada nuevo. Solo lectura: no cambia `backend/src/main` ni `frontend/src`.

Lo verifica `.github/scripts/test_complexity_screen_map.py`: toda clave de `perf/budget.json` tiene su fila, cada fila declara `MEDIDO` o `ESTIMADO` y toda fila `ESTIMADO` dice qué benchmark falta (`Falta:`).

## Cómo leerlo

- **Estado.** `MEDIDO`: existe un benchmark con tamaños 1x/10x/100x que respalda la complejidad (id `B1`…`B10` del `AlgorithmicComplexityBenchmarkTest`, o la medición en jsdom del informe del front). `ESTIMADO`: salido de leer el código; la columna final dice qué falta para confirmarlo.
- **Variables.** `n` alumnos, `p` programas, `c` cursos, `s` comisiones, `i` facturas, `t` períodos, `k` filas de una lista sin paginar. Una consulta con índice se cuenta como `O(log n)` por fila de la página; la ejecución real en Postgres es de la Épica 33 (`perf/index-report.md`) y de 32-I.
- **Paginada.** El servidor entrega `page`/`size` (10 a 25 filas): el DOM y la respuesta no crecen con el total. **Completa**: llega todo y el cliente renderiza todo.
- Las peticiones comunes a toda pantalla (`/me`, módulos, avisos legales, notificaciones sin leer) son O(1) por usuario y no se repiten en cada fila.

## Pantallas del presupuesto (`screen:`)

| Clave | Pantalla | Qué carga | Variable de tamaño | Complejidad | Estado | Evidencia o benchmark que falta |
|---|---|---|---|---|---|---|
| `/director/financiero` | Panel financiero | `/financial-dashboard`, `/financial-dashboard/debtors/page` (paginada, 25), `/billing/metrics/*` (serie de 12 meses), `/programs`, `/courses` | `n` alumnos activos para el resumen; `i` facturas vencidas para deudores | Resumen O(n) con `HashSet`; deudores O(i log i) en una sola consulta con `group by` y página de 25 | MIXTO: resumen MEDIDO, deudores y métricas ESTIMADO | Resumen: B10 (x4,1 y x6,7, lineal). Falta: mora con `perf/seed-large.sql` (30.000 facturas) y las consultas de `/billing/metrics/*` (32-I, #1603) |
| `/director/alumnos` | Padrón de alumnos | `/students` (paginada, 25) y `/prospects` (paginada, E32-D H6) | `n` alumnos y `q` prospectos (solo pesan en la base) | Servidor O(página) más conteo y búsqueda en base; DOM constante (25 filas) | ESTIMADO | Falta: medir la búsqueda `search` sobre 5.000 alumnos con el seed grande (32-I, #1603). Front: lista paginada, sin riesgo en el informe del front (sección 2, filas 1 y 2) |
| `/director/listas-de-espera` | Listas de espera | `/waitlists` (paginada, 20) y su historial paginado | `w` alumnos en espera | O(página) en servidor; expiración O(w) con un `save` por alumno (E33) | ESTIMADO | Falta: benchmark de `CourseWaitlistExpiration` y de la promoción contra base (32-I, #1603) |
| `/director/periodos` | Períodos | `/terms` (completa) | `t` períodos del instituto | O(t) en una consulta; t es de decenas | ESTIMADO | Falta: ninguno relevante; t no crece con alumnos. Se confirmaría en 32-I si se quisiera |
| `/director/preceptores` | Cobertura de preceptores | `/preceptor-coverages` (completa), `/preceptor-coverage/uncovered` (paginada), `/staff?role=PRECEPTOR` | `k` coberturas históricas y `p` preceptores | O(k) con lecturas por lote (`IN`) de personas, destinos y descripciones: sin consulta por fila. `k` solo crece con el tiempo | ESTIMADO | Falta: benchmark con miles de coberturas; `PreceptorCoverageReader.list` no pagina y filtra en memoria (hallazgo nuevo de este mapa, bajo: k es de decenas por año) |
| `/director/oferta-academica` | Oferta académica | `/programs?status=ACTIVE`, `/courses?status=ACTIVE` y una llamada `/academic-offering-cycles?programId=` por programa | `p` programas | Peticiones O(p) desde el front (N+1 de pantalla, de E31/E33); cada una O(ciclos del programa) con dos conteos por lote | ESTIMADO | Falta: medir con 30 comisiones por cuatrimestre; el N+1 por programa es de E31/E33 y el endpoint agregado quedó diferido (32-J, #1603) |
| `/director/oferta-academica/calendario` | Calendario de aulas | `/classrooms`, `/terms?status=ACTIVE`, ocupación por aula y disponibilidad por período | `a` aulas y `s` franjas de la ventana | Ocupación O(s log s) por aula (ensamblado más `sorted`); la disponibilidad no se leyó a fondo | ESTIMADO | Falta: benchmark de `ClassroomOccupancyReader` y de `ClassroomAvailabilityReader` con 300 comisiones (32-I, #1603) |
| `/director/gestion-academica` | Gestión académica | `/subjects` (completa) | `m` materias del catálogo | O(m) en una consulta | ESTIMADO | Falta: ninguno relevante; m es del orden de 40 por carrera. Confirmable en 32-I |
| `/director/aprobaciones` | Bandeja de aprobaciones | Cinco listas de pendientes: configuraciones de evaluación, egresos, excepciones, facturación y oferta | `k` pendientes de cada tipo | O(k) por lista, sin paginar; k lo acota el flujo de aprobación | ESTIMADO | Falta: benchmark con cientos de pendientes (32-I, #1603) |
| `/director/cierres-de-comision` | Cierres de comisión | `/commission-closures` (paginada) y `/terms` | `s` comisiones del período | Lista O(página); el cierre en sí es O(n) alumnos de la comisión con `Map` (`ClosureNotificationTargetsFinder`) | ESTIMADO | Falta: cierre completo de una comisión de 133 inscriptos contra base, con tiempo y cantidad de consultas (32-I, #1603) |
| `/director/mesas-de-examen` | Mesas de examen | `/exam-boards` (completa, filtrada por alcance del tribunal) y `/instructors` | `k` mesas visibles y `d` docentes | O(k) con el alcance del tribunal resuelto en `ExamBoardTribunalScopeResolver` (no leído a fondo); `/instructors` O(d) | ESTIMADO | Falta: benchmark con cientos de mesas y contar consultas del resolutor de alcance (32-I, #1603) |
| `/director/esquemas-evaluacion` | Esquemas de evaluación | `/evaluation-schemes`, `/section-evaluation-configs` en tres estados, `/holidays` | `e` esquemas y `s` comisiones con configuración | O(e + s) en cuatro listas completas | ESTIMADO | Falta: ninguno relevante; ambas cifras son de decenas a cientos |
| `/director/financiero/anios-lectivos` | Años lectivos | `/programs`, `/terms?status=ACTIVE`, cohortes y plantillas de facturación del programa elegido | `p` programas y `h` cohortes | O(p + h) con una llamada por programa elegido | ESTIMADO | Falta: ninguno relevante a escala de un instituto; las lecturas de cohortes y plantillas no se leyeron a fondo y se medirán con 32-I |
| `/director/facturacion` | Facturación del alumno | `/bank-transfer-receipts` pendientes, `/payment-config`, versiones de ajustes; al elegir alumno `/students/{id}/billing-overview` | `r` comprobantes pendientes e `i` facturas del alumno elegido | O(r) más O(i) de un solo alumno; la aprobación de un comprobante es O(S) con `Set` | MIXTO: aprobación MEDIDO, listas ESTIMADO | Aprobación: B6 (x2,0 y x7,2, lineal). Falta: estado de cuenta de un alumno con 10 años de cuotas contra base (32-I, #1603) |
| `/director/precios` | Precios | `/prices` (completa) más nombres de programas y cursos | `p + c` ofertas con precio | O(p + c) | ESTIMADO | Falta: ninguno relevante; el catálogo es de decenas |
| `/director/descuentos` | Descuentos | `/discount-definitions` (completa) | `d` definiciones | O(d) con una consulta `countPlacesUsed` por definición (N+1 en el servidor, de E33) | ESTIMADO | Falta: benchmark con cientos de definiciones y conteo de consultas; el N+1 se pasa a la Épica 33 |
| `/director/corridas-de-facturacion` | Corridas de facturación | `/billing-runs?from&to` (ventana de fechas) | `u` corridas de la ventana | O(u); una corrida diaria deja ≤ 31 por mes | ESTIMADO | Falta: ninguno relevante; la emisión mensual por alumno (O(n) facturas) es de 32-I |
| `/director/constancias` | Constancias | `/certificate-exceptions` y su resumen, `/regular-certificate-requests?outcome=PENDING_STAFF` (paginada), `/regular-certificates` (paginada) | `k` excepciones | O(k) en la lista completa; el resto paginado | ESTIMADO | Falta: ninguno relevante a escala de un instituto; k son excepciones activas |
| `/director/personal` | Gestión de personal | `/staff` (completa) | `p` personas del personal | O(p) en una consulta con roles; la resolución del rol es O(roles de la persona) | ESTIMADO | Falta: ninguno relevante; p es de decenas |
| `/director/importacion-inicial` | Importación inicial | `/data-imports` (paginada); al validar un lote, el motor de importación | `f` filas del lote | Lista O(página); validación O(f) con `HashSet`/`HashMap`; ciclos de correlativas en una pasada O(V+E) (32-E, #1787) | MIXTO: ciclos MEDIDO, resto ESTIMADO | Ciclos: B9. Falta: validación de 50.000 filas contra base y los otros `*ImportDefinition` (32-I, #1603) |
| `/director/ajustes-del-instituto` | Ajustes del instituto | Una fila de ajustes con su versión | ninguna | O(1) | ESTIMADO | Falta: ninguno; no depende de la cantidad de datos |

## Endpoints del presupuesto

| Clave | Endpoint | Qué hace | Variable de tamaño | Complejidad | Estado | Evidencia o benchmark que falta |
|---|---|---|---|---|---|---|
| `/students` | `GET /students` | Padrón paginado con filtros y búsqueda | `n` alumnos | O(página) más conteo y búsqueda en la base | ESTIMADO | Falta: búsqueda sobre 5.000 alumnos con el seed grande (32-I, #1603); la latencia ya tiene tope en `perf/budget.json` |
| `/staff` | `GET /staff` | Personal visible para el rol, ordenado | `p` personas del personal | O(p log p) por el orden en la base | ESTIMADO | Falta: ninguno relevante; p es de decenas |
| `/me/section-enrollments` | `GET /me/section-enrollments` | Inscripciones del alumno autenticado | `s` inscripciones del alumno | O(s); s es de decenas por alumno | ESTIMADO | Falta: ninguno relevante; no crece con el total de alumnos |
| `/program-enrollments/{id}/attendance-summary` | `GET /program-enrollments/{id}/attendance-summary` | Presencia por materia de una inscripción | `s` secciones de la inscripción y `d` clases | O(s) con una lectura por lote de asistencias; el cálculo por sección es O(d) (`AttendanceRiskCalculator`) | ESTIMADO | Falta: benchmark de `readProgramSectionAttendance` con 40 clases por sección y 100.000 asistencias en total (32-I, #1603). Lo más parecido medido es B8 (historial de sección, lineal) |
| `/financial-dashboard` | `GET /financial-dashboard` | Alumnos al día y en mora | `n` alumnos activos | O(n) con `HashSet` (`FinancialDashboardReader`) | MEDIDO | B10: 0,4 ms (700), 1,8 ms (7000, x4,1), 12,0 ms (70000, x6,7); lineal |
| `/financial-dashboard/debtors/page` | `GET /financial-dashboard/debtors/page` | Deudores agrupados por alumno y moneda, paginados | `i` facturas vencidas | O(i log i) en una consulta (`DebtorPageReader`); respuesta de 25 filas | ESTIMADO | Falta: ejecutar con 30.000 facturas del seed grande y ver el plan; la latencia ya tiene tope en `perf/budget.json` (32-I, #1603) |

## Hallazgos nuevos de este mapa

Salieron de leer el código para cruzarlo con las pantallas; ninguno se corrige acá (esta rebanada no toca producción) y todos son de bajo impacto con los volúmenes de hoy.

- `PreceptorCoverageReader.list` (`identity/specialist/PreceptorCoverageReader.java`) lee todas las coberturas y filtra por fase en memoria: O(k) que solo crece con el tiempo. No pagina; con decenas por año no duele.
- `ListDiscountDefinitionsService` llama a `countPlacesUsed` una vez por definición: O(d) consultas. Es N+1 de la Épica 33.
- `/director/oferta-academica` pide los ciclos con una llamada por programa: N+1 de pantalla de la Épica 31; el endpoint agregado quedó diferido (32-J).

## Qué falta para cerrar la columna `ESTIMADO`

Todo lo que dice `Falta:` necesita la base real (`perf/seed-large.sql`, Docker y Postgres con el perfil `perf`), que es la rebanada 32-I. Se difiere junto con la virtualización de la grilla (32-D) y el endpoint agregado de notas (32-J) al Issue #1603 (decisión de Gabriel del 9-dic). Cuando se mida, se pasa la fila a `MEDIDO` con el comando en `perf/complexity-report.md`.
