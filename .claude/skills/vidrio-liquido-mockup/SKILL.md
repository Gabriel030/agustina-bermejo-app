---
name: vidrio-liquido-mockup
description: Use when the user asks to design, mockup, or draft a screen/pantalla for agustina-bermejo-app's frontend before implementing it (e.g. "armame el mockup de X", "diseñá la pantalla de Y", "necesito ver cómo quedaría esto antes de programarlo"). Produces an interactive Vidrio Líquido 2.0 mockup as a Claude Artifact (light/dark, responsive) plus its Obsidian note, reviewed by the ux-advisor agent before it is shown — not React code.
---

> **Atención:** el estilo «Vidrio Líquido» quedó reemplazado por la **Dirección B** (plana). De este documento vale el procedimiento (Artifact, claro/oscuro, móvil, revisión con `ux-advisor`); para colores, tokens y componentes mandan `origin/develop` (`frontend/src/theme/tokens.css`, `docs/context/frontend.md`, `components.md`).

# Mockup de pantalla — sistema Vidrio Líquido 2.0

Arma una **pantalla de referencia visual interactiva** para el roadmap frontend de
`agustina-bermejo-app`, siguiendo el sistema ya implementado (Vidrio Líquido 2.0) —
nunca inventa un estilo nuevo por pantalla. Formato: un **Artifact HTML** (CSS + JS
inline, un solo archivo) + una nota de Obsidian que guarda el código fuente. La
implementación en React va después, en su propia fase, y solo tras aprobación.

Antes de publicar el Artifact, cargar la skill `artifact-design` (contrato de página:
título, tokens en `:root`, modo oscuro, ancho móvil, favicon).

## Paso 0 — catálogo y contexto reales (OBLIGATORIO)

1. Leer `docs/context/frontend.md` y `docs/context/components.md` del repo.
2. `ls frontend/src/components/ frontend/src/components/ui/` y reportar brevemente qué
   componentes compartidos existen y sus variantes relevantes.
3. Buscar en `frontend/src/pages/` y `frontend/src/features/*/pages/` una pantalla del
   mismo tipo (lista, detalle, ficha, wizard, dashboard) y leerla: copiar sus patrones de
   filas, botones y layout.
4. **Tokens: fuente de verdad `frontend/src/theme/tokens.css`** (claro y oscuro). Se
   copian literales, nunca se recalculan valores OKLCH. El Documento maestro de Obsidian
   (`Roadmap frontend/Documento maestro - Stack y sistema de diseño.md`) aporta las reglas
   de interacción; si difiere del código, gana el código.
5. Buscar un mockup aprobado parecido en `Roadmap frontend/Diseño UI - Vidrio
   Líquido/Pantallas/` (mismo rol y patrón) y extender su lenguaje visual. Leer la spec de
   la pantalla si existe (`Roadmap frontend/Épica N/Fase M/Spec - <nombre>.md`); si no,
   preguntar los datos y acciones mínimas en vez de inventarlos.

**Nunca inventar un patrón que ya exista.** Si el mockup necesita algo sin equivalente en
`src/components/`, documentarlo en la nota como "componente nuevo a crear" y justificarlo.

## Paso 0.9 — revisión con el agente `ux-advisor` (OBLIGATORIO)

Invocar `ux-advisor` (`~/.claude/agents/ux-advisor.md`) con la descripción de la pantalla
y su flujo **antes** de mostrar nada, y de nuevo con el mockup terminado. Incorporar sus
hallazgos (componentes, coherencia, usabilidad, redundancias, sobrecarga) o explicar por
qué se descartó alguno. Sin esa revisión, el mockup no se presenta.

## Paso 1 — construir el Artifact

- Un único `.html` autocontenido. Tokens de `tokens.css` en `:root`, con el bloque
  oscuro bajo `@media (prefers-color-scheme: dark)` (guardado con
  `:root:not([data-theme='light'])`) y bajo `:root[data-theme='dark']`; `body` con fondo
  explícito por token. Incluir un switch claro/oscuro funcional.
- **Responsive real**, no un lienzo fijo: se ve bien a 1440px y a ~390px (sidebar →
  hamburguesa con drawer, grillas que colapsan, tablas densas a card por fila).
- Fuentes: Sora (títulos) y Manrope (texto) por Google Fonts, con fallback.
- Réplicas fieles de los componentes existentes: `GlassCard` (`.interactive` con hover
  elevado), `Table` (header sticky en mayúsculas, hover `accent-soft`), Tabs `segmented`
  con fondo deslizante, `StatusPill` (5 tonos), `Stepper` (completados en verde con tilde),
  `Button` `gradient` (CTA) / `outline` / `destructive`, `Skeleton` shimmer, `EmptyState`,
  toasts. Motion: solo las animaciones ya definidas (stagger, shimmer, pop-in, pulse-ring)
  y respetar `prefers-reduced-motion`.
- Estado inicial realista y visible sin interactuar (sin contenido escondido a la espera
  de scroll).

## Paso 2 — patrones estructurales según el tipo de pantalla

- **Layout con sidebar** (rol logueado): sidebar fijo 232px con logo, nav items (el activo
  con fondo deslizante en gradiente), "Cerrar sesión" al fondo. La lista de ítems es
  idéntica entre todas las pantallas del mismo rol (ver `RUTAS_POR_ROL` en `AppRouter.jsx`).
- **Dashboard con stats**: fila de `StatCard` con label en mayúsculas y cifra grande;
  color semántico solo si el número es un estado (rojo morosos, verde cobrado), nunca el
  acento.
- **Grilla/tabla densa**: `Table` dentro de `GlassCard`; badge de estado como
  `StatusPill` (mapear al tono semántico más cercano, nunca un color nuevo); filtros en el
  encabezado de columna estilo Excel, nunca una toolbar de filtros.
- **Ficha de detalle** (solo lectura): campos como `Input readOnly`; link "← Volver a X";
  nunca editar inline — "Editar" navega a otra pantalla.
- **Búsqueda que escala**: input buscable; tabs/chips solo para 2-5 opciones estables.
- **Acción irreversible**: único caso legítimo de `Dialog`; todo lo demás es página propia.
- **CTA**: máximo un `gradient` por vista.

## Paso 3 — datos de ejemplo

Nombres, montos y fechas ficticios pero realistas ("Valentina Suárez", "$15.000", fechas
del año en curso); nunca "Lorem ipsum". Mostrar al menos un caso de cada estado relevante
(ej. `PAID`/`PENDING`/`OVERDUE`/`PARTIALLY_PAID`).

## Paso 4 — guardar como nota de Obsidian

1. **`Pantallas/html/<Nombre de la pantalla>.html`** — el HTML del Artifact, standalone.
2. **`Pantallas/<Nombre de la pantalla>.md`** con este frontmatter:
   ```yaml
   ---
   proyecto: agustina-bermejo-app
   tipo: mockup de pantalla
   pagina: <Rol o sección>
   rol: <Administrativo|Director|Alumno|Docente|Preceptor|—>
   archivo original: <NombreSinEspacios>.html
   artifact: <URL del Artifact publicado>
   diseño: Vidrio Líquido 2.0
   estado: mockup en revisión
   ---
   ```
   Cuerpo: título, una línea de contexto (qué requisito resuelve), sección
   `## Componentes a usar` (lista contra `components.md`, marcando los "componente
   nuevo"), sección `## Revisión ux-advisor` (hallazgos incorporados/descartados) y
   `## Código fuente` con el HTML en un bloque ```` ```html ````.

No marcar `estado: mockup aprobado`: lo decide el usuario.

## Paso 5 — enlazar y confirmar

Agregar la pantalla al índice `Diseño UI - Vidrio Líquido.md` y al de su Épica/Fase.
Mostrar el link del Artifact y preguntar si hay que iterar; un mockup nunca se da por
aprobado en el mismo turno en que se crea. Sin aprobación explícita no se escribe código.

## Qué NO hacer

- No recalcular ni "mejorar" tokens; no colores fijos (`#hex`/`oklch()` sueltos): todo
  por token, para que el modo oscuro funcione.
- No usar el acento para comunicar estado, ni inventar colores fuera de los pares
  semánticos success/warning/danger/neutral.
- No meter un modal para un flujo de pantalla completa (alta, edición, detalle).
- No editar inline en una tabla/grilla.
- No presentar un mockup que no haya pasado por `ux-advisor`.
- No mockear una sola resolución sin dejar constancia del patrón responsive.
