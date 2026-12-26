# E45 — Asignación de esquema de evaluación a una comisión desde la app

Estado: **spec para revisión del dueño** (no hay código nuevo). Issue [#1958](https://github.com/Gabriel030/agustina-bermejo-app/issues/1958). Sesión `sess-specs`, 21-dic-2026. Relevado contra `origin/develop` (`64766da66`). **Hallazgo principal: el diseño del issue quedó superado por DC-54 (11-dic)**: el esquema ya no se asigna comisión por comisión, se define en la **materia** y las comisiones lo heredan. La mayor parte de A y C está hecha por otro camino; esta spec re-escopa lo que falta.

## 1. Qué cambió desde el issue (verificado)

- `1ddbefdd3` (#2037, «la evaluación se define en la materia y las comisiones la heredan», #1958): migración `V547__evaluation_scheme_on_subject.sql`; `evaluationSchemeId` en `CreateSubjectRequest`, `UpdateSubjectRequest`, `CreateCourseSubjectRequest` y `UpdateCourseSubjectRequest` (opcional); `SubjectSection` resuelve su esquema desde la materia cuando la comisión no tiene uno propio (`SubjectSection.java:43-46`).
- DC-54 (`docs/cell/decisions.md:91`): la materia define tipo, parciales (1 a 4), TPs (0 a 3), régimen (promocional, final obligatorio, sin final), mínimos por parcial sin promediar y recuperatorios; las comisiones heredan; el docente puede pedir otra cantidad de TPs por el flujo de configuración existente; Director y Administrativo definen la evaluación, el Preceptor no; el paso 3 del asistente de materias reutiliza un esquema idéntico o crea uno.
- Frontend: el asistente `AdministrativoSubjectWizard` tiene el paso 3 de evaluación; la pantalla de esquemas suma TPs y recuperatorios; las grillas de notas del docente y del Director ya muestran «Esta comisión todavía no tiene un esquema de evaluación… Pedile a Dirección» (`TeacherGradeGrid.jsx:178`, `DirectorGradeGrid.jsx:67`) en vez de un error genérico, y `NO_EVALUATION_SCHEME` está traducido en `domainErrorMessages.js:209`.
- Lo que **no** cambió: `UpdateSectionRequest` conserva `evaluationSchemeId` (pisa al de la materia) y ninguna pantalla lo usa; `evaluationSchemeId` en la materia es **opcional**, así que una materia nueva o vieja puede quedar sin esquema.

## 2. Mapa de las rebanadas del issue contra lo que hay

| Issue | Estado |
|---|---|
| A. Asignar o cambiar desde el detalle de la comisión | **Reemplazada** por la herencia desde la materia (DC-54). El selector por comisión solo sería un override; ver Q1. |
| B. Faltantes: marca «Sin esquema», filtro, aviso al docente, asignación masiva | **Parcial:** el aviso al docente y al Director existe. Falta detectar y corregir **a nivel materia** (listado, filtro, masivo). |
| C. Al crear: esquema por defecto | **Hecha en la práctica:** la comisión nace heredando el de la materia; CA-10 y CA-11 se cumplen mientras la materia tenga esquema. |

## 3. Solapamientos

- **E54 (reglas de aprobación y asistencia configurables por materia, #1968):** E45 ya dejó el esquema en la materia; E54 amplía ese mismo objeto con reglas. Cualquier selector nuevo debe construirse sobre la materia, no sobre la comisión, para que E54 lo reutilice. Es el solapamiento más fuerte.
- **E47 (reglas configurables de materias y mesas):** también vive en la materia; coordinar para no abrir dos pantallas de configuración de materia distintas.
- **E49 (circuito de publicación de notas, hecha):** no depende de E45; el circuito se define por materia (`GradePublicationCircuitField`) y convive en el mismo asistente.
- **E48 (centro de configuración):** una vista «Materias sin evaluación» es un candidato natural para el área Académica del centro; si E48 existe, la lista vive ahí.
- **E64 (resoluciones y planes):** al crear un plan nuevo por copia (`createDraftFrom`), las materias copian su esquema; verificar que la copia lo conserve (CA-5).
- **E42:** sin relación con el esquema; solo comparte las comisiones.

## 4. Rebanadas

| Rebanada | Entrega | Tamaño | Migración estimada | Pantalla / mockup |
|---|---|---|---|---|
| S1 | Auditoría de materias sin esquema en la base real y regla de entrada: el asistente de materias exige evaluación al crear (o muestra el aviso persistente), y el copiado de plan conserva el esquema | ≤60k | 0–1 (backfill o `NOT NULL` según Q2) | Ajuste del asistente existente |
| S2 | «Materias sin evaluación»: marca en el listado de materias y comisiones, filtro con contador | ≤70k | 0 | Ajuste de listado: **mockup chico** |
| S3 | Asignación masiva a nivel materia (varias materias a un esquema), con resumen de válidas y no modificables y su motivo | ≤70k | 0 | **Mockup** (es pantalla nueva) |
| S4 (condicional) | Selector de override por comisión en el detalle (solo si Q1 = b) | ≤50k | 0 | Selector: cambio chico |

Total: 0–1 migración. S1 antes que S2 y S3; S2 y S3 en paralelo sobre archivos distintos.

## 5. Criterios de aceptación (Given-When-Then)

Se descartan CA-1, CA-2 y CA-10/11 del issue en su formulación por comisión (cumplidos por herencia) y se reformulan:

- **CA-1'** Dado una materia sin esquema, cuando Director o Administrativo guardan una evaluación en la materia, entonces todas sus comisiones sin override pasan a tener esquema y el docente puede cargar notas.
- **CA-2'** Dado una materia de curso, cuando se le asigna evaluación, entonces funciona igual que en una materia de carrera y no toca otra materia con el mismo nombre.
- **CA-3** (del issue, vigente) Dada una comisión con notas cargadas, cuando se cambia la evaluación de su materia, entonces rige Q3 (por defecto: se rechaza si el nuevo esquema no admite las notas, y nunca se pierden notas en silencio).
- **CA-4** (vigente) Dada una cursada cerrada, cuando se intenta cambiar, entonces se rechaza con mensaje en castellano.
- **CA-5** (vigente) Dado Docente, Preceptor o Alumno, cuando intentan asignar, entonces el servidor responde 403.
- **CA-7'** Dado un listado de materias con algunas sin esquema, cuando se filtra «Sin evaluación», entonces muestra solo esas con su cantidad y cada fila lleva a su evaluación.
- **CA-8** (cumplido) Dado un Docente en una comisión sin esquema, entonces ve «Esta comisión todavía no tiene un esquema de evaluación; pedilo a Dirección».
- **CA-9'** Dada una selección múltiple de materias donde alguna tiene la cursada cerrada o notas incompatibles, cuando se aplica, entonces se asigna a las válidas y se informan las otras con su motivo.
- **CA-12** Dado un plan copiado con `createDraftFrom`, cuando se crean sus materias, entonces conservan la evaluación de las originales.
- **CA-13** Dada una materia con esquema y una comisión con override propio (dato viejo), cuando se consulta la comisión, entonces el override prevalece y la pantalla lo indica (si Q1 = a, el override viejo se informa en una lista de revisión).

## 6. Pantallas

S2 y S3 con mockup (Artifact, `mockup-direccion-b`, `ux-advisor`). Pantallas hermanas: el asistente de materias, el listado de materias del Director y la pantalla de esquemas; `DataTable` con filtro segmentado y acciones por lote como en las pantallas masivas existentes. Si E48 se construye primero, S2 y S3 se ubican en su área Académica.

## 7. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| Q1 | (b) El override por comisión se mantiene sin pantalla | Recomendada |
| Q2 | (b) El esquema es obligatorio al crear una materia nueva; el backfill de las existentes depende de lo que muestre S1 | Gabriel |
| Q3 | (b) Se puede cambiar el esquema con notas cargadas si el nuevo las admite, con aviso (compatible con DC-54) | Gabriel |
| Q4 | (b) El listado «Materias sin evaluación» lo ve también el Subdirector, en solo lectura | Recomendada |
| Q5 | (a) La épica se cierra con S1–S3 y los remanentes van a E54 | Recomendada |

## 8. Observabilidad y seguridad

Cada cambio de evaluación en una materia con comisiones activas queda en auditoría (quién, cuándo, esquema anterior y nuevo); métrica «materias sin evaluación» como gauge con enum local de tags; permisos sin cambios (`evaluation.manage_schemes` o el vigente de V336).
