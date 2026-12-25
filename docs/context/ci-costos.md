# Costo del CI en minutos facturables (E60)

Cuándo leerlo: antes de tocar `.github/workflows/`, al decidir qué corre en un PR y al revisar la factura de Actions.

## Cómo se factura

GitHub redondea hacia arriba **cada job** al minuto: un job de 17 s cuenta 1 min. Los jobs `skipped` no cuentan. Plan gratis: 2.000 min/mes (solo cuando el repo es privado; hoy es público y no cobra). Excedente en Linux: ~USD 0,006/min (a confirmar en Billing).

```text
USD/mes = max(0, corridas_por_día × 30 × min_por_corrida − 2000) × 0,006
```

Medir una corrida (suma de `ceil(duración/60)` por job no omitido):

```bash
gh api "repos/Gabriel030/agustina-bermejo-app/actions/runs/<id>/jobs?per_page=100" --jq '.jobs[] | [.name,.conclusion,((.completed_at|fromdateiso8601)-(.started_at|fromdateiso8601))] | @tsv'
```

## Qué ya existía antes de este paquete (verificado en `ci.yml` y `detect-changes.sh`)

| Medida | Estado |
|---|---|
| `concurrency` por ref con `cancel-in-progress` en PRs | Hecho (`ci-${{ github.ref }}`; los push a develop/master no se cancelan a propósito) |
| Filtros por ruta: el frontend no corre si solo cambió backend y al revés; markdown solo corre `docs-guard`; `deploy-checks` y `deploy-images` solo con cambios de deploy | Hecho (`detect-changes.sh`) |
| `backend` y `frontend` siempre reportan (agregadores con `always()`, «skipped = OK») | Hecho; PR 50477803138 (solo backend) y 50477931305 (solo frontend) los muestran verdes con el otro lado omitido |
| El push a develop reutiliza el árbol ya verificado por el PR | Hecho: el push 50478599956 costó 10 min en vez de ~54 |
| Borradores sin CI | Hecho |

## Medición por PR (19-dic-2026, corridas reales)

| Tipo de PR | Corrida | Jobs | Min facturables |
|---|---|---|---|
| Solo backend | 50477803138 | 15 | 54 (8 shards = 45; el resto 9 jobs chicos) |
| Solo frontend | 50477931305 | 10 | 31 (tests 18, Lighthouse 4, screen-budget 3, checks 2) |
| Mixto | 50462392704 | 22 | 96 |
| Toca el CI (todo corre) | 50478138130 | 26 | ~95 |
| Push a develop reutilizando el PR | 50478599956 | 5 | 10 |

### Jobs que pesan

| Job | Min por corrida | Cuándo corre |
|---|---|---|
| `backend-tests` ×8 | 45 (5 a 9 c/u) | Backend relevante, PR y push |
| `frontend-tests` ×3 | 18 (4 a 7 c/u) | Frontend relevante |
| `demo-seed` | 7 | PR con la etiqueta `ci-demo-seed` o `ci-full`; además corre en la nightly |
| `frontend-lighthouse` | 3 a 4 | Antes: cada push de PR de frontend. Ahora: push a develop/master, dispatch y `ci-full` (costo 2) |
| `frontend-screen-budget` / `frontend-checks` | 3 / 2 | Frontend relevante |
| `changes`, `secret-scan-pr`, `backend-contract`, `test-report`, `test-report-comment`, `backend`, `frontend` | 1 c/u (7 en total) | Casi siempre: cuestan el mínimo de 1 min aunque duren segundos |
| `Architecture tests on develop` | 4 | Push a develop con cambios de backend (~10 por día) |

## Línea base de tiempos (25-dic-2026)

`ruby scripts/ci-metrics.rb --last 8` (últimas 8 corridas verdes de PR, medianas):

| Métrica | Valor |
|---|---|
| Reloj de la corrida | 694 s |
| Minutos facturables | 95 |
| Mayor espera en cola de un job | 104 s (hasta 705 s) |
| Duración de un shard de backend | 417 s |
| De eso, compilación | 79 s |
| De eso, tests | 320 s |

## Lo que la medición descartó

- **Rebalancear o reducir shards (C)**: el arranque (checkout + Maven + Postgres) es 15 a 20 s de 255 a 405 s por shard (~6 %). Pasar de 8 a 6 shards ahorraría ~1,5 min por corrida y alargaría el reloj. No se hizo. El desbalance (255 a 405 s) mueve el reloj, no los minutos facturables.
- **Cachés (D)**: Maven y npm ya están cacheados (`Restore the Maven repository` 3 a 5 s, `Install dependencies` 7 a 13 s). La imagen de Postgres se baja en segundo plano. No hay layers de Docker en los PR.
- **Concurrency (A)** y **filtros por ruta (B)**: ya estaban.
- **Merge de jobs chicos** (secret-scan, backend-contract, test-report-comment dentro de otros jobs): ahorraría ~3 min por corrida (3 a 5 %) a cambio de tocar checks que ven los revisores. No se hizo; queda como opción.

## Cambios de este paquete

| PR | Cambio | Ahorro medido |
|---|---|---|
| costo 1 | `workflow_dispatch` y etiqueta `ci-full`: fuerzan todos los jobs | Ninguno; es la salida de emergencia para los demás recortes |
| costo 2 | Lighthouse fuera de los PR comunes | Medido en corridas reales de un PR que toca workflows: 91 min con Lighthouse (50482471667, Lighthouse 5 min) contra 86 min sin él (50482500995, omitido): -5 min por corrida de PR con frontend relevante; ~8 a 12 min por PR con 3 corridas (48 corridas de PR, ~15 merges el 19-dic) |

`ci-full` por `workflow_dispatch` (50482507236) cuesta 113 min: es el techo de una corrida que lo fuerza todo.

Cómo forzar todo: poner la etiqueta `ci-full` al PR (aplica desde el siguiente push) o correr `gh workflow run ci.yml --ref <rama>`.

## Costo mensual

Con corridas completas de 95 min:

| Corridas por día | Min/mes | USD/mes |
|---|---|---|
| 10 | 28.500 | ~159 |
| 20 | 57.000 | ~330 |
| 40 | 114.000 | ~672 |

Con la mezcla medida (supuesto: 40 % backend 54 min, 35 % frontend 31 min, 25 % mixto 96 min = ~57 min por corrida):

| Corridas por día | Min/mes | USD/mes |
|---|---|---|
| 10 | 17.100 | ~91 |
| 20 | 34.200 | ~193 |
| 40 | 68.400 | ~398 |

La mezcla real hay que medirla con los primeros 15 días de facturación; el supuesto es solo para dimensionar.

## Release note check (E73 S5)

Job `release-note` de `.github/workflows/release-note-check.yml`: un runner `ubuntu-latest`, dos pasos de Ruby y una llamada a `gh api` (segundos de trabajo, 1 minuto facturable por corrida porque GitHub redondea cada job). Corre en `opened`, `reopened`, `synchronize`, `edited`, `labeled` y `unlabeled` de PRs contra `develop`, con `concurrency` que cancela la corrida anterior del mismo PR. Estimación sin medir: 3 a 4 corridas por PR. Medirlo con el comando de arriba tras los primeros PRs y corregir esta línea.

## Decisión del dueño: cero gasto en GitHub (19-dic-2026)

El dueño descartó pagar minutos de Actions. Con el repo privado y el límite de gasto en USD 0, el techo es el plan gratis: **2.000 min/mes**, y al agotarlos el CI se detiene. No hay presupuesto ni tope que configurar.

| Escenario con 2.000 min/mes | Corridas completas posibles |
|---|---|
| Corridas completas de 95 min | ~21 al mes (menos de 1 por día) |
| Mezcla medida de ~57 min | ~35 al mes (~1 por día) |
| 10 corridas por día de la mezcla medida (~17.100 min/mes) | Se agotan en ~3,5 días |

Con el flujo actual (decenas de corridas completas por día) el cupo no alcanza ni de cerca. Hay que elegir una de estas salidas antes de pasar el repo a privado:

| Opción | Costo en GitHub | Consecuencia |
|---|---|---|
| Mantener el repo público hasta que haya otra salida | 0 (en repos públicos Actions es gratis) | El código queda visible; los secretos nunca van en el repo |
| Runner propio (self-hosted) para los jobs pesados | 0 (los minutos de runners propios no se cobran) | Hay que tener una máquina, mantenerla y aislar los PR (riesgo de ejecutar código ajeno en esa máquina) |
| PR livianos y suite completa solo al mergear a master y en release | 0 mientras entre en 2.000 min | Menos cobertura en el PR; el CI local antes del PR pasa a ser el filtro principal |

La segunda opción está implementada como interruptor: ver [runner-propio.md](runner-propio.md).

Presupuesto para la tercera opción: 2.000 min = ~20 corridas completas de 95 min al mes, así que la suite completa solo puede correr en los releases (a lo sumo unas pocas por mes) y no por PR.
