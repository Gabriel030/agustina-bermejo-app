# Propuesta de estándares v0 (borrador; 5 decisiones cerradas por Gabriel el 2026-12-14)

Estado: **borrador**. Sale de los informes por rol (`alumno.md`, `docente.md`, `preceptor.md`, `administrativo-director.md`) y de `tablas.md`. Cubre 5 de 7 roles. De las 106 pantallas capturadas, **37 se miraron una por una** (7 Alumno, 4 Docente, 14 Preceptor, 12 Administrativo/Director); el resto solo tiene captura e inventario. No fue validado todavía por `ux-advisor` ni por Gabriel.
Principio: **primero usar lo que ya existe**. La mayoría de los problemas son de adopción, no de falta de componentes.

## Decisiones propuestas

| # | Tema | Hoy | Propuesta | Evidencia |
|---|---|---|---|---|
| E1 | Encabezado de página | `PageContainer` (143 archivos) pero: miga idéntica al título (A1), una pantalla sin `h1` (A2), orden invertido en Listas de espera (P1), migas de 1 y 2 niveles | `PageContainer` con `title` obligatorio. Miga solo si hay ≥2 niveles. Orden fijo: miga → título (+ `titleHelp`) → descripción → acción | A1, A2, P1, P2 |
| E2 | Tablas | `DataTable` 67 + `<Table>` manual 25 + filas-botón 15 + tarjetas | Todo listado de datos = `DataTable`. `<Table>` manual solo para tablas fijas de contenido (comparaciones, plan de estudio) | tablas.md §1 |
| E3 | Filtros de tabla | 3 estilos (columna, toolbar, a mano) | `TableToolbar` arriba (buscador + acciones a la derecha). Filtro por columna **solo** para columnas categóricas o de fecha. Prohibido armar filtros a mano | tablas.md §2, X3 |
| E4 | Paginación | Opt-in, 39 tablas sin rastro | Regla: >10 filas esperables ⇒ paginar (servidor si el endpoint ya pagina, `pageSize` en cliente si no). Tamaño estándar único | tablas.md §3 |
| E5 | Listados de personas (Padrón, Personal) | Filas-botón de 3-4 líneas con pills apiladas | Pasar a `DataTable` con columnas (nombre, DNI/legajo, cohorte, estado) y `mobileLayout="cards"` | P3, P4, X2 |
| E6 | Pestañas vs segmentado vs chips | 5 mecanismos, 4+ estilos visibles | **Pestañas** = `TabsList variant="line"` (estándar vigente en `develop`, 46 archivos, 0 con `segmented`): secciones distintas del mismo objeto. **`KpiSegmentedGroup`** (aprobado 3-dic) = filtro de estado de un listado. **Chips** = filtros combinables. Retirar las pestañas repartidas a todo el ancho. Doble nivel: ver revisión | A10, P7, X13, `frontend.md` de `develop` |
| E7 | Pills | `StatusPill` (229 archivos), 15 pills a mano; color arbitrario en roles (Auditoría) | Pill de color solo para **estado**. Rol/tipo/categoría = pill neutra. Máximo 1 pill por fila; lo demás a una columna o a ⓘ | X4, P4, A7 |
| E8 | Estado vacío | `EmptyState` con emoji, sin ícono o alto variable | Un solo componente con alto mínimo y CTA opcional | A4, A5, P11 |
| E9 | KPI | 3+ estilos; tarjetas que no ocupan el ancho | Un `StatCard` único: rótulo, valor, leyenda, ⓘ opcional; grilla que reparte el ancho | A12, D1, X9, X11 |
| E10 | Información ampliable | `InfoTip` (32 archivos) y `PopoverMark` (2) coexisten | Un solo componente, apoyado en `InfoTip`. Texto largo auxiliar (p.ej. "Libre por inasistencias…", avisos de solo lectura) pasa a ese popover | A7, P9, X7 |
| E11 | Avisos | Banner de términos en todas las pantallas; avisos de solo lectura en gris y en celeste | `Notice` único para solo lectura. El banner de términos compacto y descartable | A6, X15, P9 |
| E12 | Calendario | 2 implementaciones | 1 componente | X8 |
| E13 | Buscador | `Buscador.jsx`, `SearchBox` en `TableToolbar`, input suelto en Precios | 1 componente con ícono | X12 |
| E14 | Barra superior | El buscador tapa ítems del menú a 1280 px. `TopNav` es el menú aprobado (26-nov); no usar sidebar | Corregir el desborde; ver revisión sobre escala (44 ítems en Director) | X1 |

## Preguntas abiertas (necesitan decisión de Gabriel)
1. **Ícono de ayuda:** hoy es ⓘ (`Info`). Pediste "!" . Propongo ⓘ para explicar y reservar ▲/! para advertencias. ¿De acuerdo o querés "!" para todo?
2. **Estado vacío:** ¿emoji (como hoy en varias) o ícono de la librería? Mezclar es lo que molesta.
3. **Banner de términos:** ¿se puede descartar con "Más tarde" para toda la sesión? Hoy se repite en cada pantalla.
4. **Listados de personas:** ¿tabla (E5) o mantener filas?
5. **Tamaño de página estándar** (¿10 o 25?).

## Lo que esto NO cubre
Subdirector y platform_admin; 20 pantallas sin revisar de Administrativo/Director; subpantallas; estados con datos; oscuro; mobile.

## Biblioteca de Penpot (etapa 3) — orden de construcción
1. `PageHeader` (con miga, ayuda y acción) · 2. `DataTable` + `TableToolbar` + `Paginador` + estado vacío · 3. `StatCard` · 4. `InfoTip` · 5. `Notice` · 6. `Tabs` / `Segmentado` / `Chip` · 7. `Card` · 8. `Buscador` · 9. `Calendario`. `Button` (+icon, +loading) y `StatusPill` ya están.

## Revisión de ux-advisor (devuelta; verificada en parte)

**Corrección importante sobre la revisión.** `ux-advisor` leyó los docs `docs/context/frontend.md` y `components.md` del checkout local del usuario, que están desactualizados (verificados a 2026-10-31). Con eso afirmó dos contradicciones "críticas". Las verifiqué contra `origin/develop` (docs del 2026-12-12 y código) y **ninguna se sostiene**:
- *Pestañas:* el estándar vigente es `TabsList variant="line"` (subrayado). `segmented` fue eliminado como pestaña; solo sobrevive como `KpiSegmentedGroup`. En código: 46 archivos con `line`, 0 con `segmented`. **E6 queda como estaba**, con el ajuste de arriba.
- *Navegación:* el menú aprobado el 26-nov es `TopNav` (barra superior), y el doc dice textualmente que no se usa el sidebar. **El sidebar no es el estándar.**
(La misma trampa del checkout viejo que ya me había pasado a mí con los tokens: cualquier agente que lea `agustina-bermejo-app/docs` lee la versión vieja.)

**Puntos de la revisión que SÍ adopto** (respaldados por las capturas y los informes):

| Tema | Ajuste |
|---|---|
| E1 | El problema es de arquitectura: la miga la pinta `RoleShell` y el `h1` `PageContainer`. Un solo dueño del bloque. Título = texto del menú. Una sola acción primaria. La regla de miga ("≥2 niveles") se escribió sin mirar pantallas de detalle: provisional |
| E2 | Regla por audiencia y cardinalidad: staff + conjunto no acotado ⇒ `DataTable`; autoservicio con pocos ítems y una acción ⇒ fila con chevron (patrón ya documentado); `<Table>` manual solo con rowSpan/colSpan |
| E3 | Redactar en negativo: toolbar = buscador + resumen + acciones, **nunca controles de filtro**. Un solo lugar para "Limpiar". Ninguna tabla abre filtrada en silencio (Mis tareas). Persistir filtros y página al volver del detalle |
| E4 | Regla por naturaleza del conjunto (acotado ⇒ sin paginar; no acotado ⇒ paginar), mostrar siempre "X–Y de N", `Paginador` dentro de la tabla. No citar los 39 como evidencia (ya desautorizados) |
| E7 | Pill neutra para rol/tipo, color solo estado: sí. Pero "máx. 1 pill por fila" puede esconder alertas accionables (Libre por inasistencias, Documentación pendiente): columna Estado + columna Alertas, o "+N" |
| E8 | Tres variantes: vacío inicial (con CTA), sin resultados por filtro (limpiar filtros, sin crear), sin permiso/no disponible |
| E10 vs E11 | Se contradicen: `InfoTip` = explicación opcional; `Notice` = condición permanente que afecta lo que el usuario puede hacer. El estado "No es alumno regular" (A7) es un `Notice`, no ayuda |
| E11 | El banner de términos ya tiene "Más tarde", pero no persiste: el problema es ese, no la falta de salida |
| E12 | Calendario: un componente con dos modos (consulta / edición) |
| E13 | Buscador: un componente, tres usos (global, en listado, pantalla de búsqueda). Facturación necesita estado inicial con ayuda |

**Patrones que faltan** (según la revisión; todos coherentes con lo visto): formularios, confirmaciones destructivas (Editar/Quitar iguales en Recordatorios), acciones por fila (4 formas conviven), jerarquía de botones (misma acción repetida en Gestión académica), controles deshabilitados sin explicación (Aprobar, Cargar presupuesto, selector de mes), estados de carga/error de KPI y detalle, glosario y microcopy, truncado y alineación en tablas, y detalle/edición como página vs panel vs diálogo.

**Cambio de plan que adopto:** en Penpot, definir **plantillas de pantalla** (listado, detalle, formulario, wizard, dashboard) además de componentes, empezando por el shell (TopNav + franja de avisos + buscador global). Y validar E2/E4/E5/E8 con **dos pantallas piloto con datos reales** (Padrón y Auditoría) antes de darlas por cerradas, porque son decisiones sobre comportamiento con datos y no se vieron datos.

**Punto de la revisión que NO adopto:** que las pestañas pasen a `segmented` o que la navegación sea un sidebar (ver corrección arriba). Queda abierta, con criterio propio, la **escala de la barra superior**: con 44 entradas en Director solo caben unos 5 grupos a 1280 px.

### Recomendaciones de la revisión sobre las preguntas abiertas (criterio del agente, no decisión)
1. ⓘ para explicar, ▲/! para advertencia, 🔒 para restricción por permisos; abrir por click además de hover.
2. Ícono de la librería (lucide) en vez de emoji: el emoji varía entre sistemas, no toma tokens (oscuro) y ya hay 7 distintos.
3. Banner de términos: solo en Inicio + "Más tarde" persistente por sesión + pendiente en campana/Mi perfil; si hay requisito legal de bloqueo, un diálogo una vez al iniciar sesión. Lo legal no está verificado.
4. Personas: tabla para staff (compara filas), fila con chevron para alumno (elige una). Falta el volumen real del padrón para decidir.
5. Tamaño de página: 25 por defecto, 10 para filas altas, siempre con total. Sin datos de volumen real.

## Decisiones de Gabriel (2026-12-14)

| # | Pregunta | Decisión |
|---|---|---|
| 1 | Ícono de ayuda ampliable | ⓘ para explicar (`InfoTip`, abre por click). "!" / triángulo reservado para advertencias que afectan al usuario. 🔒 para restricción por permisos |
| 2 | Estado vacío | Ícono de la librería (lucide). Se retira el emoji |
| 3 | Banner de términos | Solo en Inicio + "Más tarde" que dura toda la sesión; el pendiente queda visible en la campana y en Mi perfil con el plazo. Pendiente de confirmar por Gabriel: si hay requisito legal de bloqueo |
| 4 | Listados de personas | Tabla (`DataTable`) para staff; fila con chevron para el alumno |
| 5 | Tamaño de página | 25 por defecto, 10 si la fila es alta; siempre "Mostrando X–Y de N". Sin datos de volumen real: confirmar con el padrón de producción |

Consecuencias para la biblioteca: `EmptyState` con ícono lucide y 3 variantes; `InfoTip` único (se retira `PopoverMark`); `Notice` aparte para condiciones permanentes; `DataTable` de personas con columna identidad (nombre + mail) y `mobileLayout="cards"`.
