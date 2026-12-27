# E43 — Planes de estudio: títulos intermedios, analíticos parciales y equivalencias asistidas

Estado: **spec para revisión del dueño**, sobre una épica **parcialmente implementada**. Issue [#1955](https://github.com/Gabriel030/agustina-bermejo-app/issues/1955). Sesión `sess-specs`, 21-dic-2026. Relevado contra `origin/develop` (`64766da66`). Esta spec re-escopa lo que queda: el backend de A y B1 está hecho, falta todo el frontend, el analítico parcial y una versión mucho más chica de C, porque **E64 ya cubre casi todo C**.

## 1. Estado real (verificado)

| Pieza del issue | Estado | Evidencia |
|---|---|---|
| A. Título intermedio por plan y elegibilidad | **Backend hecho** | `b791add3b` (#2053), migración `V571__create_curriculum_plan_intermediate_title.sql`, permiso `academicstructure.manage_intermediate_titles` |
| B1. Certificado de título intermedio, a pedido y aprobado por Secretaría | **Backend hecho** | `dc3113851` (#2124), `V573__intermediate_title_certificate.sql`, `CertificateDocumentType.INTERMEDIATE_TITLE_CERTIFICATE`, `IntermediateTitleCertificateController` (pedido por matrícula, bandeja de pedidos, aprobar/rechazar, descarga) |
| B2. Analítico parcial | **No existe** | `git grep PARTIAL_TRANSCRIPT -- backend/src/main` sin resultados |
| Frontend de todo lo anterior | **No existe** | `git grep -l "IntermediateTitle\|intermediate-title" -- frontend/src` sin resultados: ninguna de las 4 pantallas propuestas el 12-dic está construida |
| C. Equivalencias asistidas y simulación | **Cubierta casi toda por E64** | `V660__curriculum_plan_mapping.sql` (mapeo versionado entre planes consecutivos), E64 S2 (#2634) y S3 (#2640) mergeados; el motor `PendingCurriculumEvaluator` con modo simulación está en E64 S4 (spec: `docs/specs/e64-cohortes-resoluciones.md` §5) |
| D. Equivalencias con otras carreras o instituciones | Sin código, propuesta | D5 del issue: «después de usar C» |

Último Flyway en `origin/develop`: V673.

### Decisiones ya confirmadas por el dueño (comentario del 14-dic, no se re-preguntan)

Plan activo con matriculados: se bloquea toda edición de títulos. Créditos mínimos: solo las materias del título. D1c certificado institucional con resolución oficial opcional. D2a equivalencias entre planes como tabla de Secretaría. D3c la simulación al alumno solo si el instituto la habilita. D4b emisión a pedido del alumno y aprobada por Secretaría. D6a emitir no cambia el estado de la matrícula.

## 2. Solapamientos

- **E64 (resoluciones, mapeo, pase controlado): el principal.** E64 introduce `curriculum_plan_mapping` (entre un plan y el **siguiente** de la misma carrera, versionado, publicado con firma) y un motor «qué le falta según su resolución» con modo simulación. La tabla `plan_subject_equivalence_rule` que proponía E43-C duplicaría esa tabla. **Recomendación: E43-C no crea una tabla propia**; lo único que le queda es (1) permitir al alumno ver la simulación cuando el instituto lo habilita (D3c) y (2) sugerencias en el cambio de plan, que E64 S5 reemplaza por el pase controlado. Ver Q1.
- **E47 / E54 (reglas de materias y de aprobación):** la elegibilidad A cuenta «aprobadas»; si E54 cambia qué es aprobada por materia, A hereda el cambio por el lector de progreso, sin tocar código de A.
- **E38 (legajo digital):** B1 pide «sin deuda ni documentación pendiente» como las constancias; cuando E38 valide documentos, el chequeo cambia solo (ambos usan el mismo guard de completitud).
- **E39 (listados):** un reporte de «alumnos elegibles a título intermedio» sería natural pero no se incluye; Q6.
- **E49 (publicación de notas) y E51 (matriz de estados):** la matriz muestra el progreso del alumno; el bloque de títulos intermedios no se duplica ahí, enlaza.
- **E57 / E58 (billing):** la regla de deuda de B1 reutiliza la de la constancia de materias aprobadas; no se toca billing.
- **E62 (Primeros pasos / menú por tareas) y E48 (centro de configuración):** la pantalla de títulos vive en el plan (E48 la puede enlazar); el interruptor de D3c es configuración del instituto y cae en E48 si existe (Q3).

## 3. Rebanadas

| Rebanada | Entrega | Tamaño | Migración estimada | Pantalla / mockup |
|---|---|---|---|---|
| S1 (B2) | Analítico parcial: tipo de documento nuevo `PARTIAL_TRANSCRIPT`, plantilla por defecto, listado de las materias del título con nota, fecha y condición, leyenda de D1c; pedido junto con el certificado | ≤90k | 1 (valor de tipo y plantilla) | Sin pantalla propia |
| S2 (A front) | Sección «Títulos intermedios» en el plan (alta, edición, baja, solo lectura si el plan está bloqueado) | ≤80k | 0 | **Mockup** |
| S3 (elegibilidad front) | Bloque en la ficha de la matrícula (staff) y tarjeta en «Mi carrera» (alumno) con progreso y «Solicitar» | ≤80k | 0 | **Mockup** (2 pantallas) |
| S4 (bandeja) | Bandeja de Secretaría de pedidos pendientes: aprobar o rechazar con motivo; descarga del certificado y del analítico | ≤80k | 0 | **Mockup** (hermana de las bandejas de trámites existentes) |
| S5 (C mínima) | Interruptor «mostrar simulación de plan al alumno» (D3c) y pantalla del alumno sobre el motor de E64 S4; **espera a E64 S4** | ≤70k | 1 (ajuste del instituto) | **Mockup** |
| S6 (D, opcional) | Equivalencias con otras carreras o instituciones | — | — | Solo si Q5 lo habilita |

S1, S2 y S3 son independientes entre sí (S3 espera a los endpoints de A, ya existentes). S5 depende de E64 S4. Total: 2 migraciones estimadas.

## 4. Criterios de aceptación (Given-When-Then)

Rigen CA-1 a CA-8 del issue para A y B (en lo que ya está implementado, los cubren #2053 y #2124; cada rebanada de frontend verifica que sigan verdes). CA-9 a CA-14 (C) **solo aplican en S5 y reformulados** sobre el motor de E64 (CA-11 «una simulación no guarda nada», CA-12 «bloqueada por correlativa» y CA-14 «alumno sin habilitación recibe 403» siguen igual). Se agregan:

- **CA-15** Dado un plan activo con matriculados, cuando Director abre «Títulos intermedios» del plan, entonces ve los títulos en solo lectura con el aviso «Este plan tiene alumnos matriculados: para cambiar los títulos creá una versión nueva», sin botones de edición.
- **CA-16** Dado un alumno elegible a un título, cuando abre «Mi carrera», entonces ve la tarjeta con «Elegible desde <fecha>» y el botón «Solicitar título intermedio»; uno no elegible ve «Te faltan N materias» con la lista y sin botón.
- **CA-17** Dado un pedido ya enviado, cuando el alumno vuelve a la tarjeta, entonces ve «Pedido en revisión» y no puede enviar otro igual (idempotente).
- **CA-18** Dado un pedido rechazado por Secretaría, cuando el alumno abre la tarjeta, entonces ve el motivo y puede volver a pedir.
- **CA-19** Dado el analítico parcial emitido, cuando se genera el PDF, entonces lista solo las materias del título, con nota, fecha y «Aprobada» o «Por equivalencia», y la leyenda «Este documento no reemplaza el título oficial» (D1c); al pie, la resolución oficial si el título la tiene.
- **CA-20** Dado el certificado emitido sin analítico parcial pedido, cuando se descarga, entonces el certificado se entrega solo; el analítico es una descarga aparte.
- **CA-21** Dado un rol sin `academicstructure.manage_intermediate_titles`, cuando abre la sección del plan, entonces ve los títulos en solo lectura o no la ve (según Q4) y el servidor rechaza las escrituras con 403.

## 5. Pantallas y mockups

Cuatro pantallas necesitan mockup antes de programar (S2, S3 ×2, S4) más la de S5. Pantallas hermanas a copiar: la edición del plan de estudios (`features/academic-structure`), «Mi carrera» del alumno (`features/workspace`) y las bandejas de trámites existentes (`BandejaTramites`). Usar `DataTable`, `EmptyState`, `StatusBadge`, el formateo de fechas existente; nada de tablas a mano. Revisión P1–P20, claro/oscuro, 1280 y 390, PWA, `ux-advisor`.

## 6. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| Q1 | (a) E43-C queda como S5 sobre E64, sin tabla de reglas propia | Recomendada |
| Q2 | (a) Secretaría pide el título en nombre del alumno y queda registrado quién lo inició | Gabriel |
| Q3 | (a) El interruptor de «mostrar simulación al alumno» es un ajuste del instituto; E48 lo enlaza | Recomendada |
| Q4 | (b) Administrativo ve el listado de títulos del plan, en solo lectura | Gabriel |
| Q5 | (a) Equivalencias con otras carreras o instituciones, después de usar C | Recomendada |
| Q6 | (a) Sin reporte de alumnos elegibles por ahora | Recomendada |
| Q7 | (a) El analítico parcial se pide por separado y es opcional | Gabriel |
| Q8 | (a) S1–S4 ahora, porque el backend ya está y falta lo visible | Recomendada |

## 7. Observabilidad y seguridad

Cada emisión, aprobación y rechazo ya audita quién y cuándo; el QR de verificación pública devuelve datos mínimos y vigencia o revocación; métricas de pedidos por estado con enum local de tags; las descargas del alumno solo de su propio documento.
