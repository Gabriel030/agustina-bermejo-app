# E48 — Centro de configuración del instituto por áreas

Estado: **spec para revisión del dueño** (no hay código nuevo). Issue [#1961](https://github.com/Gabriel030/agustina-bermejo-app/issues/1961). Sesión `sess-specs`, 21-dic-2026. Relevado contra `origin/develop` (`64766da66`). **Hallazgo principal: E62 («Primeros pasos» y menú por tareas) cubrió buena parte de B y C y parte de A.** Esta spec re-escopa E48 a lo que E62 no hace: el estado por **área** durante todo el año, no solo en la puesta en marcha inicial.

## 1. Qué cambió desde el issue (verificado)

- **Backend de estado de configuración ya existe:** módulo `onboarding` (`SetupStatusController`, `SetupStatusAssembler`, `SetupStepId`), contrato `GET /onboarding/setup-status` (`contracts/openapi.json:111604`), estado por **permiso** (E62 T#4, #2597). `SetupStepId` tiene 15 pasos: `TEAM, HOLIDAYS, SUBJECTS, PROGRAM, PLAN, PEOPLE, TERM, ROOMS, COHORT, CYCLE, APPROVE, EVAL, PREC, OPEN, IMPORT`, cada uno atado a un permiso o a ninguno.
- **Frontend:** modal «Primeros pasos» (`features/onboarding/components/PrimerosPasosDialog.jsx`, #2639) y `PrimerosPasosProvider`; el mockup aprobado está en el repo de diseño (`mockups/e62-modal-primeros-pasos.html`), el menú por tareas está implementado (T#2, #2621), el manual lo documenta (T#6, #2625) y el Director carga los feriados desde el recorrido (T#7, #2633).
- **Lo que el issue pedía y NO existe:** una pantalla «Configuración del instituto» con tarjeta por **área** (académica, estudiantes, comunicación, cobros, reportes), estado «Listo / Falta / Revisar» por área durante todo el año (feriados del año que viene, plantilla de certificados, WhatsApp, firmantes), y marcar un área como «no la usamos» (decisión recomendada en el issue). El modal de E62 es lineal y de arranque, no un tablero de áreas.
- El menú «Institución» sigue agrupando ajustes, WhatsApp, importación, auditoría, permisos y backups (`roleMenu.js`), y los ajustes siguen en tres campos (`institutionSettings.js`).
- La facturación **ya no está congelada** (DC-51): el área de cobros del issue sí aplica, condicionada a `FeatureCode.BILLING`.
- Último Flyway en `origin/develop`: V673.

## 2. Solapamientos

- **E62 (el principal):** E48-B y E48-C no deben construir un segundo motor de estado. Todo estado de área sale de `SetupStatusAssembler` (se **extiende** con pasos nuevos y con el agrupamiento por área), y la vista ordenada de «Puesta en marcha» (C) es el modal existente, no otra pantalla. Cualquier paso nuevo se agrega a `SetupStepId` con su permiso.
- **E61 (alta de instituto) y E68 (backoffice):** el alta de un instituto nuevo ya arranca el recorrido; los módulos los maneja el administrador de la plataforma, no Dirección (fuera de alcance, como en el issue).
- **E45 / E47 / E54 (reglas de materias, mesas, aprobación):** la configuración de esas reglas vive en la materia (asistente) y en los parámetros de mesa del instituto; E48 solo **enlaza** y refleja si faltan (por ejemplo «materias sin evaluación», de E45). No duplica pantallas.
- **E46 (tope de deuda):** la regla general de deuda es configuración de Dirección; aparece como acceso en el área de cobros con su estado (¿está definida la regla?).
- **E41 (comunicación) y E37 (aula):** sus parámetros (horario de atención, secreto del aula) caen en las áreas Comunicación e Integraciones cuando existan; hoy se declara como acceso futuro.
- **E49 (publicación de notas):** el circuito se define por materia; el área académica enlaza.

## 3. Rebanadas

| Rebanada | Entrega | Tamaño | Migración estimada | Pantalla / mockup |
|---|---|---|---|---|
| S1 (A) | Pantalla «Configuración del instituto» con tarjeta por área y accesos filtrados por permiso (CA-1 a 6 del issue); acceso en el menú «Institución» | ≤80k | 0 | **Mockup** |
| S2 (B backend) | Agrupar los pasos de `SetupStatusAssembler` por área y agregar comprobaciones de **régimen anual** (feriados del año siguiente, plantilla de certificados, firmantes, regla general de deuda si hay billing, WhatsApp si está prendido); estado `READY`, `MISSING`, `REVIEW`, `NOT_APPLICABLE` | ≤90k | 0 | — |
| S3 (B front) | Estado en cada tarjeta, lista de pendientes con enlace, carga y error por tarjeta (CA-7 a 13) | ≤80k | 0 | En el mockup de S1 |
| S4 («no la usamos») | Marcar un área o paso como «no aplica» con quién y cuándo; no suma a pendientes | ≤60k | 1 (marcas por instituto) | Control en la tarjeta |
| S5 (C) | Vista de puesta en marcha: **no se construye**; se reutiliza el modal de E62 (Q2) | — | — | — |

Total: 0–1 migración. S1 y S2 en paralelo (front y back); S3 depende de ambas; S4 al final.

## 4. Criterios de aceptación (Given-When-Then)

Rigen CA-1 a CA-13 del issue #1961 (S1: CA-1 a 6; S2 y S3: CA-7 a 13). **CA-14 a CA-17 (rebanada C) se descartan** por reutilizar el modal de E62; sus equivalentes ya los cubre la spec de E62. Se agregan:

- **CA-18** Dado un instituto con facturación apagada, cuando Dirección abre la pantalla, entonces no existe el área de cobros ni se consulta ninguna comprobación de billing (CA-3 con el módulo `FeatureCode.BILLING`).
- **CA-19** Dado un paso de E62 completado en el modal de Primeros pasos, cuando Dirección abre la tarjeta del área correspondiente, entonces aparece cumplido sin otra consulta ni otra fuente de verdad (mismo valor que `GET /onboarding/setup-status`).
- **CA-20** Dado un área marcada «no la usamos», cuando se abre la pantalla, entonces la tarjeta dice «No aplica» con quién y cuándo la marcó, no cuenta como pendiente, y se puede revertir.
- **CA-21** Dado un rol con acceso parcial (Subdirector, Administrativo, según Q2), cuando abre la pantalla, entonces ve solo las tarjetas y accesos que su permiso le permite y ningún estado de pasos que no puede cambiar.
- **CA-22** Dado el año lectivo siguiente sin feriados cargados, cuando faltan menos de 60 días para su inicio (parámetro), entonces el área académica pasa de «Listo» a «Falta: feriados 2027» con enlace a la carga de feriados.

## 5. Pantallas y mockups

Un mockup de la pantalla de áreas (escritorio y celular, con carga, error por tarjeta, sin permiso y sin datos) por `mockup-direccion-b` y `ux-advisor`, aprobación de Gabriel antes de programar. Pantallas hermanas: el modal de Primeros pasos (aprobado en el repo de diseño) y el menú «Institución». Componentes: tarjeta existente (`Card`), `StatusBadge` con ícono y texto, `EmptyState`, `PageHeader`; nunca solo color para el estado.

## 6. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| Q1 | (a) E48 sigue como pantalla de áreas durante todo el año (S1–S4) | Recomendada |
| Q2 | (a) La pantalla de estado la ve solo Dirección | Gabriel |
| Q3 | (a) «Listo» exige solo lo que bloquea a alguien | Recomendada |
| Q4 | (a) «No la usamos» se puede marcar | Recomendada |
| Q5 | (b) Se entrega primero pantalla y estado | Recomendada |
| Q6 | (a) La vista de puesta en marcha se descarta por duplicar el modal de E62 | Recomendada |
| Q7 | (a) Convive con el menú «Institución» y la pantalla es la entrada | Recomendada |

## 7. Observabilidad y seguridad

Las comprobaciones son consultas de lectura sin efectos; un fallo de una área no rompe a las demás; la consulta se cachea por instituto con vencimiento corto y se invalida al cambiar el dato; las marcas «no aplica» se auditan; sin datos personales en el estado.
