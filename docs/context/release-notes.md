# Novedades de versión (E73)

Cuándo leerlo: al entregar algo que el personal del instituto va a ver distinto, al cortar un release, o antes de tocar `scripts/release-notes.rb` o `.github/workflows/release-note-check.yml`.

Qué es: un aviso corto, escrito por una persona, de lo que trae cada versión para Director, Subdirector, Administrativo, Preceptor y Docente. La «versión» que ve la persona es el **número de release** (`Versión 56 · 26 de diciembre de 2026`); los releases sin novedades visibles no aparecen. El Alumno no lo ve (tiene su carrusel del Inicio) ni `PLATFORM_ADMIN` (decisión DC-203 sobre la spec #2901).

## La regla

**El PR que entrega la capacidad escribe el archivo; los demás llevan la etiqueta `sin-novedad`.** Una rebanada interna (backend de algo que todavía no se ve, un refactor, un ajuste de tests) lleva `sin-novedad`. El PR que hace visible la capacidad escribe la novedad.

El check `Release note check` (job `release-note`) es **bloqueante**: si el título lleva `(E<n> …)` y el PR toca `frontend/src/**` o `backend/src/main/**` (salvo tests, `__fixtures__` y el propio contenido de novedades), exige un archivo **nuevo** en `frontend/src/features/release-notes/fragments/` o la etiqueta `sin-novedad`. Un PR solo de docs o tests no lo dispara. Poner o sacar la etiqueta vuelve a correr el check.

## Formato

Un archivo por novedad, `frontend/src/features/release-notes/fragments/<slug>.md`, con front-matter:

```markdown
---
type: new
title: Historial de la proyección de ingresos
roles: [administrativo, subdirector, director]
permission: billing.save_forecast_snapshot
manual: billing/financial-projection
epic: E3
---
Guardá una foto de la proyección y compará después cuánto se cobró de verdad.
```

| Campo | Obligatorio | Regla |
|---|---|---|
| `type` | sí | `new` o `fix` |
| `title` | sí | hasta 60 caracteres |
| `roles` | sí | lista de `docente`, `preceptor`, `administrativo`, `subdirector`, `director` |
| `permission` | no | código de `permissionCodes`: la novedad solo se muestra a quien lo tiene |
| `manual` | no | `<sección>/<tarea>` de `frontend/src/features/help/content/`; el artículo tiene que existir y estar `publicado` |
| `epic` | sí | `E<número>` |
| cuerpo | sí | 1 o 2 líneas, hasta 160 caracteres |

Un rol creado en el instituto (E70) ve las novedades cuyo `permission` tiene; sin `permission`, solo las dirigidas a los cinco roles de personal.

Tono: lo que la persona puede hacer ahora, en segunda persona del voseo, sin jerga. `scripts/release-notes.rb check` rechaza `PR`, `API`, `endpoint`, `V<número>`, `#<número>`, backticks y siglas de 4 o más mayúsculas o guion bajo.

Bien: «Guardá una foto de la proyección y compará después cuánto se cobró de verdad.»

Mal: «Nuevo endpoint POST /forecast-snapshots (V696) para el job FORECAST_SNAPSHOT (#2703).» (jerga, números internos, nada que la persona pueda hacer.)

## Cortar un release

`cell-release` lo hace antes de elegir el SHA verde (paso 2). Resumen:

```bash
git fetch origin
ruby scripts/release-notes.rb missing --since <sha del release anterior>
ruby scripts/release-notes.rb compile <n> --date AAAA-MM-DD
```

- `missing` lista los PRs de épica mergeados desde el release anterior sin fragmento ni `sin-novedad` (la red de seguridad: si algo olvidado se ve, se escribe el fragmento o se pone la etiqueta antes de seguir). Usa `gh pr view`; con otra cuenta, `RELEASE_NOTES_GH="ruby ~/.claude/skills/personal-github/scripts/pgh.rb gh"`.
- `compile` mueve (`git mv`) los fragmentos a `releases/<n>/`, crea `index.md` con `release`, `date` y `items` (los slugs ordenados: «Nuevo» antes que «Arreglado», agrupados por épica) y avisa si hay más de 8 ítems. Con 0 fragmentos no crea la carpeta. No pisa un release existente.
- El líder técnico cura el texto en el PR `(E73) docs: novedades del release <n>` (fusiona las novedades de una misma épica, borra las redundantes) y lo mergea a `develop` **antes** de elegir el SHA verde.

Todo PR `release/*` contra `master` falla en el control `release-compiled` mientras queden fragmentos sin compilar.

La novedad solo vive en el bundle del build que la trae: aparece cuando el instituto se actualiza.

## Costo de CI

Ver la fila «Release note check» en [ci-costos.md](ci-costos.md).
