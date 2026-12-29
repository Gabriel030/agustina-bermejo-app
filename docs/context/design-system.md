# Sistema de diseño: tokens y guardas

Objetivo: restilizar la app cambiando un solo lugar (tokens). Todo componente reutilizable lee variables; ningún componente fuera de `src/theme/` y `src/components/ui/` declara colores, sombras ni radios literales.

Hay un único diseño: la dirección B (plana). No hay registro de diseños ni selección en runtime: no existen `data-design`, `?design=`, `VITE_DEFAULT_DESIGN` ni `DEFAULT_DESIGN`. 

## Archivo de tokens

- Único archivo: `frontend/src/theme/tokens.css`. El bloque `:root` define el modo claro y `:root[data-theme='dark']` el oscuro.
- Toda variable se declara en los dos bloques. Un test comprueba que el oscuro redefine las mismas variables de color que el claro.
- Modo oscuro: `data-theme` en `<html>`, que maneja `context/ThemeContext.jsx` (`useTheme()`) y el script anti-flash de `frontend/index.html`.
- Mapeo a utilidades Tailwind: `frontend/src/index.css` (`@theme inline`): `bg-surface`, `text-ink`, `text-on-accent`, `text-primary`, `shadow-popover`, `rounded-card`, etc.
- Cada par texto/fondo nuevo se suma a `TEXT_PAIRS` en `frontend/src/theme/tokens.test.js` (contraste AA); cada par que no es texto, a `NON_TEXT_PAIRS` (3:1).

## Cómo restilizar

- Cambiar el valor de una variable en `tokens.css` (claro y oscuro) cambia todos los componentes que la usan.
- Un valor nuevo de color, sombra o radio se agrega como variable, no como clase literal en un componente.
- Estados deshabilitados: `--disabled-fg` y `--disabled-bg`, sin `opacity`. Borde de popovers y menús: `--popover-edge`.
- Foco: `--focus-ring` se declara en la raíz compartida, así claro y oscuro lo heredan.
- Fondos: sin desenfoques de fondo ni degradés. Los botones, segmentados e indicadores de navegación usan color liso (`--btn-primary-bg`, `--seg-indicator-bg`, `--nav-indicator-bg`).

## Variables (resumen)

- Color: `--page-bg`, `--bg1..3`, `--surface`, `--control-bg`, `--border`, `--ink`, `--ink-soft`, `--ink-faint`, `--accent`, `--accent-soft`, `--success|warning|danger` (+ `-bg`, `-ink`), `--neutral-bg`, `--neutral-ink`, `--dialog-bg`, `--on-accent` (texto sobre acento y rellenos de estado), `--on-overlay` (texto sobre scrim), `--overlay-bg`, `--overlay-bg-sheet`, `--overlay-bg-menu`, `--disabled-fg`, `--disabled-bg`.
- Paleta A «Petróleo y coral»: el acento sigue siendo el petróleo (`--accent`, `--accent-soft`, `--accent-ink` para texto de acento sobre fondo claro); el coral es el único resaltado (`--highlight`, `--highlight-bg`, `--highlight-ink`, `--on-highlight`), para «lo más urgente» y similares. Utilidades: `bg-highlight`, `text-highlight-ink`, `text-accent-ink`.
- Conjunto cerrado de 5 tonos de etiqueta (neutro, acento, éxito, aviso, peligro): `--tone-<tono>-bg`, `--tone-<tono>-fg` (texto, AA sobre el fondo) y `--tone-<tono>-mark` (ícono, punto, borde; 3:1). Utilidades: `bg-tone-success-bg`, `text-tone-success-fg`, `text-tone-success-mark`. Son alias de los tokens por estado existentes; todo estado se expresa con uno de los 5 tonos, con ícono o texto además del color.
- Movimiento: `--dur-fast` 120 ms (hover, foco, menús), `--dur-base` 200 ms (entradas, diálogos), `--dur-slow` 300 ms (indicadores, progreso); `--ease-out` (`ease-standard`) para todo lo que entra o se mueve; `--ease-in` (`ease-exit`) solo para salidas; `--stagger-step` 40 ms y `--stagger-max` 6 (aparición escalonada, máximo 240 ms); `--enter-distance` 8 px. Ninguna duración supera 300 ms; `prefers-reduced-motion` lo neutraliza el bloque global de `index.css`.
- Forma: `--r-*` (radios), `--row-h`, `--shell-pad`, `--shell-gap`, `--card-lift-y`, `--btn-lift-y`.
- Sombras: `--sh-card`, `--sh-overlay`, `--sh-dialog`, `--sh-popover`, `--sh-sticky-left`, `--sh-sticky-right`, `--sh-highlight-row`, `--btn-primary-shadow*`, `--seg-indicator-shadow`.
- Botón primario, segmentado, navegación, tabla y pills: `--btn-*`, `--seg-*`, `--nav-*`, `--table-head*`, `--pill-*-fg`, `--row-*`.
- Foco y superficies flotantes: `--focus-ring`, `--ring-surface`, `--popover-edge`.

## Alias de color y mapa de tonos (DC-35, P-09)

- Acento de marca: `primary` (`bg-primary`, `text-primary`, `border-primary`). `brand` queda retirado.
- `accent` como utilidad de color queda retirado: el fondo pálido de hover y selección es `accent-soft` (`bg-accent-soft`). Nunca `text-accent-soft` para texto (sin contraste).
- Peligro: `danger` (`text-danger`, `bg-danger-bg`). `destructive` queda retirado; la variante `destructive` de `Button` y `Badge` no cambia.
- Neutro: `neutral-bg` y `neutral-ink`. `secondary` queda retirado; `text-muted-foreground` pasa a `text-ink-faint`. El fondo `muted` no se consolida en `neutral-bg`: las cajas neutras que son tarjetas se migran a `Card` en la rebanada de familia que las toque, con captura aprobada antes y después (DC-38, que resuelve P-17 en `docs/cell/decisions.md`). La guarda `noHandMadeNoticeBox` no cambia. Las excepciones de `bg-muted` que no se migran están listadas abajo.
- Mapa de tonos confirmado: pendiente = aviso; en curso = acento; cerrado, vencido o ausente = neutro. Aplicarlo estado por estado es trabajo de las rebanadas E36-F a E36-I, no de los tokens.

## Excepciones justificadas de `bg-muted` (DC-38, P-17)

`bg-muted` queda vigente solo en estas categorías. No son deuda: no se migran a `Card` ni se consolidan. Cualquier otro uso fuera de `components/ui/` es una tarjeta neutra y se migra.

- Zonas punteadas (borde discontinuo, para soltar o cargar archivos): `TemplateLogoField`, `SignatureField` y la zona de carga de `InscripcionWizard`.
- Tiles, chips e íconos: contenedor de ícono de `AlumnoMisCursos`, `ProcedureRow`, tile de ícono de documento en `DetalleSolicitud` y `CurriculumSummaryBar`.
- Calendario: `CalendarAgendaRow`, `CalendarEventButton`, día feriado y muestra de leyenda en `CalendarioConfiguracion`.
- Bloques de código y comandos: `CodeWithCopy` y `CopyableCommand`. El `<code>` en línea de `BackupWhatIsBackedUp` también queda.
- Monto anidado dentro de otra `Card`: el monto a pagar de `InscripcionWizard`, que queda como caja anidada.
- Estados de hover, que no son fondo de caja: `hover:bg-muted` y `hover:bg-muted/50` en `SignatoryAccordionItem`, `PendingExceptionRow`, `NotificationBell`, `ReplacementAssignmentsPicker` y `PanelAgregarMateria`.

Las capturas de cada migración (antes y después, claro, oscuro, 1280 y 390 px) se adjuntan al PR de la rebanada y las aprueba Gabriel.

## Radios (DC-35, P-07)

- `rounded-xl` pasa a `rounded-card` (0,75 rem) y `rounded-2xl` pasa a `rounded-control` (0,5 rem); ya tenían esos valores, así que no cambia el aspecto. Los nombres `xl` y `2xl` quedan retirados (`retiredRadiusNames.test.js`).
- `rounded-md` y `rounded-lg` pasan a `rounded-control` (0,5 rem), con sus variantes de esquina y responsive; `rounded-[var(--radius-md|lg)]` pasa a `rounded-[var(--radius-control)]`. Ya tenían ese valor, así que no cambia el aspecto. Los tokens `--r-md`, `--r-lg`, `--radius-md` y `--radius-lg` se retiran, y los nombres `md` y `lg` quedan retirados en `retiredRadiusNames.test.js`.
- Nombres vigentes: `rounded-control`, `rounded-card`, `rounded-dialog` (1 rem) y `rounded-full`. Siguen sin decidirse `rounded-sm`, `rounded-3xl`, `rounded-4xl` y el `rounded` sin sufijo.

## Guardas automáticas

- `tokens.test.js`: paridad de variables entre claro y oscuro, contraste AA de `TEXT_PAIRS`, 3:1 de `NON_TEXT_PAIRS`, botón primario deshabilitado distinguible del habilitado, colores dentro de sRGB.
- `literal-values.test.js`: falla ante hex, `oklch(`, `rgb(`, `hsl(`, `text|bg|border|ring|from|to|via|fill|stroke` con blanco o negro, `shadow-[...]` y tamaños de texto en píxeles arbitrarios fuera de `src/theme/` y `src/components/ui/`. Las excepciones van en `ALLOWED` del test, por archivo y regla.
- `restyle-guards.test.js`: falla ante radios arbitrarios, `font-mono` fuera de los archivos de identificadores, `MeshBackground` y la variante de diseño retirada.
- `noLiteralBlur.test.js` (en `components/ui/`, escanea todo `src/`): prohíbe cualquier desenfoque o saturación de fondo (utilidades `backdrop-*`) y los tokens de blur.
- `noRetiredDesignTokens.test.js`: impide reintroducir el alias de acento retirado, el atributo de diseño y los nombres del registro de diseños.
- `themeInit.test.js`: script anti-flash de `frontend/index.html` (tema guardado, preferencia del sistema y fallback a claro).
- `focusVisibleTokens.test.js`: toda variable usada por un `:focus-visible` está definida; ningún anillo de foco usa alfa translúcido.
- `reducedMotion.test.js`: las animaciones y transiciones se neutralizan con "reducir movimiento".
- `scales.test.js`: duraciones sobre la escala de `--dur-*`, piso de 12 px en los tokens `--fs-*` y lista cerrada de tamaños de texto bajo el piso (`LEGACY_SUB_FLOOR_TEXT_SIZES`).
- `focusIndicatorGuard.test.js`: toda supresión de `outline` trae una alternativa de foco o está en `PROGRAMMATIC_FOCUS_TARGETS` (la lista solo puede achicarse).
- `sliceDebtGuards.test.js`: siete reglas con deuda declarada por rebanada en `src/theme/guardDebt/*.json` y techo por regla (detalle en `testing.md`, «Guardas con deuda por rebanada»).

## Baselines visuales

- Catálogo: `/dev/catalog` (disponible en `npm run dev` o con `VITE_ENABLE_CATALOG=true`). Specs: `e2e/specs/visual/catalog.spec.js` y `shell.spec.js`.
- Baselines en `e2e/specs/visual/__screenshots__/chromium/<spec>/b-<tema>-<viewport>/` (claro y oscuro, escritorio y móvil).
- Verificar desde `e2e/`: `npm run test:visual -- -g "b-"` (ver abajo para actualizar).
- Un cambio visual aprobado actualiza sus baselines en el mismo PR y el PR enumera cuáles cambiaron.
- Pantallas piloto: `e2e/specs/visual/pilots.spec.js` (datos en `pilotsData.js`). Con el cierre de E36 son 14 pilotos y `npm run test:visual` lista 128 tests, todos con baseline commiteado (PR #1876; incluye los pilotos `cierres-de-comision-listado`, `inicio-del-director`, `inicio-del-administrativo` y `dialogo-de-confirmacion` en claro y oscuro, 1280 y 390). El Inicio del Subdirector comparte pantalla con el de Administrativo (`RoleHome`) y no tiene piloto propio. `acta-de-cierre-tabla-ancha` corre solo en 1280 y `acta-de-cierre-exportar` solo en 390.
- Dónde corre: no corre en cada PR. El job `visual-regression` de `.github/workflows/nightly-tests.yml` lo ejecuta en el nightly (solo si develop cambió desde la última corrida verde) y a pedido con `workflow_dispatch` (en una rama, compara esa rama). Si hay una diferencia el job falla y sube el artefacto `visual-regression-report` (reporte HTML y, en `test-results/`, las imágenes `*-actual.png` y `*-diff.png`).
- Actualizar baselines: solo por el dispatch `update_baselines` de `Nightly tests` (Actions, `Run workflow`, o `gh workflow run nightly-tests.yml --ref <rama> -f update_baselines=true`) y únicamente desde una rama de feature. El job corre en el contenedor `mcr.microsoft.com/playwright:v1.55.0-noble`, regenera, y commitea los PNG de `e2e/specs/visual/__screenshots__` a la rama disparada (push normal; se niega en `develop`, `master`, `release/*` y `hotfix/*`). Como ese push no dispara CI, después se dispara a mano la verificación (mismo workflow sin el input) hasta ver todos los baselines en verde (128 hoy, todos commiteados desde #1876).
- No se regeneran baselines en la VM ni en la Mac: su headless shell da otro antialiasing que el contenedor de CI. `npm run test:visual` local (con una config no commiteada para el headless shell) sirve de chequeo de humo, sin valor de baseline.
- Causa de las diferencias tras retirar el blur (26-D T4): la hipótesis `blur(0px)` no se confirmó. Un diálogo del catálogo con y sin `backdrop-filter: blur(0px)` produce capturas idénticas byte a byte, en claro y oscuro.

## Qué NO se centraliza con tokens

Estructura y layout (orden y agrupación de ítems del menú, qué se muestra o se oculta por pantalla, grillas, anchos máximos), tipografía por pantalla (`text-size-13` y similares, tokens de tamaño en `index.css`: son tamaños, no color) y los textos. Cambiar eso es trabajo de componente, no de tokens.

## Título de página

El token `--fs-page-title` (24 px en móvil, 28 px desde 768 px; utilidad `text-size-page-title`) lo aplica `PageTitle`, que dibujan `PageContainer` (pantallas con sesión) y `AuthCardTitle` (pantallas públicas: Login, Registro, Recuperar contraseña, Activar cuenta, verificación de e-mail, baja de comunicaciones, confirmación de responsable y revisión de cambio de e-mail). Los `<h1>` escritos a mano que quedan son deuda declarada en `guardDebt/*.json` (regla `noHandWrittenPageHeading`, techo 9 archivos); el hero del Inicio tiene su propio token. El hero y el saludo del Inicio tienen su propio token (`--fs-greeting`). El subtítulo de `AuthCardTitle` usa `ink-faint` sobre `surface`, par ya cubierto por `TEXT_PAIRS` en claro y oscuro.

Piso de 12 px (DC-21): `StatusPill` ya usa `text-size-12`. `StatCard` sigue a 11 px por DC-25 (WhatsApp, «sin variante»; subirlo es ticket aparte). `LEGACY_SUB_FLOOR_TEXT_SIZES` en `scales.test.js` (hoy `--text-size-10`, `--text-size-10-5` y `--text-size-11`; `--text-size-11-5` se eliminó en E36-J por no tener usos) no se puede borrar mientras queden usos en componentes y pantallas.

## Cuántos usos tiene cada componente

Objetivo: saber que un componente se usa en N lugares y que cambiarlo aplica a todos.

- `npm run component-usage` (en `frontend/`) recorre `src` y, por cada componente exportado de `src/components/` (incluye `ui/`), imprime en cuántos archivos se importa y cuántas veces se usa en JSX, ordenado de más a menos usado. Excluye tests. Con `--json` devuelve el mismo informe como JSON (incluye el detalle por archivo de los elementos crudos). Acepta una carpeta como argumento (los tests lo corren contra `frontend/scripts/__fixtures__/component-usage/src`).
- Al final cuenta los elementos HTML crudos (`<button>`, `<table>`, `<input>`, `<select>`, `<textarea>`) fuera de `components/ui/` y el componente que los reemplaza, y lista los componentes compartidos que nadie importa. Los componentes que se importan a través de un barrel (`@/components/charts`) no se atribuyen al archivo que los define.

## Elementos crudos de formulario y tabla

- Regla de lint `local/no-raw-elements` (`frontend/eslint-rules/raw-elements.js`, error): prohíbe `<table>`, `<select>`, `<textarea>` e `<input>` fuera de `src/components/ui/` y de tests. Usar `Table*`, `Select` (shadcn, para listas con estilos propios) o `NativeSelect` (select nativo con el estilo compartido; mismo contrato `onChange`/`value`), `Textarea` e `Input`.
- `<input>` con `type` `checkbox`, `radio`, `file` o `hidden` queda permitido por la regla: son controles nativos sin aspecto de campo (los `file` van ocultos detrás de un botón). Para checkbox preferir `Checkbox` de `ui/`.
- Excepciones por archivo: `RAW_ELEMENT_EXCEPTIONS` en `frontend/eslint-rules/raw-elements.js`. Hoy: `DocenteTomarAsistencia.jsx` (grilla con `rowSpan`, columnas pegajosas y bordes propios que `Table` no soporta). `raw-elements.test.js` falla si un archivo de la lista ya no tiene el elemento crudo: la lista solo puede achicarse.
- `<button>` queda fuera de esta regla (lo cubre otro paquete).

## Nota sobre `components/ui/`

Vienen del CLI de shadcn con modificaciones locales para leer variables. Un `npx shadcn add` sobre un archivo existente las pisa: revisar el diff antes de aceptar.

## Decidido: petróleo #0B5D69 (aprobado por Gabriel)

El petróleo de la app (`--accent`) pasó de `#0F6E8C` al de la paleta A del mockup aprobado, `#0B5D69` en claro y `#5EC2CC` en oscuro, por decisión de Gabriel. Contraste WCAG como texto/relleno sobre blanco (`--surface`) y sobre `--bg1` (claro):

| Petróleo | Sobre blanco | Sobre bg (`--bg1`) | AA texto (4,5:1) |
|---|---|---|---|
| `#0F6E8C` (anterior) | 5,79:1 | 5,33:1 | cumple |
| `#0B5D69` (vigente, paleta A) | 7,54:1 | 6,95:1 | cumple (también AAA) |

Variantes del petróleo: `--accent-soft` es `oklch(94.3% 0.020 197)` en claro y `oklch(28.5% 0.038 204)` en oscuro; `--accent-ink` es `oklch(39.3% 0.064 210)` en claro y `oklch(82.9% 0.076 203)` en oscuro (antes alias de `--accent`). El peor par de texto es `--ink-faint` sobre `--accent-soft`: 4,81:1 en claro y 4,74:1 en oscuro, por eso `--accent-soft` no debe aclararse en oscuro ni oscurecerse en claro sin repetir `tokens.test.js`.

El coral (`--highlight`, `--highlight-bg`, `--highlight-ink`, `--on-highlight`) parte de `#C2552C` (claro) y `#F0956E` (oscuro). `#C2552C` rinde 4,54:1 sobre blanco pero 4,18:1 sobre `--bg1`, por eso se usa como relleno/marca y el texto coral usa `--highlight-ink` (más oscuro, ≥ 5,6:1 sobre `--highlight-bg`).

## Cierre de E36 (re-styling de toda la app, #1724)

Estado al 5-dic-2026, verificado contra el código de develop. Facturación queda fuera por DC-01: no se tocó y su deuda se lista aparte.

**Hecho:** paleta y tokens (B), título de página por token, componentes base (C1 a C4), guardas con deuda por rebanada (D2), listados (F1 a F3), formularios y wizards (G1), pantallas públicas con `AuthCardTitle` (G2), diálogos y hojas con `Notice` (H), pantallas por rol (I1 a I3) e Inicio por rol (E y E2: Director, Administrativo y Subdirector con `RoleHome`).

**Patrones que dejó la épica** (detalle de API en `components.md`):

- `PageContainer title/back/titleProps`: el h1 sale de `PageTitle`; `back` solo donde no hay breadcrumb; `titleProps` para mover el foco al título.
- `AuthCardTitle` para toda pantalla pública.
- `KpiFilterChip variant="segmented"` dentro de `KpiSegmentedGroup` como filtro de estado de un listado (Cierres de comisión).
- `DataTable`: `expandOnRowClick` (la fila despliega; el botón es el equivalente de teclado) y `meta.cardAction` (la columna pasa al pie de la tarjeta en móvil), más `scope="col"` y grupo accesible de tarjetas con `caption`.
- Guardas con deuda por rebanada: un JSON por rebanada, techo por regla; solo se achican.

**Deuda declarada (lo que queda y por qué):**

| Excepción | Qué queda | Por qué | Qué haría falta para eliminarla |
|---|---|---|---|
| `RAW_ELEMENT_EXCEPTIONS` | 1 archivo: `DocenteTomarAsistencia.jsx` (`<table>` de la grilla) | Grilla con `rowSpan`, columnas pegajosas y bordes propios que `Table` no soporta | Variante de `Table` para grillas (decisión de componente compartido) |
| `RAW_BUTTON_EXCEPTIONS` | 15 archivos: 10 primitivos compartidos (`ChoiceChip`, `KpiFilterChip`, `MobileMenu`, `RoleSwitcher`, `Sidebar`, `Stepper`, `ThemeToggle`, `InfoTip`, `ColumnFilter`, `DataTable`), `NotificationBell`, `SeccionAsistencia` y 3 de facturación (`MonthPicker`, `InvoiceCoverageList`, `ReasonCards`) | Los primitivos son el control mismo (chips, tabs, menús) y `Button` no cubre su aspecto; `SeccionAsistencia` es una tarjeta seleccionable | Un `ChoiceChip`/tarjeta seleccionable único en `ui/` y migrar los 12 no facturación; los 3 de facturación esperan a DC-01 |
| `ARBITRARY_RADIUS_PENDING` | 3 archivos: `InstitutionBrand` (`rounded-[17px]`), `Sidebar` (`before:rounded-r-[3px]`), `MonthPicker` (`rounded-[10px]`, facturación) | Radios fuera de la escala de tokens | Token de radio para avatar grande y para el indicador de nav; `MonthPicker` con facturación |
| `MONEY_MONO_ALLOWED` | 9 archivos | `font-mono` solo en identificadores (DNI, código de materia, rutas y comandos de backup, CBU y alias), no en plata | Ninguna: es la regla vigente |
| `MONEY_MONO_PENDING` | 2 archivos de facturación (`InvoiceSummary`, `AmountBreakdown`) con `font-mono` en montos | Facturación congelada (DC-01) | Sacar `font-mono` y dejar `tabular-nums` cuando se reabra facturación |
| `PROGRAMMATIC_FOCUS_TARGETS` | 12 archivos | Reciben foco por código (`tabIndex={-1}` o contenedor de diálogo, tabs, popover, command, hero) y no deben dibujar anillo; `HomeTaskCard` dibuja el foco en la tarjeta con `has-[a:focus-visible]` | Ninguna: son objetivos de foco programático |
| `LEGACY_SUB_FLOOR_TEXT_SIZES` | 3 tokens (`10`, `10-5`, `11`) con 46 usos fuera de tests: 12 en `components/`, 11 en facturación, 5 en `FinancieroTab` y `GraduationDebtCard` (excluidos de la guarda por facturación) y 18 en 12 archivos de pantallas declarados en `guardDebt` (`F2`, `I`) | Piso de 12 px (DC-21); la grilla de notas tiene excepción prevista | Subir cada uso a `text-size-12` y revisar el layout denso (grilla de notas, tarjetas de carrera y curso) |
| `guardDebt/*.json` | 82 declaraciones en 7 reglas (techos: `noHandWrittenPageHeading` 9, `noHandMadeNoticeBox` 20, `noTailwindTextScale` 26, `noSubFloorTextSize` 12, `dataTableNeedsEmptyState` 1, `noDataTableScrollOrTableLayout` 1, `noDirectUiTableImport` 13) | Pantallas que no entraron en las rebanadas; `RoleHome` conserva su `<h1>` por el token de saludo | Rebanada nueva por regla; la mayor es `I.json` (59 declaraciones: avisos, textos y tablas de identidad, ayuda, legales, carreras y cursos) |

**Backlog (no entra en E36):**

- `StatCard` sigue a 11 px por DC-25; subirlo es ticket aparte.
- `StatusPill` ya está a 12 px (DC-29, incluye facturación).
- Inicio de Preceptor (P-16): el Inicio nuevo llega a Administrativo y Subdirector (DC-30); el Preceptor queda para después.
- `EmailChangeComparisonTable`: la celda de la esquina del encabezado es un `TableCell` vacío, sin nombre accesible.
- Filtro por riesgo del roster (`StaffSectionRoster`) en móvil: backlog del planificador sin reproducir en el código (`DataTable` ofrece filtros en tarjetas).
- Tablas con `ui/table` directa (13 archivos, entre ellos la grilla de notas de DC-21) y 3 columnas para los chips segmentados a 390 px.
- Facturación: fuera de la épica por DC-01.

## Resúmenes y filas que llevan al detalle

- Una `StatCard` cuyo dato se ve en otra pantalla o sección recibe `to`, con el filtro ya aplicado si corresponde. Sin destino o sin permiso no recibe `to`: no es clickeable ni muestra la flecha. Las que filtran en la misma pantalla siguen siendo `KpiFilterChip`.
- Una fila de `DataTable` con detalle natural recibe `onRowClick`; si solo algunas filas lo tienen, además `isRowClickable`. La tabla resuelve teclado (Enter o espacio), foco visible y flecha, e ignora los clics en enlaces, botones y menús.
- Una `StatCard` con `to` no lleva botones ni enlaces adentro.
- Si la fila tiene varios destinos posibles (una materia en varias carreras), la fila no navega y cada destino es un enlace en su celda.
