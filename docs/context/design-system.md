# Sistema de diseño: tokens y guardas

Objetivo: restilizar la app cambiando un solo lugar (tokens). Todo componente reutilizable lee variables; ningún componente fuera de `src/theme/` y `src/components/ui/` declara colores, sombras ni radios literales.

Hay un único diseño: la dirección B (plana). No hay registro de diseños ni selección en runtime: no existen `data-design`, `?design=`, `VITE_DEFAULT_DESIGN` ni `DEFAULT_DESIGN`. Vidrio Líquido se retiró en 26-D y no se diseña nada nuevo sobre él.

## Archivo de tokens

- Único archivo: `frontend/src/theme/tokens.css`. El bloque `:root` define el modo claro y `:root[data-theme='dark']` el oscuro.
- Toda variable se declara en los dos bloques. Un test comprueba que el oscuro redefine las mismas variables de color que el claro.
- Modo oscuro: `data-theme` en `<html>`, que maneja `context/ThemeContext.jsx` (`useTheme()`) y el script anti-flash de `frontend/index.html`.
- Mapeo a utilidades Tailwind: `frontend/src/index.css` (`@theme inline`): `bg-surface`, `text-ink`, `text-on-accent`, `text-brand`, `shadow-popover`, `rounded-card`, etc.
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

## Guardas automáticas

- `tokens.test.js`: paridad de variables entre claro y oscuro, contraste AA de `TEXT_PAIRS`, 3:1 de `NON_TEXT_PAIRS`, botón primario deshabilitado distinguible del habilitado, colores dentro de sRGB.
- `literal-values.test.js`: falla ante hex, `oklch(`, `rgb(`, `hsl(`, `text|bg|border|ring|from|to|via|fill|stroke` con blanco o negro, `shadow-[...]` y tamaños de texto en píxeles arbitrarios fuera de `src/theme/` y `src/components/ui/`. Las excepciones van en `ALLOWED` del test, por archivo y regla.
- `restyle-guards.test.js`: falla ante radios arbitrarios, `font-mono` fuera de los archivos de identificadores, `MeshBackground` y la variante de diseño retirada.
- `noLiteralBlur.test.js` (en `components/ui/`, escanea todo `src/`): prohíbe cualquier desenfoque o saturación de fondo (utilidades `backdrop-*`) y los tokens de blur.
- `noRetiredDesignTokens.test.js`: impide reintroducir el alias de acento retirado, el atributo de diseño y los nombres del registro de diseños.
- `themeInit.test.js`: script anti-flash de `frontend/index.html` (tema guardado, preferencia del sistema y fallback a claro).
- `focusVisibleTokens.test.js`: toda variable usada por un `:focus-visible` está definida; ningún anillo de foco usa alfa translúcido.
- `reducedMotion.test.js`: las animaciones y transiciones se neutralizan con "reducir movimiento".

## Baselines visuales

- Catálogo: `/dev/catalog` (disponible en `npm run dev` o con `VITE_ENABLE_CATALOG=true`). Specs: `e2e/specs/visual/catalog.spec.js` y `shell.spec.js`.
- Baselines en `e2e/specs/visual/__screenshots__/chromium/<spec>/b-<tema>-<viewport>/` (claro y oscuro, escritorio y móvil).
- Verificar desde `e2e/`: `npm run test:visual -- -g "b-"` (ver abajo para actualizar).
- Un cambio visual aprobado actualiza sus baselines en el mismo PR y el PR enumera cuáles cambiaron.
- Pantallas piloto: `e2e/specs/visual/pilots.spec.js`. En total `npm run test:visual` compara 112 baselines.
- Dónde corre: no corre en cada PR. El job `visual-regression` de `.github/workflows/nightly-tests.yml` lo ejecuta en el nightly (solo si develop cambió desde la última corrida verde) y a pedido con `workflow_dispatch` (en una rama, compara esa rama). Si hay una diferencia el job falla y sube el artefacto `visual-regression-report` (reporte HTML y, en `test-results/`, las imágenes `*-actual.png` y `*-diff.png`).
- Actualizar baselines: solo por el dispatch `update_baselines` de `Nightly tests` (Actions, `Run workflow`, o `gh workflow run nightly-tests.yml --ref <rama> -f update_baselines=true`) y únicamente desde una rama de feature. El job corre en el contenedor `mcr.microsoft.com/playwright:v1.55.0-noble`, regenera, y commitea los PNG de `e2e/specs/visual/__screenshots__` a la rama disparada (push normal; se niega en `develop`, `master`, `release/*` y `hotfix/*`). Como ese push no dispara CI, después se dispara a mano la verificación (mismo workflow sin el input) hasta ver 112/112.
- No se regeneran baselines en la VM ni en la Mac: su headless shell da otro antialiasing que el contenedor de CI. `npm run test:visual` local (con una config no commiteada para el headless shell) sirve de chequeo de humo, sin valor de baseline.
- Causa de las diferencias tras retirar el blur (26-D T4): la hipótesis `blur(0px)` no se confirmó. Un diálogo del catálogo con y sin `backdrop-filter: blur(0px)` produce capturas idénticas byte a byte, en claro y oscuro.

## Qué NO se centraliza con tokens

Estructura y layout (orden y agrupación de ítems del menú, qué se muestra o se oculta por pantalla, grillas, anchos máximos), tipografía por pantalla (`text-size-13` y similares, tokens de tamaño en `index.css`: son tamaños, no color) y los textos. Cambiar eso es trabajo de componente, no de tokens.

## Título de página

El token `--fs-page-title` (24 px en móvil, 28 px desde 768 px; utilidad `text-size-page-title`) lo aplica `PageTitle`, que dibujan `PageContainer` (pantallas con sesión) y `AuthCardTitle` (pantallas públicas, todavía sin usos). Los `<h1>` escritos a mano con `text-2xl`, `text-lg` o `text-size-22` son deuda a migrar en las rebanadas E36-F a I; durante la transición conviven tamaños. El hero y el saludo del Inicio tienen su propio token (`--fs-greeting`). El subtítulo de `AuthCardTitle` usa `ink-faint` sobre `surface`, par ya cubierto por `TEXT_PAIRS` en claro y oscuro.

Piso de 12 px (DC-21): `StatusPill` ya usa `text-size-12`. `StatCard` sigue a 11 px por DC-25 (WhatsApp, «sin variante»; subirlo es ticket aparte). `LEGACY_SUB_FLOOR_TEXT_SIZES` en `scales.test.js` no se puede borrar mientras queden usos de `text-size-10`, `text-size-10-5`, `text-size-11` y `text-size-11-5` en componentes y pantallas.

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
