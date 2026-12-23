# E39 — Listados, exportación y reportes demográficos

Estado: **spec para revisión del dueño** (no hay código). Issue [#1950](https://github.com/Gabriel030/agustina-bermejo-app/issues/1950). Sesión `sess-specs`, 21-dic-2026. Relevado contra `origin/develop` (`64766da66`). **Hallazgo principal: las rebanadas A y B del issue ya están en `develop` en el backend** (PR #2012); esta spec re-escopa la épica a lo que falta.

## 1. Qué hay hoy (verificado contra develop)

| Pieza | Estado | Evidencia |
|---|---|---|
| A. Exportar padrón de alumnos (Excel y PDF) | **Backend hecho; falta el botón en el front** | `GET /students/export` (`contracts/openapi.json:146390`), `identity/usecase/student/ExportStudentsUseCase`, `identity/specialist/StudentExportReader`; commit `2c5a232d4` (#2012) |
| B. Exportar prospectos y solicitudes | **Backend hecho; falta el front** | `GET /prospects/export`, `GET /program-enrollment-applications/export`, `ProspectExportReader`, `ProgramApplicationExportReader` |
| Marco común de exportación | Hecho | `shared/export/*` (`ExportFileWriter`, `ExportFormat`, `ExportRowLimitExceededException`, `ExportPersonalDataVisibility` con permiso `identity.export_personal_data`), tope `app.export.max-rows=20000` (`application.properties:303`), auditoría con `AuditAction` |
| Exportaciones previas de otras épicas | Hechas | asistencia y libro de temas (E42), cierre de comisión, matriz de estados (E51, #2118/#2127), riesgo de asistencia y retención por cohorte (E15, #2415) |
| C. Buscador avanzado de alumnos | **Parcial** | `StudentController` ya filtra por `status`, `onboarding`, `search`, `cohort`, `withoutCohort`, `missingDocuments`; faltan carrera, estado de inscripción, edad y sexo |
| D. Reportes demográficos | **No existe** | solo hay analytics de riesgo y retención; `sex` sigue siendo `String` libre en `Person.java:43`, aunque la UI ya usa un catálogo `M/F/X` (`features/identity/lib/person.js`) |
| E. Rendimiento por materia y comisión | **No existe** como reporte propio | hay cierre por comisión y matriz de estados (E51) |
| F. Exportaciones de cobranza | **No existe** | `git grep -il export -- backend/.../billing backend/.../crm` sin resultados |

Último Flyway en `origin/develop`: V673.

## 2. Solapamientos

- **E51 (matriz de estados, ya hecha):** reutilizó el marco de exportación; E39-D/E no deben duplicar «materias aprobadas por alumno». «Aprobada» se define allí; Q5 solo decide si el reporte de rendimiento por comisión usa la misma definición (recomendado: sí).
- **E38 (legajo, #1948):** el filtro `missingDocuments` del padrón ya existe y E38-C lo enriquece con la validación; el buscador de C debe leer el mismo estado, no una regla paralela.
- **E43 / E64 (planes y resoluciones):** el filtro por **carrera** y por **cohorte** usa los términos de E64 (cohorte con egreso esperado); no inventar otro concepto de cohorte.
- **E57 (CRM de cobranza) y E58 (reversas):** F expone morosos y cuotas no cobradas; debe leer el mismo estado que usa la cobranza de E57-F y no recalcular mora. Sin cambios en permisos de billing (`billing.*` existentes).
- **E15 (analytics):** D y E son reportes agregados como los de `analytics/`; se ubican en el módulo `reports/` (donde ya vive la matriz de E51), no en `analytics/`, para no mezclar riesgo con demografía.
- **#1966 (buscador global de personas, `people-search`):** fuera de alcance; el buscador de C es el filtro del padrón, no la búsqueda global.
- **E48 (centro de configuración):** el tope de filas y los tramos de edad (Q3, Q7) podrían configurarse ahí a futuro; hoy quedan como propiedad y constante.

## 3. Rebanadas

| Rebanada | Entrega | Tamaño | Migración estimada | Pantalla / mockup |
|---|---|---|---|---|
| S1 | **Botón «Exportar» en el front** del padrón, prospectos y solicitudes: componente único `ExportDialog` (formato, aviso de tope, aviso de datos sensibles), hook por listado, mensajes de `ExportRowLimitExceededException` en `domainErrorMessages.js` | ≤60k | 0 | **Mockup** del diálogo (una vez, reutilizable) |
| S2 | Buscador avanzado (C): filtros `programId`, `enrollmentStatus`, edad desde/hasta, `sex`; la exportación de S1 los respeta | ≤80k | 0 (índices si hacen falta: 0–1) | Panel de filtros del padrón: **mockup** |
| S3 | Sexo con catálogo cerrado en altas nuevas y «Sin dato» en lo ya cargado (Q4) | ≤50k | 1 (columna normalizada o constraint) | Sin pantalla nueva; ajusta el formulario existente |
| S4 | Reporte demográfico (D): matrícula por carrera, año, sexo y tramo de edad; «Sin dato» incluido | ≤90k | 0 | Sección «Reportes»: **mockup** (junto con la de E51) |
| S5 | Rendimiento por materia y comisión (E) | ≤80k | 0 | **Mockup** |
| S6 | Exportaciones de cobranza (F): morosos, contacto, cuentas, cuotas no cobradas, «con deuda» | ≤80k | 0 | Botones en pantallas de billing existentes; sin pantalla nueva |

Total: 1–2 migraciones estimadas. S1 destraba lo que ya está construido y es la que más se nota; S4 y S5 pueden ir en paralelo (archivos distintos en `reports/`).

## 4. Criterios de aceptación (Given-When-Then)

Rigen CA-1 a CA-21 del issue por rebanada (S1: CA-1 a 9 en lo que toca al front; S2: CA-10 a 13; S4: CA-14 a 17; S5: CA-18 y 19; S6: CA-20 y 21). Los de backend de A y B ya los cubre #2012 (se verifica en S1 que sigan verdes). Se agregan:

- **CA-22** Dado el padrón con filtros aplicados, cuando el usuario toca «Exportar», entonces el diálogo muestra cuántas filas se van a exportar y los filtros activos, antes de descargar.
- **CA-23** Dado un usuario sin `identity.export_personal_data`, cuando abre el diálogo, entonces ve el aviso «El archivo no incluye datos personales sensibles» y el archivo no trae DNI, domicilio, teléfono ni fecha de nacimiento (reusa CA-3).
- **CA-24** Dado un resultado que supera `app.export.max-rows`, cuando intenta exportar, entonces ve el mensaje en castellano con el tope y no se inicia la descarga (backend responde con el error de dominio, el front lo traduce).
- **CA-25** Dado el padrón de 390 px, cuando se abre el panel de filtros avanzados, entonces los filtros se apilan sin desplazamiento horizontal y «Limpiar» está a la vista.
- **CA-26** Dado el reporte demográfico, cuando una persona no tiene fecha de nacimiento, entonces cuenta en «Sin dato» del tramo de edad y la suma de tramos iguala el total (CA-14).
- **CA-27** Dado el reporte de rendimiento, cuando una comisión de materia tiene el cierre aprobado y otra no, entonces la primera muestra sus categorías y la segunda «Sin cerrar» (CA-18 y 19), y la definición de «aprobado» es la misma que la de la matriz de E51.
- **CA-28** Dada una exportación de cobranza con billing apagado, cuando se consulta el endpoint directo, entonces responde 404 y el botón no aparece (CA-21).

## 5. Pantallas y mockups

Sección «Reportes» (junto con E51), diálogo `ExportDialog`, panel de filtros, reporte demográfico y rendimiento. Pantallas hermanas a mirar: la matriz de estados de E51 (`features/reports`), `ExportAttendanceDialog` de asistencia (ya resuelve formato y descarga: **reusar su patrón, no reinventar**), `people-search`. Componentes: `DataTable`, `EmptyState`, segmentado, `PageHeader`, formateo con el VO de dinero donde haya montos. Claro/oscuro, 1280 y 390, PWA.

## 6. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| Q1 | (a) Primero el botón de exportación y el buscador (el backend de A y B ya está hecho y no se ve) | Gabriel |
| Q2 | (a) Exportan Dirección y Administrativo; las columnas sensibles solo Dirección (lo gobierna `identity.export_personal_data`) | Gabriel |
| Q3 | (a) Tope de 20.000 filas | Recomendada |
| Q4 | (a) Sexo no obligatorio: opciones cerradas en altas nuevas y «Sin dato» | Recomendada |
| Q5 | (a) «Materia aprobada» según la definición de la matriz E51 | Recomendada |
| Q6 | (a) Sin nacionalidad por ahora | Recomendada |
| Q7 | (a) Tramos de edad fijos | Recomendada |
| Q8 | (a) Grupos chicos: se muestra el número mientras sea uso interno | Recomendada |
| Q9 | (b) La cobranza (S6) va después, cuando E57 y E58 se asienten | Gabriel |

## 7. Observabilidad y seguridad

Cada descarga ya se audita (quién, listado, filtros, cantidad); se mantiene. Los reportes agregados no devuelven datos individuales (CA-15). Escape de fórmulas (`=`, `+`, `-`, `@`) ya lo hace `ExportFileWriter` (se verifica en S1 con un nombre de prueba). Métricas con enum local de tags.
