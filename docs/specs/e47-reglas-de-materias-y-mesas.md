# E47 — Reglas configurables de materias y mesas de examen

Estado: **spec para revisión del dueño** (no hay código). Issue [#1960](https://github.com/Gabriel030/agustina-bermejo-app/issues/1960). Sesión `sess-specs`, 21-dic-2026. Relevado contra `origin/develop` (`64766da66`). El issue y sus cinco comentarios del 10-dic ya traían alcance, criterios (CA-1 a CA-19) y decisiones P1–P8; esta spec los verifica contra el código de hoy, declara los solapamientos con lo que se hizo después y fija el orden de entrega.

## 1. Estado real (verificado)

No hay ningún commit de E47 en `develop` (`git log origin/develop --grep=E47` solo trae menciones en commits de otras épicas). Se verificó que los huecos siguen:

| Pieza | Hoy en develop |
|---|---|
| A. Correlativas seguras | `PanelCorrelativas.jsx` sin confirmación de borrado; `ProgramSubjectPrerequisite` sin autor ni fecha |
| B. Mesas completas | Sin roles de tribunal (lista de docentes en `ExamBoard`/`ExamBoardInstructor`); libro y folio solo en el cierre histórico (`HistoricalClosure*`, `CommissionClosure`); plazo de cierre de inscripción fijo en `SectionFinalCallCreator` |
| C. Notas del acta (escrita, oral, historial) | No existe |
| D. Redondeo | `shared/domain/Grade.java` redondea a dos decimales con `RoundingMode` fijo |
| E. Correlativas por momento | `PrerequisiteRequirementPolicy` no recibe el momento (cursar, rendir, promocionar) |
| F. Opciones de materia (no cuenta para egresar, fuera del promedio, rendir libre) | No existen columnas ni reglas |
| G. Documentación obligatoria para cursar o rendir | Sin catálogo; hoy hay tres documentos fijos (ver E38) |

Cambió desde el 10-dic: **E46 (tope de deuda) ya se implementó** (D-548 a D-553, D-559); **E49 (circuito de publicación de notas por materia) ya se implementó** (#2087, #2086, #2121); **E45 definió la evaluación en la materia** (DC-54, #2037); **E64 agregó resoluciones y mapeo entre planes** (V628/V629, V660). Último Flyway en `origin/develop`: V673.

## 2. Solapamientos

- **E54 (reglas de aprobación y asistencia, #1968):** E47 deja los mínimos y la aprobación a E54 (decisión del 10-dic). Quedan **dos puntos de contacto**: el redondeo (D), que el issue pone acá pero afecta quién promociona, y las opciones de materia (F: «fuera del promedio»), que modifican el cálculo de egreso. Hay que decidir un único dueño por archivo: `Grade.java` y la política de cierre los toca solo uno (Q1).
- **E45 (evaluación en la materia):** la configuración de materia ya tiene el paso 3 de evaluación en el asistente; D, F y G suman campos al mismo asistente y a `Subject`. Coordinar para no abrir dos pasos distintos: **F y G van como pasos del asistente existente**, no como pantalla aparte.
- **E46 (tope de deuda en mesas, hecha):** el control de deuda ya vive en `ExamBoardRegistrationManager` y en `SubjectDebtBlockFields`; E47-C (inscripción manual con motivo, P6) debe pasar por el mismo guard de deuda y de correlativas y registrar la excepción como las habilitaciones de E46 (D-559). No se reimplementa ningún bloqueo.
- **E49 (circuito de notas, hecha):** las notas de acta (C) y la corrección posterior deben respetar el circuito de autorización de la materia; la corrección de una nota ya publicada sigue ese camino, sin atajo.
- **E38 (legajo digital):** G «documentación obligatoria para cursar o rendir» usa el catálogo de documentos requeridos por carrera de E38-B. **G espera a E38-B** o define un catálogo mínimo común (Q3).
- **E43 y E64 (planes, resoluciones, mapeo):** las correlativas por momento (E) viven en el plan; E64 ya maneja `legacy_prerequisites` (regla R12) al evaluar a alumnos que pasan de plan. La migración de E (CA-16, «exigen lo mismo que antes en los tres momentos») tiene que conservar ese tratamiento y no crear una tercera noción de correlativa.
- **E42 (libro de temas, horas cátedra) y E39 (reportes):** el acta exportable de C puede reutilizar el marco de exportación de E39 (`shared/export/*`); no se crea otro.

## 3. Rebanadas

Orden recomendado por P1 (a): A y B primero, bajo riesgo y sin cambiar resultados de alumnos.

| Rebanada | Entrega | Tamaño | Migración estimada | Pantalla / mockup |
|---|---|---|---|---|
| S1 (A) | Confirmar antes de borrar, carga múltiple (incluso un año completo), quién y cuándo (historial de correlativas) | ≤90k | 1 (auditoría de correlativas) | Panel de correlativas: **mockup** |
| S2 (B) | Tribunal con presidente y vocales, libro y folio en la mesa, días de antelación configurables (P2: instituto), inscripción manual con motivo (P6) | ≤100k | 2 (tribunal con rol; parámetros de mesa y libro/folio) | Mesa y acta, parámetros del instituto: **mockup** |
| S3 (C) | Nota escrita y oral, final según P4, historial de cambios del acta, exportación con el marco de E39 | ≤100k | 1–2 | Acta de mesa: **mockup** |
| S4 (D) | Redondeo separado para cursada y final, por ciclo lectivo (P8) | ≤80k | 1 | Selector en la materia y en parámetros: **mockup chico** |
| S5 (E) | Correlativas por momento (cursar, rendir, promocionar) con backfill equivalente | ≤100k | 1 (columna y backfill) | Selectores en el panel de S1 |
| S6 (F) | No cuenta para egresar, fuera del promedio, rendir libre (P7); paso del asistente de materias | ≤100k | 1 | Paso del asistente: **mockup chico** |
| S7 (G) | Documentación obligatoria para cursar y para rendir, con resumen en texto | ≤80k | 1 (depende de E38-B) | Paso del asistente |

S1 y S2 en paralelo (archivos distintos). S5 depende de S1 (mismo panel). S6 y S7 comparten el asistente de materias: **en serie**. Total estimado: 8–10 migraciones. Todas cambian contrato.

## 4. Criterios de aceptación (Given-When-Then)

Rigen CA-1 a CA-19 del issue #1960 por rebanada (S1: CA-1 a 4; S2: CA-5 a 8; S3: CA-9 a 11; S4: CA-12 a 14; S5: CA-15 y 16; S6: CA-17 y 18; S7: CA-19). Se agregan:

- **CA-20** Dado el borrado de una correlativa que otros planes de la misma carrera usan por mapeo de E64, cuando se confirma, entonces el aviso lista los planes afectados y el borrado solo aplica al plan editado.
- **CA-21** Dada la inscripción manual por Secretaría (P6 = b), cuando se guarda sin motivo, entonces se rechaza; con motivo, queda registrada con quién, cuándo y qué controles se omitieron, y no se omiten el de deuda de E46 ni el máximo de intentos salvo permiso explícito (Q4).
- **CA-22** Dada la carga de una nota de acta, cuando la materia usa el circuito de autorización de E49, entonces la nota queda «Pendiente de autorizar» y no se publica sola.
- **CA-23** Dado un cambio de redondeo para el ciclo siguiente, cuando se abre un cierre ya confirmado del ciclo anterior, entonces conserva el valor guardado y la pantalla muestra con qué redondeo se calculó.
- **CA-24** Dada una materia marcada «no cuenta para egresar» con alumnos que ya la aprobaron, cuando se recalcula el egreso, entonces el cambio rige solo para cálculos nuevos y se informa a Dirección cuántas matrículas cambian de estado antes de aplicar (vista previa).
- **CA-25** Dado el tribunal de una mesa, cuando el presidente es reemplazado, entonces el cambio queda en el historial de la mesa con quién y cuándo.
- **CA-26** Dado el panel de correlativas en 390 px, cuando se carga un año completo, entonces la selección múltiple es usable sin desplazamiento horizontal y confirma cuántas se van a crear.

## 5. Pantallas y mockups

Mockup obligatorio (Artifact, `mockup-direccion-b`, `ux-advisor`, aprobación de Gabriel): panel de correlativas (S1/S5), mesa y acta (S2/S3), parámetros del instituto (S2), pasos del asistente (S4, S6, S7). Pantallas hermanas: `PanelCorrelativas`, el asistente `AdministrativoSubjectWizard`, la pantalla de mesas del Director y `ExamBoardActa`. Componentes: `DataTable`, `EmptyState`, segmentado, `PageHeader`, `Stepper` (asistente). Claro/oscuro, 1280 y 390, PWA.

## 6. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| Q1 | (b) El redondeo (D) va en E47 y E54 se apoya en él | Recomendada |
| Q2 (P1) | (a) Primero A y B | Recomendada |
| Q3 (P2/P3) | Parámetros de mesa a nivel instituto; tribunal configurable con presidente por defecto | Recomendada |
| Q4 (P4) | (a) La nota final de la mesa la carga el tribunal | Gabriel |
| Q5 (P5) | (a) Libro y folio por mesa hasta confirmar el libro matriz | Recomendada |
| Q6 (P6) | (b) Secretaría inscribe a mano con motivo y registro, sin saltear deuda ni intentos | Gabriel |
| Q7 (P7) | (a) Sí hay exámenes libres: se construyen en S6 | Gabriel |
| Q8 (P8) | (a) Un redondeo nuevo rige por ciclo lectivo | Recomendada |
| Q9 | (a) G espera a E38-B | Recomendada |

## 7. Observabilidad y seguridad

Auditoría de correlativas (alta, baja, quién, cuándo), del tribunal, de la inscripción manual con motivo y de cada nota de acta corregida; métricas de «inscripción manual» y «corrección de acta» con enum local de tags; los permisos son los de academicstructure/evaluation vigentes más uno nuevo para inscribir sin controles si Q6 = (b); decisiones de negocio nuevas al registro `docs/cell/decisions.md`.
