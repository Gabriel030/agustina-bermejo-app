# agustina-bermejo-app — índice de contexto

Este archivo es un **índice**, no la documentación en sí. Su único trabajo es decirte
qué archivo leer según el tipo de tarea, para no cargar todo el contexto del proyecto
de una — cada doc de `docs/context/` es acotado y se lee solo si la tarea lo pide.

Backend: Spring Boot 3 + Postgres + Flyway, `backend/`. Frontend: React 19 + Vite +
Tailwind v4 + shadcn/ui, `frontend/`. Roadmap y specs de producto: Obsidian, ver
`docs/context/specs.md` para la ubicación exacta.

## Reglas de código que NO se pueden pasar por alto

Estas tres aplican a **todo código nuevo**, backend y frontend, sin excepción — se
pidieron explícitamente y de forma repetida, así que van acá arriba de todo para
no perderlas en medio de una tarea larga:

1. **Identificadores de código en inglés, siempre.** Clases, métodos, variables,
   endpoints — todo en inglés (`createSection`, `submitForApproval`, no
   `crearComision`/`enviarAAprobacion`). Nunca mezclar idiomas dentro del mismo
   código. Solo aplica a código nuevo — lo que ya existe en castellano (gran
   parte del backend actual) no se toca de forma retroactiva salvo pedido
   explícito. Los mensajes/comentarios que el usuario pida puntualmente sí
   siguen en castellano, y todo lo que ve el usuario final en el frontend
   siempre se traduce a castellano — esto es solo sobre identificadores.
2. **Cero comentarios y cero javadoc en código nuevo.** Ni explicando el "qué"
   ni el "por qué", ni una decisión de diseño sutil — nada. Si hace falta
   explicar un razonamiento, va en la conversación, no en el código. Aplica a
   Java y a JS/JSX por igual.
   **Única excepción (aprobada el 7-nov-2026): `package-info.java`**, que lleva
   javadoc en castellano con cuatro rótulos (Qué es / Expone / No hacer / Ejemplo),
   antes de la anotación del paquete. Fuera de `package-info.java` no se escribe
   javadoc (lo hace cumplir `JavadocOnlyInPackageInfoTest`). No se hace limpieza retroactiva de comentarios ya
   existentes salvo pedido explícito.
3. **Nombres de tests también en inglés** (`validTokenMarksEmailAsVerified`, no
   `tokenValidoMarcaEmail...`).

Reglas de proceso igual de no negociables (detalle en `docs/context/workflow.md`
y `~/.claude/instructions/workflow-git.md`):

- **CI local antes de abrir cualquier PR**: correr lo mismo que corre el CI y verlo
  pasar. No se abre un PR que pueda romper el CI (GitHub Actions cobra minutos).
- **PRs siempre contra `develop`** (`--base develop` explícito); rama propia por cambio;
  aprobación explícita antes de cada commit y de cada push; el merge lo hace el Líder Técnico de la célula (dominio delegado por Gabriel el 17-nov, release a master incluido).
  **Excepción para trabajo autónomo:** si el encargo (el prompt de una sesión en la nube o de un agente)
  autoriza abrir el PR y mergearlo con la CI verde, esa autorización reemplaza la aprobación
  commit por commit; las decisiones del día a día se toman solas según
  [docs/context/criterio-agentes.md](docs/context/criterio-agentes.md). Nunca `master` ni despliegue.
- **Migraciones Flyway**: antes de crear una, reservar el número con
  `scripts/next-migration.sh --reserve "<épica y para qué>"` (issue #2535). Lo exigen un
  hook y el CI.
- **Abrir o mergear un release**: skill `cell-release`.
- **Todo diseño o mockup pasa por el agente `ux-advisor`** antes de mostrarse, y no se
  codifica sin aprobación del diseño. Ver `docs/context/frontend.md`.
- **Todo diseño o cambio de pantalla cumple [docs/context/ui-criterios.md](docs/context/ui-criterios.md)**:
  leerlo antes de diseñar o tocar código. Editar usa el mismo formulario que dar de alta.
- **Releases y hotfixes**: Claude puede abrir PRs contra `master` (`release/*` desde
  develop, `hotfix/*` desde master). Cadencia obligatoria: con 15 PRs mergeados a develop
  desde el último release, o al cierre de cada jornada si hay al menos 5, o antes de abrir
  una ventana de migraciones, se abre un PR `release/*` y mergearlo pasa a ser prioridad
  para que develop y master no se alejen. Un push a `master` que no venga de `release/*`
  dispara un PR automático "Backport" (rama `backport/*`, cherry-pick) hacia `develop`, salvo que venga de una rama `release/*`. No existe un PR
  automático develop → master.
- **Diseño versionado**: el diseño vive en el repo privado `Gabriel030/agustina-bermejo-design` (tokens, especificación por rol, prototipos, lienzos, relevamiento). Si tu PR cambia una pantalla, abrí también un PR allá con la skill `actualizar-diseno-tras-cambio-de-pantalla` de ese repo; los tokens se leen siempre de `origin/develop`. Al cerrar la pantalla se actualizan los casos de uso de cada rol afectado, y la descripción del PR de la app lleva `Diseño: Gabriel030/agustina-bermejo-design#N`; el check `design-link` queda en rojo si falta, salvo con la etiqueta `sin-cambio-de-diseño` (solo cuando no cambian pantallas, botones ni casos de uso).
- **Tablero**: todo PR lleva la etiqueta de épica en el título y quien lo abre mantiene su comentario `REPORTE-TABLERO` en el issue de la épica (un hook de este repo lo recuerda al hacer `gh pr create` o `gh pr merge`).
- **Mockups: siempre como Artifact** (skill `mockup-direccion-b`), nunca un `.html` suelto.
- **Evento de GitHub o PR mergeado** (wake `external-event`, reporte de un subagente): skill `cell-on-pr-event`.
- **Decisiones y autorizaciones de Gabriel**: skill `cell-decisions` (cuestionario con AskUserQuestion); antes de preguntar, buscar en `docs/cell/decisions.md`.
- **Retomar tras compactar o en sesión nueva**: skill `cell-resume` (el hook SessionStart corre `scripts/cell-session-start.sh`).

## Qué leer según la tarea

| Tarea | Leer |
|---|---|
| Programar una feature de **backend** (entidad, servicio, controller, migración) | [docs/context/backend.md](docs/context/backend.md) |
| Programar una feature de **frontend** (componente, pantalla, hook, ruteo) | [docs/context/frontend.md](docs/context/frontend.md) |
| Tocar **límites entre módulos** (Spring Modulith: api/events/model, línea base de violaciones) | [docs/context/modules.md](docs/context/modules.md), [ADR 0002](docs/adr/0002-patron-de-modulos.md) |
| Escribir o revisar **tests** (unitarios, integración, frontend) | [docs/context/testing.md](docs/context/testing.md) — empezá por "Mapa de herramientas: qué pregunta responde cada una" |
| Agregar un **diseño nuevo**, restilizar por tokens o entender qué se centraliza | [docs/context/design-system.md](docs/context/design-system.md) |
| **Desplegar** a un servidor (Docker, Caddy, variables, runbook) | [docs/deploy/README.md](docs/deploy/README.md) |
| **Costo del CI**: minutos facturables por job, qué corre en un PR, `ci-full`, tope de gasto | [docs/context/ci-costos.md](docs/context/ci-costos.md) |
| **Novedades de versión**: escribir la novedad de un PR, cortar un release, el check `sin-novedad` | [docs/context/release-notes.md](docs/context/release-notes.md) |
| **Debuggear** algo que no arranca o falla localmente | [docs/context/debugging.md](docs/context/debugging.md) |
| **Git / commits / PRs / ramas / CI local / migraciones / Backport** | [docs/context/workflow.md](docs/context/workflow.md) |
| Elegir **qué componente usar** / listar componentes en una spec | [docs/context/components.md](docs/context/components.md) |
| **Crear, modificar o revisar una pantalla** (criterios P acordados: tablas, filtros, alta y edición, barra, móvil/PWA) | [docs/context/ui-criterios.md](docs/context/ui-criterios.md) — mirar pantallas hermanas y usar componentes existentes antes de escribir |
| **Usuarios de prueba** y qué usuario usar para probar cada flujo | [docs/context/test-users.md](docs/context/test-users.md) |
| **Diseñar o mockear** una pantalla (flujo con `ux-advisor`) | [docs/context/frontend.md](docs/context/frontend.md), sección "Flujo de diseño" |
| Escribir una **spec técnica/funcional nueva** antes de implementar | Skill `spec-writing` — no leas un doc, disparala directamente |
| Trabajar en la **célula de agentes** (líder, backend, frontend, revisores, mecánico; sesiones locales o en la nube) | [docs/context/cell.md](docs/context/cell.md) |
| **Trabajar sin supervisión** (agente o sesión en la nube): qué se decide solo, cuándo y cómo se pregunta, qué se informa | [docs/context/criterio-agentes.md](docs/context/criterio-agentes.md) — leerlo ANTES de preguntar algo |
| Elegir un **patrón de diseño** (GoF o táctico DDD) para una feature o refactor | Skill `design-patterns` |

Si la tarea no encaja en ninguna fila, seguí con el juicio normal — este índice
cubre lo recurrente, no reemplaza pensar.

## Verdad de una sola fuente

Estos docs describen **convenciones y patrones**, no el estado actual del código ni
del roadmap — para eso siempre el código real y Obsidian (`docs/context/specs.md`)
ganan por sobre lo que diga cualquier doc de esta carpeta si llegan a discrepar.

Regla de mantenimiento: lo que lleve mucho contenido va en su archivo de
`docs/context/` y acá solo se referencia; este archivo se mantiene corto.
