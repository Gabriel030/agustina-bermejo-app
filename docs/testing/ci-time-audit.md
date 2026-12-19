# Auditoría de tiempos del CI (E60 fase A)

Medición del 19-dic-2026 sobre las últimas 28 corridas terminadas de `ci.yml` en pull requests (25 verdes, 3 rojas), con `gh api .../actions/runs/{id}/jobs`. Issue: #2445. Este documento no cambia ningún workflow ni ningún test.

## Resumen

1. **El tiempo de pared lo domina la espera de un runner libre, no la ejecución.** Mediana de pared de una corrida con backend: **43,6 min**. El shard más lento tarda **9,5 min** en ejecutarse, pero el último shard espera **19,4 min** (mediana) para que lo asignen. La espera máxima llegó a 41 min.
2. **El costo real es el tiempo de runner sumado**: mediana de **73,5 min por corrida con backend** (54 min contando las que no corren backend). `backend-tests` es el 68,5 % de todo; `frontend-tests`, el 17,3 %.
3. Varios datos de partida **no se reproducen** (sección 2.4): el 429 de Maven Central existe pero solo en PRs contra `master` (sin caché), el reparto de shards está bastante parejo y casi todas las mejoras clásicas (caché de `~/.m2`, `concurrency`, reparto por tiempo, reuso de árbol verificado, reintento del wrapper) **ya existen**.
4. Lo que queda es: bajar la cantidad de jobs y de runner-minutos por PR (estimado 10 a 15 %), y una decisión del dueño sobre la capacidad de runners, que es lo que más pesa y que no puedo medir desde acá.

## 1. Dónde se va el tiempo

### 1.1 Por job (28 corridas; ejecución sin cola)

| Job | Veces | Mediana | p90 | Máx | Cola mediana¹ | Runner-min | % del total |
|---|---|---|---|---|---|---|---|
| `backend-tests` (8 shards) | 184 | 5,9 min | 8,7 | 11,8 | 13,8 min | 1133 | 68,5 % |
| `frontend-tests` (3 shards) | 57 | 4,9 min | 6,2 | 6,6 | 8,8 min | 286 | 17,3 % |
| `frontend-lighthouse` | 19 | 3,7 min | 4,0 | 4,1 | 7,3 min | 70 | 4,2 % |
| `demo-seed` (solo si cambia el seed) | 7 | 6,5 min | 6,7 | 7,0 | 10,4 min | 45 | 2,7 % |
| `frontend-screen-budget` (unido a `frontend-checks` en E60 B4) | 19 | 2,3 min | 2,4 | 2,5 | 7,1 min | 44 | 2,7 % |
| `frontend-checks` (lint + build) | 19 | 1,6 min | 2,1 | 2,2 | 6,2 min | 32 | 1,9 % |
| `deploy-images` (solo si toca deploy) | 2 | 3,4 min | | 3,6 | | 7 | |
| `deploy-checks` (solo si toca deploy) | 2 | 1,1 min | | 1,1 | | 2 | |
| `changes`, `secret-scan-pr`, `backend-contract`, `test-report`, `test-report-comment`, `backend`, `frontend` | 23 a 28 | 0,1 a 0,3 min | | 0,6 | 1,3 a 5,4 min | ~25 | 1,5 % |
| **Total** | | | | | | **1654** | |

¹ Cola = `started_at - created_at` del job: tiempo esperando runner. En `backend`/`frontend`/`test-report-comment` (que son de segundos) la cola es varias veces el trabajo.

### 1.2 Por corrida

| Métrica (mediana) | Todas (28) | Con backend (23) |
|---|---|---|
| Pared del workflow | 38,4 min | 43,6 min |
| Runner-min sumados | 54,1 | 73,5 |
| Cola del último job | 18,5 min | 19,4 min |
| Ejecución del shard más lento | | 9,5 min |

Pared de las 25 corridas verdes: de 6,0 a 81,9 min. Solo 4 de 25 quedaron bajo los 20 min.

### 1.3 Por paso (job `backend-tests`, mediana de 184)

| Paso | Mediana |
|---|---|
| **Compile and run the shard** (compilación + tests) | **332 s** (máx 691) |
| Checkout | 4 s (máx 315 s, un outlier) |
| Restaurar caché de Maven | 4 s (máx 13) |
| Prefetch del wrapper de Maven | 3 s |
| Verificar reparto + bajar timings | 2 s |
| Subir reportes del shard | 2 s |
| Resto (setup, JDK, post) | menos de 1 s cada uno |

El overhead fuera del paso de Maven es **~15 s por shard**: el checkout, la caché y el JDK no son el problema.

Dentro del paso de Maven, en el log de un shard sano (corrida 50425862395, shard 2): compilar 7557 fuentes main y 2194 de test lleva **~60 s** (01:47:24 a 01:48:24), el resto son tests. Se compila **lo mismo en cada uno de los 8 shards**: ~8 runner-min por corrida.

### 1.4 Por shard (mediana de ejecución, 22 corridas)

| Shard | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 |
|---|---|---|---|---|---|---|---|---|
| Min | 5,7 | 5,3 | 6,1 | 5,4 | 6,5 | 5,4 | **8,3** | 6,0 |

La diferencia entre el más lento y el más rápido es 3 min (el 6 es el peor), no la de 11 min contra 1 min de los datos de partida. Los máximos individuales (10 a 12 min) son corridas con un contexto frío o con un reintento.

### 1.5 Otros pasos

- Frontend: `Install dependencies` 9 a 11 s en cada uno de los 6 jobs (`npm ci` con caché de npm: funciona). Tests de Vitest: 264 s por shard (3 shards). Lighthouse: 204 s. Presupuesto de pantallas: 117 s. Lint 41 s, build 32 s.
- `demo-seed`: 374 s, solo cuando cambia el seed o algo que lo afecta (7 de 28).
- `backend-contract`: 12 s. `test-report`: 0,3 min (7 s de autotests de los scripts).

## 2. Causas probables y evidencia

### 2.1 Capacidad de runners saturada (causa principal, hipótesis con evidencia indirecta)
- La cola mediana del último shard es 19,4 min y llega a 41 min; la ejecución del más lento es 9,5 min.
- Hay muchos PRs abiertos a la vez (el hook de sesión listaba unos 24 PRs abiertos) y cada corrida con backend lanza hasta **17 jobs simultáneos** (8 + 3 + 1 + 1 + 1 + `changes`, `secret-scan-pr`, `backend-contract`...).
- El repo es público (`visibility: public`), así que los runners estándar son gratis y el límite es de **jobs simultáneos de la organización/cuenta**, no de minutos. Con el límite de 20 jobs concurrentes de un plan Free, una sola corrida con backend ocupa casi todo el cupo.
- **Qué no pude medir**: el plan y el límite real de concurrencia (Settings > Billing / Actions), y la cola por hora (la muestra cubre solo ~2 h). Es la primera pregunta para el dueño (sección 5, D-1).
- Nota: `CLAUDE.md` dice «GitHub Actions cobra minutos». En un repo público no cobra; vale confirmarlo, porque cambia qué se optimiza (minutos vs. jobs simultáneos).

### 2.2 Costo fijo por shard repetido 8 veces
- ~60 s de compilación + ~15 s de setup + arranque del contenedor de Postgres por shard: ~1,5 min × 8 = ~12 runner-min de los 73,5.

### 2.3 Tests lentos y contextos de Spring
- Del bot `test-time-report` (comentario de #2428, que se reescribe en cada corrida; hoy dice 52:05 de pared, 76:53 de tests sumados, **30 de 32** contextos y 111 clases `@SlowTest`).
- `ModularityTest` 260 s y `AuthorizationMatrixTest` 165 s corren dentro de los shards de cada PR con backend (no medí en qué shard cae cada uno).
- `ModuleDocumentationTest` (412 s) **no corre en los PRs**: está etiquetado `docs` y `-Dtest.excludedGroups=docs` lo excluye salvo que `run_docs` sea verdadero (`detect-changes.sh`). Su peso cuenta solo en corridas que lo activan.
- Cada contexto de Spring distinto se arranca por JVM; con 2 forks por shard, el costo se puede pagar en cada fork. No lo medí por contexto (ver sección 6).

### 2.4 Datos de partida que no se reproducen
| Dato del encargo | Lo medido |
|---|---|
| 24 min de pared | Es el mejor caso: mediana 43,6 min con backend (mín 18,8, máx 81,9). El comentario de #2428 hoy dice 52:05. |
| Shard 2 de 11 min contra shard 6 de 1 min | Medianas de 5,3 a 8,3 min. Un shard de 1 min no aparece. Los extremos son excepciones puntuales. |
| 429 de Maven Central que falla shards enteros | **Existe, pero solo en PRs contra `master`** (los `release/*`). Corrida 50412941381 (#2428, base `master`): los **8 shards** tuvieron `Cache not found for input keys: maven-Linux-<hash>, maven-Linux-` (ni siquiera el prefijo) y bajaron todo de Maven Central; el shard 6 (job 155547645648) recibió `status 429` en `prefixes.txt` con los 4 intentos de Maven agotados (5, 10 y 15 s) y falló; los otros 7 bajaron bien. Causa: `Save the Maven repository` solo corre en `push` a `develop`, y la caché de un ref solo la leen ese ref, su rama base y la rama por defecto (`master`). Un PR a `master` nunca ve la caché de `develop`. En PRs contra `develop` la caché se restaura y hay 0 líneas `Downloading from`. El fallo masivo de la corrida 50411515632 (8 de 8 shards) fue otra cosa: una migración V576 duplicada (#2412). Dato aportado por otra sesión y verificado en los logs. |

### 2.5 Lo que ya está hecho (no repetir)
`concurrency` con `cancel-in-progress` en PRs; caché de `~/.m2/repository` y `~/.m2/wrapper` (clave por hash de `pom.xml`, con `restore-keys`); `prefetch-maven-wrapper` con 4 intentos y backoff; reparto por tiempo medido (`test-shards.py`, promedio móvil de las últimas 8 corridas de develop); reuso de un árbol ya verificado por otro PR (`reuse_backend`/`reuse_frontend`); `changes` por rutas (backend, frontend, deploy, migraciones, docs); `paths-ignore` de docs en pushes; `docker pull` de Postgres en segundo plano; `npm ci` con caché de npm.

### 2.6 Un PR solo de docs corre todo el backend
`detect-changes.sh` define `docs_backend_scope='^(docs/|perf/seed-large\.sql$)|^[^.].*\.md$'` y, en pull requests, fuerza `relevant=true` si cambia cualquier archivo que lo cumpla. Evidencia: este mismo PR (solo `docs/testing/ci-time-audit.md`) mostró `RELEVANT: true` en el job `backend` y lanzó los 8 shards de `backend-tests` y `backend-contract`. Hay una razón: varios tests del backend leen `docs/` (`ErrorCatalogTest`, `BillingDecisionRegistryTest`, `BillingDecisionCoverageTest`, `PolicyCatalogTest`, `ModularityTest`, `ModuleDocumentationTest`, entre otros). Pero la regla es más ancha que esa lista: **cualquier** cambio en `docs/` o `*.md` cuesta una corrida de ~73 runner-min. Medición directa en este mismo PR (solo `docs/testing/ci-time-audit.md` y `docs/README.md`): 8 shards, 14:46 de pared, 56:54 de tests sumados y 30 de 32 contextos de Spring. Un test que lo justifica: `DocsIndexTest` falló en este PR hasta que el informe se agregó a `docs/README.md`. No medí cuántos de los 28 PRs de la muestra fueron solo de docs.

## 3. Mejoras ordenadas

Ahorro: **M** = medido en esta auditoría, **E** = estimado. Riesgo y esfuerzo: B/M/A.

| # | Mejora | Ahorro | Riesgo | Esfuerzo | Notas |
|---|---|---|---|---|---|
| 0 | Guardar la caché de `~/.m2` también en push a `master` (condición de `Save the Maven repository`) | evita bajar todo y el 429 en PRs `release/*` (M: 8 de 8 shards sin caché en 50412941381); ~1 a 2 min por shard (E) | B | B | PR abierto aparte, sin mergear: el efecto solo se ve tras el siguiente push a `master`. |
| 0b | Acotar `docs_backend_scope` a las carpetas de `docs/` que leen los tests del backend, para que un PR de otro doc (por ejemplo `docs/testing/`) no corra los 8 shards | hasta ~73 runner-min por PR solo de docs (E; solo en esos PRs) | M (hay que listar bien las rutas que leen los tests o se deja pasar un doc roto) | M | Decisión D-5. `detect-changes.sh` tiene su propio test: `.github/scripts/test_detect_changes.py`. |
| 1 | **Más capacidad de jobs simultáneos** (plan, o runners más grandes con concurrencia propia) | hasta ~19 min de pared por corrida (M, es la cola) | B | B (decisión del dueño) | Es lo único que ataca la causa principal. Sin esto el resto mejora poco la pared. |
| 2 | Compilar una vez y compartir `target/` entre shards (artefacto) | ~7 runner-min por corrida (E, 60 s × 7 shards); ~1 min de pared | M (tamaño del artefacto, orden de jobs, paso extra en la ruta crítica) | M | Hay que medir el tamaño y el tiempo de subida y bajada antes: puede no compensar. |
| 3 | Bajar de 8 a 6 shards | ~3 runner-min (E, 2 costos fijos de ~1,5 min) y 2 jobs menos por corrida | B | B (un número en dos lugares) | Si sobra capacidad, la pared sube ~2 min; si falta, baja. Depende de 1. |
| 4 (hecho en E60 B4, PR abierto) | Frontend: unir `frontend-checks` y `frontend-screen-budget` en un job | ~1 runner-min y 1 job (E) | B | B | Pierde paralelismo entre ellos (+1,6 min de pared si hay runners libres). |
| 5 | Frontend: 3 shards a 2 | ~0,5 runner-min y 1 job (E) | B | B | Marginal. |
| 6 | Mover `ModularityTest` y `AuthorizationMatrixTest` a nightly | hasta ~7 runner-min (E) | **A** | B | Son controles de arquitectura y de seguridad: **decisión del dueño**, no se toca solo (sección 4). |
| 7 | Reducir contextos de Spring (30 de 32) con `@SharedMockBeans` | no medido | M | A | Se paga por clase nueva; hay que medirlo por contexto. |
| 8 | Paralelismo de clases en surefire | no medido | A | M | Hoy `forkCount=2` + `reuseForks`; paralelizar dentro de un fork choca con la base compartida de los IT. No recomendado sin una prueba aparte. |
| 9 | Cola de merge o limitar PRs con CI simultáneo | M (la cola es el problema) | B | M | Alternativa a 1 si no hay presupuesto. |

**Ya existen, no son mejoras nuevas**: caché de `~/.m2`, `concurrency`, reintento con backoff, reparto por tiempo histórico, reuso de árbol, `changes` por rutas. Un mirror o proxy de Maven solo tendría sentido si el 429 reaparece con la caché restaurada.

## 4. Qué NO tocar sin decisión del dueño

- Los nombres de los checks requeridos de la protección de rama: **`backend` y `frontend` deben seguir existiendo** (son los jobs agregadores del final de `ci.yml`). Renombrar o quitar un job que ellos esperan rompe el merge.
- La cobertura de tests: nada de mover o desactivar clases (`@SlowTest` incluidos) para ganar tiempo. El perfil `coverage` y la etiqueta `coverage` no se tocan.
- El tope de 32 contextos de Spring (`test-report.py --max-contexts`): subirlo es una decisión de producto, en un PR aparte.
- `ModularityTest`, `AuthorizationMatrixTest`, `OpenApiSnapshotTest` y el job `backend-contract`: protegen arquitectura, permisos y contrato.
- `archunit-frozen/`.
- Los presupuestos de Lighthouse y de requests por pantalla.

## 5. Plan en paquetes y decisiones del dueño

### 5.1 Paquetes (≤ 100k tokens cada uno, sin dos tocando los mismos archivos)

| Paquete | Contenido | Archivos | Depende de |
|---|---|---|---|
| E60-B0 | Guardar también la caché de Maven en pushes a `master` (1 línea en la condición de `Save the Maven repository`) | `ci.yml` | ninguna (ver sección 3, mejora 0) |
| E60-B1 | Medir en una corrida de prueba el costo de compartir `target/` (tamaño, subida, bajada) y, si compensa, implementar la mejora 2 | `ci.yml` (jobs `backend-tests` y uno nuevo de build), `test-shards.py` si cambia el nombre de shard | D-2 |
| E60-B2 | Cantidad de shards (mejora 3) | `ci.yml` (matriz y `verify`/`select`), `test-shards.py`, `docs/context/testing.md` | D-1 (y B1 si se hace) |
| E60-B3 | Unir jobs de frontend (mejoras 4 y 5) | `ci.yml` (jobs `frontend-*`) | ninguna; sí toca `ci.yml`, así que **no en paralelo con B1 y B2** |
| E60-B4 | Medir el costo por contexto de Spring y proponer fusiones | `backend/src/test/**` | D-3; no toca workflows, puede ir en paralelo con B1 a B3 |
| E60-C | Verificar con la tabla de tiempos del bot después de cada paquete | solo lectura | |

### 5.2 Decisiones del dueño

**D-1. Capacidad de runners**
- Contexto: la cola mediana del último shard es 19,4 min y la ejecución del más lento 9,5 min (28 corridas). El repo es público, así que los minutos son gratis y el límite es de jobs simultáneos.
- Pregunta: ¿cuál es el plan y el límite de jobs simultáneos, y se puede ampliar?
- Opciones: (a) subir el plan o contratar runners más grandes con concurrencia propia; (b) dejar la capacidad y limitar los PRs con CI a la vez (cola de merge o `concurrency` global); (c) no hacer nada.
- Recomiendo (a) porque la cola explica ~19 de 44 min de pared y ninguna otra mejora la toca.
- Mientras tanto: (c), y se avanza con las mejoras 2 a 5, que bajan jobs y runner-minutos.

**D-2. Compartir el build del backend entre shards**
- Contexto: se compila lo mismo 8 veces (~60 s cada vez, ~8 runner-min por corrida).
- Pregunta: ¿se autoriza un job de build nuevo que suba `target/` como artefacto para que lo bajen los shards?
- Opciones: (a) sí, tras medir tamaño y tiempo de transferencia; (b) no.
- Recomiendo (a), con una corrida de prueba primero, porque el ahorro estimado es ~10 % del tiempo de runner del backend y no cambia qué se prueba.
- Mientras tanto: (b).

**D-3. Contextos de Spring y tests lentos de arquitectura y seguridad**
- Contexto: 30 de 32 contextos; `ModularityTest` 260 s y `AuthorizationMatrixTest` 165 s corren en cada PR con backend.
- Pregunta: ¿pueden correr solo en push a develop y en nightly, y en el PR solo cuando cambien rutas relacionadas?
- Opciones: (a) sí, con rutas; (b) sí, solo nightly; (c) no, siguen en todos los PRs.
- Recomiendo (c) hasta tener la medición de B4, porque el ahorro es ~7 runner-min y el riesgo es dejar pasar una violación de arquitectura o de permisos que recién se vería después del merge.
- Mientras tanto: (c).

**D-5. Qué docs disparan el backend completo**
- Contexto: cualquier cambio en `docs/` o `*.md` de un PR corre los 8 shards (sección 2.6), aunque solo algunos docs los leen los tests.
- Pregunta: ¿se acota `docs_backend_scope` a las rutas de `docs/` que leen los tests?
- Opciones: (a) sí, con una lista explícita de rutas y un test que falle si un test nuevo lee un doc fuera de la lista; (b) no, se acepta el costo.
- Recomiendo (a) porque los PRs de docs son frecuentes en este repo y cada uno gasta una corrida completa sin cambiar código.
- Mientras tanto: (b).

**D-4. Caché de Maven en `master`**
- Contexto: los PRs `release/*` contra `master` no tienen caché y bajan todo de Maven Central (429 en 1 de 8 shards de 50412941381).
- Pregunta: ¿se aprueba guardar la caché también en pushes a `master`? (el PR del paquete E60-B0 está abierto, sin mergear)
- Opciones: (a) sí; (b) no, y se acepta el relanzamiento.
- Recomiendo (a) porque el cambio es de una línea y no altera qué se prueba.
- Mientras tanto: (b).

## 6. Qué no pude medir

- El plan y el límite de concurrencia de runners (decisivo para D-1) y el uso de la caché de `~/.m2` (el endpoint de `actions/caches` está bloqueado por el proxy de esta sesión; la evidencia es indirecta: 0 descargas en el log de un shard sano y 4 s de restauración mediana).
- Si hubo otros 429 en las corridas relanzadas hoy (solo verifiqué la 50412941381).
- El tiempo de Vitest por archivo y el uso de la caché de Vitest (no hay `cacheDir` en CI).
- La muestra cubre ~2 h (28 corridas de la tarde del 18 al 19 de dic), con muchos PRs a la vez; la cola de una hora tranquila puede ser mucho menor.
- La pared de la corrida con PIT: no encontré ningún job de PIT en `ci.yml`.
- El ahorro de las mejoras 2 a 5 son **estimaciones** a partir de tiempos de log, no de una prueba.
