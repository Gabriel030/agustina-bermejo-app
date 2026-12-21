# E38 — Legajo digital y documentación del estudiante

Estado: **spec para revisión del dueño** (no hay código). Issue [#1948](https://github.com/Gabriel030/agustina-bermejo-app/issues/1948). Sesión `sess-specs`, 21-dic-2026. Relevado contra `origin/develop` (`64766da66`). El issue ya traía alcance, criterios y decisiones; esta spec los verifica contra el código de hoy, declara solapamientos y los ordena en rebanadas.

## 1. Verificado hoy (origin/develop)

- `LegajoAlumno.jsx` sigue con cinco solapas (`Datos personales`, `Académico`, `Evaluación`, `Plan de estudio`, `Financiero`); la solapa Financiero se oculta si el rol no la ve (`financialTabVisible`). No hay mesas de examen ni comunicaciones.
- `DocumentType` sigue siendo un enum cerrado de tres valores (`DNI_FRENTE`, `DNI_DORSO`, `ANALITICO_SECUNDARIO`). `StudentDocument` solo tiene `id`, `student`, `type`, `filePath`, `uploadedAt`: sin estado, sin revisor, sin motivo de rechazo.
- Las exigencias siguen en tres sitios: `StudentRequiredDocumentsFinder`, `RequiredApplicationDocumentsGuard`, `ProgramApplicationDocumentCompletenessGuard`; y `ClosureConditionPolicy` consulta la documentación completa al cerrar la cursada.
- `DocumentTemplateType` tiene cinco tipos (constancia de alumno regular, materias aprobadas, inscripción a examen, examen, informe); no hay carta libre.
- Último Flyway en `origin/develop`: V673 (el «V536» del issue quedó viejo). Las migraciones de abajo son estimadas; el número sale de `scripts/next-migration.sh`.
- DC-51 (11-dic): billing ya no está congelado; la cabecera (A) puede leer deuda real, con billing apagado no muestra deuda (CA-4).

## 2. Solapamientos

- **E41 (mensajería y entrega de email):** D (comunicaciones en la ficha) necesita un registro por destinatario; ese registro lo trae E41. D se hace **después** de E41 o se limita a lo que hoy persista (`notification`), declarado en el PR.
- **E46 / E47 (tope de deuda y reglas de mesas):** «bloqueo de mesas por documentación» queda en E47; E38 solo publica el hecho «documentación completa y validada» (un único método de consulta en `enrollment/api`) para que E47 lo use, sin duplicar la regla.
- **E48 (centro de configuración):** B (documentos por carrera) es configuración. Si E48 llega primero, la pantalla de B vive en su área «Académica»; si no, se hace en la ficha de la carrera y E48 solo la enlaza. No construir dos editores.
- **E43 / E64 (planes y resoluciones):** los requisitos se atan a la **carrera** (`program`), no a la resolución ni a la cohorte. E64 no cambia ese eje.
- **E40 (embudo, reuniones informativas):** `ProgramApplication` es la solicitud que valida los documentos; E40 ya entrega prospectos hasta ahí. Sin conflicto.
- **E57-F (CRM de cobranza):** la deuda vencida de la cabecera lee el mismo estado que usa la cobranza; no agrega reglas.
- **E62 (Primeros pasos) y E61 (alta de instituto):** no tocan la ficha. Sin solapamiento.
- **E60-importación (legajo anterior, E29):** los documentos importados deben quedar según Q4.

## 3. Rebanadas

Orden de entrega según Q8. A, C, D y F tocan la misma pantalla: **no en paralelo** (un dueño por archivo en `LegajoAlumno.jsx` y `tabs/`).

| Rebanada | Entrega | Migración estimada | Pantalla / mockup |
|---|---|---|---|
| S1 (A) | Cabecera de la ficha con avisos: documentación pendiente, deuda vencida, otras matrículas | 0 | Cabecera: **mockup** |
| S2 (B) | Documentos requeridos por carrera (tabla `program_required_document`; los tres actuales por defecto) y `DocumentType` abierto a catálogo | 1–2 (tabla, backfill de los tres) | Editor por carrera: **mockup** |
| S3 (C) | Validación documento por documento: estado, revisor, motivo, historial, aviso al alumno, lista de pendientes | 1 (columnas y tabla de historial) + permiso `enrollment.review_document` | Revisión y lista de pendientes, vista del alumno: **mockup** |
| S4 (D) | Solapas Mesas de examen y Comunicaciones | 0 | Dos solapas: **mockup** |
| S5 (E) | Cartas libres con plantilla (reusa `graduation/certificate/template`, firma y verificación pública) | 1 (tipo de plantilla y registro de emisión) | Editor y emisión: **mockup** |
| S6 (F) | Campos personalizables (solo si Q7 lo confirma) | 1–2 | **mockup** si se hace |

Todas cambian contrato salvo S1 y S4 (que solo agregan lectura). Total estimado: 4–7 migraciones.

## 4. Criterios de aceptación (Given-When-Then)

Rigen CA-1 a CA-22 del issue #1948, por rebanada: S1 = CA-1 a 4; S2 = CA-5 a 8; S3 = CA-9 a 14; S4 = CA-15 a 17; S5 = CA-18 a 20; S6 = CA-21 y 22. Se agregan:

- **CA-23** Dado un alumno con documentación pendiente y deuda vencida, cuando abre la cabecera un Preceptor sin acceso a finanzas, entonces ve el aviso de documentación y no ve el de deuda ni su importe.
- **CA-24** Dado un documento aceptado que el alumno vuelve a subir (reemplazo), cuando se guarda, entonces el nuevo queda «Pendiente de revisión» y el anterior se conserva en el historial como reemplazado.
- **CA-25** Dado un requisito cuyo tipo se quita de una carrera, cuando hay alumnos con ese documento ya validado, entonces el documento se conserva y deja de exigirse; no se borra.
- **CA-26** Dado el permiso de revisión sin el de edición de requisitos, cuando el usuario intenta editar la lista de la carrera, entonces recibe 403 (y a la inversa).
- **CA-27** Dado un archivo rechazado, cuando el alumno entra a «Mi documentación», entonces ve el motivo y el botón «Volver a subir» en la misma fila, con el formato de tamaño y tipo ya validados por `FileStorageService` (firma real del archivo).
- **CA-28** Dado un lote de 200 documentos pendientes, cuando el personal abre la lista, entonces carga paginada con `DataTable` y filtro por carrera, sin recorrer los alumnos de a uno.

## 5. Pantallas (todas con mockup antes de codificar)

Mirar antes las pantallas hermanas: la propia ficha, `ReceiptDropzone` (subida) y la lista de revisión de comprobantes de billing. Usar `DataTable`, `EmptyState`, `StatusBadge`, pestañas existentes, `PageHeader`; nada de tablas a mano. Claro/oscuro, 1280 y 390. El mockup pasa por `ux-advisor` y por Gabriel.

## 6. Preguntas abiertas para Gabriel

| # | Pregunta | Opciones | Recomendación |
|---|---|---|---|
| Q1 | ¿La documentación se define por carrera? | (a) por carrera, tres actuales por defecto; (b) igual para todo el instituto | (a) |
| Q2 | ¿Quién configura y quién valida? | (a) Dirección configura, Preceptor y Administrativo validan; (b) todo el sector académico | (a), permiso propio de revisión |
| Q3 | ¿Un rechazo frena la aprobación de la solicitud? | (a) rechazado o sin revisar; (b) solo rechazado; (c) informativo | (a); (b) si hay demoras de revisión |
| Q4 | Estado de los documentos ya cargados (incluye los importados por E29) | (a) pendiente de revisión; (b) aceptados si el alumno ya fue aprobado | (b), evita una cola retroactiva |
| Q5 | ¿Quién ve las comunicaciones en la ficha? | (a) Dirección y Administrativo; (b) todo el que ve la ficha | (a) |
| Q6 | ¿Cartas con firma y verificación pública? | (a) como las constancias; (b) solo firma; (c) PDF simple | (a), reusa lo existente |
| Q7 | ¿Qué campos extra hacen falta de verdad? | (a) dos o tres fijos; (b) configurables; (c) posponer | (c); con tres o menos, (a) |
| Q8 | ¿Con qué se empieza? | (a) cabecera con avisos; (b) documentos por carrera y validación | (a) |
| Q9 | ¿D espera a E41 o se entrega con lo que hay? | (a) espera a E41; (b) entrega parcial hoy | (a), para no hacer dos veces el registro de destinatarios |
| Q10 | ¿El editor de requisitos vive en E48 o en la ficha de carrera? | (a) en E48; (b) en la carrera | (b) hasta que E48 exista, y E48 lo enlaza |

Si ninguna se responde: S1 (cabecera, solo lectura, sin migración) se puede arrancar con el default de Q8 = (a); todo lo demás espera.

## 7. Observabilidad y seguridad

Auditoría de cada validación (quién, cuándo, motivo); los archivos solo se sirven con permiso y por URL firmada, igual que hoy; no se loguea el contenido ni el nombre original del archivo; métricas con enum local de tags (`document_review_total{result}`); los datos sensibles de F (si se hace) filtrados en el servidor por rol, nunca solo ocultos en el front.
