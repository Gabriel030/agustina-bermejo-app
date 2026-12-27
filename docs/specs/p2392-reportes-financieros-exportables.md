# Pedido 2392 — Reportes financieros exportables

> Spec corta, funcional y técnica, sin código. Issue [#2392](https://github.com/Gabriel030/agustina-bermejo-app/issues/2392), tarjeta 2 del tablero; DC-74 (18-dic-2026) lo difirió junto con facturación (fuera del MVP). Sesión `sess-specs2`, 23-dic-2026. Relevada contra `origin/develop` (`3cd0720d6`). El issue no dice qué reportes; esta spec propone un catálogo a partir de lo que el sistema ya calcula y deja la elección a Gabriel. **Toca plata y datos de deudores**: nada se mergea sin sus respuestas.

## 1. Qué se pide y cómo se parte con otras épicas

Que Dirección y Administración puedan **bajar a planilla y a PDF** los reportes financieros que hoy solo se ven en pantalla. Dos límites para no duplicar:

- Las **exportaciones de cobranza** (morosos, contactos, cuentas, cuotas no cobradas) son el alcance F de E39 ([#1950](https://github.com/Gabriel030/agustina-bermejo-app/issues/1950)). Acá solo se las enlaza; si E39-F se hace primero, esta spec se apoya en ella.
- La plantilla de reportes con logo, filtros, fecha y firmantes es la de E51 (PR #2701): acá se reutiliza, no se vuelve a definir.

## 2. Relevamiento (verificado)

| Qué | Hoy | Evidencia |
|---|---|---|
| Tablero financiero | 11 paneles mensuales: facturas emitidas, descuentos, mora detectada, recargos, pago a tiempo (total y por carrera), comprobantes, stock de cobranza, alumnos morosos por antigüedad, cambios de situación de pago y salud de la corrida nocturna; filtros de rango, moneda, carrera y curso | `billing/reporting/domain/MetricPanel.java`; `GET /billing/metrics/{panel}` en `contracts/openapi.json` |
| Proyección de ingresos | `GET /billing/forecast` (E3 F6) | `billing/reporting/controller/BillingForecastController.java` |
| Estados de cuenta | `GET /billing/account-statements` paginado con filtros de estado, búsqueda y carrera, y `/summary` | `AccountStatementController.java` |
| Exportación en billing | **No existe**: ningún endpoint de billing exporta | `git grep -n -i "export" -- backend/src/main/java/com/red_escuela/backend/billing` sin resultados |
| Exportador común | `shared/export` (`ListingExporter`, tope `app.export.max-rows` = 20000, neutralización de fórmulas en planillas, datos personales opcionales) y `reports/specialist/ReportExporter` con plantilla y firmantes por tipo | `shared/export/service/ListingExporter.java:33`; `reports/specialist/ReportExporter.java` |
| Catálogo de reportes | `ReportType` tiene categorías de alumnos, estadísticas, inasistencias y situación académica; **ninguna financiera** | `reports/domain/ReportType.java` |
| Permisos de lectura | `billing.read_billing_metrics` (paneles y proyección), `billing.read_financial_dashboard` (resumen de estados de cuenta), `billing.read_student_billing` (lista de estados de cuenta) | controladores de `billing/reporting`; V380 |
| Pantalla | «Balance financiero» (`financiero`) en el menú de Dirección y Administrativo | `frontend/src/routes/roleMenu.js:28` |
| Cobros | `Payment` guarda moneda, estado, medio (`methodType`), importe, importe aprobado, fecha de pago y quién lo registró y revisó | `billing/payment/domain/Payment.java` |

## 3. Catálogo propuesto

| Reporte | Fuente | Tipo |
|---|---|---|
| R1. Cualquier panel del tablero tal como se ve (la serie mensual del panel, con sus filtros) | `MetricPanel` | exporta lo que ya se calcula |
| R2. Proyección de ingresos a 12 meses con capas emitido, activos y posibles | `GET /billing/forecast` | exporta lo que ya se calcula |
| R3. Libro de cobranzas: un renglón por pago aprobado, con fecha de pago, moneda, medio, importe, quién lo registró o revisó, carrera | `Payment` | consulta nueva |
| R4. Facturación emitida del período: un renglón por factura con estado, importe, descuentos y recargos | `Invoice` | consulta nueva |
| R5. Estados de cuenta (saldos por alumno) | `account-statements` | lo cubre E39-F |

R1 y R2 no necesitan fórmulas nuevas: se exporta la salida del cálculo existente, así no hay dos formas de contar lo mismo. R3 y R4 sí son consultas nuevas y son las que más valen para contabilidad.

## 4. Diseño (PROPUESTA)

- Tipos nuevos en `ReportType` con categoría `FINANCIAL`, usando `ReportExporter`: así heredan logo, filtros, fecha y hora de emisión y firmantes por tipo. La pantalla de Firmantes ya lista los tipos del catálogo.
- Endpoints `GET /billing/reports/{type}/export` con `format` (`XLSX`, `CSV`, `PDF`) y los mismos filtros de la pantalla; sin cambios a los endpoints actuales. Contrato aditivo.
- **Moneda**: nunca se suman pesos con dólares; cada archivo es de una moneda o trae una hoja por moneda. Dinero con `Money` (sin redondeos propios) y porcentajes con `Percentage`.
- **Permiso nuevo** `billing.export_financial_reports`, distinto de leer: exportar saca datos del sistema. Se trata como permiso de dinero (alineado con E70).
- **Auditoría de cada descarga**: quién, qué reporte, filtros y cantidad de filas (mismo criterio que E39 CA-4).
- **Datos personales**: R3 y R4 llevan nombre de alumno; el DNI y el correo salen solo con el permiso de datos sensibles (`ExportPersonalDataVisibility`), como en E39 CA-3.
- Tope de filas del exportador común: si lo supera, se avisa en castellano y no se descarga; con exactamente el tope, se descarga.
- Cuotas en curso al exportar: el libro refleja el momento de la consulta y lo dice en el encabezado (fecha y hora de emisión).

## 5. Rebanadas

| Rebanada | Entrega | Tamaño | Migración | Pantalla |
|---|---|---|---|---|
| S1 | Categoría `FINANCIAL`, permiso nuevo, R1 (todos los paneles) y R2, con auditoría de descarga | ≤100k | 1 (permiso, categoría de firmantes si hace falta) | Botón «Exportar» en el tablero y la proyección: **mockup** |
| S2 | R3 libro de cobranzas con filtros de período, medio, moneda y carrera | ≤90k | 0 | Pantalla de listado con filtros y exportación: **mockup** |
| S3 | R4 facturación emitida del período | ≤80k | 0 | Igual que S2 |

S1 es la más barata porque no escribe consultas nuevas. Todas cambian contrato (`contracts/openapi.json`, mocks, `domainErrorMessages.js`).

## 6. Criterios de aceptación

- **CA-1** Dado el panel «facturas emitidas» filtrado por una carrera y un rango, cuando se exporta, entonces el archivo trae las mismas cifras que la pantalla para ese filtro (test que compara el JSON del panel contra las filas del archivo).
- **CA-2** Dado un usuario con permiso de leer el tablero pero sin `billing.export_financial_reports`, cuando intenta exportar, entonces recibe 403 y el botón no aparece.
- **CA-3** Dado un libro de cobranzas en pesos y en dólares, cuando se exporta sin elegir moneda, entonces se pide elegirla (o trae una hoja por moneda según la decisión 4) y nunca suma las dos.
- **CA-4** Dado un pago aprobado por $100.000 con un reintegro parcial de $20.000, cuando se exporta, entonces el renglón muestra importe aprobado $100.000 y reintegrado $20.000 como `Money`, y el neto $80.000.
- **CA-5** Dado un nombre de alumno que empieza con `=`, `+`, `-` o `@`, cuando se exporta a planilla, entonces queda como texto (`FormulaNeutralizer`).
- **CA-6** Dado un resultado vacío, cuando se exporta, entonces se informa y no se genera archivo (`NothingToExportException`).
- **CA-7** Dado un resultado mayor al tope, cuando se exporta, entonces se avisa en castellano y no se descarga.
- **CA-8** Dada una descarga, cuando termina, entonces la auditoría guarda quién, qué reporte, filtros y cantidad de filas.
- **CA-9** Dado un rol sin permiso de datos sensibles, cuando exporta R3, entonces el archivo no trae DNI ni correo.
- **CA-10** Dado un PDF, cuando se genera, entonces lleva logo, filtros, fecha y hora de emisión y los firmantes elegidos para ese tipo de reporte.

## 7. Pantallas

Mockup obligatorio (Artifact con `mockup-direccion-b`, `ux-advisor`, aprobación de Gabriel): botón y diálogo de exportación (formato, moneda, filtros; se reutiliza el diálogo de E39), y la pantalla del libro de cobranzas. Pantallas hermanas: «Balance financiero», la matriz de estados con su exportación y el listado de estados de cuenta.

## 8. Decisiones de Gabriel (23-dic)

Gabriel aprobó la spec el 23-dic-2026. Las que respondió están marcadas «Gabriel»; las demás se resuelven con la opción recomendada por la propia spec.

| # | Decisión | Origen |
|---|---|---|
| 1 | (a) y (b) R1 y R2 primero, R3 y R4 después | Gabriel |
| 2 | (a) Exporta solo Dirección | Gabriel |
| 3 | (a) Planilla y PDF | Recomendada |
| 4 | (a) En R3 y R4 se elige una moneda antes de exportar | Recomendada |
| 5 | (b) Se implementa ahora: reemplaza el diferimiento de DC-74 | Gabriel |
| 6 | (a) Reusan el diálogo de exportación único de E39 (S1, que va primero); no esperan a la cobranza de E39-F, que va después | Recomendada |

