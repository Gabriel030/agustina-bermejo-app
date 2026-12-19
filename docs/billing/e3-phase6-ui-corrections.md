# E3 Fase 6: correcciones de UI de facturación

> Investigación y mockup del 19-dic-2026. Solo docs, sin código de producción. Origen: Issue #1603 (diferido del 26-nov) y DC-37 de `docs/cell/decisions.md`.

## 1. Qué es la Fase 6

El Issue #1603 la define en una línea: «E3 Fase 6, correcciones UI de facturación». Quedó diferida por «facturación apagada». DC-51 (11-dic) volvió a priorizar el motor de facturación, y el seed demo permite recorrerla hoy, así que el motivo del diferimiento ya no rige.

No existe una spec propia de la Fase 6. Su contenido real son los criterios P18, P23, P32 a P35, P39 y P53 a P55 de `docs/context/ui-criterios.md`, más lo que se ve al recorrer las pantallas. Parte ya se implementó después del 16-dic (Corridas de facturación, Recordatorios de pago, Financiero del Director, Simulador de cuota, Aprobaciones). Este documento lista lo que sigue sin corregir.

### Qué no se pudo leer
- La bóveda de Obsidian (`~/Documentos No SYNC/Obsidian-vault/...`), incluida «Spec - Administrativo, facturación.md» y las specs de fases 6.x: no está en el contenedor de la sesión. Si esa spec dice algo distinto, manda la spec.
- La skill `revision-pantalla` (P1..P63), `vidrio-liquido-mockup` y `mockup-direccion-b`: no existen en este repo ni en la sesión. Se usó la tabla P1..P56 de `docs/context/ui-criterios.md` y el flujo de `docs/context/frontend.md`. Los criterios P57..P63 no se pudieron contrastar.
- Pantallas del Alumno (`/alumno/pagos` y flujo de pago): solo se generó la captura de escritorio y móvil, no se revisó.

## 2. Cómo se recorrió

Backend con `SPRING_PROFILES_ACTIVE=local,demo` (facturación en FULL por `application-local.properties`), Postgres 16 local, frontend con `npm run dev`. El seed demo dejó 367 facturas. Se recorrieron como `administrativo.demo` y `director.demo` (escritorio 1366 px, móvil 390 px, modo claro): Estados de cuenta, Simulador de cuota, Descuentos, Precios, Corridas, Emisión mensual, Recordatorios, Medios de pago, Financiero, Aprobaciones, Bloqueo por deuda y Términos del pago anual. Modo oscuro y PWA no se revisaron.

Nota para quien lo repita: con el rate limit por defecto el seed demo recibe 429 y tarda varios minutos de espera. Se resolvió subiendo `auth.rate-limit.*` y `app.rate-limit.*` por argumentos de arranque, sin tocar el repo (`--auth.rate-limit.login.capacity=1000000`, etc.). Con eso el seed completo tarda unos 95 s. Conviene documentarlo en `docs/context/debugging.md` (paquete F6-J).

## 3. Inventario de correcciones

Tamaño: XS menos de 1 h, S medio día, M un día, L dos a tres días, XL más. «Mockup» indica que necesita decisión de diseño.

| # | Pantalla | Problema observado | Criterio | Tamaño | Mockup |
|---|---|---|---|---|---|
| 1 | Estados de cuenta | Arranca vacía: solo un buscador, y no muestra nada hasta escribir 2 letras. No hay tabla global de alumnos ni las 4 tarjetas. Hoy solo existen la lista y la búsqueda por alumno | P32 (rebanadas 2 y 3), P3, P1, P12, P18 | L | Sí (A) |
| 2 | Emisión mensual | La tabla de ítems muestra «Inscripción #41», sin alumno, concepto ni importe; sin buscador ni paginación estándar; recuadro doble (tarjeta con la tabla adentro). No hay botón «Ejecutar emisión ahora»: solo «Simular emisión» | P55, P2, P3, P11 | M | Sí (B) |
| 3 | Financiero | Solo hay pestañas Cobranza y Emisión. Falta «Proyección» y las dos barras nuevas de Cobranza (pago a término por carrera, deuda por antigüedad en alumnos). No hay endpoint de forecast | P35, P34 | XL | Sí (C, pendiente) |
| 4 | Descuentos | Título «Descuentos y promociones» (P54: «Descuentos») y bajada distinta; botón «Proponer descuento» para el Administrativo; falta buscador «Buscar descuento»; el título de sección se repite dentro de la pestaña; tabla sin Tipo ni Valor y sin filtros por columna | P54, P51, P3, P13 | S | No (criterio decidido) |
| 5 | Corridas de facturación (y detalle) | La miga «Facturación» enlaza a Estados de cuenta, que ahora se llama distinto | P37, P39 | XS | No |
| 6 | Varias (9 campos en 6 archivos) | Fechas con `<input type="date">` nativo (dd/mm/aaaa): CashPaymentDialog, ReminderConfirmStep, ReversalDialog, CompleteRefundDialog, DiscountDefinitionFormPage, NewPriceVersionPage. La biblioteca no tiene selector de fecha | P14, P49 | M | Sí (D, componente) |
| 7 | Recordatorios de pago | «Editar» y «Quitar» como texto en cada fila; el destructivo se repite por fila | P13 | XS | No |
| 8 | Emisión mensual y Aprobaciones (móvil) | Las tarjetas de resumen se apilan a todo el ancho y ocupan más de media pantalla | P6, P12 | S | No |
| 9 | Montos | Hay dos formateadores (`lib/billing.js` y `lib/utils.js`) y 18 archivos de facturación con `toFixed` o `toLocaleString` propios. Los montos vistos salen sin «,00», pero no hay garantía | P18 | S (mecánico) | No |
| 10 | Docs | El arranque del seed demo con rate limit no está documentado | P17 | XS | No |

Lo que ya cumple y no se toca: Precios (tarjetas, buscador corto, tabla ordenable y filtrable), Recordatorios (estructura de P53), Bloqueo por deuda (P24), Corridas, tarjetas de Financiero con montos sin «,00». El aviso de términos y el seed distinto son ruido de captura (P17), no desvíos.

## 4. Paquetes lanzables

| Paquete | Alcance | Archivos | Tamaño | Depende de | Mockup |
|---|---|---|---|---|---|
| F6-A | Estados de cuenta global: tarjetas, segmentado de estado, tabla con orden y filtro | `frontend/src/features/billing/pages/AdministrativoFacturacion.jsx` (751 líneas: separar la vista global), hooks de `features/billing/hooks`, handlers MSW. Backend a verificar: `GET /debtors/page` y un resumen del mes («Cobrado en el mes») | L | Aprobación de mockup A; verificar endpoint antes de empezar | Sí (A) |
| F6-B | Emisión mensual: columnas Alumno, Concepto, Importe, Estado; buscador; botones | `monthly-run/MonthlyRunItemsTable.jsx`, `monthly-run/MonthlyRunPage.jsx`, `monthly-run/monthlyRunLabels.js`; backend: el DTO de ítems tiene `enrollmentId` y hace falta alumno, concepto e importe; endpoint de ejecución manual | M (más S de backend) | Mockup B aprobado; decisión del dueño sobre el botón primario | Sí (B) |
| F6-C | Financiero: Proyección y barras nuevas | `dashboard/FinancialDashboardPage.jsx` y nuevos componentes; backend nuevo de forecast por moneda | XL (M-L de backend) | Mockup C; backend primero; es plata, revisa el orquestador | Sí (C, pendiente) |
| F6-D | Descuentos alineados a P54 | `discounts/DiscountsPage.jsx` y sus tablas | S | Ninguna | No |
| F6-E | Migas de Corridas | `features/billing/routes.jsx` (líneas 70 y 71) | XS | Ninguna | No |
| F6-F | Selector de fecha de la biblioteca y reemplazo | nuevo `components/DatePicker.jsx` (+ `docs/context/components.md`) y los 6 archivos de la fila 6 | M | Mockup D del componente | Sí (D) |
| F6-G | Acciones de Recordatorios y tarjetas móviles | `reminders/ReminderTimeline.jsx`, `monthly-run/`, tarjetas de resumen | S | Ninguna | No |
| F6-H | Auditoría de montos | los 18 archivos de la fila 9, un único formateador | S | Ninguna | No |
| F6-J | Doc del seed demo con rate limit | `docs/context/debugging.md`, `docs/context/test-users.md` | XS | Ninguna | No |

Orden sugerido: F6-E, F6-J, F6-D y F6-H (sin diseño, se pueden lanzar ya y en paralelo); F6-A y F6-B cuando el dueño apruebe el mockup; F6-F tras su mockup; F6-C al final, porque necesita backend nuevo. Todo es facturación: PR contra `develop` con revisión del orquestador y CI local antes de abrirlo.

## 5. Qué necesita mockup

Revisión de `ux-advisor` (19-dic): sin bloqueantes. Se incorporó el selector de período, el diálogo coherente con los conteos, foco inicial en Cancelar, tokens en el buscador, `tabular-nums` y la lista de componentes. Quedan para la implementación: estados vacío, cargando y error, accesibilidad de filas y segmentados (roles, foco, 44 px), íconos y enlaces en las tarjetas (P12), orden y filtros dentro del cuadro en móvil (P6) y confirmar en `roleConfig` qué rol ve «Ejecutar» deshabilitado. No se verificó el mockup renderizado en claro y oscuro.

- **A y B** están hechos: https://claude.ai/artifact/GJwwndudPU1A4PmNRXwNor (Estados de cuenta global y Emisión mensual; claro y oscuro, escritorio y móvil).
- **C** (Proyección y barras de Financiero) y **D** (selector de fecha) no se hicieron en este paquete: C depende de un endpoint inexistente y D es un componente nuevo. Se arman cuando el dueño apruebe A y B.

### Decisiones del dueño
1. **Botón primario de Emisión mensual.** Contexto: P55 deja la elección a la sesión. Pregunta: ¿«Simular emisión» o «Ejecutar emisión ahora» como primario? Recomiendo «Simular» primario porque no mueve plata y la ejecución real pide diálogo con cantidad y total. Mientras tanto: el mockup se hizo así.
2. **Aprobación de A y B.** Aprobados por el dueño el 19-dic-2026, con «Simular emisión» como botón primario. F6-A y F6-B quedan habilitados para codificar.
