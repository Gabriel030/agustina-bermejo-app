# Módulos (Spring Modulith)

> Verificado: 2026-10-31, commit `cd1ede80`.

Cada paquete de primer nivel de `com.red_escuela.backend` es un módulo de Spring Modulith 1.4.13. Leer este doc antes de tocar cualquier módulo. Decisión de fondo: [ADR 0002](../adr/0002-patron-de-modulos.md). Los límites se declaran en el `package-info.java` de cada módulo y se verifican con `ModularityTest`.

## Capas

Un módulo solo puede depender de los de capas inferiores y de `shared` (módulo abierto). De abajo hacia arriba:

`shared` < `identity` < `academicstructure` < `enrollment` < `attendance` < `evaluation` < `billing` < `graduation` < `announcement` < `notification`

`academicrecord` es un módulo de composición que puede usar a todos. `dataimport` (importación inicial de datos, Épica 29) es otro módulo de composición: depende de `shared`, `identity` y `platform` (y de los demás a medida que se sumen bloques) y solo escribe historia a través de especialistas `Historical*Recorder` expuestos en la `api` de cada módulo, sin eventos. `analytics` (Épica 15, solo lectura, protegido con `@RequiresModule(RequiresModule.ANALYTICS)`) es otro módulo de composición: depende de `shared`, `identity` y `attendance :: api`, y cada indicador lo lee de un especialista concreto del módulo dueño del dato. `reports` (Épica 51, solo lectura) es otro módulo de composición: depende de `shared`, `identity` y `graduation :: api` (firmantes y logo), arma la plantilla común de exportación (encabezado con logo, filtros y fecha de emisión; pie con los firmantes elegidos por tipo de reporte) y cada reporte nuevo lee del módulo dueño del dato por su `api`. `crm` (Épica 57) es otro módulo de composición: depende solo de `shared` e `identity`, lleva los presupuestos de descuentos por categoría y período con su libro de movimientos (`DiscountBudgetLedger`) y no depende de `billing`; quien necesite consumir saldo lo hace a través del libro, sin que `crm` conozca otros módulos. `approvals` (UI-A2b, solo lectura) es otro módulo de composición: depende de `shared`, `platform :: api` y de la `api` de `graduation`, `academicstructure`, `evaluation`, `enrollment` y `billing`, y suma en `GET /approvals/pending-count` los pendientes que cada módulo cuenta con un especialista `Pending*Counter` de su `api`, respetando el permiso y el módulo apagado de cada listado. `demo` es un módulo de composición distinto: solo carga con el perfil `demo`, depende únicamente de `shared` y siembra la institución de prueba hablando por HTTP con la propia aplicación (cliente en `demo.infrastructure`), sin repositorios ni entidades de otros módulos; así no suma violaciones a la línea base. `config` (seguridad, filtros, scheduler) no tiene restricción de salida. Desde el cierre del hito 1 de E18 (7-dic-2026) no existe ninguna dependencia hacia arriba entre estos módulos y `ModularityTest.introducesNoDependencyOnAHigherLayer` (`UpwardModuleDependencies`, capas de esta lista) hace fallar el build ante cualquiera nueva, sin línea base: una necesidad hacia arriba se resuelve con evento o `*Port`. Los módulos de composición (`academicrecord`, `analytics`, `crm`, `dataimport`, `demo`, `reports`, `config`, `platform`) quedan fuera de esta regla: es un hueco aceptado, cubierto por la línea base y por `cycles.txt` vacío. `chat` (Épica 41) es otro módulo de composición: depende de `shared`, `identity :: api` y `model`, y de la `api` y el `model` de `academicstructure` y `enrollment` solo para saber si un docente o preceptor atiende a un alumno; lleva las conversaciones directas, los mensajes numerados por conversación con clave de idempotencia, el leído y la revisión de una conversación ajena con motivo registrado; se prende por instituto con `FeatureCode.CHAT` (`@RequiresModule(RequiresModule.CHAT)`, apagado responde 404 sin borrar datos) y no lo consume ningún otro módulo. `feedback` (Épica 67) es otro módulo de composición: depende de `shared`, `identity :: api`, `identity :: model`, `platform :: api` y `platform :: model`, guarda en la instalación el feedback que mandan los usuarios (`feedback_submission` y `feedback_attachment`) sin ninguna ruta de lectura para los roles del instituto y no lo consume ningún otro módulo. Lo entrega a la central con `PlatformOutbox` (texto, en la misma transacción del alta) y `PanelBinaryUploader` (imágenes), y en la central registra su `PlatformMessageHandler`, recibe las imágenes con `InstituteCredentialVerifier` y arma la bandeja del `PLATFORM_ADMIN` (`/platform/feedback/**`: lista, detalle, estado, notas, imagen y exportación CSV) leyendo nombre y ambiente de cada instituto por `InstituteDirectory` (`platform :: api`, con `InstituteReference` de `platform :: model`) y auditando con `AuditTrail`; `platform` no conoce a `feedback`. `website` (Épica 79) es otro módulo de composición: depende de `shared`, `identity :: api` y `academicstructure :: api`, emite y revoca las claves de servicio de la web propia (`X-Api-Key`, solo `PLATFORM_ADMIN`, bajo `/platform/website/**`) y le entrega el catálogo publicado en `GET /integrations/web/v1/catalog`, sin datos de personas; `/integrations/**` tiene su propia cadena de seguridad, no se publica a internet y se prende con `FeatureCode.WEBSITE`. `releasenotes` (Épica 73) es otro módulo de composición: depende de `shared` e `identity :: api`, guarda hasta qué release vio cada persona del personal con cada rol (`staff_release_note_seen`) y no lo consume ningún otro módulo; el contenido de las novedades viaja en el build del frontend.

## Qué expone un módulo

Decisión vigente: [ADR 0002](../adr/0002-patron-de-modulos.md) (aceptado 30-oct-2026). Un módulo expone tres paquetes y nada más:

| Interfaz | Contenido | Cómo se declara |
|---|---|---|
| `api` | **especialistas concretos**, sin interfaz, y los records de lectura que devuelven (los `Current*Service` de identity y academicstructure NO están en `api`: viven en `service`, hoy `specialist` en migración, y son colaboradores nombrados de las reglas de controller); única excepción de interfaz: los `*Port` (ver abajo) | `@NamedInterface("api")` en `<modulo>/api/package-info.java` o a nivel de tipo |
| `events` | eventos con ids y valores planos, nunca entidades | `@NamedInterface("events")` en `<modulo>/events/package-info.java` |
| `model` | entidades que otro módulo referencia por relación JPA | `@NamedInterface("model")` a nivel de tipo en la entidad |

Todo lo demás (`usecase`, `service`, `repository`, `entity` no expuestas, `dto`, `policy`, `exception`) es interno. **Los casos de uso no se exponen**: desde afuera solo se llega a los especialistas de `api`. Los métodos públicos de `api` solo reciben y devuelven tipos de `java.*`, records de la propia `api`, tipos `model` y eventos; nunca una entidad no expuesta. En `billing`, `@NamedInterface("api")` queda fuera de `billing.usecase` hasta que V2-02 lo reubique; la API pública de billing es `billing.events`. Los consumidores existentes que todavía llaman a un `*UseCase` o `*Queries` de otro módulo se migran por pasos (ver la sección de migración del ADR).

### Figuras y cadena de llamadas

- **Coordinador** (`*Controller`, `@Scheduled`, listeners, receivers): llama solo a casos de uso de su módulo.
- **Caso de uso** (`XxxUseCase` + `XxxService`): llama solo a especialistas de su módulo. **Nunca a otro caso de uso.**
- **Especialista** (`service/` y los expuestos en `api/`): usa herramientas propias y la `api` de módulos inferiores. No depende de `usecase`.
- **Herramienta** (`repository`, mappers, clientes): nadie más la toca.

La cadena es coordinador -> caso de uso -> especialista -> herramienta, sin saltear escalones ni ir al revés.

### `@Transactional`

Vive en el especialista (incluido el de `..api..`), que es el compositor más externo de las escrituras, y no en el caso de uso (D4 del ADR). La regla tiene ratchet: los casos de uso nuevos no pueden declararlo y los existentes (~100 de 235) quedan congelados y se migran con el tiempo. Cuidado: un caso de uso que orquesta varias escrituras necesita un especialista compositor que abra la transacción, o pierde atomicidad.

Entidades en `model` y motivo (se referencian por relación JPA y cambiarlas por un id exigiría migración): `Person`, `Student` (identity); `Institution`, `Program`, `Course`, `Subject`, `SubjectSection`, `CourseSubjectSection`, `Instructor`, `Term`, `CourseSubject` (academicstructure; además los enums `CurricularTerm`, `InstructorRole` y `RequirementType`, que viven en `academicstructure.domain`, igual que `SectionKind`); `ProgramEnrollment`, `CourseEnrollment`, `SubjectSectionEnrollment`, `CourseSubjectSectionEnrollment` (enrollment). Regla: si la relación se puede cambiar por un id sin migración y sin perder una consulta necesaria, no se expone.

## Comunicación entre módulos

| Mecanismo | Cuándo | Transacción | Ejemplo |
|---|---|---|---|
| Llamada directa a la `api` del inferior | Necesito respuesta o que pase en el mismo momento, hacia abajo en las capas | La misma | el especialista `AttendanceSectionAccessChecker` (attendance) llama a `SectionTeachingFinder` (`academicstructure.api`) |
| Puerto invertido (`*Port`) | El inferior necesita algo del superior, o de billing/notification | La misma | `OutstandingDebtPort` (D-185, ver abajo) |
| Evento síncrono (`@EventListener`) | El inferior no debe conocer al superior y el efecto es atómico | La misma | notificaciones in-app de `notification` ante eventos de negocio |
| Evento async con registro | Efectos secundarios y canales externos | Nueva, tras el commit | emails (se introduce en V2-00c1) |

Hacia arriba y hacia billing y notification se usa evento o puerto invertido; nunca una llamada directa. Un caso de uso nunca llama a un caso de uso de otro módulo (ni del propio). Todo lo que mueve plata o el estado de una inscripción es síncrono. Los eventos llevan ids y valores, nunca entidades JPA.

## Agregar una consulta pública

Ejemplo: `attendance` necesita saber si un docente da una comisión.

1. En el módulo proveedor, crear un especialista **concreto** en `academicstructure.api` (`SectionTeachingFinder`), sin interfaz, que usa su repositorio y devuelve records de lectura de la propia `api`, nunca entidades no expuestas.
2. Anotar el paquete `api` con `@NamedInterface("api")` si todavía no lo está.
3. En el consumidor, un especialista propio (`attendance.specialist.AttendanceSectionAccessChecker`) inyecta `SectionTeachingFinder` y lo llama directo.
4. El caso de uso (`LoadAttendanceUseCase`) llama a `AttendanceSectionAccessChecker`, y `AttendanceController` llama al caso de uso. Cadena: controller -> caso de uso -> especialista propio -> especialista de `api` -> repositorio. Cero interfaces, cero adaptadores. Verificar con `ModularityTest`.

Si la consulta va hacia arriba o hacia billing/notification, no se expone un especialista: se publica un evento o se declara un `*Port` (única interfaz admitida en `api`) que implementa el módulo superior.

### Reglas de ArchUnit que lo hacen cumplir

Cada una entra con `FreezingArchRule` y su test negativo de fixture (como `transactionRuleDetectsATransactionalControllerAndAllowsAService`); entran **congeladas** con las violaciones actuales y se descongelan cuando su cuenta llega a cero. Una violación nueva no se congela: se arregla.

- **R2**: ningún caso de uso depende de otro `*UseCase`.
- **R3**: un especialista (`service`) no depende de `usecase`.
- **R4**: un controller depende solo de casos de uso de su módulo (y DTOs); no de `repository` ni de `service`.
- **R5**: una clase de `api` no depende de `usecase` ni de controllers.
- **R6**: los métodos públicos de `api` no mencionan tipos de `entity` salvo los `model`.
- **R7**: una interfaz en `api` se llama `*Port` y la implementa una clase de otro módulo.
- **R10** (`@Transactional`, D4): los casos de uso nuevos no pueden declararlo; `..api..` se agrega a `TRANSACTION_BOUNDARY_PACKAGES`. Los ~100 existentes quedan congelados (el almacén se re-indexa con ~100 líneas nuevas que son deuda declarada, no violaciones escondidas).

- **R12** (`billingDoesNotDependOnForeignEntitiesOrInternals`): ninguna clase de `billing` depende de entidades JPA, repositorios, especialistas o servicios de otro módulo; billing consume otros módulos por su `api`, ids y valores. Los enums quedan permitidos. Cualquier violación nueva falla: no entra al almacén.

#### Estado de la modularización de billing (E18 B0 a B10)

El almacén de R12 pasó de 147 líneas medidas en B0 a **44** al cierre de B10. Lo que queda es deuda declarada a propósito, y `ModulePatternRulesTest.billingForeignDebtStoreOnlyHoldsTheDeclaredClassesAndNeverGrows` la fija: las clases dueñas de las líneas del almacén tienen que coincidir exactamente con `backend/src/test/resources/billing-declared-foreign-debt.txt` y las líneas no pueden superar 44. Si se cierra deuda, hay que borrar la clase de esa lista; si alguien regenera el almacén para esconder una violación nueva, el test falla.

| Deuda declarada | Líneas | Por qué no se cerró |
|---|---:|---|
| `PaymentPlanSelection.courseEnrollment/programEnrollment` y `ProgramYearBillingTemplate.program/term` (relaciones JPA a entidades ajenas) y sus accesores | 17 | Plata (corrida mensual y plantilla anual). Pasarlas a ids exige doble mapeo o reescribir JPQL; ver B11 |
| `HistoricalProgramCohortRecorder.newTemplate` (`getReference(Program/Term)`) | 2 | Escribe esas mismas relaciones; cae con B11 |
| `SelectPaymentPlanForProgramTransaction.select` (lee `ProgramEnrollment.getStudent/getProgram`) | 4 | Escribe `PaymentPlanSelection`; cae con B11 |
| `BankTransferReceipt.reviewedBy` (`Person`) y la cadena aprobar/rechazar comprobante (entidad, puerto, revisor, finder, 4 casos de uso, respuesta de admin) | 21 | El cambio es mecánico y sin importes, pero cambia la firma de `ApprovePaymentReceiptUseCase` y `RejectPaymentReceiptUseCase`, usadas por unos 30 tests de billing y enrollment. Va en un paquete aparte (B11a) para no mezclar |

Fuera del almacén de R12 y también declarado: el JPQL que nombra entidades ajenas (ArchUnit no lo ve), los enums `ProgramEnrollmentStatus` y `EnrollmentStatus` dentro de `enrollment.entity`, y `billing.api` exponiendo `EnrollmentPaymentStatus` (es de billing).

**B11 (opcional, no antes de probar billing):** las 4 relaciones restantes. La técnica menos invasiva es el doble mapeo (`@Column` que escribe más la relación `insertable=false, updatable=false` para el JPQL), pero la entidad sigue importando el tipo y la relación queda nula en memoria justo después de guardar; eliminarla del todo obliga a reescribir el JPQL con theta-join. Se recomienda no hacerlo: riesgo alto sobre cobros por una ganancia solo nominal.

Ya existentes y sin cambios: R1 (un caso de uso depende solo de su subdominio), R8 (línea base de `ModularityTest`) y R9 (`subdomainsDoNotUseOtherSubdomainRepositories`). Límite: ArchUnit no ve SQL/JPQL nativo que lea tablas de otro módulo.

## Estado de la modularización (frente MOD, 19-dic-2026)

Medida: líneas del almacén de ArchUnit (`backend/src/test/resources/archunit-frozen/`), `cat <archivos> | grep -c .` sin `stored.rules`. Punto de partida: 2.161. Con #2470 (identity) y #2472 (enrollment): **781**, baja de 63,9 % (790 y 63,4 % antes de esos dos PR).

`ModularityTest` corrido en local el 19-dic-2026: 3 de 3 en verde, cero violaciones de módulo; `modulith-baseline/` solo contiene `cycles.txt`, vacío, y no hay entradas sobrantes. Los almacenes solo bajan: se editan borrando las líneas arregladas y siempre se corre con `-Darchunit.freeze.store.default.allowStoreUpdate=false`.

| Regla (almacén) | Líneas | Siguiente paso |
|---|---:|---|
| R4 controllers que llaman a servicio o repositorio | 187 | academicstructure 77, enrollment 48, evaluation 29, billing 29 (plata, al final), identity 0. Orden: lecturas de módulos chicos, luego escrituras sin plata ni notas |
| Ciclos de subpaquetes de billing | 147 | plata, último |
| R1 casos de uso billing | 75 | plata |
| R1 casos de uso announcement, identity, enrollment, attendance, graduation, academicstructure, evaluation | 65, 38, 38, 34, 16, 15, 3 | un PR por módulo |
| Ciclos de subpaquetes (academicstructure, evaluation, enrollment, attendance, announcement) | 25, 12, 12, 8, 8 | un PR por módulo |
| R12 billing hacia entidades ajenas | 23 | deuda declarada, ver arriba |
| Resto (money como número, R2, `*Port`, ROLE_, tests) | 17, 16, 11, 10, 13, 6, 5 | clases legacy, sin urgencia |

Los controllers que escriben notas o importes (`GradeItemController`, `MeExamBoardRegistrationController`, billing) no se tocan sin revisión del dueño.

## Línea base y `ModularityTest`

`ModularityTest` corre `ApplicationModules.detectViolations()` y compara contra `backend/src/test/resources/modulith-baseline/`:

- `<modulo>.txt` por módulo de origen: un mensaje normalizado por línea (sin números de línea).
- Si el módulo de origen o el de destino es `billing` o `enrollment` (los toca el Motor de facturación v2), el archivo guarda líneas `COUNT <destino> <n>` y el test compara cantidad por módulo destino, no texto, hasta que mergee V2-02.
- `cycles.txt`: un par `a<->b` por línea; dos módulos forman par si son mutuamente alcanzables en el grafo de dependencias directas. Vacío desde el cierre del hito 1 de E18 (7-dic-2026): no se admite ningún ciclo entre módulos y el archivo no debe volver a tener líneas.

Leer un fallo:
- `<origen>: <origen> -> <destino> went from X to Y`: agregaste accesos a tipos no públicos de `<destino>`. Usar su API pública en lugar de agregar líneas a la línea base.
- `<origen>: Module '...' depends on non-exposed type T within module '...'`: `T` no es público; usar un use case, un evento o exponerlo vía API.
- `cycles: new dependency cycle between a<->b`: apareció una dependencia circular nueva.
- Entradas sobrantes: el test pasa y las imprime por stderr; el PR que elimina violaciones tiene que borrarlas o bajarlas regenerando con `./mvnw -f backend/pom.xml test -Dtest=ModularityTest -DargLine=-Dmodulith.baseline.update=true`.

## Inversión de dependencia: enrollment consulta a billing (D-185)

El estado de cobranza de la inscripción vive en billing, pero billing está por encima de enrollment en las capas y ya depende de él (billing -> enrollment). Si enrollment llamara a billing se formaría un ciclo. Se resuelve con un puerto:

1. enrollment declara en su `api` un puerto (sufijo `Port`, la única interfaz admitida en `api`) con nombre de dominio, por ejemplo `EnrollmentPaymentEligibilityPort` con `isEligibleToEnroll(studentId)`.
2. billing lo implementa (`billing -> enrollment :: api`, dirección permitida) y Spring lo inyecta donde enrollment lo use.
3. enrollment solo conoce el puerto, nunca un tipo de billing.

Ya existen `EnrollmentDebtGuardPort` y `EnrollmentBillingStandingPort` en `enrollment.api`, implementados por billing (`StudentDebtEnrollmentGuard`, `EnrollmentBillingStandingPortAdapter`); los demás puertos se crean junto con el caso de uso que los necesita. Se verificó que `ModularityTest` no prohíbe el patrón (un puerto en `enrollment.api` implementado por un componente de billing no agrega violaciones).

Deuda a invertir en V2-09 / M3b: hoy hay accesos enrollment -> billing registrados en la línea base (el conteo vigente está en las líneas `COUNT` de `backend/src/test/resources/modulith-baseline/enrollment.txt`; no se copia acá porque cambia con cada PR): el gate de matrícula (`EnrollmentFeeRequirementService`, `GetEnrollmentFeeStatusService`, `GrantEnrollmentFeeExemptionService`), la alta de cohortes y plantillas (`ProgramCohort`, `ProgramYearBillingTemplate`), la emisión de cargos (`ChargeIssuer`) y los comprobantes (`PaymentReceipt`, `UploadPaymentReceiptUseCase`). Cada reemplazo por un puerto o un evento debe bajar ese conteo.

## Documentación generada

`ModuleDocumentationTest` escribe por defecto en `backend/target/modulith-docs/` (no ensucia el árbol). Para regenerar lo versionado en `docs/architecture/` (`components.puml`, `module-*.puml`, `module-*.adoc`) correr `./mvnw -f backend/pom.xml test -Dtest=ModuleDocumentationTest -DargLine=-Dmodulith.docs.update=true`. La salida es determinista (aristas ordenadas): si no cambió la arquitectura, no hay diff.


## Glosario de roles (ADR 0007)

| Rol | Carpeta | Nombre | Ejemplo |
|---|---|---|---|
| Coordinador | `controller/` | `XxxController` | `AttendanceController` |
| Caso de uso | `usecase/` | `XxxUseCase` (interfaz, un método) + `XxxService` (implementación, `@UseCase`) + `XxxCommand` | `JustifyAttendanceUseCase` / `JustifyAttendanceService` |
| Especialista interno | `specialist/` (hoy `service/`) | sustantivo de rol: `Finder` (devuelve entidades), `Reader` (devuelve vistas), `Recorder`/`Submitter` (escribe), `Calculator`, `Resolver`, `Loader`, `Checker`, `Exporter` | `AttendanceRiskCalculator` |
| Especialista expuesto | `api/` | mismo vocabulario; los records de lectura terminan en `View` | `StudentAttendanceReader` |
| Puerto | `api/` | interfaz `XxxPort`, solo para dependencia invertida; la implementa otro módulo | `WithdrawalCorrectsLateFeesPort` |
| Adaptador | `specialist/` del módulo superior | `XxxPortAdapter` (implementa un puerto); un cliente de lo externo vive en `infrastructure/` | a definir con el primer puerto |
| Herramienta | `entity/`, `repository/` | `XxxRepository` | `AttendanceRepository` |
| Regla pura | `policy/` | `XxxPolicy`, sin Spring | `JustificationDeadlinePolicy` |

`Service` es solo la implementación de un caso de uso. `Port` es solo una interfaz invertida. Durante la migración conviven `service/` y `specialist/`; las reglas ArchUnit aceptan ambos.

## Dónde va cada clase nueva

1. ¿Lo pide un actor (HTTP, job) y es el guion de un flujo? Caso de uso en `usecase/`.
2. ¿Es el endpoint? `controller/`.
3. ¿Otro módulo de capa superior lo necesita? Especialista concreto en `api/` con records `*View`; si la dependencia va hacia arriba, evento en `events/` o `*Port` en `api/`.
4. ¿Es una regla pura sin Spring ni repositorio? `policy/`.
5. ¿Es parte de un flujo del propio módulo (leer, escribir, calcular)? Especialista en `specialist/` con sustantivo de rol, nunca `Service`.
6. ¿Es un valor o enum? `domain/`. ¿Un error? `exception/`. ¿Un cliente de lo externo? `infrastructure/`.

## Documentación de paquetes

Cada paquete lleva `package-info.java` con javadoc en castellano y cuatro rótulos: `<b>Qué es</b>`, `<b>Expone</b>`, `<b>No hacer</b>`, `<b>Ejemplo</b>`. El javadoc va antes de la anotación (`@ApplicationModule`, `@NamedInterface`) y Spring Modulith lo ignora. Es la única excepción a "cero comentarios y cero javadoc"; `JavadocOnlyInPackageInfoTest` la hace cumplir. Escritos hoy: `academicrecord`, `announcement`, `attendance`, `platform` y `notification`; el resto se escribe al migrar cada módulo.

## Diagramas de los módulos piloto

`attendance` (flechas hacia otros módulos tomadas de `docs/architecture/module-attendance.puml`):

```mermaid
flowchart LR
    C[controller: AttendanceController] --> U[usecase/record y usecase/changerequest: LoadCourseSectionAttendanceService, RequestAttendanceChangeService]
    U --> S[specialist: AttendanceRiskCalculator, SectionAttendanceRecorder, AttendanceSectionAccessChecker]
    S --> P[policy: AttendanceSameDayCorrectionPolicy]
    S --> R[repository: AttendanceRepository]
    S --> AS[academicstructure.api: SectionTeachingFinder]
    S --> EN[enrollment.api]
    API[attendance.api: StudentAttendanceReader] --> R
    EV[attendance.events] -.publica.-> OT[evaluation, billing, notification]
```

`academicrecord` (solo compone lo que exponen otros módulos):

```mermaid
flowchart LR
    C[controller: MeAcademicRecordController] --> U[usecase: ListMy... Read My...]
    U --> S[specialist: AcademicRecordGradeItemFinder, AcademicRecordAttendanceFinder]
    S --> A1[attendance.api]
    S --> A2[evaluation.api]
    S --> A3[enrollment.api]
```

`announcement` (emite eventos que consume `notification`; lee de los módulos de abajo):

```mermaid
flowchart LR
    C[controller: AnnouncementController, MeAnnouncementController] --> U1[usecase/broadcast: CreateAnnouncementService...]
    C --> U2[usecase/audience: PreviewAudienceService...]
    U1 --> S[specialist: AnnouncementDispatcher, SectionMembershipChecker]
    U2 --> AU[specialist/audience: AudienceSegmentResolver]
    S --> R[repository: AnnouncementRepository]
    S --> OT[academicstructure, enrollment, attendance, evaluation: api]
    S -.publica.-> EV[announcement.events]
    J[specialist: ScheduledAnnouncementDispatchJob] --> S
```

`evaluation` (lo consultan otros módulos por `api`; emite eventos que consume `notification`):

```mermaid
flowchart LR
    C[controller: GradePublicationController, ExamBoardController] --> U[usecase/gradepublication, examboard, gradecorrection, gradegrid, sectionconfig: PublishCourseSectionGradeItemService...]
    U --> S[specialist: SectionGradeItemPublisher, PublishedGradeCorrector, ExamBoardManager]
    S --> P[policy: RegularStudentForFinalExamPolicy]
    S --> R[repository: ExamBoardInstructorRepository]
    S --> OT[academicstructure, enrollment, attendance: api]
    S -.publica.-> EV[evaluation.events]
    API[evaluation.api: GradeItemFinder, GraduationRequestTriggerPort] --> R
    J[specialist: SectionEvaluationConfigReminderJob] --> S
```

`graduation` (usa `evaluation.api` y `billing`; emite eventos que consume `notification`):

```mermaid
flowchart LR
    C[controller: GraduationRequestController, MeCertificateController] --> U[usecase/request: RequestGraduationService...]
    U --> S[specialist: GraduationRequestRegistrar, GraduationRequestApprover, GraduationDebtChecker]
    S --> R[repository: GraduationRequestRepository]
    S --> OT[evaluation, billing, platform: api]
    S -.publica.-> EV[graduation.events]
    TA[specialist: ProgramGraduationRequestTriggerPortAdapter] --> S
    CC[certificate/controller, regular/controller, verification/controller] --> CU[certificate/usecase, regular/usecase, verification/usecase]
    CU --> CS[certificate/specialist, regular/specialist, verification/specialist]
    CS --> CE[certificate/engine: CertificatePdfRenderer]
```

`platform` (lo consultan otros módulos solo por `api`):

```mermaid
flowchart LR
    C[controller: ModulesController, InstituteSettingsController] --> U[usecase/modules, usecase/settings: GetMyModulesService...]
    U --> S[specialist: EffectiveModulesReader, PlatformFeatureChanger]
    S --> R[repository: PlatformFeatureRepository]
    S --> I[infrastructure: FeatureSnapshotHolder]
    API[platform.api: FeatureQuery, BillingModeGate] --> I
    G[guard: ModuleGuard] --> API
```

`notification` (el módulo más alto: consume eventos de todos los demás):

```mermaid
flowchart LR
    EV[events de announcement, attendance, enrollment, billing, graduation...] -.-> L[specialist: *NotificationListener]
    L --> D[domain: XxxNotification, recipients]
    D -.publica.-> DS[specialist: NotificationDispatcher]
    DS --> CH[specialist: InAppNotificationChannel]
    L --> DE[delivery/specialist: NotificationDeliveryEnqueuer]
    DE --> J[delivery/specialist: EmailDeliveryDispatchJob]
    C[controller: MeNotificationController] --> IB[specialist: NotificationInboxManager]
    CH --> R[repository: NotificationRepository]
```
