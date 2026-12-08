# E34-C (#1880) · Ausencias y reemplazos (frontend)

Rama: `feat/e34c-absences-front`. Dependencias: `feat/e34c-coverage-front` (#1889), `feat/e34c-a3-temporary-coverage` (#1890, contrato de `holder-assignments` y nombres de comisión), develop mergeado.

## Criterios de aceptación

| Criterio | Estado |
|---|---|
| Pestaña «Licencias y reemplazos» en Preceptores (solo Director y Administrativo; nombre por decisión de Gabriel del 7-dic) | pasa |
| Listado con filtro segmentado Vigentes / Próximos / Vencidos o finalizados por fase del backend; comisiones con nombre | pasa |
| Finalizar vigentes y cancelar próximos con confirmación, pendiente, error con Reintentar y 409 ya finalizado | pasa |
| Estados de carga, vacío, error y 403 | pasa |
| Botón «Nuevo reemplazo» y diálogo de dos pasos (Dialog / Sheet bajo 768 px, Stepper, ChangesTable) | pasa |
| Selección de titular y reemplazante activos; comisiones y cohortes del titular con nombre, checkbox con fila de 44 px | pasa |
| Inicio y fin obligatorios sin tope; fin no anterior al inicio; inicio no anterior a hoy | pasa |
| Errores 400/409 del alta con aria-invalid y aria-describedby; D11 PRECEPTOR_COVERAGE_REPLACEMENT_ALREADY_ASSIGNED | pasa |
| Motivo visible del botón «Revisar cambios» deshabilitado | pasa |
| Tests Vitest por comportamiento, sabotajes (filtro por fase, fin antes de inicio, mapeo D11) | pasa |
| Lint, build:check, screen-budget (`screen:/director/preceptores`) | pasa |
| Verificación en navegador claro/oscuro × 1280/390, sin desborde horizontal ni errores de consola | pasa |

## Notas de progreso

- Hecho: merge de #1890 y develop (conflictos resueltos conservando la pestaña y sus mocks); hook de comisiones del titular y de alta; lib de formulario pura; diálogo de alta; selector de comisiones; fixtures y handlers MSW alineados con `contracts/openapi.json`.
- Tests: 7 del diálogo de alta y 11 del panel en verde; 1054 en los cinco archivos relacionados con Cobertura y notificaciones.
- Decisiones: el diálogo reutiliza `PlanVersionDialogShell`, `FormField` y `SelectField` del módulo para no duplicar el shell. El error D11 se muestra en el campo de comisiones.
- Sin pendientes de contrato.
- Relevo (7-dic): pestaña renombrada a «Licencias y reemplazos» (value `licencias`) por la guarda de vocabulario. Mock POST de reemplazos sin cuerpo responde 400 (la auditoría de handlers ya no rompe). Baseline de contrato sin cambios: no hay desvíos de handlers por default. Aviso `PRECEPTOR_COVERAGE_EXPIRED` enlaza a `?tab=licencias` para Director y Administrativo; Subdirector sin enlace.
