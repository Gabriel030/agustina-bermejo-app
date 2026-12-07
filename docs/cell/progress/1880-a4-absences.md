# E34-C (#1880) · Ausencias y reemplazos (frontend)

Rama: `feat/e34c-absences-front`, base de dependencia: `feat/e34c-coverage-front` (#1889) más `feat/e34c-a3-temporary-coverage` (#1890, contrato).

## Criterios de aceptación

| Criterio | Estado |
|---|---|
| Pestaña «Ausencias y reemplazos» en Preceptores (solo Director y Administrativo) | pasa |
| Listado con filtro segmentado Vigentes / Próximos / Vencidos o finalizados que filtra por fase del backend | pasa |
| Finalizar vigentes y cancelar próximos con confirmación, pendiente, error con Reintentar y 409 ya finalizado | pasa |
| Estados de carga, vacío, error y 403 | pasa |
| Alta en dos pasos (titular, comisiones, reemplazante, fechas, errores de formulario, 400/409, D11) | no pasa: bloqueado por falta de listado de comisiones del titular en el contrato |
| Tests Vitest por comportamiento, a11y axe, sabotaje del filtro | pasa |
| Lint, build:check, screen-budget (`screen:/director/preceptores`) | pasa |
| Verificación en navegador claro, oscuro y 390 px | no hecha |

## Notas de progreso

- Hecho: pestaña, lógica de fases, hook de listado y de acciones, diálogo de finalizar y cancelar, MSW y fixtures contra el contrato, 26 tests focalizados en verde.
- Sigue: alta de reemplazo. Falta una fuente de comisiones y cohortes del titular; el contrato no expone asignaciones de preceptor por persona.
- Decisiones: los nombres de comisiones no vienen en `PreceptorCoverageResponse`; se muestra el conteo.
- Bloqueos: NECESITO DECISIÓN sobre el listado de asignaciones del titular y los nombres de comisiones en la respuesta.
