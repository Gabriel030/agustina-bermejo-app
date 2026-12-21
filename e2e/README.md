# E2E (Playwright)

Dos configuraciones, cada una con su propio backend de sistema (Postgres de Testcontainers nuevo en cada arranque; requiere Docker):

| Config | Backend | Specs | Comando |
|---|---|---|---|
| `playwright.config.js` | `SystemTestApplication`: 5 cuentas `.demo` + 2 cuotas abiertas de `alumno.demo` | `specs/smoke`, `specs/flows` | `scripts/system-tests.sh` |
| `playwright.demo.config.js` | `DemoSystemTestApplication`: perfil `local,demo` (seed educativo demo: carrera, ciclo, comisiones, alumnos con asistencia) | `specs/demo` | `scripts/system-tests.sh --config playwright.demo.config.js` |

`scripts/system-tests.sh` toma el semáforo de Maven, elige puertos libres, instala dependencias y corre Chromium. Para iterar con servidores ya levantados: `E2E_REUSE_SERVERS=1 npx playwright test --config playwright.demo.config.js` (backend en `E2E_BACKEND_PORT`, default 8090, y `vite preview` en `E2E_FRONTEND_PORT`, default 4173).

`specs/demo/crm.spec.js` recorre el CRM con `administrativo.demo` y `director.demo` (Resumen, Tablero, Interesados, Mis tareas, Contactos y Presupuesto) sobre los interesados, tareas, contactos y topes que siembra `DemoCrmSeedStep`, y espera a que el seed termine antes de empezar. Las cuentas del seed no tienen aceptados los avisos institucionales: el spec los acepta por API antes de navegar.

## Verificación de correo del autoservicio

`specs/flows/self-service-email-verification.spec.js` recorre registro, enlace de verificación, reserva (DC-70) y el «Reenviar enlace» del personal con su espera de 10 minutos. El backend de sistema reemplaza el envío de correo por un buzón en archivo (`E2E_MAIL_OUTBOX`) y publica la conexión a Postgres en `E2E_DATABASE_FILE`; el escenario del personal deja sin verificar a un inscripto con `psql`, que tiene que estar en el PATH. Con un Chromium ya instalado: `E2E_CHROMIUM_PATH=/ruta/chromium`.

## Datos y repetibilidad

El seed demo es idempotente y los specs de `specs/demo` no dependen de su estado: cada test crea sus propios datos por API (por ejemplo `fixtures/attendance.js` registra una inasistencia nueva con una fecha de clase única) y puede correrse varias veces contra el mismo backend.

Los specs de inscripción y notas usan las cuentas `alumno.inscripcion.demo`, `alumno.cupo.demo` y `alumno.notas.demo` (seed demo, sin datos propios): cada test crea una carrera, materia y comisión nuevas por API (`fixtures/academic.js`), da de baja las inscripciones vigentes de la cuenta y la matricula en la carrera nueva. El spec de inscripción corre en serie porque comparte cuentas.

## CI

No hay job de E2E en el workflow. Cómo sería: un job con Docker, `node 20`, JDK 21 y `scripts/system-tests.sh --config playwright.demo.config.js` (el flujo de asistencia tarda ~25 s, inscripción, notas y riesgo de asistencia 3 a 10 s cada uno; el arranque en frío del backend demo y el build del front suman ~3 a 4 min en una máquina cargada), con `retries: 1` (ya activo con `CI`) y el reporte HTML (`playwright-report/`) como artefacto.

## Matriz offline de la PWA

`playwright.offline.config.js` corre `specs/offline` solo contra el build del front (`vite preview`) con la API mockeada: sin backend ni Docker. Comando: `npm run test:offline` (puerto `E2E_FRONTEND_PORT`, default 4174; `E2E_CHROMIUM_PATH` para usar un Chromium ya instalado). Corre en el job `pwa-offline-e2e` del nightly, no en cada PR. La matriz completa y su vínculo con los tests unitarios está en `docs/context/testing.md`.

## Ingreso con huella

`specs/flows/passkey-login.spec.js` activa una huella desde Mi perfil y entra con ella usando el autenticador virtual de Chromium (CDP `WebAuthn.addVirtualAuthenticator`, en `fixtures/virtualAuthenticator.js`): no hace falta un dispositivo real. Cubre el ingreso sin contraseña, la huella quitada que ya no entra y la verificación fallida que deja la contraseña. `SystemTestApplication` prende las passkeys con `rp-id=localhost` y el origen del front. La prueba en celulares reales y PWA es manual: lista en `docs/deploy/passkeys.md`.
