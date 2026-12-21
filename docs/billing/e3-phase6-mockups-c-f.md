# E3 Fase 6, paquetes F6-C y F6-F: mockups y spec técnica

Solo diseño y spec: este documento no trae código de producción. El dueño debe aprobar los mockups antes de implementar (regla del repo, `docs/context/frontend.md`, «Flujo de diseño»). Origen: `docs/billing/e3-phase6-ui-corrections.md` (filas 3 y 6), criterios P14, P34, P35, P49 y P51 de `docs/context/ui-criterios.md`. Issue de seguimiento: #1603.

## Mockups

Un solo Artifact con tres pantallas, claro y oscuro, escritorio y móvil, y los estados con datos, cargando, vacío y error:

- Artifact: https://claude.ai/artifact/6UagKXGnrTSV4SEbqd2bvF
- «Proyección»: pestaña nueva del Financiero (P35).
- «Barras de Cobranza»: las dos barras nuevas (P34).
- «Selector de fecha»: componente `DatePicker` (P14, P49).

Pasó por el agente `ux-advisor`; los hallazgos incorporados y descartados están al final.

## C. Financiero: Proyección y barras de Cobranza

### Componentes de la biblioteca (P49)

`PageContainer`, `Tabs` (línea), `StatCard` con `hint` e ícono, `ComposedTrendChart` sobre `ChartFrame` (leyenda interactiva, «Ver como tabla», carga, error con `onRetry`, vacío), `KpiSegmentedGroup` (Total / Por carrera / Por curso, 3 opciones en una fila), `DataTable` con `Paginador` (10 por página, orden por encabezado), `TableToolbar` o `Buscador` corto, `Sheet` (Supuestos y detalle de oferta; inferior en móvil), `Notice`, `StatusPill`, `MonthPicker` si se elige el mes de corte. Lo único que hoy falta es el gráfico de barras horizontales de las dos barras nuevas: se agrega como variante `orientation="horizontal"` de `TrendBarChart` y se documenta en `components.md` antes de usarlo (P49).

### Decisiones de diseño ya cubiertas en el mockup

- Orden de la pestaña: encabezado con fecha de corte, mes parcial y escenario; tarjetas (Cobrado, Emitido por cobrar, Proyectado, Total a 12 meses); aviso de «techo» si mora y bajas están en 0 %; gráfico de 3 capas con leyenda interactiva única; ranking «Qué más aporta»; gráfico aparte «Posibles»; historial de fotos.
- Capas: Cobrado (sólido), Emitido pendiente de pago (sólido claro), Proyectado por plan de cuotas (rayado). El rayado es la señal que no depende del color.
- Posibles: sin matrícula paga (solicitudes sin pagar e interesados del CRM) van aparte, por etapa, con el importe completo y sin probabilidades. Nunca suman al total.
- Imputación en base caja: el ingreso cuenta en el mes en que se paga; una cuota anual por adelantado no se reparte.
- Montos sin «,00» (P18). Título de sección fuera del recuadro y buscador corto (P51). Móvil: tarjetas de 2 columnas, tabla en tarjetas.
- Estados: cada bloque (gráfico, ranking, posibles) tiene cargando, vacío y error con «Reintentar».

### Endpoint de forecast: verificación

`billing/reporting` solo publica `GET /billing/metrics/{panel}` con 9 paneles (`MetricPanel`: emitidas, descuentos, vencido detectado, mora, pago a término, comprobantes, stock de cobranza, cambios de situación de pago, salud nocturna) y `GET /billing/metrics/first-month`. Ninguno proyecta: miran hacia atrás. No hay entidad, tabla ni caso de uso de forecast. Las dos barras nuevas de Cobranza tampoco tienen panel: «Pago a término por carrera» sale de `OnTimePaymentMetricQuery` agrupado por programa y «Deuda por antigüedad en alumnos» de `CollectionsStockCalculator` (hoy cuenta importe por tramo, no alumnos por tramo; el alumno ya existe como `studentsWithOverdue`).

### Spec del endpoint de forecast

Permiso: `billing.read_billing_metrics` (ya lo tienen Administrativo y Director). Módulo `billing/reporting`, arquitectura de puertos como el resto (`usecase`, `service`, `dto`, `domain`).

**Lectura:** `GET /billing/forecast?from=yyyy-MM&months=12&currency=ARS&programId=&courseId=&moraPercent=0&dropPercent=0&scheduledIncreases=true`

Respuesta (un objeto por moneda pedida; hoy solo ARS):

```json
{
  "currency": "ARS",
  "cutoffDate": "2026-12-21",
  "months": ["2026-12", "2027-01"],
  "partialMonth": "2026-12",
  "assumptions": { "moraPercent": 0, "dropPercent": 0, "scheduledIncreases": true },
  "ceiling": true,
  "layers": {
    "paid":   [{ "month": "2026-12", "amount": { "amount": "18400000", "currency": "ARS" } }],
    "issued": [],
    "projected": []
  },
  "byOffer": [{ "offerType": "PROGRAM", "offerId": 12, "name": "Tecnicatura en Programación", "projected": { "amount": "46200000", "currency": "ARS" }, "sharePercent": 14.4, "monthly": [] }],
  "possibles": [{ "stage": "UNPAID_REQUEST", "people": 38, "monthlyFee": { "amount": "95000", "currency": "ARS" }, "total": { "amount": "3610000", "currency": "ARS" } }]
}
```

`ceiling` es verdadero cuando mora y bajas valen 0. Montos con `Money` (`amount` + `currency`), como el resto de reporting; nunca se suman monedas distintas.

**Cálculo (por moneda, por mes, en base caja):**

1. **Cobrado:** pagos aplicados del mes (mismo origen que el panel de recibos), solo meses ya iniciados.
2. **Emitido pendiente:** facturas emitidas y no pagas, imputadas al mes de su vencimiento (`dueDate`) si no vencieron, o al mes en curso si ya vencieron (supuesto declarado).
3. **Proyectado:** por cada inscripción activa, el calendario que ya calcula `planning` (`MonthlyInvoicePlan` / `PlannedInvoice`: tipo, período, vencimiento, plan de pago elegido en `PaymentPlanSelection`) desde el mes siguiente a lo emitido hasta el egreso o fin del curso (`LectiveYearBillingTerms`, `YearCycles`). El importe de cada cuota es el precio vigente en `priceDate` (`PriceVersionResolution`) con los descuentos vigentes (`discount`: becas, promociones, pago anual) y, si `scheduledIncreases`, las versiones de precio programadas a futuro (`PriceVersion` en estado programado).
4. **Matrícula:** una inscripción que ya pagó la matrícula (`EnrollmentPaymentStatus`) entra al proyectado como activa. Una que no la pagó va a «Posibles».
5. **Supuestos:** `proyectado × (1 − mora) × (1 − bajas acumuladas)`; las bajas se aplican compuestas mes a mes. No toca Cobrado ni Emitido.
6. **Posibles:** solicitudes sin pagar e interesados del CRM por etapa × la cuota de la oferta elegida, sin probabilidad.
7. Alcance: total, un programa o un curso; la tabla `byOffer` se calcula siempre (ranking) con 10 por página en el cliente.

No usa el reloj del sistema: recibe la fecha de corte de `Clock` inyectado (testeable).

**Historial:** `POST /billing/forecast/snapshots` (guarda fecha de corte, supuestos, serie por mes, oferta y capa) y `GET /billing/forecast/snapshots` (paginado, con el desvío contra lo cobrado). Tabla nueva `billing_forecast_snapshot` + `billing_forecast_snapshot_line` (migración con `scripts/next-migration.sh`). Escritura con permiso nuevo `billing.save_forecast_snapshot`, para Administrativo y Director.

### Rebanadas lanzables

| Rebanada | Qué entrega | Archivos principales | Tamaño | Depende de |
|---|---|---|---|---|
| C1 | Panel de cobranza por carrera y alumnos por antigüedad (backend) | `reporting/service` (nuevas queries sobre `OnTimePaymentMetricQuery` y `CollectionsStockCalculator`), `MetricPanel` | M | nada |
| C2 | Dos barras nuevas en Cobranza + `TrendBarChart` horizontal + «Ver como tabla» | `FinancialDashboardPage.jsx`, `financialPanels.js`, `components/charts`, `components.md` | M | C1, mockup aprobado |
| C3 | Dominio del forecast: calendario de cuotas por inscripción, precios futuros y descuentos | `reporting/domain` (nuevo `ForecastCalculator`), puertos en `planning`, `pricing`, `discount` | L | nada (plata: revisa el orquestador) |
| C4 | Endpoint `GET /billing/forecast` por moneda, con supuestos y posibles | `reporting/controller`, `usecase`, `dto`, `contracts/openapi.json` | M | C3 |
| C5 | Historial de fotos: tablas, migración, guardar y listar | migración Flyway, `reporting/repository`, `usecase`, controller | M | C4 |
| C6 | Pestaña Proyección: tarjetas, gráfico de capas, supuestos, posibles | `features/billing/dashboard/projection/*`, hook `useForecast`, MSW | L | C4, mockup aprobado |
| C7 | Ranking «Qué más aporta», detalle de oferta e historial en pantalla | mismo directorio | M | C5, C6 |

Orden: C1 y C3 en paralelo; C2 tras C1; C4 tras C3; C5 y C6 tras C4; C7 al final. Todo backend de C3 a C5 es plata: contrato primero (`cell-contract`), PR por rebanada, revisión del orquestador y registro de decisiones D-xxx.

## F. Selector de fecha de la biblioteca

### Estado actual

La biblioteca no tiene selector de fecha. `MonthPicker` (billing) elige mes y año; la grilla de días que ya existe es `MonthGrid` de Feriados (`features/academic-structure`), con navegación por flechas, y `lib/calendario` aporta nombres de día y grilla. Hay 9 `<input type="date">` en 6 archivos de `features/billing`:

| Archivo | Campos | Regla |
|---|---|---|
| `CashPaymentDialog` | 1 | no futura |
| `ReminderConfirmStep` | 1 | desde mañana |
| `ReversalDialog` | 1 | no futura |
| `CompleteRefundDialog` | 1 | sin límite |
| `DiscountDefinitionFormPage` | 4 (dos rangos) | hasta ≥ desde |
| `NewPriceVersionPage` | 1 | hoy o futura |

### Componente `DatePicker` (nuevo, `components/DatePicker.jsx`)

Compone `Popover` + `Input` + `Button` de `components/ui`; en móvil abre en `Sheet` inferior (`useMediaQuery`). La grilla se extrae de `MonthGrid` a un componente compartido para que Feriados y el selector usen una sola (una sola forma de hacer cada cosa).

API: `value` (`yyyy-MM-dd` o vacío), `onChange(value)`, `min`, `max`, `disabled`, `id`, `aria-invalid` y `aria-describedby` (los pone `FieldError`), `placeholder` (por defecto `dd/mm/aaaa`). El rango son dos `DatePicker`: el «hasta» toma `min` del «desde» (el mockup lo muestra). No hay `mode="range"` en esta primera versión: los 4 usos de rango son campos separados con etiqueta propia, y un solo calendario con rango no aporta.

Comportamiento: escribir a mano `dd/mm/aaaa` (se valida al salir del campo), o elegir en el calendario; «Hoy» y «Borrar» abajo; días fuera de `min`/`max` deshabilitados con `aria-label` que lo dice; foco al día elegido y devuelto al botón al cerrar; Escape cierra. Teclado: flechas (±1 y ±7 días), Re Pág y Av Pág (mes), Inicio y Fin (semana), Enter elige. El valor viaja como `yyyy-MM-dd`, igual que hoy: los 6 archivos no cambian de contrato. Errores: fecha inexistente, fuera de rango y obligatoria, con el texto debajo vía `FieldError`. Objetivos táctiles de 40 px en escritorio y 44 px con `pointer: coarse`. Claro y oscuro solo con tokens (`--accent`, `--accent-soft`, `--row-hover`, `--disabled-*`, `--sh-popover`).

### Rebanadas

| Rebanada | Qué entrega | Archivos | Tamaño | Depende de |
|---|---|---|---|---|
| F1 | Grilla de mes compartida extraída de `MonthGrid` (Feriados sigue igual) | `MonthGrid.jsx` y su test | S | nada |
| F2 | `DatePicker` + tests (teclado, min/max, error, móvil) + `components.md` + guard contra `type="date"` | `components/DatePicker.jsx`, test, `docs/context/components.md` | M | F1, mockup aprobado |
| F3 | Reemplazo en los 6 archivos y sus tests | los 6 de la tabla | M | F2 |

## Decisiones abiertas del dueño

1. **Fecha de corte del Emitido vencido:** ¿lo emitido que ya venció y no se pagó cuenta en el mes en curso (propuesto) o se muestra aparte como «Vencido»?
2. **Historial:** ¿«Guardar foto del mes» manual (propuesto, como P35) o también automática el último día del mes?
3. **Rango en un calendario:** ¿alcanza con dos selectores (propuesto) o se quiere un calendario de rango único para Descuentos?
4. **Barras de Cobranza:** ¿«Pago a término por carrera» muestra solo carreras o también cursos con pago mensual?
5. **Permiso del historial:** ¿`billing.save_forecast_snapshot` para Administrativo y Director (propuesto) o solo Director?

## Hallazgos de ux-advisor

Primer veredicto: rechazado (2 bloqueantes, varios importantes). Incorporado en la versión 2 del Artifact:

- Días no disponibles con `aria-disabled` y enfocables (el foco ya no se pierde); grilla como grupo de botones con `aria-pressed` y etiqueta que dice «seleccionado» y «dentro del rango».
- Móvil: calendario como hoja inferior modal con fondo, `aria-modal` y botón «Cerrar»; foco devuelto al botón. En la implementación se usa el `Sheet` real.
- Validación: «hasta» anterior a «desde» falla al tipear; el obligatorio se avisa al salir del campo; rango con `fieldset`/`legend` y `aria-describedby` con pista y error.
- Íconos lucide (CalendarDays, ChevronLeft, ChevronRight, X) en lugar de emoji y glifos; se quitó `MonthPicker` de las referencias.
- Objetivos táctiles de 44 px; aviso de «foto guardada» como toast y «Guardar foto» con estado cargando.
- Supuestos: mora y bajas validadas entre 0 y 100, «Aplicar» deshabilitado con error.
- Gráfico: en móvil abre como tabla; «Emitido» con borde propio además del tono; barras de Cobranza escaladas al máximo de la serie; textos de vacío propios; 6 tarjetas con texto de apoyo y migas.

Pendiente para la implementación (no se resuelve en el mockup): tarjetas con ícono lucide en las 6 de Cobranza, `InfoTip` para los textos explicativos, `EmptyState` con ícono y `LoadErrorState` reales, matriz de roles (Administrativo y Director ven Proyección; solo ellos guardan fotos) y mover la grilla de `MonthGrid` a `components/` documentando `DatePicker` y las barras horizontales en `components.md` antes de usarlos.
