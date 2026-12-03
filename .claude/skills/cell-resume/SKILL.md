---
name: cell-resume
description: Retomar el rol de coordinador o líder tras una compactación de contexto, un relevo o una sesión nueva, sin depender de la memoria de la sesión. Lee la salida del hook scripts/cell-session-start.sh y reconstruye el estado desde GitHub y desde docs/cell/decisions.md. Usar al arrancar, al volver de un resume o de un compact, o si no recordás qué hacer ("retomá", "cell-resume", "perdí el contexto").
---

# cell-resume

El hook `SessionStart` (sources `startup`, `resume` y `compact`, en `.claude/settings.json`) corre `scripts/cell-session-start.sh` e imprime el estado en el contexto. Esta skill dice qué hacer con eso. El estado de la célula vive en GitHub y en el repo, no en la sesión (`docs/context/cell.md`, regla 12).

## 1. Leer lo que imprimió el hook
Si no está en el contexto, correrlo a mano: `bash scripts/cell-session-start.sh` (rápido, tolerante a fallos; sin red imprime solo lo local).

## 2. Qué hacer con cada bloque
| Bloque | Acción |
|---|---|
| Decisiones pendientes | No volver a redactarlas ni preguntarlas sueltas: skill `cell-decisions`, cuestionario de a 4 cuando Gabriel esté disponible. Las «Resueltas» no se reabren |
| PRs abiertos y CI | ROJO: causa raíz (skill `cell-on-pr-event`, caso CI rojo). «sin checks»: caso «CI no arranca» de la misma skill. `listo` y verde: mergear según las reglas 22 y 23 de `cell.md` |
| Mergeados hoy sin `epic:*` | Skill `cell-on-pr-event`, paso 4 por cada PR de la lista |
| Recordatorio | Aplicarlo: eventos de GitHub, cuestionarios, registro, reglas |

## 3. Reconstruir el estado de las épicas y los relevos
1. Comentario `ESTADO VIVO` del Issue del área y último handoff (`docs/cell/handoffs/`, skill `cell-relevo`). Sesiones vivas: `get_session` por ID, sin listar historial ni lanzar nuevas.
2. Tablero: `scripts/epic-board.sh` y `scripts/cell-board.sh` (o `scripts/cell-reconcile.sh` si ya está en `develop`).
3. Suscripciones: tras una compactación se pueden perder. Volver a suscribirse a cada PR abierto de la célula con `subscribe_pr_activity` (owner `Gabriel030`, repo `agustina-bermejo-app`); es idempotente.
4. `git worktree list` y `gh api "repos/Gabriel030/agustina-bermejo-app/pulls?state=open&per_page=50"` para saber qué rama y worktree corresponde a cada PR antes de tocar nada.

## 4. Qué no hacer al retomar
- No preguntarle a Gabriel algo que esté en `docs/cell/decisions.md`.
- No dar por perdido un evento de GitHub: el estado real se lee con `gh api`, no se infiere de lo que se recuerda.
- No empezar trabajo nuevo sin haber procesado antes los PRs mergeados sin épica y los rojos.
