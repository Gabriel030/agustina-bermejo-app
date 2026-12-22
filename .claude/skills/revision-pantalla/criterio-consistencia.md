# Criterio de consistencia entre pantallas (fuente única)

Fecha: 2026-12-14. Este documento define **un solo criterio** para listas, filtros, estados, acciones y botones. Todas las pantallas (los prototipos y, cuando se implemente, la app real) se revisan contra esto, no contra lo que cada pantalla "venía haciendo".

## De dónde sale cada regla

- **Capacidades reales del código** (`origin/develop`, verificado leyendo los archivos): `components/table/DataTable.jsx` ordena por columna (`aria-sort`, ícono de orden en el encabezado); `components/table/ColumnFilter` tiene 3 variantes: opciones con selección múltiple, texto (debounce) y rango (`rangeKind="amount"`, fechas); `KpiSegmentedGroup`; `StatusPill` con tonos success/warning/danger/accent/neutral; `Paginador`; `EmptyState`; `Notice`; `Button` con `variant` y `size`.
- **Decisiones cerradas por Gabriel (2026-12-14)**: `estandares.md` → "Decisiones de Gabriel".
- **Diseños en Penpot (Dirección B)**: componentes Button (24 variantes), StatusPill (12), TopNav, PageHeader, TableToolbar, Pagination y la pantalla piloto Padrón. **Lo que Penpot todavía no tiene**: encabezado de columna con filtro y orden, fila con acciones, KpiSegmentedGroup, pestañas, EmptyState, Notice, InfoTip y diálogo. Hasta que se dibujen, el criterio de este documento los define y el prototipo HTML es su referencia visual.

## 1. Tablas (toda lista de objetos)

Una sola construcción para todas, con columnas declaradas por tipo. Ninguna pantalla arma el encabezado a mano.

| Tipo de columna | Qué lleva el encabezado | Ejemplos |
|---|---|---|
| Categórica (pocos valores repetidos) | Filtro de opciones con selección múltiple, opciones sacadas de los datos, contador y "Limpiar" | Estado, Carrera, Tipo, Modalidad, Condición, Etapa |
| Fecha | Filtro de rango + orden | Vencimiento, Fecha y hora, Enviado el |
| Número o importe | Filtro de rango + orden | Importe, Inscriptos, Saldo, Asistencia % |
| Texto libre / identidad | Filtro de texto + orden | Alumno, Reunión, Materia, Persona |
| Acciones / chevron | Nada | |

Reglas de la tabla:
1. **Toda tabla con más de 1 fila de datos tiene filtro u orden en todas sus columnas de datos.** Sin excepciones por pantalla.
2. Las planillas de trabajo (asistencia, notas) también cumplen la regla; lo que no hacen es abrir filtradas.
3. Barra de herramientas: buscador arriba a la izquierda, acciones globales a la derecha. **Sin controles de filtro en la barra** (viven en el encabezado). Un solo "Limpiar filtros", visible solo si hay filtros activos.
4. Ninguna tabla abre filtrada sin avisarlo.
5. Pie idéntico: `Mostrando X–Y de N`. Paginación solo si hay más de 25 filas (10 si la fila es alta). El tamaño de página no cambia por pantalla.
6. Estado vacío: variante "sin resultados por filtro" con "Limpiar filtros".
7. Móvil: modo tarjeta, con los mismos campos y el orden y filtros accesibles desde un control único ("Ordenar y filtrar").

## 2. Cómo se elige el estado de un listado

- **Secciones distintas de un mismo objeto** (Resumen / Alumnos / Notas) → pestañas subrayadas (`TabsList variant="line"`).
- **Estado de los elementos de una misma tabla** (Todas / Pendientes / Vencidas, Próximas / Realizadas / Canceladas) → `KpiSegmentedGroup` con contadores, debajo del título, encima de la barra de herramientas.
- Nunca los dos para lo mismo en la misma pantalla. Una pantalla puede tener pestañas **y** segmentado solo si el segmentado filtra la tabla de la pestaña activa y está declarado como segundo nivel.
- Chips (`KpiFilterChip`) solo para filtros combinables fuera de las tablas (calendario).
- El contador de las pestañas y del segmentado se ve igual: píldora neutra a la derecha del texto.

## 3. Acciones por fila

- **Acción principal = la fila**: enlace dentro de la celda de identidad (primera columna). Toda la fila es clickeable.
- Hasta 2 acciones secundarias visibles como botones secundarios pequeños.
- 3 o más acciones → menú "⋯" (mismo ícono, mismo menú, misma posición en todas las tablas).
- **Chevron**: solo cuando la fila no tiene otra acción y no hay columna de acciones; nunca junto a un "⋯".
- Acción destructiva: dentro del menú, con confirmación que nombra el objeto.

## 4. Botones

| Variante | Uso | Máximo por vista |
|---|---|---|
| Primario (relleno cian) | La acción principal de la pantalla | 1 |
| Secundario (borde) | Acciones alternativas y de fila | sin tope |
| Fantasma | Cancelar, acciones terciarias, "Limpiar" | sin tope |
| Destructivo | Solo en confirmaciones | 1 por diálogo |

- Una acción no se repite en la misma pantalla.
- Un botón deshabilitado siempre explica el motivo (tooltip o texto visible).
- "Aprobar" en una bandeja es primario; "Rechazar", secundario.

## 5. Pills

- **Color solo para estado** (éxito, advertencia, peligro, acento, neutral). Rol, tipo, modalidad y categoría son neutros.
- Una pill por celda; si hay más, "+N" que despliega.
- El ícono de la pill es parte del tono; no se agregan íconos sueltos.

## 6. Encabezado de pantalla

- Un solo dueño: título (igual al ítem del menú), descripción de una línea, migas solo con 2 o más niveles, **una** acción primaria a la derecha.
- Los saludos no compiten con el título: si hay saludo, es el título.

## 7. Estados vacíos, avisos y ayuda

- Vacío: ícono lucide + título + una línea + CTA solo si hay algo que hacer. Tres variantes: inicial, sin resultados por filtro, sin permiso (🔒 con motivo).
- ⓘ explica, ▲ advierte, 🔒 explica un permiso. Un mismo aviso no se repite en varias pantallas.
- Banner de términos solo en Inicio.

## 8. Cómo se revisa

- **Automática** (`prototipos/_auditoria/audit.mjs`): recorre todas las rutas de cada prototipo y lista cada tabla con los encabezados sin filtro/orden, pantallas con pestañas y segmentado a la vez, patrones de acción por fila mezclados, más de un botón primario por vista y títulos que no coinciden con el menú. Resultado esperado: cero hallazgos.
- **Visual**: matriz pantalla × regla con capturas, hecha por `ux-advisor` sobre los prototipos ya unificados.
- **App real**: cada tarea T01–T29 cita la sección de este documento que cumple.

## 9. Navegación: ruta y volver atrás (decidido por Gabriel, 2026-12-15)

- **Ruta (migas):** se muestra solo con 2 o más niveles (por ejemplo "Estudios › Oferta académica"). En pantallas de un nivel no se muestra, porque repite el título. En móvil la ruta se reemplaza por una flecha "‹ <nombre del padre>".
- **Flecha ‹ de la pantalla:** siempre sube a la pantalla padre según la ruta.
- **Gesto de volver (deslizar a la izquierda / botón atrás del navegador):** vuelve a la pantalla anterior realmente visitada (historial real). Los diálogos, hojas y paneles abiertos se cierran primero con el gesto (cada capa abierta suma una entrada de historial y se retira al cerrarla). Las pestañas, filtros, orden y paginación NO suman historial (reemplazan la entrada actual), para no atrapar al usuario.
- **Relacionado:** issue E55-E (#1973, rastro faltante), UI-T02 (#2132, un solo dueño del encabezado) y UI-T36 (navegación).
