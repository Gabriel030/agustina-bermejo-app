# Testing — estrategia

> Verificado: 2026-10-31, commit `cd1ede80`.

Principio general del proyecto: **la cobertura numérica no es el objetivo, los
casos de uso reales sí lo son.** Un test que solo existe para subir el % de
cobertura sin verificar un comportamiento que alguien podría romper no vale nada.
Priorizá: (1) casos de uso de negocio con sus bordes, (2) flujos críticos de punta
a punta, y recién después mirá cobertura como termómetro de qué quedó sin tocar.

## Mapa de herramientas: qué pregunta responde cada una

JUnit es solo el motor que ejecuta los tests. Antes de escribir un test, elegí la
herramienta por la **pregunta de riesgo** que tiene que responder: cada tipo de
prueba encuentra bugs que los demás no ven.

| Herramienta | Tipo de prueba | Pregunta que responde | Estado |
|---|---|---|---|
| JUnit 5 | Unitario | ¿Esta regla puntual (Policy, Value Object, cálculo) funciona con sus bordes? | En uso |
| JUnit 5 + Testcontainers (Postgres real) | Integración | ¿Funciona contra la base real, con transacciones, CHECKs, triggers e índices únicos? | En uso |
| PIT (Pitest, perfil `-P mutation`) | Mutation testing | ¿Mis tests detectarían un bug si alguien lo introduce? (umbral 90% en el dominio puro de billing) | En uso, **solo en local** (ya no corre en el CI desde el 14-nov-2026) |
| jqwik | Tests de propiedades | ¿Se cumplen los invariantes con cualquier combinación de datos, no solo con los casos que se me ocurrieron? | En uso |
| `MutableClock` + `BillingInvariantChecker` | Escenarios temporales | ¿Funciona con el paso del tiempo (días, meses, años lectivos) y los invariantes se sostienen en cada paso? | En uso |
| Hilos reales contra Postgres | Concurrencia | ¿Dos operaciones simultáneas (pagos, emisiones, imputaciones) no duplican ni corrompen nada? | En uso |
| ArchUnit | Arquitectura | ¿La estructura del código no se degrada (sin setters de estado, sin clases en paquetes congelados, validaciones solo en Policies)? | En uso |
| Spring Modulith (`ModularityTest`) | Límites de módulos | ¿Ningún módulo accede a internos de otro ni aparecen dependencias o ciclos nuevos? | En uso; no corre en el CI de PR: corre en cada push a develop (`architecture-develop.yml`), en el nightly y en los PRs contra master (grupo `architecture`) |
| `BillingDecisionCoverageTest` | Cobertura de decisiones | ¿Cada decisión de negocio vigente (D-xxx del registro) tiene al menos un test con su `@Tag`? | En uso |
| JUnit sobre HTTP (`characterization/`) | Caracterización | ¿Quedó fijado el comportamiento actual antes de refactorizar, para detectar cambios no buscados? | En uso |
| Awaitility | Procesos asíncronos | ¿El efecto en segundo plano ocurrió? (esperar siempre por el propio eventId, nunca por conteos globales) | En uso |
| Vitest + RTL + MSW | Front unitario/componente | ¿El componente muestra y reacciona bien ante cada respuesta del backend? | En uso |
| Playwright | End-to-end en navegador | ¿El usuario real puede completar el flujo crítico en el navegador (CORS, permisos por rol, ruteo)? | En uso (solo local: `scripts/system-tests.sh`) |
| Playwright visual (`npm run test:visual`) | Regresión visual | ¿Alguna pantalla o componente cambió de aspecto sin que nadie lo aprobara (128 baselines commiteados desde #1876)? | En uso: nightly y `workflow_dispatch` (job `visual-regression` de `nightly-tests.yml`), no en cada PR; ver `design-system.md`, «Baselines visuales» |
| Lighthouse CI (`frontend/lighthouserc.json`, `lighthouserc.screens.json`) | Presupuesto de rendimiento y PWA en móvil | ¿Login, Inicio del alumno y Tomar asistencia siguen dentro del presupuesto de peso del bundle, LCP, CLS y TBT (proxy de INP: el laboratorio no mide INP) y la categoría PWA sigue completa? | En uso: job `frontend-lighthouse` de `ci.yml`, en pushes a develop y master con cambios de `frontend/`, en `workflow_dispatch` y en PRs con la etiqueta `ci-full` (no corre en los PRs comunes: su costo se paga una vez por merge y no por cada push al PR). **Aserciones deterministas (las que detectan un bundle más pesado)**: `resource-summary:script:size` y `total-byte-weight`, máximo medido + 10 %: Login 597313 / 698922 bytes; Inicio del alumno 1024178 / 1059638; Tomar asistencia 979327 / 1014786. **Aserciones de tiempo (mediana de 3 corridas, porque el runner de CI tiene outliers: TBT de Login 2363, 68 y 77 ms; LCP 4888 a 5623 ms)**: Login LCP 7029 ms (máximo del runner + 25 %), TBT 400 ms, CLS 0,05 (el runner midió 0,019 en una corrida); Inicio del alumno LCP 17590 ms, CLS 0,266, TBT 396 ms; Tomar asistencia LCP 14237 ms, CLS 0,01, TBT 281 ms. PWA ≥ 0,9 (medido 1). Alumno y docente se miden con el build de mocks (`npm run build:lighthouse`), por eso pesan y tardan más. Local: `cd frontend && npm ci && npm run lighthouse` |
| OpenAPI + validación en ambos lados | Contrato front-back | ¿El front y el back hablan el mismo idioma, o un cambio del backend rompe al front? | En uso (lado backend: instantánea `contracts/openapi.json` + `oasdiff`); falta la validación de los mocks del front (Q13b) |
| k6 | Carga y rendimiento | ¿Aguanta el volumen real (corrida mensual de miles de alumnos, pipeline nocturno, locks por cuenta)? | En uso para HTTP (solo local: `scripts/load-tests.sh`); falta el batch (Q15b) |
| OWASP Dependency-Check / ZAP + matriz de autorización por rol | Seguridad | ¿Hay vulnerabilidades conocidas o algún endpoint accesible por un rol que no corresponde? | Dependency-Check y `npm audit`: en uso (solo local); matriz por rol (`security/AuthorizationMatrixTest`, `authorization-matrix.csv`): en uso, no corre en el CI de PR sino en cada push a develop, en el nightly y en los PRs contra master (grupo `architecture`; localmente con `./mvnw test -Dgroups=architecture -Dtest.excludedGroups=none`), y todo endpoint nuevo o cambio de permisos exige tocar el CSV; ZAP: plan y workflow manual desactivado por defecto, sin ejecutar (`docs/security/pentest-interno.md`, `security/zap/`, `.github/workflows/zap-manual.yml`) |

## Criterio: qué tests escribir para un cambio

Se decide en dos pasos: el **tipo de cambio** fija la base obligatoria, y cada **señal de riesgo** que tenga el cambio suma su herramienta. Un PR que no cubre lo que piden estas dos tablas se devuelve en la revisión.

### Paso 1: base obligatoria según qué cambiaste

| Cambiaste… | Mínimo obligatorio | Por qué |
|---|---|---|
| Una regla de negocio pura (Policy, Value Object, cálculo, máquina de estados) | JUnit puro con bordes (cero, negativo, límite, redondeo) y **cada transición válida e inválida** | Es barato y ahí viven la mayoría de los bugs de lógica |
| Algo que guarda o lee de la base (servicio, repository) | Integración con Testcontainers (Postgres real) | Constraints, triggers, índices únicos y cascadas solo aparecen contra la base real |
| Un endpoint (controller, DTO, código de error) | MockMvc con status, JSON y `code` de error (los IT con MockMvc son la cobertura HTTP del repo) | El front depende del contrato exacto |
| Una pantalla o un componente | Vitest + RTL + MSW con cada respuesta posible del backend: ok, error, vacío y cargando | Testea lo que ve el usuario, no la implementación |
| Una migración que transforma datos existentes | Integración que carga datos con la forma vieja, migra y verifica el resultado | Un esquema vacío no prueba una migración de datos |
| Un refactor grande de algo que ya funciona | Caracterización **antes** de tocar, y que siga verde después | Cualquier diferencia de comportamiento sale a la luz |

### Paso 2: señales de riesgo (cada una suma su herramienta)

| Si el cambio… | Sumá | Pregunta que responde |
|---|---|---|
| Mueve plata o toca la cuenta corriente | `BillingInvariantChecker` construido **antes** de escribir, `@Tag("D-xxx")` de la decisión y revisión independiente del PR | ¿Los saldos cierran después de cada operación? |
| Depende de fechas (vencimiento, mora, corrida mensual, año lectivo) | `MutableClock` con escenarios que **avanzan el tiempo** y bordes de fecha (fin de mes, febrero, 31 de diciembre) | ¿Sigue funcionando el día después y el mes que viene? |
| Combina varios valores en un invariante (saldos, imputaciones, descuentos) | jqwik | ¿Se cumple con combinaciones que no se me ocurrieron? |
| Puede ejecutarse dos veces o en paralelo (pagos, webhooks, jobs, eventos reintentados) | Hilos reales contra Postgres y un test de **idempotencia**: la misma entrada dos veces produce un solo efecto | ¿Un reintento duplica o pierde algo? |
| Es asíncrono (evento, listener, notificación) | Awaitility esperando por el **propio** id de evento | ¿El efecto ocurrió, sin depender de otros tests? |
| Es lógica de dominio de facturación | PIT (umbral 90%): ya NO corre en el CI; correrlo en local antes de mergear cambios de plata (`cd backend && ./mvnw -P mutation test-compile org.pitest:pitest-maven:mutationCoverage`), con el semáforo de CI | Si alguien rompe esto, ¿algún test se entera? |
| Agrega clases, paquetes o dependencias entre módulos | ArchUnit y Modulith (corren en CI) | ¿La estructura se degrada? |
| Cambia permisos o roles | Matriz rol × endpoint: 403 para cada rol que no corresponde | ¿Un rol puede hacer algo que no debería? |
| Es un flujo crítico del usuario (inscribirse, pagar, aprobar) | Playwright (`e2e/`, solo local) | ¿Un usuario real lo completa en el navegador? |
| Cambia la forma de una respuesta que consume el front | Contrato OpenAPI (`contracts/openapi.json`, verificado en CI) | ¿El cambio rompe al front sin que nadie se entere? |
| Procesa volumen (corrida mensual, pipeline nocturno) | k6 (`scripts/load-tests.sh`, solo local) | ¿Aguanta miles de alumnos en el tiempo disponible? |

### Dónde corre cada cosa y cómo queda constancia

El repo es público (los runners estándar no cobran minutos; lo que cuesta es el tiempo de espera y el tope de 20 jobs concurrentes), así que en el CI corre: `./mvnw clean verify` (JUnit, Testcontainers, ArchUnit, Modulith) y el front (lint, build, Vitest), cada uno solo si cambió su área. **PIT ya NO corre en el CI** (desde el 14-nov-2026). **PIT, Playwright, k6 y OWASP Dependency-Check corren solo en local**, mientras se programa, con el semáforo de CI.

### PIT en local

PIT ya no corre en el CI ni en workflows aparte (se quitaron el job `mutation` de `ci.yml`, `mutation-full.yml` y `mutation-develop-cold.yml`). El perfil `mutation` del `backend/pom.xml`, su umbral de 90 % sobre los `targetClasses` de dominio puro y `docs/billing/mutation-exclusions.md` siguen vigentes (los vigila `MutationTestingConfigurationTest`). Comando:

`cd backend && ./mvnw -P mutation test-compile org.pitest:pitest-maven:mutationCoverage`

Se recomienda correrlo antes de mergear cambios de plata (dominio puro de `shared/domain` y `billing`), con el semáforo de CI, y matar los sobrevivientes con tests; las exclusiones solo van en `mutation-exclusions.md`. El reporte queda en `backend/target/pit-reports`.

### Qué corre en un push a `develop`

- **Detección de cambios.** `.github/scripts/detect-changes.sh` (con tests en `test_detect_changes.py`) diferencia contra el `headSha` del último push exitoso de `develop` (`gh run list`); si no hay (o `gh` falla, o el commit ya no existe por un force-push) no hay base y corre todo. Backend, frontend y `audit:prod` (solo si cambió `frontend/package-lock.json`) se saltan si el diff no los toca. Un push a `master` siempre corre todo. En PRs el mismo script aplica filtros por rutas: solo frontend no corre backend, solo backend no corre frontend, `docs/`, `*.md` y `perf/seed-large.sql` corren backend (y `docs/api/error-catalog.md`, `docs/context/testing.md` y `AuditAction.java` también frontend) porque hay tests que los leen, y `.github/**`, `contracts/**`, `deploy/**`, poms, `mvnw`, `package.json`, lockfiles o rutas sin clasificar corren todo (detalle en `workflow.md` §7). Los push a `develop` no usan la regla de rutas sin clasificar.
- **Dedupe por árbol.** Si el árbol de `HEAD` coincide con el árbol que verificó el run verde del PR (segundo padre `HEAD^2`, o el PR asociado al commit en un squash; artifact `tested-tree` que sube cada run de PR), se saltan los tests de esa área que el PR sí corrió, el agregador `backend` queda verde con «reusado del PR #N» y el baseline de tiempos se hereda de los `shard-reports-*` del run del PR. Si el árbol difiere (por ejemplo porque `develop` avanzó después del run del PR), o si el push es directo, corre todo. El merge squash también reutiliza cuando el árbol del commit coincide (ver `workflow.md` §7, REUSE). Auditoría: el resumen del run muestra «Reused from PR #N», el árbol y los minutos de cómputo ahorrados. Consecuencia: el grupo `docs` (`ModuleDocumentationTest`), que solo corre en push, no se ejecuta en los merges deduplicados.
- **Concurrencia.** Grupo `ci-<ref>`. `cancel-in-progress` solo en eventos `pull_request`: cada push al PR cancela la corrida anterior. En push a `develop` y `master` NO se cancela: la corrida en curso termina y, con `cancel-in-progress: false`, GitHub deja como máximo UNA corrida pendiente por grupo; si entra otro push, el pendiente más viejo se reemplaza (se cancela) por el más nuevo, y la que ya corre nunca se toca. La cola no crece sin límite (1 corriendo + 1 pendiente) y `develop` completa corridas enteras en vez de quedar siempre cancelado. El run pendiente que sobrevive diferencia contra el último push verde, así que cubre también los cambios del pendiente reemplazado. El baseline de tiempos lo publica el run que termina.
- **Caches.** `~/.m2/repository` y `~/.m2/wrapper` bajo una sola clave `maven-<os>-<hash del pom>`: todos los jobs la restauran (`actions/cache/restore`), solo el shard 0 de un push a `develop` la guarda. La distribución de Maven que baja `mvnw` tiene su propia caché (`~/.m2/wrapper`, clave por el hash de `maven-wrapper.properties`) y un paso previo que corre `./mvnw -v` con hasta 4 intentos y espera creciente (acción `.github/actions/prefetch-maven-wrapper`), porque la caché grande no se vuelve a guardar cuando cambia solo el wrapper y el `wget` del runner falla de forma intermitente. `TESTCONTAINERS_RYUK_DISABLED=true` en todo el workflow y `postgres:16-alpine` se baja en segundo plano al empezar cada shard (Ryuk no se baja: está desactivado).
- **Frontend.** `npm ci --no-audit --no-fund --prefer-offline`; Vitest en 3 shards (`frontend-tests (1)`, `(2)` y `(3)`, `--shard=N/3`) en paralelo con `frontend-checks` (audita si cambió el lockfile, lint y build); el job `frontend` solo agrega los resultados de todos los shards.

En local, para el dominio de billing, alcanza con compilar y correr los tests focalizados; PIT se corre solo en local (`cd backend && ./mvnw -P mutation test-compile org.pitest:pitest-maven:mutationCoverage`, con el semáforo de CI); se recomienda antes de mergear cambios de plata.

Las herramientas que siguen siendo locales (Playwright, k6, Dependency-Check) se anotan en [`docs/testing/local-test-log.md`](../testing/local-test-log.md): fecha, PR, commit, área, herramienta, comando y resultado. Antes de modificar un área, buscá ahí qué herramientas pesadas la cubren y volvé a correrlas.

### Qué clases ejecuta `./mvnw clean verify`

El plugin surefire del `pom.xml` declara `<includes>` explícitos: `Test*`, `*Test`, `*Tests`, `*TestCase` (los defaults), más `*IT` (integración con Testcontainers) y `*Properties` (jqwik). Una clase de test con otro sufijo **no corre** ni en local ni en GitHub, sin avisar. `SurefireDiscoversEveryTestClassTest` escanea `src/test/java` y falla si una clase con `@Test`/`@Property` no matchea esos includes; al nombrar una clase nueva, usá uno de esos sufijos. PIT sigue excluyendo el grupo `integration`.

### Auditoría de dependencias (solo local)

Responde: ¿alguna librería empaquetada tiene un CVE publicado? Corre cuando un PR agrega o sube una dependencia, y antes de cada release.

- **Backend (OWASP Dependency-Check):** desde `backend/`, con el semáforo de CI: `zsh -ic './mvnw -P dependency-check org.owasp:dependency-check-maven:check'`. Falla con CVSS >= 7. La clave del NVD vive solo en el entorno de quien corre (`NVD_API_KEY` exportada en `~/.zshrc`; el `zsh -ic` la hereda). Nunca se escribe en el repo, en logs ni en reportes, y no hay secret en GitHub. Reporte en `backend/target/dependency-check-report.html` y `.json`. La primera corrida baja el NVD (decenas de minutos); después usa `~/.m2/repository/org/owasp/dependency-check-data`.
- **Supresiones:** `backend/dependency-check-suppressions.xml`. Cada `<suppress>` lleva `until="AAAA-MM-DDZ"` (máximo 90 días) y un `<notes>` con el motivo y el link al CVE. Ninguna sin `until`.
- **Front:** `npm run audit:prod` (`npm audit --omit=dev --audit-level=high`, bloqueante al adoptarse) y `npm run audit:all` (incluye devDependencies, informativo). `audit:prod` corre en el job `frontend` del CI de GitHub (queda en verde desde Q11b); `audit:all` y Dependency-Check no están en el CI.
- Anotar cada corrida en `docs/testing/local-test-log.md`.

### Paso 3: un test que nunca falló no prueba nada

Todo test de una regla crítica se ve fallar al menos una vez: romper el código o corromper el dato a propósito y comprobar que se pone rojo; recién después se arregla. PIT lo automatiza para el dominio puro, pero no cubre los tests de integración: ahí se hace a mano (por ejemplo, un test que corrompe `unallocated_credit_amount` y exige que `BillingInvariantChecker` falle).

## Backend (ya establecido, verificado contra el repo real)

**No se mockea la base de datos.** Todo test que toca un repository corre contra
Postgres real vía Testcontainers (`AbstractIntegrationTest`, `@SpringBootTest`,
`@ActiveProfiles("test")`, `@Transactional` para rollback automático entre tests).
Esto aplica incluso a los tests que se llaman `*ServiceTest` — no son unit tests
con mocks de repository, son tests de integración con nombre de service. Es una
decisión deliberada: un mock de repository nunca detecta un problema real de
constraint, cascada o query — solo Postgres real lo hace.

**Excepción real**: lógica pura sin dependencia externa (`JwtService`,
validadores, cálculos) sí tiene unit test puro sin Spring — ver `JwtServiceTest`.
La regla para decidir: si la clase no toca un repository ni el contexto de
Spring, unit test puro; si lo toca, integración con `AbstractIntegrationTest`.

**Controllers**: `@AutoConfigureMockMvc` + `MockMvc`, mismo `AbstractIntegrationTest`
como base — un test de controller verifica el contrato HTTP completo (status,
JSON, headers) contra la app real levantada, no contra el service mockeado.

**Convención de nombres de test**: en inglés, describe el escenario + el resultado
esperado en un solo identificador camelCase, ej.
`putMeUpdatesOnlyOwnPersonAndNeverDni`, `getMeWithoutAuthReturns401OrForbidden`.
No `test1`. No se renombran retroactivamente tests viejos en castellano salvo
pedido explícito.

Correr todo: `./mvnw clean verify` desde `backend/`. Necesita Docker corriendo (Testcontainers
levanta Postgres) — ver [docs/context/debugging.md](debugging.md) si Docker no
está arriba.

## Reporte de tiempos y pirámide de tests

El CI del backend corre en 8 shards balanceados por tiempo (`.github/scripts/test-shards.py`). No hay presupuesto de tiempo: ningún límite por clase, por `@SlowTest` ni por shard hace fallar el CI (se eliminaron el 13-nov-2026, a pedido de Gabriel, después de cuatro rojos por tiempos al borde sin bug real). Los tiempos se miden y se reportan, nada más.

**Lo único que bloquea es el tope de contextos de Spring distintos en toda la corrida (32)**, que no es una regla de tiempo: lo hace cumplir `test-report.py aggregate` (parámetro `--max-contexts`), en el job `test-report`, solo en pushes (en un PR es una advertencia). Subirlo es una decisión de producto que va en un PR aparte, con motivo.

Las reglas ArchUnit sobre los tests (`TestSuiteRulesTest`) no cambian: sin violaciones nuevas.

### La pirámide de tests

1. **Base, la gran mayoría: tests de dominio puros.** Policies, value objects, cálculos y reglas se testean sin Spring, sin base y sin mocks de infraestructura (JUnit + AssertJ, jqwik donde haya propiedades). Corren en milisegundos. ArchUnit impide que las clases de test de paquetes `..domain..` y `..policy..` usen `@SpringBootTest` o extiendan `AbstractIntegrationTest`.
2. **Medio: tests de integración solo para persistencia e integración real.** Queries, constraints, transacciones, eventos entre módulos, endpoints. Extienden `AbstractIntegrationTest` (Postgres real, aislamiento por clase con `TestDatabaseIsolation`). No repitas ahí lo que ya cubre un test de dominio.
3. **Punta: escenarios largos con `@SlowTest`.** Los que recorren meses simulados, concurrencia o varias etapas del pipeline son lentos. Se marcan con `@SlowTest(reason = "...")` (`com.red_escuela.backend.testsupport.SlowTest`, que lleva `@Tag("slow")`). El motivo es obligatorio y tiene que explicar por qué no se puede partir en tests más chicos. Aparecen listados en el reporte de cada PR; es solo una etiqueta informativa, no tiene un límite de tiempo.

### Tiers de tests: PR y nightly

El tier se elige con la propiedad `test.exploration` (`pr` por defecto, `nightly`): `./mvnw test -Dtest.exploration=nightly`. Surefire la pasa a los forks y el perfil `exploration-nightly` del `pom.xml` sube los intentos de jqwik. Un valor desconocido falla en vez de caer en `pr`.

| | Tier `pr` (cada PR y push) | Tier `nightly` (corrida nocturna y release) |
|---|---|---|
| Secuencias aleatorias (`CurrentAccountAllocationCommandSequencesIT`, `CancellationPropertiesIT`, `CreditNoteCommandSequencesIT`, `LateFeeCorrectionSequencesIT`) | 5 / 5 / 5 / 1, semilla fija | 50 / 40 / 40 / 6, semilla rotativa |
| `LateFeeRandomScenariosIT` | 1 escenario (semilla 3, con gracia) | 10 escenarios |
| jqwik (`@Property`) | 200 intentos (`jqwik.tries.default`), semillas fijas del propio test | 1000 intentos, mismas semillas |
| Tests `@NightlyTest` | se saltean | corren |

- **Cómo se lee el tier en un test:** `ExplorationTier.sequences(prCount, nightlyCount)` y `ExplorationTier.seed(owner, fixedSeed)` (`testsupport/ExplorationTier.java`). En nightly la semilla sale del reloj y se **loguea** (`Exploration seed of <test> in tier nightly: <n>`); para reproducir una falla: `-Dtest.exploration=nightly -Dtest.exploration.seed=<n>`.
- **jqwik:** no pongas `tries =` en `@Property`; el valor sale de `jqwik.tries.default` (200 en `src/test/resources/junit-platform.properties`, 1000 en nightly). jqwik no tiene semilla global: la semilla fija sigue en el `@Property` y por eso en nightly se rota solo en las secuencias propias. PIT conserva 1000 intentos (`jvmArgs` del perfil `mutation`) hasta medir qué mutantes se pierden con menos.
- **`@NightlyTest(reason = "...")`** (`testsupport/NightlyTest.java`, lleva `@Tag("nightly")`) marca tests de volumen o performance (400 facturas vencidas, 24 meses de datos). Se deshabilita solo con `ExecutionCondition`, sin depender de `excludedGroups`, así que ningún workflow puede ejecutarlos por error. Úsalo solo en tests que no llevan ningún `@Tag("D-xxx")` exclusivo (ver regla R5).
- **Grupos que el CI corre solo cuando corresponde** (`detect-changes.sh` decide, `ci.yml` los excluye con `-Dtest.excludedGroups`):

| Grupo | Tests | PR contra `develop` | Push a `develop` | PR/push a `master` | Nightly |
|---|---|---|---|---|---|
| `migration` | los 19 tests `*Migration*` | solo si el diff toca `db/migration/**`, un test `*Migrat*`, `backend/pom.xml`, `scripts/` o `.github/` | siempre | siempre | siempre |
| `docs` | `ModuleDocumentationTest` | nunca | nunca | siempre | siempre |

  Cuando el push a `develop` reutiliza los tests de un PR verde (mismo árbol) y ese PR se saltó `migration`, el job `backend-extra-tests` corre solo ese grupo. El registro `tested-tree.json` del PR guarda qué grupos corrió; un registro sin esos campos cuenta como «no corrió».
- **Nightly (`nightly-tests.yml`):** corre la suite completa en 8 shards con `-Dtest.exploration=nightly -Dtest.excludedGroups=none` (migration, docs y tests `@NightlyTest` incluidos). Se saltea si `develop` no cambió desde la última corrida verde. `schedule` solo corre desde la rama por defecto: hasta el próximo release se dispara a mano con `workflow_dispatch`.
- **Benchmarks de complejidad (E32-H):** el job `complexity-benchmarks` de `nightly-tests.yml` corre `AlgorithmicComplexityBenchmarkTest` con `-Dperf.benchmark=true -Dperf.benchmark.runs=25 -Dperf.benchmark.warmups=5` (sin esas propiedades el test queda deshabilitado y el CI de PR no lo corre). `.github/scripts/complexity-benchmark-summary.py` publica los factores 10x y 100x en el resumen del job y como artefacto, y falla solo si un salto de x10 en el tamaño supera x25 en un benchmark que debe ser lineal (nunca por tiempo absoluto; saltos con base menor a 0,05 ms se ignoran como ruido de JIT; B5 es cuadrático por diseño y solo informa). Hasta el 2026-12-23 (`ENFORCE_FROM` de `complexity-benchmark-summary.py`, única fuente; hasta entonces el job no bloquea `record`, DC-46) solo informa. Un benchmark nuevo se suma a `EXPECTED_BENCHMARKS` del script. Detalle y lectura de los resultados: `perf/complexity-report.md`.
- **Regla R5 (`BillingDecisionCoverageTest`):** cada decisión D-xxx vigente implementada o parcial necesita **al menos un test del tier PR**, es decir, con su `@Tag("D-xxx")`, sin `@NightlyTest`, sin `@Tag("nightly")`, sin `@Tag("migration")` y sin `@Disabled`. Si movés el único test de una decisión a nightly, el build falla con `R5 D-xxx ... sin test del tier PR`. Agregá un test liviano de PR en vez de saltear la regla.

### Reglas para no pagar contextos y esperas de más

- **Reutilizá la configuración compartida de mocks.** Cada combinación distinta de `@MockitoBean`/`@MockBean`/`@TestPropertySource`/`@ActiveProfiles` crea un contexto de Spring nuevo (varios segundos de arranque). Si tu test solo necesita mockear el envío de mails o el validador de Google, anotalo con `@SharedMockBeans` (`testsupport/SharedMockBeans.java`): mockea `EmailService` y `GoogleIdTokenService`, y todos los tests que lo usen comparten contexto. Para espiar servicios usá `@SharedSpyBeans` (`testsupport/SharedSpyBeans.java`) y `@Autowired` del bean (es el spy); para propiedades distintas (rate limit bajo, API docs apagada, actuator) `@SharedPropertyOverrides`. Ambos resetean después de cada test (`MockReset.AFTER`): quien cambia el comportamiento de un spy/mock lo restaura solo, y si el tipo falta en la anotación se agrega ahí en vez de declarar un `@MockitoBean`/`@MockitoSpyBean` por clase. Si hace falta un mock común más, se agrega a esa anotación, no se declara de nuevo en cada clase.
- **No uses `Thread.sleep`.** Usá Awaitility (`await().atMost(...).until(...)`). ArchUnit lo bloquea.
- **No uses `@DirtiesContext`.** Tira el contexto cacheado y obliga a recrearlo. Si un test deja estado, limpialo en un `@AfterEach` o usá `TestDatabaseIsolation`.
- **Acotá los procesos globales.** La detección de facturas vencidas y el barrido de mora (`InvoiceOverdueSweepService`), el barrido de cumplimiento (`EnrollmentBillingComplianceSweepService`), la emisión mensual (`MonthlyInstallmentIssuanceJob`), el vencimiento de solicitudes de autorización (`ExpireAuthorizationRequestsJob`), la activación de versiones de configuración (`ActivateDueConfigurationVersionsJob`) y el reenvío de eventos (`EventPublicationResubmissionJob`) recorren toda la base. En un test nuevo, no llames a esos jobs: invocá el caso de uso o el paso que recibe ids explícitos (la cuenta, la factura, la inscripción de tu escenario). ArchUnit lo detecta por llamada directa a esos métodos, con una lista de excepciones legadas que solo puede achicarse. Lo que ArchUnit **no** puede verificar es una llamada indirecta (un helper que invoca el job por reflexión o vía un bean intermedio): ahí manda esta regla y la revisión del PR.

### Listas de excepciones legadas

Las reglas de `TestSuiteRulesTest` usan `FreezingArchRule`, igual que las de `ArchitectureTest`: las violaciones existentes viven en `backend/src/test/resources/archunit-frozen/` y **solo pueden achicarse**. Si arreglás una, el archivo no se actualiza solo (`allowStoreUpdates=false`): borrá la línea a mano en el mismo PR. Nunca agregues líneas para tapar una violación nueva; corregí el test.

**Congelado en CI.** El CI corre con `-Darchunit.freeze.store.default.allowStoreUpdate=false` (la propiedad se llama `allowStoreUpdate`, sin "s"; la `allowStoreUpdates` de `archunit.properties` no existe para ArchUnit y se ignora). Con esa flag, el CI falla si una regla congelada tiene una clave nueva (cambió su lista de paquetes o su `because`, o es una regla nueva) o si el almacén tiene líneas de violaciones ya corregidas. Para regenerar el almacén en local, corré el test **sin** la flag (`./mvnw test -Dtest=<Clase>`): ArchUnit crea las entradas nuevas en `archunit-frozen/` y `stored.rules`; commiteá esos archivos, borrá las líneas obsoletas a mano y revisá en el diff que solo aparezca lo esperado. Para probar como el CI, agregá la flag al comando.

### Cómo leer el reporte del PR

El job `test-report` publica un comentario en el PR (se actualiza en cada push, no se duplica) y el mismo contenido en el resumen del job:

- **Tiempo de pared y suma de tests**, con la diferencia contra la última corrida de `develop` que publicó mediciones.
- **Contextos de Spring distintos** (unión entre shards) contra el tope de 32, con su diferencia.
- **Top 5 de clases más lentas tocadas por el PR** (o del total si el PR no toca clases de test), con su tiempo en `develop`.
- **Clases `@SlowTest`** con su tiempo y motivo.

Los tiempos para repartir clases entre shards no se editan a mano: cada push a `develop` suma sus medidas de surefire al historial de las últimas 8 corridas (`samples.json`, dentro del artifact `test-baseline`) y publica el promedio por clase como `timings.txt`. Una sola corrida es ruidosa: el costo de arrancar cada contexto de Spring lo paga la primera clase del shard que lo usa, así que cambia de clase cuando cambia el reparto. Por eso el reparto solo usa el baseline si tiene al menos 3 corridas de historial; si no (artifact viejo, sin historial, corrupto o con forma inesperada, o ausente) cae al `.github/test-shards/timings.txt` versionado, que es el promedio de 7 corridas. Las clases nuevas sin medición pesan el promedio de las medidas.

### Correr tests focalizados en local: `backend/dev-test`

```bash
backend/dev-test PolicyEvaluationTest,QualityRulesTest        # clases (una sola invocación de Maven)
backend/dev-test com.red_escuela.backend.billing.catalog      # todo un paquete de tests
backend/dev-test --changed                                    # tests tocados + homónimos (XTest/XTests/XIT) de las clases de producción tocadas
```

Arma una única invocación `./mvnw -o test -Dtest=… -Dsurefire.failIfNoSpecifiedTests=false -Darchunit.freeze.store.default.allowStoreUpdate=false`, toma el semáforo `~/.claude/epica18/ci-slot.sh` si existe y lo suelta al salir (también ante error o Ctrl-C). `--changed` compara contra `origin/develop` y el working tree, y solo sugiere: sumá a mano `architecture/` y lo que tu cambio afecte aunque no tenga archivo homónimo. Reglas: siempre `-o`, sin `clean` ni `test-compile` previo, una sola invocación por tanda. Un archivo `.java` cuyo nombre no coincide con su clase hace que Maven recompile todos los tests en cada corrida; `SourceFileNameMatchesTypeTest` lo impide.

### CI de PR: reintento de flaky

En eventos `pull_request` los shards corren con `-Dsurefire.rerunFailingTestsCount=1` (en `push` y nightly no). Un test que falla y pasa en el reintento no rompe el shard, pero el reporte del PR lo lista como flaky (`flakyFailure`/`flakyError` del XML de surefire): estabilizalo, no lo ignores.

### Reproducir una falla de un shard en local

Cada fallo de CI dice en qué shard ocurrió (`backend-tests (N)`). Para correr exactamente las mismas clases, con el mismo algoritmo y los mismos tiempos que la CI:

```bash
python3 .github/scripts/test-shards.py list 2     # clases del shard 2 (de 8)
python3 .github/scripts/test-shards.py run 2      # las corre desde backend/ con ./mvnw test
```

`run` toma el semáforo de CI (`~/.claude/epica18/ci-slot.sh acquire shard-2`) y lo libera al terminar, también si falla; si ese script no existe en la máquina, corre sin él. El reparto usa el `timings.txt` versionado: la CI usa el medido en la última corrida de `develop`, así que si difiere mucho puede variar la composición. Para reproducir con el reparto exacto, bajá el artifact `test-baseline` de esa corrida y corré `python3 .github/scripts/test-shards.py use <carpeta>` (reescribe `timings.txt`; no lo commitees).

### Qué hacer si falla el tope de contextos o ArchUnit

| Falla | Qué hacer |
|---|---|
| Más de 32 contextos | Mirá el reporte: tu clase nueva trajo una combinación de mocks/propiedades propia. Pasala a `@SharedMockBeans` o alineá sus propiedades con un contexto existente. |
| ArchUnit en tests | Leé el mensaje: sleep → Awaitility; `@DirtiesContext` → limpiar estado; `@SpringBootTest` en `domain`/`policy` → test puro; job global → caso de uso con ids. |

**Arranque en frío.** `testsupport/SharedInfrastructureWarmUp` (un `LauncherSessionListener` registrado en `META-INF/services`) inicializa Postgres (Testcontainers), las migraciones de Flyway y el snapshot de `TestDatabaseIsolation` al abrir la sesión de JUnit, antes de que arranque cualquier clase. Solo actúa con la variable `CI` definida (GitHub Actions la define); en local no cambia nada.

Para armar el reporte en local: `python3 .github/scripts/test-report.py aggregate --shards DIR --out DIR` sobre carpetas con `reports/`, `contexts.txt` y `meta.json` por shard. Los contextos de una corrida quedan en `backend/target/spring-contexts/contexts.txt` (los escribe `SpringContextCensusListener`, una línea por configuración distinta).

### Cobertura con JaCoCo

Mide líneas y ramas reales del backend (no reemplaza a PIT, que solo cubre dominio puro). **No hay umbral todavía**: nada falla por cobertura; es un termómetro para ubicar casos de uso sin ejercitar.

- **Cómo se genera**: perfil Maven `coverage` (`./mvnw -Pcoverage test ...`); agrega el agente de JaCoCo a surefire y escribe `backend/target/jacoco.exec` y `backend/target/site/jacoco/jacoco.{xml,csv}`. Sin el perfil el build no cambia. Se excluyen `BackendApplication`, `config/**` y los `dto/**`; los métodos generados por Lombok y los records ya los filtra JaCoCo.
- **Dónde se ve en CI**: es opt-in: solo corre en los PR que lleven la etiqueta `coverage` (en una medición local el agente sumó ~50 % al reloj de los tests, así que no va en cada PR ni en cada push; en esos runs el presupuesto de tiempo de shards y clases queda en advertencia). Para medir la rama base, abrir un PR con la etiqueta. Cada shard sube `jacoco-exec-N`; el job `coverage-report` los une (`-Pcoverage-merge`), publica el artifact `jacoco-report` (HTML, XML, CSV) y escribe en el resumen del run la cobertura de los `*Service` bajo `usecase` por módulo y por clase.
- **En local**: `python3 .github/scripts/coverage-usecase-summary.py backend/target/site/jacoco/jacoco.csv --classes` imprime la misma tabla de un reporte local (con un subconjunto de tests, "nunca ejecutado" solo significa que ese subconjunto no lo toca).
- **Cómo leerlo**: "never executed" = ninguna línea del servicio corrió en ningún test; cobertura alta no garantiza aserciones (para eso está PIT/mutación en dominio).

## Frontend (Vitest + RTL + MSW, instalado desde la Fase 1)

Guardas de movimiento y foco: `frontend/src/theme/motionGuards.test.js`. Cada regla lleva su lista `exceptions` (archivos con deuda) y su `ceiling`. Las listas solo pueden achicarse: al sacar un archivo se baja el `ceiling` de esa regla en el mismo commit; el test falla si una lista supera su `ceiling`, si un archivo listado ya cumple o si aparece un incumplimiento nuevo.

Stack propuesto: **Vitest** (nativo de Vite, mismo config/transform que el build,
sin duplicar setup) + **React Testing Library** (testea comportamiento visible al
usuario, no detalles de implementación) + **MSW (Mock Service Worker)** para
interceptar `fetch` a nivel de red, no mockear `apiFetch` ni los hooks.

Tres niveles, elegidos con cuidado por qué cubre cada uno — no todo necesita los
tres:

1. **Unit test** — funciones puras sin React (formatters, `apiFetch` en
   aislamiento con MSW simulando responses reales incluyendo 401/429/error
   vacío). Ejemplo obligatorio: `apiFetch` reintenta refresh una vez en 401 y
   after eso dispara `AuthError` — es lógica con bordes reales, no trivial.
2. **Component test** — un componente con lógica propia (validación, estados de
   error, disabled durante submit) renderizado con RTL, sin red real (MSW
   mockea el endpoint que ese componente llama). Ejemplo: `Login.jsx` — usuario
   vacío no envía, credenciales inválidas muestra el mensaje correcto, 429
   muestra el mensaje distinto.
3. **Integration test (selectivo, no todo)** — varios componentes reales
   montados juntos con `AuthProvider` + `MemoryRouter` reales, MSW mockeando
   solo el backend. Se reserva para **flujos que si se rompen, rompen algo caro
   de notar tarde**: login end-to-end con redirect por rol, `ProtectedRoute`
   bloqueando un rol no autorizado, persistencia de sesión al recargar. No se
   escribe un integration test por cada pantalla — se eligen los 3-6 flujos más
   críticos del roadmap (login, inscripción a materias, carga de notas/asistencia,
   aprobación de ciclo, facturación) y se los blinda ahí.

**Qué NO se re-testea en el frontend**: reglas de negocio que el backend ya
verifica exhaustivamente (ej. que no se puede exceder el cupo de una comisión) —
esas viven y se testean en el backend. El frontend testea que **la pantalla haga
la llamada correcta y reaccione bien a la respuesta**, no que reimplemente la
regla de negocio en el test.

**E2E real contra navegador (Playwright)**: carpeta `e2e/` en la raíz, con su propio
`package.json`. `scripts/system-tests.sh [args de playwright]` toma el semáforo, elige
puertos libres (`E2E_BACKEND_PORT` / `E2E_FRONTEND_PORT` los pisan), levanta el backend de
sistema (`backend/src/test/.../testsupport/system/SystemTestApplication`, con
`./mvnw spring-boot:test-run`: Postgres de Testcontainers, las 5 cuentas `.demo` con
`Test1234` y dos cuotas abiertas para `alumno.demo`) y el build de producción del front
(`vite preview`), y corre Chromium. Requiere Docker Desktop arriba. Etiquetas: `@smoke`
(login y ruteo por rol, sesión) y `@flow` (flujos de dinero). Corre solo en local, nunca
en Actions.

### Guardas con deuda por rebanada (E36-D2)

`frontend/src/theme/sliceDebtGuards.test.js` escanea las fuentes de `src/` (sin `components/`, `theme/`, `test/`, `mocks/`, tests ni billing, DC-01) con siete reglas: `noHandWrittenPageHeading` (`<h1>` a mano en vez de `PageContainer title`), `noHandMadeNoticeBox` (`bg-*-bg` con `rounded` en vez de `Notice`), `noTailwindTextScale` (`text-xs/sm/base/lg/xl/2xl/3xl` en vez de `text-size-*`), `noSubFloorTextSize` (`text-size-10/10-5/11/11-5`, bajo el piso de 12 px de DC-21), `dataTableNeedsEmptyState`, `noDataTableScrollOrTableLayout` e `noDirectUiTableImport` (`ui/table` directa sin versión móvil).

La deuda vive en un JSON por rebanada, `frontend/src/theme/guardDebt/<F1|F2|F3|G|H|I>.json` (más `E.json` para el inicio por rol y `J.json` para lo que no tenía dueño), con la forma `{ "<regla>": ["/src/ruta/Archivo.jsx"] }`. Cada rebanada edita solo su JSON, así no chocan al mergear. El test falla si:

- un archivo rompe una regla y ningún JSON lo declara (código nuevo y rebanadas posteriores quedan protegidos);
- un archivo declarado ya no rompe la regla (hay que sacarlo del JSON: la deuda solo se achica);
- un archivo figura en dos JSON;
- la suma de archivos declarados de una regla supera su `ceiling` en el test (subirlo es una decisión visible en la revisión).

Cada rebanada corrige sus pantallas y, en el mismo PR, borra esas rutas de su JSON. Para agregar una regla: detector + `ceiling` en `RULES`, un test del detector con fixture que viole a propósito y la deuda inicial repartida por JSON.

Reglas que NO se automatizaron (falsos positivos altos o necesitan juicio visual) y quedan en el checklist del `ux-advisor`: fila clickeable con el patrón de `frontend.md`, estado vacío con `EmptyState` en vez de texto suelto, `StatusPill` en vez de spans con color, targets táctiles de 44 px, un solo control por función (regla 1 de `ux-usabilidad`), justificación de un `mobileLayout` distinto de `cards`, y estados cargando/error/sin permiso/sin resultados.

### Modo MSW de navegador (desarrollo sin backend y capturas)

`cd frontend && npm run dev:mock` (equivale a `VITE_ENABLE_MSW=true vite`) levanta la app con los handlers de `src/test/mocks/` corriendo en un Service Worker de MSW, sin backend. La sesión es simulada: `/auth/refresh` y `/me` responden según el rol elegido con `?mockRole=director|subdirector|administrativo|preceptor|docente|alumno|platformadmin (o VITE_MOCK_ROLE)` (sin parámetro se reusa el último rol guardado en `localStorage.mockRole`; por defecto `director`). Ejemplo: `http://localhost:5173/?role=alumno`. Los GET sin handler devuelven `[]`.

- Código en `frontend/src/mocks/` (`mockRoles.js` perfiles por rol, `browserHandlers.js`, `enableBrowserMocking.js`); `main.jsx` lo carga con import dinámico solo si `VITE_ENABLE_MSW === 'true'`, así que un `build` normal no incluye msw ni `mockServiceWorker.js` (verificar con `grep -ril mockServiceWorker dist`).
- `mockServiceWorker.js` no está en `public/`: un plugin de `vite.config.js` lo sirve en dev y lo emite en `dist/` solo con el flag (sirve también `VITE_ENABLE_MSW=true npm run build && npm run preview`; con el flag no se registra el SW de la PWA).
- Para capturas con Playwright: abrir la URL con `?role=...` y `localStorage.tema = 'light' | 'dark'`; esperar a que cargue el shell (la primera carga en frío de Vite tarda).
- Nuevos fixtures para una pantalla: agregar el handler en `src/test/mocks/handlers.js` (lo comparten tests y modo navegador), no uno aparte.

### Matriz offline de la PWA

Cada estado de la PWA tiene al menos un test e2e o unitario; la tabla es la fuente y `frontend/src/pwa/offlineMatrix.test.js` falla si una referencia deja de existir. Los e2e (`e2e/specs/offline/`, config `e2e/playwright.offline.config.js`) usan Chromium con service worker real contra el build de producción y la API mockeada con `page.route`: no necesitan backend ni Docker. Son lentos (build + varios segundos por caso), así que **no corren en cada PR**: corren en el job `pwa-offline-e2e` del workflow nocturno (`nightly-tests.yml`) y a mano con `cd e2e && npm run test:offline` (`E2E_CHROMIUM_PATH` apunta a un Chromium ya instalado si la versión de Playwright no coincide).

| Estado | Qué se verifica | Tests |
|---|---|---|
| Online | Sin avisos de conexión ni de versión, pantalla sana | `e2e/specs/offline/pwa-offline-matrix.spec.js` › `onlineSessionShowsNoOfflineBanner`; `frontend/src/pwa/SystemBar.test.jsx` › `keepsAnEmptyPoliteStatusRegionInTheDomWhileOnline` |
| Offline | Aviso, shell servida por el service worker en arranque en frío, perfil guardado, datos cifrados | `e2e/specs/offline/pwa-offline-matrix.spec.js` › `losingTheConnectionShowsTheOfflineBannerAndKeepsTheShell`; `e2e/specs/offline/pwa-offline-matrix.spec.js` › `coldStartOfflineServesTheShellFromTheServiceWorker`; `frontend/src/pwa/SystemBar.test.jsx` › `showsTheOfflineMessageOnlyWhileOffline`; `frontend/src/context/AuthContext.test.jsx` › `storedProfileIsExposedWhilePendingAndDoesNotEnableAuthenticatedCalls`; `frontend/src/api/offlinePersistence.test.js` › `rawIndexedDbValuesContainNoPlaintextAndNoBase64` |
| Red lenta | El login termina con respuestas lentas; reintentos y circuito abierto | `e2e/specs/offline/pwa-offline-matrix.spec.js` › `slowNetworkStillCompletesTheLogin`; `frontend/src/api/client.retry.test.jsx` › `retries network errors and reports a clear message at the end`; `frontend/src/api/client.retry.test.jsx` › `opens the circuit after repeated transient failures and fails fast with a clear message` |
| Reanudación | Vuelve la conexión sin recargar: se quita el aviso, se resetea el circuito, se vuelve a pedir `/me` y la pantalla se recupera; chequeo de versión al volver al primer plano | `e2e/specs/offline/pwa-offline-matrix.spec.js` › `resumingTheConnectionClearsTheOfflineBannerAndRestoresTheSession`; `frontend/src/pwa/useOnlineStatus.test.jsx` › `reflectsOnlineAndOfflineEvents`; `frontend/src/context/AuthContext.test.jsx` › `realProfileReplacesTheStoredOneWhenTheNetworkReturns`; `e2e/specs/offline/pwa-offline-matrix.spec.js` › `resumingTheConnectionLoadsTheProfileAgainWithoutReloading`; `frontend/src/context/AuthContext.test.jsx` › `leavesOfflineSessionModeBeforeLoadingTheProfile`; `frontend/src/context/AuthContext.test.jsx` › `resumingTheConnectionResetsTheCircuitsBeforeRestoring`; `frontend/src/routes/lazyPage.test.jsx` › `loadsThePageAfterTheBoundaryResetsFollowingAFailedChunk`; `frontend/src/pwa/updateChecks.test.js` › `checksWhenTheAppReturnsToTheForeground` |
| Versión nueva | Se ofrece la actualización, no se activa sola y recarga al aplicarla | `e2e/specs/offline/pwa-offline-matrix.spec.js` › `aNewWorkerVersionOffersTheUpdateAndReloadsWhenApplied`; `frontend/src/pwa/registerServiceWorker.test.js` › `doesNotActivateTheWaitingWorkerUntilTheUserApplies`; `frontend/src/pwa/registerServiceWorker.test.js` › `reloadsOnlyAfterAnAppliedUpdateTakesControl`; `frontend/src/pwa/SystemBar.test.jsx` › `offersTheUpdateAndAppliesItOnClick` |
| Sesión vencida estando offline | Offline no cierra la sesión; al volver con el refresh rechazado se purga y se va al login | `e2e/specs/offline/pwa-offline-matrix.spec.js` › `anExpiredSessionDiscoveredAfterBeingOfflineSendsTheUserToLogin`; `frontend/src/context/AuthContext.test.jsx` › `rejectedRefreshPurgesTheStoredProfile`; `frontend/src/routes/AppRouter.test.jsx` › `showsTheOfflineStateInsteadOfLoginWhenTheStoredSessionCannotBeRefreshed` |

## QA de contrato HTTP — dos herramientas, dos propósitos distintos

Los tests de JUnit/Vitest verifican que el CÓDIGO se comporta como el código
espera — no necesariamente que el CONTRATO HTTP real (status code exacto, body
vacío en errores, endpoint público vs. protegido) sea el correcto, ni que un
flujo de varios pasos siga siendo consistente cuando se lo corre sin el
paraguas de una transacción de test. Encontramos esto de forma muy concreta en
Épica 7 Fase 2: un test JUnit `@Transactional` a nivel de clase daba falso
positivo en una aserción de rol otorgado, porque toda la prueba corría en una
única transacción — nunca hubo un commit real de por medio.

### Qué capa cubre qué — regla para no testear lo mismo dos veces

Dos capas pueden pegarle al mismo endpoint: el `*ServiceTest` de integración y un
test de controller con MockMvc. **Cada caso va en una sola.**

| Lo que quiero verificar | Dónde va |
|---|---|
| Que la **regla de negocio** sea correcta (invariantes, cálculos, transiciones de estado, qué pasa con un dato borde) | `*ServiceTest` — integración con Postgres real |
| Que el **contrato HTTP** sea correcto: status code exacto, forma del JSON, público vs. protegido, autorización por rol | Test de controller con MockMvc |

Desde el 14-nov-2026 las pruebas de extremo a extremo HTTP con Karate ya no forman
parte del repo (se eliminó la suite completa): los IT con MockMvc cubren los endpoints.
Los flujos de varios pasos encadenando respuestas reales se verifican a mano con Bruno
y, en el navegador, con Playwright (solo local).

**[Bruno](https://www.usebruno.com/)** (`qa/bruno/`) es para **explorar a
mano** — CLI (`bru`, `npm install -g @usebruno/cli`) o GUI
(`brew install --cask bruno`) contra un backend real corriendo. Sirve para
investigar un bug interactivamente, probar algo puntual sin escribir código,
o que alguien no-técnico corra un caso reproducible. **No corre en CI.**

### Bruno — exploración manual

Un request por caso de prueba (no un request por endpoint), en
`qa/bruno/<Dominio>/`, con `docs{}` explicando el criterio de aceptación y
`tests{}` afirmando el status code exacto. Secuencias multi-paso van en
subcarpetas `Caso de uso - <flujo>/` (`seq:` numerado).

**Correr contra una base descartable, nunca la de desarrollo persistente**
(evita dejar instituciones/carreras/alumnos de prueba mezclados con datos
reales — la mayoría de las entidades no tienen endpoint de borrado):
```bash
docker compose -f docker-compose.qa.yml up -d   # Postgres descartable, puerto 5433
DB_URL=jdbc:postgresql://localhost:5433/agustina_bermejo mvn spring-boot:run -Dspring-boot.run.profiles=local
bru run qa/bruno -r --env Local
docker compose -f docker-compose.qa.yml down    # tira todo, sin dejar rastro
```
**Cuidado con el rate limiter**: correr la colección completa varias veces
seguidas en poco tiempo agota el bucket de `/auth/login`/`/auth/register`
(capacidad 10-20/min, compartida en memoria para todo el proceso) y produce
`429` en cascada que no son bugs reales.

### Cuándo escribir casos nuevos

Cualquier endpoint nuevo o tocado en una fase, con su happy path + los bordes
reales del dominio (no solo "campo faltante" genérico — pensar como QA senior:
¿qué pasa si mando un id que pertenece a otra entidad? ¿un duplicado por una
vía que el código no valida explícito pero que un constraint de DB sí
rechaza? ¿el status code de "sin sesión" es el mismo en todos los endpoints
protegidos?) — en MockMvc (o el `*ServiceTest`) y en Bruno. Ver
`qa/bruno/BACKFILL.md` para el estado de cobertura sobre los endpoints
existentes.

### Inconsistencias o limitaciones reales encontradas durante el QA

Si el backfill de un endpoint revela un comportamiento real del backend que
no es lo que "debería" ser (un status code inconsistente con el resto del
sistema, un endpoint que falta para poder armar una feature de frontend,
una semántica de update que no permite lo que parece que debería permitir)
pero **no** es un bug bloqueante para el PR en curso, no se documenta solo
en el PR ni en `BACKFILL.md` — se agrega también como entrada nueva en
[Deuda técnica y gaps de QA](~/Documentos%20No%20SYNC/Obsidian-vault/agustina-bermejo-app/Roadmap%20frontend/Deuda%20técnica%20y%20gaps%20de%20QA.md)
(vault de Obsidian, linkeado desde `Roadmap frontend/Indice.md`) — para que
quede visible en el roadmap y no se pierda en el historial de PRs.

## Contrato OpenAPI (lado backend)

- `contracts/openapi.json` es la instantánea del spec generado por springdoc desde los controllers reales. `OpenApiSnapshotTest` falla si el código cambia el spec sin regenerarlo.
- Regenerar: `cd backend && ./mvnw test -Dtest=OpenApiSnapshotTest#generatedSpecMatchesCommittedSnapshot -Dopenapi.update=true`, y revisar el diff de `contracts/openapi.json` en el PR.
- Cambios incompatibles contra otro spec: `scripts/oasdiff-breaking.sh <base.json> <nuevo.json>` (descarga oasdiff 1.33.0 de la release oficial de GitHub y verifica el sha256 de `checksums.txt`). El CI lo corre en cada PR contra el `contracts/openapi.json` de la rama base; se saltea con la etiqueta `contract-break-approved`.
- Prueba reproducible de que el control detecta un campo borrado: `scripts/oasdiff-probe.sh`.
- `/v3/api-docs` solo existe con `springdoc.api-docs.enabled=true` (perfiles `local` y `test`); en producción la propiedad es `false` y no hay Swagger UI.
- Los componentes de un `record` de respuesta son `required` salvo `Optional` o `@Nullable`; las clases con Lombok no reciben ese tratamiento.

## Línea base de llamadas HTTP por pantalla (perf/e31)

Mide con Chromium headless (4G y CPU x4) cuántas peticiones, duplicadas, niveles de cascada y errores tiene cada pantalla de cada rol, y las compara contra `perf/e31/baseline.json`. Solo mide e informa; no corrige pantallas. Corre solo en local, con el stack de `perf/README.md` (seed grande): no corre en la CI de los PR. `cd perf/e31 && npm run measure && npm run compare` (sale 1 si alguna pantalla empeora); `npm test` prueba los scripts sin navegador, incluida la cobertura contra las rutas del front. Una mejora intencional se fija con `npm run compare:update`. Detalle en `perf/e31/README.md`.

## Antes de dar una tarea por terminada

El CI de GitHub corre `./mvnw clean verify` (backend) y `npm run lint`, `npm run build`,
`npm run test` (frontend). Esa misma verificación se corre en local **antes de abrir el
PR**, ver [workflow.md](workflow.md), sección "CI local".


**Si el comportamiento depende de una variable de entorno que el runner setea
distinto que tu máquina, corré la suite local con esa variable forzada al valor del
runner.** Correr "los mismos comandos" no es correr el mismo entorno. Caso real: la
Fase 5.0 (zona horaria) pasó en local y falló en CI porque la máquina de desarrollo
está en horario de Argentina y el runner en `Etc/UTC` — la verificación correcta era
`TZ=UTC ./mvnw clean verify`. Lo mismo aplicaría a locale o a cualquier default de la
JVM que dependa del host.

**Hay diferencias de entorno que forzar una variable NO cubre, y ahí la defensa es
cómo se escribe la aserción.** Dos casos reales:

- **Precisión del reloj.** `LocalDateTime.now()` da microsegundos en macOS y
  nanosegundos en el runner de Linux, y Postgres guarda `timestamp` con precisión
  de microsegundos. Un test que compara un `LocalDateTime` en memoria contra el
  mismo valor leído de la base pasa en una máquina y falla en la otra. Al persistir
  un instante y compararlo: truncar a `ChronoUnit.MICROS` —la precisión que la base
  guarda de verdad— o comparar dos lecturas de la base entre sí.
- **Unicidad "probabilística".** Un código generado con `System.nanoTime() % N`
  choca o no según la suerte y según cuántas filas acumuló la base compartida de
  la suite. Rompió el CI dos veces con `uk_subject_code`. Para datos con constraint
  de unicidad, usar un contador de proceso —`TestSubjectCodes.next()`— que garantice
  unicidad por construcción, no un random con espacio chico.

En los dos casos el CI local corrido entero y en verde **no puede** atrapar la falla:
no es un comando que falte correr, es una aserción mal escrita.

Si tocaste backend: `./mvnw clean verify` en verde. Si tocaste frontend: `npm run test`
en verde + `npm run build` sin errores (ver [docs/context/frontend.md](frontend.md)
para dónde va cada tipo de componente/hook nuevo, así el test queda en el lugar
correcto). Si el cambio toca un flujo de la lista de integration tests críticos
de arriba, ese test específico se corre y se muestra el resultado, no se asume.

## Checklist de QA obligatorio al cerrar una fase

Antes de pedir el merge de un PR que cierra una fase del roadmap:

1. **Cada endpoint nuevo o tocado tiene su carpeta/requests en `qa/bruno/`**
   (ver arriba) — happy path + casos borde +, si aplica, un "Caso de uso -
   ..." de punta a punta con verificación de estado real (no asumido).
2. **`bru run` de esa carpeta, en verde, contra el backend local real** —
   no alcanza con que los tests de JUnit/Vitest pasen; hay que confirmar el
   contrato HTTP real (status code exacto, body vacío o no en errores,
   público vs. protegido) corriendo contra el servidor real, sin el
   paraguas de una transacción de test.
3. **Reporte de QA de la fase** — nota nueva en Obsidian,
   `QA - <nombre de la fase>.md`, en la carpeta de esa fase, linkeada desde
   su spec técnica. Tabla por endpoint: caso probado → cómo se probó →
   resultado. Sección explícita de gaps (qué NO se probó y por qué) — no
   dar a entender cobertura total si no la hay.
4. **Todo bug real encontrado en el camino** (no solo en el endpoint que se
   estaba construyendo — un bug preexistente que aparece mientras se prueba
   se corrige ahí mismo si el alcance es chico, o se documenta como hallazgo
   explícito si es mayor) queda con: causa raíz, fix, y un caso de prueba
   nuevo (Bruno y/o JUnit/Vitest) que lo hubiera atrapado — explicando por
   qué la cobertura existente no lo atrapaba.
5. **`./mvnw clean verify` completo** (no solo los tests del área tocada) — un fix
   de alcance amplio (ej. un `@ExceptionHandler` nuevo) puede tener efectos
   secundarios en código no relacionado; correr toda la suite es la única
   forma de confirmarlo, no asumirlo.

**Carga HTTP (k6)**: carpeta `load/` con `q15a.js` y `scripts/load-tests.sh [args de k6]`
(requiere `k6` y Docker arriba). El script toma el semáforo, elige un puerto libre, levanta
`testsupport/system/LoadTestApplication` (Postgres de Testcontainers, las cuentas `.demo` y
un seed volumétrico: alumnos con matrícula y cuotas, 10 docentes con una comisión de 40
alumnos y un administrativo), espera a que el seed publique las sesiones ya firmadas en
`backend/target/load-test-sessions.json` (así el rate limit de login no interviene) y corre
tres escenarios a la vez: alumnos mirando y subiendo comprobantes (C2), staff con listados
de comprobantes y facturas (C4) y docentes con el roster. El código de salida de k6 es el
del script: 99 si algún umbral se cruza. Volúmenes y umbrales se pisan por variable de
entorno: `LOAD_TEST_STUDENTS`, `LOAD_TEST_TEACHERS`, `LOAD_TEST_ROSTER_SIZE`,
`LOAD_TEST_INVOICES_PER_STUDENT`, `LOAD_DURATION`, `LOAD_STUDENT_VUS`, `LOAD_STAFF_VUS`,
`LOAD_TEACHER_VUS`, `LOAD_THINK_TIME_SECONDS`, `THRESHOLD_ERROR_RATE`,
`THRESHOLD_READ_P95_MS`, `THRESHOLD_READ_P99_MS`, `THRESHOLD_UPLOAD_P95_MS`,
`THRESHOLD_ROSTER_P95_MS`, `THRESHOLD_STAFF_LIST_P95_MS`. Los defaults son los de la spec
(Q15). Pendiente: C1 (cupo) y C3 (contención de cuenta) con verificación SQL posterior, y
el delta de deadlocks.
