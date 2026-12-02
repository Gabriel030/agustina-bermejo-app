# Auditoría de movimiento: inventario, reducción de movimiento y escala (E36-A, actualización)

Base: `origin/develop` (49477729b, 2-dic-2026), solo lectura; no se cambió código de la app. **Actualiza y completa** la sección 2 de [restyling-auditoria-reglas-movimiento.md](../2026-11-28/restyling-auditoria-reglas-movimiento.md) (M1 a M14, base 825a6f587) en lo que ese documento dejó abierto o que develop cambió desde entonces. No repite el color de etiquetas ([restyling-auditoria-etiquetas.md](../2026-11-28/restyling-auditoria-etiquetas.md)).

Decisiones de Gabriel que rigen (issue #1724, 28-nov, no se reabren): paleta A «Petróleo y coral»; movimiento **sobrio**, siempre con `prefers-reduced-motion` y **sin interruptor propio** en la app; conjunto cerrado de 5 tonos de etiqueta (neutro, acento, éxito, aviso, peligro); aspecto más profesional; un solo sistema de movimiento como fuente de verdad (E36-C).

Método: `grep -rEn` sobre `frontend/src` sin tests, `test/` ni `mocks/`. Los números son líneas que coinciden, no instancias visuales. Comandos en la sección 7.

## 0. Qué cambió desde la auditoría del 28-nov

| Punto | 28-nov (825a6f587) | Hoy (49477729b) | Consecuencia |
|---|---|---|---|
| Tokens de movimiento | 0 definiciones (`--dur-*`, `--ease-*`) | `--dur-fast` 120 ms, `--dur-base` 200 ms, `--dur-slow` 300 ms y `--ease-out` en `theme/tokens.css:42-45`; `index.css:30-31` solo mapea `--ease-standard` y `--ease-exit`; la clase `ease-standard` existe, pero `duration-fast/base/slow` NO generan CSS en Tailwind v4 (`--duration-*` no es un namespace de utilidades): se usa `duration-(--dur-fast)`, `duration-(--dur-base)` y `duration-(--dur-slow)` | La escala existe pero **no tiene ningún consumidor**: 0 usos de `duration-fast`, `duration-base`, `duration-slow`, `ease-standard` ni `var(--dur-*)` fuera de la definición |
| `animation-delay` bajo reducción | Hipótesis abierta (M9): el bloque global no lo tocaba | `index.css:133-141` fija `animation-delay: 0s` y `transition-delay: 0s`; `reducedMotion.test.js` lo comprueba (`globalGuardZeroesDelaysSoStaggeredContentIsNotHeldAtOpacityZero`) | M9 queda **resuelto en CSS**; falta verificar en navegador (sección 3) |
| Resto de M1 a M14 | Abiertos | Siguen abiertos: 117 líneas `transition` en 89 archivos, `whileHover` con desplazamiento en 5 sitios, rebote en `ThemeToggle`, `pop-in` y `pulse-ring` en `Stepper`, `Stagger` sin tope | Se mantienen las prioridades de la auditoría del 28-nov |

## 1. Inventario de movimiento

### 1.1 Mecanismos que conviven (cinco, sin escala común)

| Mecanismo | Dónde | Cantidad | Duración y curva que usa |
|---|---|---|---|
| Keyframes propios (`index.css`) | `tab-in`, `stagger-in`, `pop-in`, `pulse-ring`, `shimmer` | 5 keyframes; 26 archivos con `animate-` | 280 ms, 400 ms, 300 ms, 1,8 s infinito, 1,6 s infinito; `cubic-bezier(0.22,1,0.36,1)` literal |
| `tw-animate-css` (clases `animate-in/out`, `fade-*`, `zoom-*`, `slide-*`) | `components/ui/*` (diálogo, alerta, hoja, menú, popover, select, tooltip) y `MobileMenu` | 8 archivos de `ui/` | 100 ms casi todo; hoja 200 ms `ease-in-out`; `MobileMenu` 150 y 200 ms |
| Librería `motion` (`m.*`) | `RoleShell`, `PublicLayout`, 6 pantallas de `identity` | 65 líneas en 28 archivos que importan o usan `m.`/`AnimatePresence` | 150 ms `easeOut` (rutas), 250 ms sin curva (pantallas públicas), hover con `y: -2` y `scale: 1.01` |
| Transiciones de Tailwind | Todo el producto | 117 líneas `transition*` en 89 archivos: `transition-colors` 61, `transition-transform` 20, `transition-all` 10, `transition-opacity` 7 | `duration-300` 9, `duration-100` 9, `duration-200` 3, `duration-500` 2, `duration-150` 2; sin `duration-*` = 150 ms por defecto de Tailwind |
| Animación de gráficos | `components/charts/chartTheme.js:35` | 1 | 700 ms |

### 1.2 Clasificación de inconsistencias

Tolerancia usada: se considera «dentro de escala» lo que coincide con 120, 200 o 300 ms y con `--ease-out`.

| ID | Qué | Dónde (archivo:línea) | Por qué es inconsistente | Escala propuesta | Prioridad |
|---|---|---|---|---|---|
| D1 | Duraciones fuera de escala (9 valores distintos) | 100 ms: `dialog.jsx:42,61`, `alert-dialog.jsx:32,49`, `sheet.jsx:40`, 9 usos de `duration-100`; 150 ms: `RoleShell.jsx:139`, `PublicLayout.jsx:27`, `MobileMenu.jsx:17`; 250 ms: `BajaComunicaciones.jsx:25`, `VerificacionEmail.jsx:29`, `ReviewEmailChangePage.jsx:126`; 280 ms `index.css:161`; 400 ms `Stagger.jsx:16`; 500 ms `ProgressBar.jsx:33`, `Stepper.jsx:88`; 700 ms `chartTheme.js:35` | Un mismo tipo de evento (aparición de overlay, entrada de contenido) dura 100, 150, 200, 250, 280 o 400 ms según el archivo | Todo a `fast` / `base` / `slow` (sección 4) | Alta |
| D2 | Curva `cubic-bezier(0.22,1,0.36,1)` copiada como literal | `Stagger.jsx:16`, `Stepper.jsx:69,70,88`, `MobileMenu.jsx:26,35`, `GlassCard.jsx:9`, `Sidebar.jsx:17,66`, `index.css:161`; 7 usos `ease-[cubic-bezier(...)]` | Ya existe `--ease-out` con ese valor exacto y nadie lo lee. Cambiar la curva obliga a tocar 8 archivos | `ease-standard` (token ya definido); ningún literal | Alta |
| D3 | Curvas distintas a la base | `ThemeToggle.jsx:22` rebote `0.34,1.56,0.64,1`; `sheet.jsx:61` `ease-in-out`; `RoleShell.jsx:139` y `PublicLayout.jsx:27` `easeOut` (nombre de `motion`, no es la misma curva); `Stepper.jsx:62,66` `ease-in-out` infinito | Cuatro curvas para el mismo propósito. El rebote contradice «sobrio» | Una sola curva de salida; sin rebote ni sobreimpulso | Alta |
| D4 | Entrada de contenido en cinco variantes | `RoleShell`/`PublicLayout` (solo opacidad, 150 ms); pantallas públicas (12 px, 250 ms); `tab-in` (8 px, 280 ms); `stagger-in` (10 px, 400 ms); `AlumnoInicio.jsx:83` (`stagger-in_0.3s_ease-out`, 300 ms con curva distinta) | El mismo gesto «aparece» tiene 4 recorridos (0, 8, 10, 12 px) y 5 tiempos | Una sola `enter`: opacidad más 8 px, `base`, `ease-standard`; `tab-in` y `stagger-in` pasan a ser esa | Alta |
| D5 | `Stagger` sin tope de demora | `Stagger.jsx:12-17` (`index * 60 ms`); usos en `TabAlumnos.jsx:159`, `StaffSectionRoster.jsx:210`, `AlumnoMisCarreras.jsx:170`, `KpiBlocks.jsx:94,146` | Con 30 filas el último elemento aparece a 1,8 s: se siente lento, no sobrio | Tope de 6 elementos con 40 ms de paso (240 ms máximo); no se usa en filas de tabla | Alta |
| D6 | Hover con desplazamiento y escala | `Login.jsx:149`, `Registrarse.jsx:269`, `ForgotPassword.jsx:119,158,265` (`whileHover y:-2, scale:1.01`, `whileTap 0.98`) | Contradice `--btn-lift-y: 0px` y `--card-lift-y: 0px` (la app es plana); es el único lugar donde un botón «salta» | Quitar; el feedback de hover es de color (`transition-colors`, `fast`) | Media |
| D7 | Rebote y pulso decorativo | `index.css:122-126` (`pop-in` escala a 1,15, usado en `Stepper.jsx:69,70`); `index.css:128-131` (`pulse-ring`, infinito, `Stepper.jsx:62,66`); `animate-pulse` en `ImportProgressPanel.jsx:12`, `RunProgressCard.jsx:9,16` | Bucles infinitos y sobreimpulso no son «sobrios» y no comunican nada que el tono no comunique | Retirar `pop-in` y `pulse-ring`; el paso activo se distingue por tono y marca. Solo quedan `shimmer` (carga) y `animate-spin` (trabajo en curso) | Media |
| D8 | `transition-all` | `button.jsx:9`, `toggle.jsx:7`, `tabs.jsx:39`, `badge.jsx:8`, `Stepper.jsx:60,88`, `NotificationBell.jsx:131`, `SeccionMensaje.jsx:44`, `ParametrosDeSegmento.jsx:14`, `EnvioYCaducidad.jsx:23` (10 líneas, 9 archivos) | Anima propiedades no previstas (ancho, alto, sombra, padding) y puede causar saltos al cambiar de tamaño | `transition-colors` o `transition-[propiedades]` explícitas | Media |
| D9 | Overlays con tiempos distintos entre sí | Diálogo, alerta, popover, select, menú: 100 ms; hoja: 100 ms el fondo y 200 ms el panel con otra curva; `MobileMenu`: 150 ms y 200 ms | Un diálogo y una hoja deberían sentirse de la misma familia | Menús, popovers, tooltips: `fast`. Diálogos, hojas y menú móvil: `base`. Mismo `ease-standard` | Media |
| D10 | Indicadores de «trabajando» | `Loader2` con `animate-spin` en 6 tamaños (12, 24, 36, 40 px y `size-4`); dos `<div>` con borde propio en `CargaInicial.jsx:6` y `ModuleGate.jsx:14` | Seis aspectos del mismo estado | Un `Spinner` con tamaños `sm/md/lg` | Baja |
| D11 | Chevron de desplegable | 13 sitios con `transition-transform` + `rotate-*`; unos con `motion-reduce:` y otros sin; giros de 90° y de 180° | Dos ángulos y dos tiempos para el mismo gesto | `DisclosureChevron` con un ángulo y `fast` | Baja |
| D12 | Hover por opacidad o brillo ad hoc | `SeccionAsistencia.jsx:24`, `MiPerfil.jsx:116,125`, `FilaAviso.jsx:96`, `MonthGrid.jsx:105,136`, `TopHeader.jsx:45` | Un tercer lenguaje de hover (los otros dos son color de fondo y color de texto) | Hover por token de fondo, sin opacidad | Baja |
| D13 | El indicador del filtro segmentado no existe | Tokens `--seg-indicator-*` sin consumidor; el único indicador deslizante es `Sidebar.jsx:66` (300 ms) | La decisión 2 de Gabriel lo incluye en «sobrio»; hay que crearlo | `SegmentedFilter` (E36-C), con `transition-transform`/`width` en `base` y `ease-standard`, y con `useSlidingIndicator` | Media |

## 2. Qué respeta `prefers-reduced-motion` y qué no

Capas de protección que existen hoy (todas verificadas leyendo el código):

| Capa | Dónde | Qué cubre | Test que la sostiene |
|---|---|---|---|
| CSS global | `index.css:133-141`: `animation-duration`, `animation-delay`, `animation-iteration-count`, `transition-duration` y `transition-delay` forzados con `!important` para `*, *::before, *::after` | Todo lo que sea CSS: `transition-*`, `tw-animate-css`, `tab-in`, `stagger-in`, `pop-in`, `pulse-ring`, `shimmer`, `animate-spin`, y también los estilos en línea de `Stagger` (un `!important` de hoja gana al `style=` sin `!important`) | `reducedMotion.test.js` (bloque global, demoras, que no haya otra hoja con keyframes, que ninguna hoja pise la guarda con `!important`, que todo `animation:` en línea referencie un keyframe de `index.css`) |
| `MotionConfig reducedMotion="user"` | `App.jsx:35` | Transformaciones y layout de la librería `motion` (`RoleShell`, `PublicLayout`, pantallas de `identity`); la opacidad se conserva, que es lo deseable | Sin test propio |
| Gráficos | `chartTheme.js:19-36` (`matchMedia` y `useChartAnimation`) | Recharts: pone `isAnimationActive` en falso | Sin test propio |
| Desplazamiento suave | `lib/scrollBehavior.js` (`smoothScrollBehavior()`) | `scrollIntoView` con `behavior` | `reducedMotion.test.js` (`smoothScrollingGoesThroughTheReducedMotionHelper`) |

Matriz por tipo de movimiento:

| Movimiento | ¿Respeta la preferencia? | Cómo | Riesgo |
|---|---|---|---|
| `transition-*` de Tailwind (117 líneas) | Sí | CSS global | Ninguno |
| `animate-in/out` de overlays (`ui/*`, `MobileMenu`) | Sí | CSS global | Ninguno |
| `tab-in`, `stagger-in`, `pop-in`, `pulse-ring`, `shimmer` | Sí | CSS global (duración y demora a 0 y una iteración) | `fill-mode: both` con demora 0 deja el estado final: correcto |
| `animate-spin` (11 sitios) | Sí, pero **solo en tiempo**: queda quieto a 0,01 ms y una iteración, es decir un ícono estático | CSS global | Se pierde la señal de «trabajando»; ver hallazgo R2 |
| `animate-pulse` (3 sitios) | Sí, doble (`motion-safe:` y CSS global) | Clase y CSS global | Redundante |
| `m.div` con `initial`/`animate` de `motion` | Sí para `y`/`scale`; la opacidad sí se anima | `MotionConfig user` | Ninguno |
| `whileHover`/`whileTap` | Sí (transform) | `MotionConfig user` | Ninguno |
| Recharts | Sí | `useChartAnimation` | Sin test |
| `scrollIntoView` (12 sitios) | **Parcial** | 8 pasan por `smoothScrollBehavior()`; `HelpPage.jsx:30-31` hace su propio `matchMedia`; **sin `behavior` (automático): `PermissionsPage.jsx:76`, `CurriculumSummaryBar.jsx:33`**, que saltan sin animación y por lo tanto no violan la preferencia | Ninguno de funcionamiento; sí de coherencia |
| `scroll-behavior: smooth` en CSS | No existe | n/a | Ninguno |

Hallazgos de reducción de movimiento:

| ID | Hallazgo | Dónde | Propuesta | Prioridad |
|---|---|---|---|---|
| R1 | 23 variantes `motion-reduce:`/`motion-safe:` en 18 archivos son **redundantes** con el bloque global y dan una falsa idea de que cada archivo debe protegerse (unos lo hacen y otros no, p. ej. `MobileMenu.jsx:17` sí y `Sidebar.jsx:17` no, y ambos quedan igual de protegidos) | `TopNavMenu.jsx:132`, `ProgressBar.jsx:33`, `PublicTopBar.jsx:35`, `CalendarStates.jsx:10,13`, `CalendarFeedSection.jsx:86`, `PermissionCell.jsx:40`, 13 chevrons | Documentar que la protección es global y retirarlas con la limpieza de E36-C; guarda opcional que prohíba nuevas | Baja |
| R2 | Con la preferencia activa `animate-spin` queda estático: el usuario no distingue «cargando» de «colgado» | `button.jsx:82`, `sonner.jsx:28`, `Loader2` en 7 pantallas, `CargaInicial.jsx:6`, `ModuleGate.jsx:14` | El `Spinner` único (E36-C) debe mostrar además texto o `aria-label` «Cargando…» y, en reducción, un pulso de opacidad lento (1 s, sin desplazamiento) o texto; hoy el spinner de `CargaInicial` no tiene texto | Media |
| R3 | `HelpPage.jsx:30-31` reimplementa la consulta en vez de `smoothScrollBehavior()` | `features/help/pages/HelpPage.jsx` | Usar el helper | Baja |
| R4 | `MotionConfig` y los gráficos no tienen test que los sostenga | `App.jsx:35`, `chartTheme.js` | Test que falle si falta `reducedMotion="user"` en `App.jsx` y que `useChartAnimation` devuelva desactivado con la consulta activa | Baja |
| R5 | Verificar en navegador (no se pudo en esta auditoría, solo lectura) con `emulateMedia({ reducedMotion: 'reduce' })`: login, inicio del director, un listado con `Stagger`, un diálogo y el `Stepper`, y confirmar que nada queda en opacidad 0 | Playwright | Prueba e2e en las pantallas piloto (E36-D) | Media |

## 3. Qué se adopta del movimiento del mockup de Gabriel

| Pieza | Decisión (coherente con «sobrio») |
|---|---|
| Aparición escalonada | Se conserva solo en grillas de tarjetas de resumen (Inicio) y con tope; nunca en filas de tabla |
| Indicador animado del filtro segmentado | Se adopta (D13) |
| Hover de fila y botón | Se adopta como cambio de color, sin desplazamiento |
| Barrido de máscara, líneas que suben, tarjetas con rebote | No se adoptan (decisión 2) |
| Interruptor completo/reducido | No se agrega a la app; se respeta solo la preferencia del sistema |

## 4. Escala de movimiento propuesta

Principios: el movimiento informa un cambio de estado, no decora; ninguna animación bloquea la tarea; nada rebota ni se repite sin que haya trabajo en curso; la propiedad animada se declara (nunca `transition-all`); todo valor sale de un token.

### 4.1 Tokens

Nota: `index.css` no define `--duration-*`, por eso en Tailwind v4 `duration-fast/base/slow` no generan CSS; la utilidad correcta es `duration-(--dur-fast|base|slow)`. `ease-standard` sí funciona (`index.css:30`).

| Token (ya en `tokens.css`) | Utilidad Tailwind (ya en `index.css`) | Valor | Se usa para |
|---|---|---|---|
| `--dur-fast` | `duration-(--dur-fast)` | 120 ms | Hover y foco (color, fondo, borde), chevrons, tooltips, menús desplegables, popovers, selects |
| `--dur-base` | `duration-(--dur-base)` | 200 ms | Entrada de contenido (`enter`), pestañas, diálogos, hojas, menú móvil, indicador del filtro segmentado, transición de ruta |
| `--dur-slow` | `duration-(--dur-slow)` | 300 ms | Indicador deslizante del menú lateral, barras de progreso, gráficos (hoy 500 y 700 ms), cambios de layout amplios |
| `--ease-out` | `ease-standard` | `cubic-bezier(0.22, 1, 0.36, 1)` | Todo lo que entra o se mueve (curva de desaceleración, sin sobreimpulso) |
| Falta: `--ease-in` | `ease-exit` | `cubic-bezier(0.4, 0, 1, 1)` (propuesta) | Solo salidas (cierre de overlays), con `fast` |
| Falta: `--stagger-step` y `--stagger-max` | n/a | 40 ms y 6 elementos | `Stagger` |
| Falta: `--enter-distance` | n/a | 8 px | Recorrido vertical de `enter` |

Ninguna duración supera 300 ms. Las duraciones de salida son iguales o más cortas que las de entrada.

### 4.2 Mapeo de lo existente a la escala

| Hoy | Pasa a |
|---|---|
| `duration-100` (9) en overlays | Menús, popovers, tooltips: `fast`; diálogos, alertas, fondo de hoja: `base` |
| `sheet.jsx:61` 200 ms `ease-in-out` | `base` y `ease-standard` |
| `MobileMenu.jsx:17` 150 ms y `:113` 200 ms | `base` |
| `RoleShell.jsx:139`, `PublicLayout.jsx:27` 150 ms `easeOut` | `base` y la curva de `ease-standard` en formato de `motion` |
| Pantallas públicas 250 ms con 12 px | `enter` (`base`, 8 px) |
| `tab-in` 280 ms / `stagger-in` 400 ms / `AlumnoInicio.jsx:83` 300 ms | `enter` |
| `duration-300` (9) en `Sidebar`, `MobileMenu`, `GlassCard`, `ThemeToggle` | `slow` solo el indicador del menú lateral; el resto `fast` (color) o `base` |
| `duration-500` (`ProgressBar`, `Stepper`) y 700 ms (gráficos) | `slow` |
| `transition` sin `duration-*` (150 ms por defecto) | `transition-colors duration-(--dur-fast)` |
| Rebote del `ThemeToggle`, `pop-in`, `pulse-ring`, `whileHover y/scale` | Se retiran |

### 4.3 Qué se anima y qué no

| Evento | Movimiento | Propiedades |
|---|---|---|
| Hover y foco de botón, fila, enlace, pastilla | Color | `background-color`, `color`, `border-color`, `fast` |
| Aparición de pantalla o pestaña | `enter` | `opacity` y `translateY(8px)`, `base` |
| Aparición de tarjetas de resumen del Inicio | `enter` escalonado | Hasta 6 con 40 ms |
| Diálogo, hoja, menú móvil | Fundido y desplazamiento corto | `base`; menús y popovers `fast` |
| Filtro segmentado | Indicador que se desliza | `transform`/`width`, `base` |
| Desplegable (acordeón, chevron) | Giro de 90° o 180° (uno solo) | `rotate`, `fast` |
| Carga | `shimmer` para contenido, `Spinner` para acciones | únicos bucles permitidos |
| Cambio de tono de pastilla de estado | Sin animación (el cambio es de contenido) | n/a |
| Toast | Entrada y salida de la librería, `base` | n/a |

### 4.4 Guardas propuestas (E36-D)

1. Falla ante `transition-all`, `duration-[`, `ease-[`, `cubic-bezier(` y `animation:` con tiempo literal fuera de `theme/` y `index.css`.
2. Falla ante `whileHover` o `whileTap` con `y` o `scale`, y ante `1.56` (sobreimpulso).
3. Falla ante `animate-pulse`, `animate-bounce`, `animate-ping` y ante animaciones `infinite` salvo `shimmer` y `animate-spin`.
4. Falla ante `duration-100`, `duration-150`, `duration-300`, `duration-500` y `duration-700` (solo `fast`, `base`, `slow`).
5. Test de que `MotionConfig reducedMotion="user"` sigue en `App.jsx` (R4) y prueba e2e con `reducedMotion: 'reduce'` en las pantallas piloto (R5).
6. Todas con lista de excepciones por archivo que solo puede achicarse, como `RAW_ELEMENT_EXCEPTIONS`.

## 5. Partición: una vez o pantalla por pantalla

| Dónde se arregla | Hallazgos | Cuáles |
|---|---|---|
| Ya hecho en tokens (E36-B parcial) | 0 | Los cuatro tokens existen; faltan `--ease-in`, `--stagger-*` y `--enter-distance` (E36-B) |
| Una vez en componentes base (E36-C) | 11 | D1 (en `ui/`), D2, D3, D4, D5, D7, D8, D9, D10, D11, D13 |
| Una vez en guardas y CSS global (E36-D) | 3 | R1, R4, R5 |
| Pantalla por pantalla (E36-F a E36-I) | 4 | D6 (5 botones de `identity`), D12, R2 (7 pantallas), R3 |
| **Total** | **18** | 13 de movimiento (D1 a D13) y 5 de reducción (R1 a R5); cada una cuenta una sola vez |

Correspondencia con la auditoría del 28-nov: M1 con D1 y D2, M2 con D3 y D7, M3 con D7, M4 con D6, M5 con D4, M6 con D5, M7 con D9, M8 con D8, M9 con R1 y R5 (hipótesis cerrada en CSS), M10 con D13, M11 con D10, M12 con D1, M13 con D11, M14 con D12.

## 6. Decisiones que quedan para Gabriel

| # | Decisión | Recomendación |
|---|---|---|
| 1 | ¿Escala de 120, 200 y 300 ms como única? (ya está en tokens; falta confirmarla como regla) | Sí; ninguna animación pasa de 300 ms |
| 2 | ¿Retirar el hover con desplazamiento de Login, Registro y Recuperar contraseña y el rebote del interruptor de tema? Es un cambio visible | Sí, es lo coherente con «sobrio» y con la app plana |
| 3 | ¿El paso activo del `Stepper` deja de latir y se distingue por tono y marca? | Sí |
| 4 | ¿El Inicio puede tener `enter` escalonado en las tarjetas (hasta 6) mientras el resto de las pantallas de trabajo no? | Sí, solo ahí, con la decisión 3 de la épica |
| 5 | ¿Spinner en reducción de movimiento: pulso lento de opacidad o solo texto «Cargando…»? | Texto más pulso de opacidad lento; no hace falta interruptor |

## 7. Comandos de verificación

Desde `frontend/src`, con `--include='*.jsx' --include='*.js' --include='*.css' --exclude='*.test.*' --exclude-dir=test --exclude-dir=mocks`:

| Dato | Patrón (`grep -rEn`) |
|---|---|
| Transiciones (117/89 archivos) | `transition` |
| `transition-all` (10/9) | `transition-all` |
| Duraciones y curvas | `duration-` (28/14) y `ease-` (15/9) |
| Curvas literales | `cubic-bezier` (13/8) y rebote `1\.56` (1) |
| Consumo de tokens (0) | `duration-(fast\|base\|slow)\|ease-standard\|var\(--(dur\|ease)` |
| Librería `motion` | `from 'motion\|AnimatePresence\|m\.(div\|span\|li\|ul\|button\|p\|section)` (65/28) |
| Hover con desplazamiento o escala | `whileHover\|whileTap\|hover:-translate\|hover:scale` (6/4; 5 son `identity`) |
| Animaciones propias | `animate-` (38/26), `animate-spin` (11), `animate-pulse` (4/3) |
| Reducción de movimiento | `motion-reduce:\|motion-safe:` (23/18), `matchMedia`, `prefers-reduced` |
| Desplazamiento | `scrollIntoView\|scroll-smooth\|scroll-behavior` |

## 8. Qué no cubre esta auditoría

- Capturas ni medición de tiempos en navegador (solo lectura de código): R5 y la sensación real de cada duración se validan con `ux-advisor` y Playwright.
- Billing: se cuenta pero no se audita pantalla por pantalla (recibe el arreglo de tokens y componentes).
- Jerarquía, espaciado, tipografía y radios: ver sección 3 de la auditoría del 28-nov (V1 a V13), que no cambió.
