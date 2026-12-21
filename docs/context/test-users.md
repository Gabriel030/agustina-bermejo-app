# Usuarios de prueba y casos de uso

> Verificado: 2026-10-31, commit `cd1ede80`.

Credenciales **solo de desarrollo local** (nunca prod/staging). El campo de login acepta username o email. Frontend en `http://localhost:5173`, backend en `http://localhost:8080`.

## 1. Cuentas demo (una por rol)

| Rol | Username | Email | Landing tras login |
|---|---|---|---|
| Alumno | `alumno.demo` | `alumno.demo@demo.local` | `/alumno/inicio` |
| Docente | `docente.demo` | `docente.demo@demo.local` | `/docente/inicio` |
| Preceptor | `preceptor.demo` | `preceptor.demo@demo.local` | `/preceptor/inicio` |
| Preceptor (solo cursos) | `preceptor2.demo` | `preceptor2.demo@demo.local` | `/preceptor/inicio` |
| Administrativo | `administrativo.demo` | `administrativo.demo@demo.local` | `/administrativo/inicio` |
| Subdirector | `subdirector.demo` | `subdirector.demo@demo.local` | `/subdirector/inicio` |
| Director | `director.demo` | `director.demo@demo.local` | `/director/inicio` |

**Contraseña según el entorno** (ambas son válidas, en bases distintas):

| Entorno | Contraseña | Por qué |
|---|---|---|
| Base creada por `LocalSeedRunner` (perfil `local`, base nueva) | `Test1234` | `LocalSeedRunner.java:23` |
| Base local de desarrollo del usuario (`agustina_bermejo`, ya existente) | `Demo1234!` | hash reseteado a mano, ver Obsidian `Usuarios de prueba.md` |

Si una no funciona, probar la otra. Para uniformar en una base existente, el comando de reseteo está en la nota de Obsidian `Usuarios de prueba.md` (ubicación en [specs.md](specs.md)); en tests JUnit las credenciales viven en `karate-config.js` y en cada test.

Arranque local: `JWT_SECRET="dev-secret-local-solo-para-pruebas" SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run` (ver [debugging.md](debugging.md)) y `npm --prefix frontend run dev`.

## 2. Datos que tiene cada cuenta

- Las cuentas del seeder son **solo `Person` + rol**: sin `Student`/`Instructor` ni datos académicos. Login, layout y ruteo por rol funcionan; las pantallas que dependen de datos propios (mis carreras, pagos, comisiones del docente) salen vacías con `alumno.demo` y `docente.demo`.
- **Alumnos con datos más completos** (existen en la base local del usuario, contraseñas desconocidas): `agustin.torres`, `camila.rodriguez`, `mateo.lopez`, `sofia.herrera`, `nicolas.fernandez`. No hace falta loguearse con ellos: se ven desde el padrón como `preceptor.demo`/`administrativo.demo`/`director.demo`.
- **Alumno nuevo con flujo real:** `/registrarse` crea una persona con `Student` confirmado, sin rol hasta la primera inscripción (sirve para probar catálogo e inscripción). Alta de prospecto: `alumno/nuevo` como Preceptor o Administrativo, y verificación de email en `GET /verify-email`.
- **Con perfil `local,demo`** hay alumnos y docente con datos académicos y clave conocida: ver 2a.

## 2a. Seed educativo demo (perfil `local,demo`)

Con `SPRING_PROFILES_ACTIVE=local,demo` el arranque deja datos educativos reales además de las 5 cuentas (clave `Test1234`). Corre una sola vez (idempotente) y el seed de sistema (E2E, perfil solo `local`) no lo incluye. `DemoLearnerAccountsSeeder` (identity) crea los alumnos y el perfil de docente; `DemoEducationalSeedRunner` (config) arma la estructura llamando a la API HTTP real con las cuentas demo.

| Usuario | Sirve para | Datos |
|---|---|---|
| `alumno.demo` | Alumno regular: Mis carreras, notas, asistencia, plan de estudios | Inscripto a "Tecnicatura en Gestión Cultural (Demo)" y a 2 de sus 3 comisiones, 4 clases con 2 inasistencias (una con comprobante enviado por el alumno, pendiente de aprobación) y un parcial con nota 7. La comisión de Políticas Culturales tiene tope de ausentismo del 25 % (el único dato con `/attendance/risk` calculable) |
| `alumno.egreso.demo` | Egreso: solicitar, verificar deuda (administrativo), aprobar (director) | Inscripto a "Tecnicatura en Producción Escénica (Demo)", cursada completa de su única materia, por eso ya es elegible y el sistema le generó la solicitud de egreso en estado REQUESTED |
| `alumno.cursos.demo` | Mis cursos con módulos | Inscripto a "Taller de Fotografía Digital (Demo)" con 3 módulos: 2 aprobados y 1 pendiente |
| `alumno.inscripcion.demo`, `alumno.cupo.demo`, `alumno.notas.demo` | Cuentas de los E2E de inscripción y notas (`e2e/specs/demo`): sin inscripciones propias, cada test les crea una carrera y comisión nueva por API | Sin datos; no usarlas a mano |
| `docente.demo` | Tomar asistencia, configurar evaluación, cargar notas | Titular (LEAD) de 6 comisiones: 4 de carreras y 2 de cursos, las primeras que crea el seed educativo (con el seed completo, las demás las dictan los docentes que crea `POST /staff`, ver 2d); ya tiene perfil de docente |
| `docente2.demo` | Segundo instructor del demo para los E2E (`e2e/specs/demo/grades.spec.js`): sirve de titular de una comisión donde `docente.demo` queda fuera | Solo perfil de docente; sin comisiones propias; no usarla a mano |
| `preceptor.demo` | Aprobar o rechazar la justificación pendiente, oferta académica | Ve en `/attendance/justifications` la justificación de `alumno.demo` |
| `administrativo.demo` | Aprobar o rechazar la justificación pendiente, verificar deuda de egreso, crear la estructura académica | Bandeja `/administrativo/solicitudes-de-asistencia` con 1 justificación |
| `director.demo` | Aprobaciones de dirección | Ciclo "Ciclo lectivo 2026 (Demo)" con inscripción abierta |

Los horarios de las comisiones son texto libre (`schedule`), no franjas con aula.

Con el rate limit por defecto, el seed demo recibe 429 y tarda varios minutos; subiendo `auth.rate-limit.*` y `app.rate-limit.*` por argumentos de arranque el seed completo tarda unos 95 s. Receta en [debugging.md](debugging.md), sección «Seed demo con rate limit».

Además, el módulo `demo` (V2-13a) siembra por HTTP alumnos con login `nombre.apellido` / `Test1234` (ej. `lucia.gomez`), con rol ALUMNO y un DNI único de 8 dígitos (desde 40100001, en el orden del seed), inscriptos a comisiones de primer año con asistencia de las últimas clases y notas de parcial en cuatro perfiles (excelente, regular, desaprobado, parcial pendiente). `docente.demo` es titular de las 3 comisiones de primer año de la primera carrera del seed; el resto lo reparte `DemoTeachingLoadSeedStep` entre los docentes creados por `POST /staff`. Los otros docentes creados por `POST /staff` tienen usuario = DNI y no tienen clave conocida: para probar como docente usar solo `docente.demo`.

## 2c. Seed de facturación de carreras demo (perfil `demo`, dataset `full`, facturación completa)

Lo siembra `DemoProgramBillingSeedStep` (orden 70) con dos carreras propias, **Tecnicatura Superior en Logística y Transporte** (cohortes que abren en el 1.er cuatrimestre: `A-2025`, `A-2026`) y **Tecnicatura Superior en Seguridad e Higiene** (cohortes del 2.º cuatrimestre: `B-2025`, `B-2026`). Recorre mes a mes con `DemoClock` de feb-2025 a dic-2026 usando la API real; no toca las carreras del seed académico. Las contraseñas están en la sección 1.

| Usuario | Cohorte | Escenario que ilustra |
|---|---|---|
| `martin.olivera` | A-2025 | Al día: 20 cuotas pagas (2025 y 2026) y las dos matrículas pagas |
| `romina.cabral` | A-2025 | Mora desde jul-2026, bloqueada por deuda al anotarse a materias (E46) |
| `gonzalo.ferrari` | A-2025 | Mora desde jul-2026 con habilitación por excepción (anotación a materia y mesa) |
| `paula.nunez` | A-2025 | Beca del 40 % en las 20 cuotas |
| `ivan.sosa` | A-2025 | Baja a mitad de año (jun-2026): sin cuotas futuras |
| `tamara.molina` | B-2025 | Descuento de ingreso del 50 % sobre la matrícula (cohorte de 2.º cuatrimestre) |
| `federico.luna` | B-2025 | Paga con comprobantes de transferencia aprobados |
| `micaela.ortiz` | B-2025 | Comprobante rechazado y luego pago en efectivo |
| `esteban.rojas` | B-2025 → B-2026 | Cambio de cohorte: baja en B-2025 y nueva inscripción en B-2026 |
| `dario.quiroga` | A-2026 | Matrícula impaga y cuotas vencidas; descuento de promoción de cohorte |
| `noelia.paz` | A-2026 | Matrícula exenta; descuento de promoción de cohorte |
| `camila.rios` | A-2026 | Cursa 2026 sin descuentos, al día |
| `lisandro.vera` | A-2026 | Comprobante pendiente de revisión (cuota en `PAYMENT_UNDER_REVIEW`) |
| `julieta.ibarra` | B-2026 | Pago de más: saldo a favor |
| `ramiro.cardozo` | B-2026 | Cohorte de 2.º cuatrimestre con descuento de ingreso, al día |

Los avisos de cobranza (por vencer y vencidas) quedan en `notification_delivery` por la corrida nocturna.

## 2d. Datos de demo para comparar con los lienzos (perfil `local,demo`, dataset `full`)

Los siembran `DemoCrmSeedStep` (orden 80), `DemoCommunicationsSeedStep` (90), `DemoTeachingLoadSeedStep` (100) y `DemoLearnerInstallmentsParticipant` (se engancha a la línea de tiempo de facturación de carreras). Todo por la API real o por SQL de demo; nada en migraciones.

| Pantalla / rol | Cuenta | Datos |
|---|---|---|
| Alumno: Pagos | `alumno.demo` | Cuotas mensuales de Gestión Cultural: de marzo a agosto 2026 pagas, las siguientes vencidas |
| Alumno: Reuniones informativas | `alumno.demo` | Inscripto a 2 reuniones (una online, una presencial); hay una cuarta sin inscripción y una cancelada |
| Preceptor: Solicitudes de ingreso | `preceptor.demo` | Solicitudes pendientes y una rechazada con motivo; interesados con contactos y tareas (una vencida por interesado) |
| Preceptor/Administrativo: CRM | `preceptor.demo`, `administrativo.demo` | 16 interesados como el lienzo: 13 activos (3 nuevos, 3 contactados, 3 en reunión, 2 en documentación y 2 con solicitud) repartidos entre `administrativo.demo` (6), `preceptor.demo` (3) y sin responsable (4), más 3 perdidos con motivo |
| Docente: Mis comisiones | `docente.demo` | 6 comisiones, con dos avisos (uno urgente) en la primera |
| Administrativo/Director: Oleadas | `administrativo.demo`, `director.demo` | Una oleada en curso y otra en borrador sobre dos lotes de ingresantes (`ingresanteN.demo`, sin contraseña hasta activar) |
| Administrativo/Director: Comunicaciones | `administrativo.demo` | Un envío confirmado, uno cancelado y uno en borrador; 3 novedades (2 publicadas) |
| Director: Presupuesto de descuentos | `director.demo` | 4 presupuestos del 3.er y 4.º trimestre 2026 con reservas, consumos, liberaciones y una excepción |
| Subdirector | `subdirector.demo` | Clave `Test1234`, mismo acceso que Administrativo más la grilla de permisos |

## 2b. Seed de sistema (E2E)

`SystemTestApplication` (solo `src/test`, nunca en el jar) levanta el backend con Postgres de Testcontainers nuevo en cada arranque: las 5 cuentas `.demo` con `Test1234` (vía `LocalSeedRunner`), más un `Student` para `alumno.demo` con dos cuotas administrativas abiertas de ARS 80.000. Se usa desde `scripts/system-tests.sh`.

## 2c. Seed demo de facturación de cursos (perfil `local,demo`, módulo de facturación en FULL)

El paso `DemoCourseBillingSeedStep` (dataset `full`) crea tres cursos propios, la mora (gracia 5 días, 0,5 % diario, recargo activo) y viaja en el tiempo con `DemoClock` para emitir y cobrar las cuotas de los últimos cuatro meses por los mismos endpoints que usa la UI. Los alumnos se loguean con su `username` y la clave común del seed demo; para mirar sus cuentas usar `administrativo.demo` o `director.demo` en `/administrativo/facturacion`.

| Alumno | Curso | Qué ilustra |
|---|---|---|
| `ramiro.suarez` | Taller de pago único (demo de facturación) | Un solo cobro de ARS 60.000, factura pagada |
| `sofia.sosa` | Curso en cuotas (demo de facturación) | Tres cuotas pagadas y la del mes por vencer |
| `benjamin.romero` | Curso en cuotas | Una cuota vencida con recargo por mora y aviso de cobranza; bloqueado para anotarse a otro curso (regla de Dirección con tope 0) |
| `martina.alvarez` | Curso en cuotas | Igual que el anterior, pero con una habilitación por deuda vigente otorgada por Dirección |
| `tomas.torres` | Curso en cuotas | Beca del 50 % (descuento porcentual) en todas las cuotas |
| `julieta.ruiz` | Curso en cuotas | Descuento de monto fijo (ARS 5.000) por convenio |
| `facundo.ramirez` | Curso en cuotas | Baja del curso: cuota impaga anulada y sin cuotas posteriores |
| `agustina.flores` | Curso en cuotas | Comprobante de transferencia pendiente de revisión |
| `nicolas.acosta` | Curso en cuotas | Comprobante aprobado: cuota del mes pagada |
| `milagros.benitez` | Curso en cuotas | Comprobante rechazado con motivo; la cuota sigue pendiente |
| `lautaro.medina` | Curso con promoción de inscripción (demo de facturación) | Promoción del 20 % obtenida por inscribirse dentro de la ventana |
| `florencia.herrera` | Curso con promoción de inscripción | Se inscribió fuera de la ventana: paga el precio de lista |

Todavía no existen los descuentos por cantidad de materias ni por medio de pago (épica E44, rebanadas A, B y C): por eso el descuento «con y sin aplicar» se ilustra con la promoción de inscripción.

## 3. Casos de uso y con qué usuario probarlos

Rutas reales de `ROLE_CONFIG` (`frontend/src/routes/roleConfig.js`) y `FEATURE_ROUTES` (`frontend/src/routes/featureRoutes.jsx`). "Necesita datos" = la pantalla se ve vacía con la cuenta demo pelada.

| Caso de uso | Usuario | Ruta | Necesita datos |
|---|---|---|---|
| Login, logout, layout y menú por rol | cualquier `.demo` | `/login` | No |
| Recuperar contraseña | cualquiera (email de una `Person`) | `/olvide-mi-contrasena` | No |
| Registro propio | sin cuenta | `/registrarse` | No |
| Ver y editar mi perfil / preferencias de notificación | cualquier `.demo` | `/perfil` | No |
| Modo oscuro / tema | cualquier `.demo` | switch en el header | No |
| Explorar catálogo e inscribirme a carrera o curso | `alumno.demo` o cuenta registrada | `/catalogo` | Carreras/cursos cargados |
| Ver mis solicitudes | `alumno.demo` | `/catalogo?tab=mis-solicitudes` | Solicitudes previas |
| Mis carreras, notas, asistencia, plan de estudios | alumno con `Student` e inscripciones | `/alumno/mis-carreras` | Sí (alumno con datos) |
| Pagos: ver cuotas, pagar por transferencia u online | alumno con inscripciones y facturas | `/alumno/pagos` | Sí |
| Tomar asistencia | `docente.demo` | `/docente/tomar-asistencia` | Comisión asignada |
| Configurar evaluación de una comisión | `docente.demo` | `/docente/mis-comisiones/:sectionId` | Comisión asignada |
| Padrón de alumnos y legajo | `preceptor.demo`, `administrativo.demo`, `director.demo` | `/<rol>/alumnos` | Alumnos cargados |
| Alta de alumno (wizard), confirmar prospecto | `preceptor.demo`, `administrativo.demo` | `/<rol>/alumnos/nuevo` | No |
| Oferta académica: carreras, cursos, calendario, nuevo ciclo | `preceptor.demo` | `/preceptor/oferta-academica` | Estructura académica |
| Mesas de examen | `preceptor.demo` | `/preceptor/mesas-de-examen` | Mesas/alumnos |
| Gestión de personal (altas, bajas, reset de contraseña) | `administrativo.demo`, `director.demo` | `/<rol>/personal` | No |
| Facturación: cuotas, comprobantes, estados | `administrativo.demo` | `/administrativo/facturacion` | Facturas generadas |
| Solicitudes de asistencia | `administrativo.demo` | `/administrativo/solicitudes-de-asistencia` | Solicitudes |
| Aprobaciones: configuración de evaluación, egresos, excepciones | `director.demo` | `/director/aprobaciones` | Trámites pendientes |
| Esquemas de evaluación | `director.demo` | `/director/esquemas-evaluacion` | No |
| Resumen financiero y morosos | `director.demo` | `/director/financiero` | Facturas |

Convención: al agregar una pantalla o flujo nuevo, sumar su fila acá (usuario, ruta, datos necesarios).
