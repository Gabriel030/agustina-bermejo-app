# Backend — convenciones (Spring Boot)

Leé esto antes de tocar `backend/`. Todo acá está verificado contra código real del
repo, no es aspiracional.

## Estructura: package-by-feature + Use Case

**Migración completa desde 2026-09-11** (arrancó con PR #47, `identity/`).
El backend quedó reorganizado de "todo en un paquete por capa" (`entity/`,
`service/`, `controller/` planos en la raíz) a **un paquete por feature de
dominio** — `identity`, `billing`, `academicstructure`, `enrollment`,
`evaluation`, `attendance`, `graduation`, `notification` — y dentro de cada
feature, **un caso de uso por operación** en vez de un `Service` con muchos
métodos no relacionados entre sí, ahí donde el service realmente mezclaba
capacidades de actores distintos (no en todos lados — ver el criterio de
alcance en cada sección de feature más abajo). `identity/` es la
referencia completa del patrón — mirala antes de tocar código nuevo.

```
<feature>/
  usecase/<subdominio>/
    <Verbo><Sustantivo>UseCase.java      interfaz — un solo método de negocio
    <Verbo><Sustantivo>Service.java      implementación, anotada @UseCase
    <Verbo><Sustantivo>Command.java      input, solo si son 2+ parámetros
  service/        colaboradores compartidos entre varios use cases (NO son
                   ellos mismos un caso de uso — ver más abajo)
  infrastructure/ técnico puro, no toca reglas de negocio (JWT, rate
                   limiting, verificación de tokens externos)
  entity/  controller/  repository/  dto/  exception/
```

**Raíz del paquete (`com.red_escuela.backend`)**: solo `BackendApplication`,
`config/`, `shared/`, los paquetes de feature y `academicrecord/` (composición:
solo el controller `MeAcademicRecordController`, sin entidades). No hay
`entity/`, `service/`, `dto/`, `controller/`, `repository/`, `util/` ni
`exception/` sueltos en la raíz.

`shared/` contiene lo realmente compartido entre features: `domain/` (Value
Objects `Money`, `Percentage`, `Grade`, etc., más `StatusType` y `Address`),
`persistence/` (convertidores JPA), `serialization/`, `validation/`,
`exception/` (bases `BadRequestException`, etc., más `ErrorCodeResponse` y
`GlobalExceptionHandler`), `storage/` (`FileStorageService`,
`TransactionBoundFileCleanup`, `UnsupportedFileTypeException`) y `mail/`
(`EmailService`, `SmtpEmailService`).

- **`@UseCase`** (`shared/UseCase.java`) es una anotación real (meta-anotada
  `@Component`), no una convención de carpeta — patrón de Tom Hombergs
  ([buckpal](https://github.com/thombergs/buckpal), *Get Your Hands Dirty on
  Clean Architecture*). Cada operación de negocio real (algo que un actor
  pide hacer, con su propio endpoint) es una interfaz `XxxUseCase` + una
  clase `XxxService implements XxxUseCase` anotada `@UseCase`. El método de
  la interfaz es igual al nombre de la interfaz sin el sufijo, en minúscula
  inicial (`ApproveBankTransferPaymentUseCase.approveBankTransferPayment(command)`),
  nunca un `execute()` genérico. Los casos de uso existentes no se renombran.
- **`Command`** solo cuando el caso de uso necesita 2+ parámetros — un solo
  `Long id` o un DTO existente que ya calza (`CreateStaffRequest`,
  `RegisterRequest`) se pasa directo, sin wrapper artificial.
- **Vocabulario de roles (ADR 0007, 7-nov-2026)**: `service/` pasa a llamarse `specialist/`
  (migración módulo por módulo; conviven durante la transición). `Service` queda solo para
  la implementación de un caso de uso (`XxxService implements XxxUseCase`); los especialistas
  llevan un sustantivo de rol (`Finder`, `Reader`, `Recorder`, `Calculator`...). `Port` es
  solo una interfaz invertida en `api`; su implementación es `*PortAdapter`. Glosario y
  árbol de decisión en `docs/context/modules.md`.
- **Documentación de paquetes**: el único lugar donde se permite javadoc es
  `package-info.java` (cuatro rótulos en castellano: Qué es / Expone / No hacer / Ejemplo).
  En cualquier otra clase sigue vigente "cero comentarios y cero javadoc"
  (`JavadocOnlyInPackageInfoTest`).
- **Colaboradores en `service/`** (sin `@UseCase`): lógica compartida entre
  varios use cases del mismo subdominio que no es en sí "algo que un actor
  pide hacer" — ver `AuthTokenIssuer`, `PasswordPolicyValidator`,
  `StaffRoleAssignmentPolicy`, `CurrentPersonService` en `identity/specialist/`.
  Si un helper se usa desde un solo use case, va como método privado ahí
  adentro — no se extrae un colaborador "por las dudas".
- **`infrastructure/`**: lo que no representa una regla de negocio (firmar
  JWT, verificar un idToken de Google, rate limiting en memoria) — ver
  `identity/infrastructure/`.
- **Los Controllers NO se explotan uno por use case.** Siguen siendo uno por
  `@RequestMapping` de recurso (`StudentController`, `AuthController`), cada
  endpoint inyecta el/los `UseCase` que necesita — decisión explícita tomada
  al diseñar el patrón, no un olvido.
  *Desde el ADR de módulos (30-oct-2026):* un controller depende solo de casos
  de uso de su módulo (y DTOs), nunca de `service` ni de `repository` (regla R4,
  congelada). Además, `@Transactional` ya no se declara en los casos de uso nuevos:
  vive en el especialista (`service` o `..api..`) que es el compositor más externo
  de las escrituras; la regla R10 corre sin congelar.
  Ver `adr/0002-patron-de-modulos.md`.
- **La persona autenticada nunca se resuelve de un id de la URL.** Se resuelve
  del `sub` del JWT vía `CurrentPersonService.resolveCurrentPerson()`
  (`identity/specialist/`) — reusalo, no dupliques esa resolución en un use case
  nuevo.
- **Autorización de rol grueso vía `@PreAuthorize("hasRole('X')")`** a nivel
  de clase o método del controller. Cuando la regla depende de datos (ej.
  "Administrativo puede crear Docente/Preceptor pero no Administrativo"), esa
  regla fina vive en un colaborador de `service/` — ver
  `StaffRoleAssignmentPolicy` (mapa `actorRole -> rolesQuePuedeCrear`), nunca
  en la anotación ni en el controller.

DTOs de request/response en `dto/` como `record`, nunca se expone una
`entity` directo en un controller. Cada DTO de response tiene un factory
estático `from(Entity)` (ver `PersonResponse.from`, `AuthResponse.from`).

## Paquete por feature: `billing`

El dominio de facturación (`Invoice`, `Payment`, `PriceRevision`, `StudentDiscount`,
`Promotion`, `LatePaymentSettings`, `ProgramCohort`, `ProgramYearBillingTemplate`,
etc. — todo lo de Fase 6.x del roadmap) vive en su propio paquete
`com.red_escuela.backend.billing.*`. Es ~25% de todo el backend, bastante
autocontenido — si otro dominio (ej. evaluación y asistencia) llega a crecer
igual de grande, este es el precedente a seguir, no antes de eso. El
acoplamiento cruzado es esperado, no un smell: `billing.*` importa
`Person`/`Course`/`Program`/`CourseEnrollment`/`ProgramEnrollment` (raíz), y
`CourseEnrollmentService`/`ProgramEnrollmentService` (raíz) importan use
cases de `billing` para el flujo de baja.

**Migrado al patrón Use Case (2026-09-08)**: `billing/usecase/<subdominio>/`
(`invoice`, `payment`, `paymentreceipt`, `creditnote`,
`promotion`, `paymentplan`, `latepaymentsettings`, `cohort`)
tiene un `XxxUseCase`+`XxxService`(`@UseCase`) por cada operación que un
controller invoca directo. Lo que queda en `billing/service/` son
colaboradores de una sola responsabilidad, no use cases — tres categorías:
1. **Compartidos entre varios use cases** del mismo subdominio (evitan
   duplicar lógica): `PaymentPlanSelectionGuard`, `PaymentPlanOptionFinder`,
   `PaymentReceiptFinder`, etc.
2. **Ya cohesivos de por sí**, no tenían el problema de "cajón de sastre"
   (varios métodos, pero todos sobre el mismo concepto — mismo criterio que
   `PersonFactory`/`CurrentPersonService` en `identity`): `InvoiceFactory`
   (Factory pattern), `PriceRevisionService`, `InvoiceQueryService`.
3. **Jobs programados** (sin actor HTTP detrás, se disparan por cron):
   `InvoiceOverdueSweepService`, `EnrollmentBillingComplianceSweepService`,
   `ProgramEnrollmentBillingScheduler` y sus `*RowProcessor`.

Antes de agregar una operación nueva a `billing`, mirá si encaja en un
subdominio existente de `usecase/` o si necesita uno nuevo — no la agregues
como método suelto a un colaborador de `service/`.

### Motor de facturación v2: subdominio primero (D-173)

**Corte al modelo nuevo de facturas (V2-02d)**: la factura es el agregado
`billing.invoice.domain.Invoice` (renglones, descuentos, historial de estados);
la entidad vieja, los ajustes manuales y la condonación ya no existen. Toda
factura se emite con `billing.invoice.service.InvoiceIssuingService` (la
operación `ISSUE_INVOICE`); las lecturas con el JSON de siempre pasan por
`InvoiceView`/`InvoiceViewLoader`, que es también el único punto de `billing`
que carga inscripciones. Una factura se paga completa o no se paga (D-136):
El cobro vive en `billing.payment` y `billing.operation` (efectivo, Mercado Pago y comprobante entran por `ApprovedPaymentRegistrationPort` y las operaciones de pago); el servicio de cobro legado ya no existe.

El código nuevo de facturación nace con el subdominio como primer nivel del
paquete (`billing.configuration`, `billing.operation`, y los que cree cada fase
V2), con la misma estructura interna en todos: `domain/`, `policy/`,
`operation/`, `usecase/`, `service/`, `repository/`, `controller/`, `dto/`,
`exception/`. Lo existente en `billing/usecase/<subdominio>/`,
`billing/service/` y `billing/entity/` se mueve en V2-02; hasta entonces
conviven los dos mapas. Reglas que ArchUnit hace cumplir en los paquetes V2
(`ArchitectureRules`): las excepciones de negocio solo salen de la evaluación
de Policies; los casos de uso dependen solo de repositorios, Policies, dominio,
servicios y DTO de su subdominio; un subdominio no usa el repositorio de otro;
las entidades no tienen setters públicos y sus montos son `NonNegativeMoney`;
toda `Policy` declara `@PolicyRule` (códigos de violación y decisiones);
`academicstructure` no depende de `billing`. `UseCaseBranchingTest` prohíbe
`if`, `switch` y ternarios en los `*Service` `@UseCase` de esos paquetes.

Pipeline de operación (V2-00c2): toda operación que cambia configuración o
estado económico implementa `BillingOperation` y corre por
`BillingOperationPipeline.runOperation` (validación, pre-procesamiento con
handlers registrados en `OperationPreHandlers`, procesamiento, y publicación de
eventos de `billing.events` dentro de la misma transacción). Los efectos de post
son `@ApplicationModuleListener` idempotentes: usan `ProcessedEffectGuard`
(tabla `processed_effect`, evento `DeduplicableDomainEvent`) porque el registro
de Spring Modulith entrega al menos una vez. Un handler de pre que pide
autorización abre un `AuthorizationRequest` (`billing.authorization`) y la
operación no se procesa hasta que se aprueba.

Puertas de calidad (todas en `./mvnw clean verify`, salvo PIT, que corre solo en local):
`BillingDecisionCoverageTest` exige un `@Tag("D-xxx")` por cada decisión
`implementada`/`parcial` de `docs/billing/decision-registry.md` (fuente de
verdad, columna Implementación); `PolicyCatalogTest` compara
`docs/billing/policy-catalog.md` con las Policies declaradas (regenerar con
`./mvnw test -Dtest=PolicyCatalogTest -Dpolicy-catalog.write=true`); jqwik para
propiedades de Value Objects (semilla fija); PIT con
`./mvnw -P mutation test-compile org.pitest:pitest-maven:mutationCoverage`,
umbral 90 % solo en paquetes de dominio puro, exclusiones únicamente en
`docs/billing/mutation-exclusions.md`. Los tests de integración heredan
`@Tag("integration")` de `AbstractIntegrationTest` y PIT los excluye.
Detalle: Obsidian, "Arquitectura y patrones - Motor de facturación v2" (§1, §2,
§4) y "Estrategia de pruebas - Motor de facturación v2".

### Datos de facturación de un tercero (E53 S1)

`billing/recipient` guarda a nombre de quién se factura a una persona: un solo pagador por persona (`billing_recipient_profile`, `person_id` único) y su historial (`billing_recipient_profile_change`, con valores anteriores y nuevos en JSON y el autor). Sin fila se lee como `SELF` con nombre y DNI de `Person`; guardar `SELF` borra los datos del tercero y cuenta como un cambio. Las reglas viven en `BillingRecipientValues.thirdParty`: responsable inscripto o monotributista exige `CUIT` (400 `BILLING_RECIPIENT_CUIT_REQUIRED`), `DNI` solo con consumidor final (400 `BILLING_RECIPIENT_DNI_REQUIRES_FINAL_CONSUMER`), el CUIT/CUIL pasa por el VO `Cuit` (módulo 11, prefijos 20, 23 a 27, 30, 33 y 34; 400 `INVALID_CUIT`) y la condición frente al IVA es el enum cerrado `VatCondition`. `GET`/`PUT /me/billing-recipient` (alumno; el menor de edad lee pero no escribe: 403) y `GET`/`PUT /students/{id}/billing-recipient` más `/history` (permiso `billing.manage_any_billing_recipient`, solo Administrativo, Subdirector y Director; Docente y Preceptor no reciben el dato). Un cambio que deja los mismos valores no escribe historial ni auditoría. La auditoría `BILLING_RECIPIENT_CHANGED` guarda modo, tipo de documento, número enmascarado (últimos 3 dígitos) y condición de IVA, porque `audit_log.before_value`/`after_value` admiten 100 caracteres; el detalle legible está solo en el historial propio.

## Paquete por feature: `academicstructure`

Institución/Programa/Curso/Materia/Comisión/Período (`Institution`, `Program`,
`ProgramSubject`, `Course`, `CourseSubject`, `CourseSubjectSection`,
`SubjectSection`, `ElectiveGroup`, `Term`, `Holiday`, `Instructor`, etc.)
viven en `com.red_escuela.backend.academicstructure.*`.

**Acá la mayoría de los services quedan cohesivos, sin Use Case** —
`CourseService`, `CourseSubjectService`, `CourseSectionService`,
`ProgramService`, `ProgramSubjectService`, `SubjectService`,
`SubjectSectionService`, `ElectiveGroupService`. Cada uno mezcla CRUD del
recurso con una operación relacionada del mismo concepto (ej.
`CourseSectionService` = CRUD de comisión + asignar/quitar docente de esa
misma comisión; `ProgramSubjectService` = CRUD de materia de plan +
correlatividades de esa materia) — no es un "cajón de sastre" de
capacidades no relacionadas, así que no se fuerza la descomposición (mismo
criterio que `InvoiceFactory`/`PriceRevisionService` en billing). Los tres
controllers que son solo lectura pegan directo al repository, sin service
intermedio: `InstitutionController`, `InstructorController`,
`HolidayController`.

**Única excepción real, migrada al patrón Use Case**:
`academicstructure/usecase/term/` — el viejo `TermController`/`TermService`
sí mezclaba dos capacidades no relacionadas: CRUD de período (crear/editar/
activar/desactivar/listar/detalle) y gestión de la ventana de inscripción
(abrir/cerrar inscripción y quitar override, sobre
`TermEnrollmentOverride`) — un actor y motivo distinto del CRUD del período
en sí. Se descompuso en 9 use cases (`CreateTermUseCase`,
`UpdateTermUseCase`, `ListTermsUseCase`, `GetTermUseCase`,
`DeactivateTermUseCase`, `ActivateTermUseCase`, `OpenTermEnrollmentUseCase`,
`CloseTermEnrollmentUseCase`, `ClearTermEnrollmentOverrideUseCase`). El
`findOrThrow` compartido por 7 de los 9 quedó extraído en un colaborador
`TermFinder` (`academicstructure/service/`), sin `@UseCase` — no es en sí
una operación que un actor pide hacer.

`StudyProgram`/`StudyProgramCourse` no se movieron: no tienen repository,
service ni controller — parecen legacy sin uso, quedaron en
`com.red_escuela.backend.entity` a la espera de una decisión explícita
sobre si se eliminan.

### Opciones de materia (E47 S6)

`subject` guarda tres booleanos (V742, `false` por defecto: con ellos nadie cambia de resultado): `excluded_from_graduation` (no cuenta para egresar), `excluded_from_average` (fuera del promedio) y `free_exam_allowed` (se puede rendir libre; hoy solo se guarda y se expone, la inscripción libre es una rebanada aparte). Viven en la materia, no en el plan: valen para todos los planes que la usan, y se editan con `CreateSubjectRequest`/`UpdateSubjectRequest` (campos opcionales; omitido = no se toca). `ProgramCurriculumFinder` los copia a `ProgramSubjectView` y `ProgramCurriculumEntryView`, y los lee `ProgramProgressReader` (egreso, créditos, pendientes, grupos de optativas, solo-finales, analítico y promedio general), `CurriculumProgressReader` (resumen de avance) y `ApprovedSubjectsSnapshotFactory` (promedio del certificado). Una materia que no cuenta para egresar sigue visible en la lista de materias del alumno, pero no suma al avance ni al egreso. `GET /subjects/{subjectId}/graduation-impact?excludedFromGraduation=` (permiso `academicstructure.manage_subjects`) lista las matrículas abiertas (`ENROLLED`, `PAUSED`) cuyo egreso cambiaría con el valor pedido, para confirmar antes de aplicar (CA-24); las ya egresadas no se recalculan.

## Paquete por feature: `enrollment`

Matriculación a curso/carrera y sus solicitudes (`CourseEnrollment`,
`ProgramEnrollment`, `CourseEnrollmentApplication`,
`ProgramEnrollmentApplication`, `SubjectSectionEnrollment`,
`DirectorApprovalRequest`, alta de prospectos) viven en
`com.red_escuela.backend.enrollment.*`. `StudentDocument`/`DocumentType`
entraron acá también — pese al nombre, su único uso real es como adjunto de
`ProspectService`/`ProgramEnrollmentApplicationService`, no es un concepto
de `identity`.

**La mayoría de los services quedan cohesivos, sin Use Case**:
`CourseEnrollmentService`, `CourseEnrollmentApplicationService`,
`CourseSectionEnrollmentService`, `ProgramEnrollmentService`,
`ProspectService`, `SubjectSectionEnrollmentService` — mismo criterio que
`academicstructure`, cada uno es CRUD/lifecycle de un solo concepto sin
mezclar actores. `CourseEnrollmentWaitlistExpiryJob` es un job programado,
tampoco es use case.

**Dos excepciones reales, migradas al patrón Use Case** — mismo criterio
que el viejo `PaymentReceiptService` de billing: dos actores con motivos
distintos mezclados en un mismo service/controller:

1. `enrollment/usecase/directorapproval/` — el viejo
   `DirectorApprovalRequestService` mezclaba Preceptor/Administrativo
   *solicitando* una excepción con Director *aprobando/rechazando/
   listando*. 5 use cases, con `DirectorApprovalRequestFinder` (findOrThrow
   compartido) y `DirectorApprovalRequestDecisionRecorder` (lógica de
   aprobar/rechazar compartida entre `ApproveDirectorApprovalRequestService`
   y `RejectDirectorApprovalRequestService`) como colaboradores en
   `enrollment/service/`.
2. `enrollment/usecase/programenrollmentapplication/` — el viejo
   `ProgramEnrollmentApplicationService` mezclaba autoservicio del Alumno
   (`solicitar con pago`/`ver las propias`/`agregar documento`) con
   decisión de Preceptor/Administrativo (`listar pendientes`/`aprobar`/
   `rechazar`). 7 use cases, con `ProgramEnrollmentApplicationFinder` como
   colaborador del findOrThrow compartido.

**Progreso y promedio (E34-B P2).** Hay un solo motor de progreso por plan de
la matrícula: `ProgramProgressReader` (egreso) y `CurriculumProgressReader`
(vista) leen las entradas activas del `ProgramEnrollment.plan` y sus totales
(`CurriculumPlan.totalCreditsRequired`), nunca las del programa. Una materia
desactivada del plan no se exige ni suma. Cuando una materia tiene varias
aprobaciones vale la más reciente (`finalScoreDate`, desempate por id de
cursada; D8) en correlativa, constancia y promedio: la elige
`SubjectStanding.approvedScore()`. El promedio es el de las materias
aprobadas del plan, una nota por materia (incluye la nota de origen de una
equivalencia). D9: el promedio se redondea a 2 decimales (`Grade.average`)
antes de compararlo con cualquier umbral, y eso es intencional: 3,996 se
trata como 4,00. `final_score_date` se escribe al aprobar en
`SectionEnrollmentOutcomeRecorder`. Registrar una equivalencia pide
elegibilidad de egreso y anularla marca `graduation_request.outdated_at`
(`SubjectEquivalenceGraduationListener`, por evento síncrono); anular exige
matrícula activa y una materia `REGULAR` no admite equivalencia.

**Seguimiento de interesados (E40, #1951).** El interesado es un `Student` en `PROSPECTO` (identity); su
seguimiento vive en `enrollment` como `ProspectFollowUp` (tabla `prospect_follow_up`, clave `student_id`): etapa
(`ProspectStage`), origen (`ProspectSource`, opcional), responsable (`assigned_person_id`, opcional) y `@Version`.
Toda alta de interesado abre su fila por `RegisterProspectTransaction` (el auto-registro con origen `WEB`, el alta
del personal sin origen); un interesado sin fila se lee como `NEW` y su primer cambio la crea. El cambio va por
`PUT /prospects/{id}/follow-up` con la versión que vio el cliente (otra versión: 409
`PROSPECT_FOLLOW_UP_STALE`), exige `enrollment.manage_prospects`, deja `PROSPECT_FOLLOW_UP_CHANGED` en la
auditoría y no deja elegir a mano `ENROLLED` ni `LOST` (los fijan los flujos de solicitud y de pérdida). Los
filtros del listado (`stage`, `source`, `assignedPersonId`) se resuelven en `enrollment` y se pasan a
`StudentFinder.listProspectsPage` como lista de ids.

Contactos y tareas del interesado (E40-B): se guardan por **persona** con un **contexto** (`FollowUpContext`: `ADMISSION`, `RETENTION`, `COLLECTION`; hoy solo se usa `ADMISSION`) en `person_contact_note` (tipo `CALL`/`MESSAGE`/`VISIT`/`NOTE`, autor, fecha) y `person_follow_up_task` (vencimiento, responsable, `OPEN`/`DONE`, `@Version`), para que retención y cobranza los reutilicen sin tablas nuevas. `ProspectActivityController`: `GET`/`POST /prospects/{id}/contacts`, `GET`/`POST /prospects/{id}/tasks`, `POST /prospect-tasks/{taskId}/completion` (idempotente, bloqueo pesimista), `GET /prospect-tasks/mine?filter=OVERDUE|TODAY|UPCOMING` (solo las abiertas asignadas a quien consulta de personas que siguen en `PROSPECTO`) y `POST /prospects/{id}/follow-up/claim` («Tomar»: 409 `PROSPECT_ALREADY_ASSIGNED` si ya tiene responsable, 409 `PROSPECT_FOLLOW_UP_STALE` con otra versión). Lectura con `enrollment.read_prospects`, escritura con `enrollment.manage_prospects`; ninguna operación envía avisos ni notificaciones, y un interesado no recibe esos permisos.

Embudo del interesado (E40-C): `ProspectStage` gana la salida `LOST` elegible a mano con motivo cerrado obligatorio (`ProspectLossReason`: `OTHER_INSTITUTION`, `NO_RESPONSE`, `SCHEDULE`, `COST`, `OTHER`; 400 `PROSPECT_LOSS_REASON_REQUIRED`) y reabrible eligiendo cualquier otra etapa; `ENROLLED` nunca se elige a mano y una vez alcanzada queda bloqueada (409 `PROSPECT_ENROLLED_STAGE_LOCKED`). `POST /prospects/{id}/applications` (`enrollment.manage_prospects`, idempotente por interesado y carrera con solicitud `PENDING`) crea la solicitud por `ProgramApplicationRegistrar` y pasa la etapa a `APPLICATION_SUBMITTED`. `ProspectStageSyncListener` (`@ApplicationModuleListener`) lleva la etapa a `ENROLLED` al aprobarse la solicitud y la devuelve a `CONTACTED` al rechazarse (solo desde `APPLICATION_SUBMITTED`), y en ambos casos deja una nota de contacto de sistema (`author_person_id` nulo). El universo del embudo es `PROSPECTO` más los estudiantes con etapa `APPLICATION_SUBMITTED` o `ENROLLED` (`ProspectStage.KEPT_AFTER_CONFIRMATION`), porque al confirmarse para poder aprobar la solicitud dejan de ser `PROSPECTO`; lista, detalle y contadores usan el mismo universo. `GET /prospects/summary` devuelve contadores por etapa, origen y responsable, sin responsable, sin contactar hace más de 3 días, altas de los últimos 6 meses, motivos de pérdida y tiempo medio al primer contacto. `PendingApplicationExpiryJob` (diario, con lock) lleva a `EXPIRED` las solicitudes `PENDING` con más de `app.enrollment.pending-application-expiry-days` días (30 por defecto), deja la nota de sistema y la auditoría y devuelve el interesado a `CONTACTED` solo si estaba en `APPLICATION_SUBMITTED`. Ningún paso depende de facturación.

Listas tipo planilla del CRM (épica E40, listados filtrables): los listados que alimentan las pantallas filtran, ordenan y cuentan en el servidor, así que paginar nunca pierde filtros ni orden. `GET /prospects` acepta `search` (todas las palabras contra nombre, apellido o email, sin tildes ni mayúsculas), `name`, `email`, `stages`, `sources` y `assignedPersonIds` (repetibles; dentro de una columna es «alguno de», entre columnas es «y»; los singulares `stage`, `source` y `assignedPersonId` siguen valiendo y se suman), `withoutSource` y `unassigned` (el valor «vacío» de esas columnas), `lastContact` (`NEVER`, `WITHIN_3_DAYS`, `BETWEEN_3_AND_7_DAYS`, `OVER_7_DAYS`, sobre el último contacto de admisión), `registeredFrom` y `registeredTo` (fechas inclusivas) y `sort=<columna>,<asc|desc>` con lista cerrada (`name`, `email`, `registeredAt`, `stage`, `source`, `assignee`, `lastContactAt`, `nextTaskDueDate`; los vacíos van al final y el desempate es el id; sin `sort` queda por apellido y nombre); una columna o dirección fuera de la lista da 400 `PROSPECT_LIST_SORT_INVALID`. Cada fila suma `lastContactAt` y `nextTaskDueDate` (opcionales y nulos). Un interesado sin fila de seguimiento cuenta como etapa `NEW`, igual que en `GET /prospects/summary`. `GET /prospects/facets` recibe los mismos filtros y devuelve `total` y, por columna de valores fijos (`stage`, `source`, `assignee`, `lastContact`), la lista `{value, count}` aplicando todos los demás filtros y excluyendo el de esa columna (cascada); las columnas con valores de enum devuelven todos los valores (con 0), `source` y `assignee` agregan la entrada vacía (`value`/`personId` nulos) y `assignee` solo trae los que tienen resultados más los seleccionados con 0, ordenados por cantidad, con `limit` (50 por defecto, 100 como máximo), `assigneeQuery` (búsqueda por nombre dentro del filtro) y `assigneeTruncated`. Los conteos coinciden con el total de la lista filtrada por ese valor y, sin filtros, con `GET /prospects/summary`. `GET /prospect-tasks/mine` suma `due` (repetible; `filter` sigue valiendo), `search`, `description`, `prospectName`, `dueFrom`, `dueTo` y `sort` (`dueDate`, `prospectName`, `description`, `createdAt`), y `GET /prospect-tasks/mine/facets` devuelve `total` y los tres vencimientos con su cantidad. Todo se resuelve con SQL nativo en `ProspectGridQuery` y `ProspectTaskGridQuery` (`NamedParameterJdbcTemplate`) y se compone en `ProspectGridReader` y `ProspectCrmReader`; lectura con `enrollment.read_prospects`. `GET /prospect-contacts` lista los contactos de admisión de todos los interesados del embudo (mismo universo que `GET /prospects`), con `search` (interesado o nota), `prospectName`, `note`, `types` y `authorPersonIds` (repetibles), `systemAuthored` (las notas de sistema, de autor nulo), `createdFrom` y `createdTo` (fechas inclusivas) y `sort` (`prospectName`, `type`, `note`, `author`, `createdAt`; por defecto `createdAt,desc`; otra columna da 400 `PROSPECT_LIST_SORT_INVALID`); cada fila trae `studentId`, `prospectName`, `type`, `note`, `authorPersonId` y `authorName` (nulos en una nota de sistema) y `createdAt`. `GET /prospect-contacts/facets` devuelve `total`, `type` (todos los valores, con 0) y `author` (los que tienen resultados más los seleccionados, con la entrada vacía de sistema, `authorQuery`, `limit` y `authorTruncated`), en cascada como las demás; se resuelve con `ProspectContactGridQuery` y `ProspectContactGridReader`, con `enrollment.read_prospects`.

## Paquete por feature: `evaluation`

Mesas de examen, notas, esquemas de evaluación y configuración de
evaluación de comisión (`ExamBoard`, `ExamBoardRegistration`, `GradeItem`,
`EvaluationScheme`, `SectionEvaluationConfig`) viven en
`com.red_escuela.backend.evaluation.*`.

**La mayoría de los services quedan cohesivos, sin Use Case**:
`EvaluationSchemeService`, `ExamBoardService` (CRUD de mesa + asignar
tribunal — mismo concepto, mismo criterio que `CourseSectionService`),
`ExamBoardRegistrationService` (inscribir/dar de baja, usado tanto por
staff como por autoservicio del alumno — es la misma operación invocada
por actores distintos, no un workflow de decisión), `GradeItemService`
(cargar nota es el Docente, ver notas es Preceptor/Administrativo/Director
— lectura vs. escritura del mismo recurso, no dos procesos de negocio
distintos). `SectionEvaluationConfigReminderJob` es un job programado.

**Única excepción real, migrada al patrón Use Case**:
`SectionEvaluationConfigService` sí mezclaba autoservicio del Docente
(crear borrador/guardar borrador/enviar a aprobación) con decisión de
Director/Administrativo (aprobar/rechazar/listar) — mismo patrón que
`ProgramEnrollmentApplicationService` en enrollment. 8 use cases en
`evaluation/usecase/sectionconfig/`, con tres colaboradores en
`evaluation/specialist/`:
- `SectionEvaluationConfigFinder` — findOrThrow compartido.
- `SectionEvaluationConfigInstructorAccessChecker` — validación de pertenencia/
  liderazgo de comisión y armado de la lista de docentes de la respuesta;
  se inyecta directo en los controllers para las consultas de soporte de
  UI (mismo patrón que `CurrentPersonService`/`CurrentInstructorService`),
  no todo tiene que pasar por un Use Case.
  *Desde el ADR de módulos (30-oct-2026):* inyectar un colaborador de `service`
  en un controller queda prohibido para código nuevo (R4, congelada): la consulta
  de soporte de UI pasa por un caso de uso de su módulo que llama al colaborador.
- `SectionEvaluationConfigDraftInitializer` — `createInitialDraft`, se
  invoca desde `academicstructure.service.SubjectSectionService` al crear
  una comisión (colaborador cross-feature, no un Use Case porque no lo
  dispara un actor con su propio endpoint).

## Paquete por feature: `attendance`

Toma de asistencia, justificación, workflow de solicitudes de cambio y
ciclo de vida de la "clase" puntual (`Attendance`, `AttendanceChangeRequest`,
`ClassSession`) viven en `com.red_escuela.backend.attendance.*`.

**Caso real de "cajón de sastre"** — a diferencia de `academicstructure`/
`enrollment`/`evaluation` (donde casi todo quedó cohesivo), acá el viejo
`AttendanceService` (21 métodos públicos) mezclaba genuinamente 5
capacidades no relacionadas con actores distintos:
1. **Cargar asistencia** (Docente) → `LoadProgramSectionAttendanceUseCase`,
   `LoadCourseSectionAttendanceUseCase`.
2. **Workflow de justificación** (Docente/Alumno *justifica* vs.
   Preceptor/Administrativo *aprueba/rechaza* — mismo patrón que
   `ProgramEnrollmentApplicationService`) → `JustifyAttendanceUseCase`,
   `SubmitAttendanceProofUseCase` (autoservicio del alumno),
   `ApproveAttendanceJustificationUseCase`,
   `RejectAttendanceJustificationUseCase`.
3. **Consultas** → `GetAttendanceUseCase`,
   `List{Program,Course}EnrollmentAttendanceUseCase`,
   `Calculate{Program,Course}EnrollmentAttendanceRiskUseCase`.
4. **Reportes/roster** → `Get{Program,Course}SectionRosterUseCase`,
   `Get{Program,Course}SectionAbsenceReportUseCase`,
   `Get{Program,Course}SectionAttendanceHistoryUseCase`.
5. **Ciclo de vida de la clase** → `Get{Program,Course}SectionClassSessionUseCase`,
   `Cancel{Program,Course}SectionClassSessionUseCase`.

Todos en `attendance/usecase/record/` (21 use cases), con colaboradores
en `attendance/specialist/`: `AttendanceFinder`, `AttendanceSectionAccessChecker`
(pertenencia de Docente a comisión + resolución de `Instructor`),
`AttendanceRiskCalculator`, `SectionRosterBuilder`, `AttendanceHistoryBuilder`,
`ClassSessionUpserter`. `AttendanceExporter` queda cohesivo (exportar a
PDF/XLS es un solo concepto) y consume los use cases de historial/reporte.

`AttendanceChangeRequestService` (5 métodos) es la segunda excepción real,
mismo patrón: Docente *solicita* un cambio vs. Preceptor/Administrativo
*decide*. 5 use cases en `attendance/usecase/attendancechangerequest/`, con
`AttendanceChangeRequestFinder` como colaborador (findOrThrow +
`requirePending`).

La resolución de la persona autenticada para justificar/aprobar/rechazar
reusa `CurrentPersonService` (identity) en vez de leer
`SecurityContextHolder` directo — el service viejo lo hacía manualmente,
duplicando el mismo mecanismo.

## Paquete por feature: `graduation`

Trámite de egreso y constancias (`GraduationRequest`, `CertificateIssuance`)
viven en `com.red_escuela.backend.graduation.*`.

**Constancias** — la constancia de alumno regular no se emite al instante: se pide y la confirma
administración (`graduation/certificate/regular`).

**`GraduationRequestService` sí es una excepción real** — mismo patrón que
`ProgramEnrollmentApplicationService`/`SectionEvaluationConfigService`/
`AttendanceChangeRequestService`: Alumno *solicita* el trámite de egreso,
Administrativo *verifica deuda*, Director *aprueba*, Administrativo/Director
*rechaza*. 7 use cases en `usecase/graduationrequest/`
(`RequestGraduationUseCase`, `VerifyGraduationRequestDebtUseCase`,
`ApproveGraduationRequestUseCase`, `RejectGraduationRequestUseCase`,
`List{ByProgramEnrollment,ByStatus}GraduationRequestsUseCase`,
`GetGraduationRequestUseCase`), con `GraduationRequestFinder` como
colaborador del findOrThrow compartido.

`createGraduationRequestIfEligible` (se dispara solo al aprobarse una
materia, ver `evaluation.specialist.GradeItemRecorder`) no es un use case — nadie
lo pide desde un endpoint propio, es un efecto automático de otro flujo.
Quedó como el colaborador `GraduationRequestAutoRequester`
(`graduation/specialist/`), que internamente invoca `RequestGraduationUseCase`
— un colaborador plano puede depender de un Use Case de su propia feature,
no hace falta que todo pase por otro Use Case.

*Desde el ADR de módulos (30-oct-2026):* un especialista (`service`) no depende
de `usecase` (R3, congelada) y un caso de uso nunca llama a otro caso de uso (R2,
congelada). `GraduationRequestAutoRequester` queda como deuda declarada: se
migra a un especialista que haga la escritura, o a un listener que invoque el
caso de uso desde el lado coordinador.

## Paquete por feature: `notification`

**Última feature del roadmap package-by-feature** — a diferencia del resto,
acá ya existía de antes un paquete `notification` (singular) con la
infraestructura de eventos de dominio: `NotificationDispatcher`, los
`NotificationChannel` (`InAppNotificationChannel`), tópicos, destinatarios
(`PersonRecipient`/`RoleRecipient`) y los eventos de cada feature
(`GraduationRequestApprovedEvent`, `SectionEvaluationConfigRejectedEvent`,
etc. — cada feature publica los suyos, cross-package, mismo patrón que
`ApplicationEventPublisher` ya usado en todo el backend). Ese paquete
YA escribía directo en la entidad `Notification` (`InAppNotificationChannel`
→ `NotificationRepository`) — la bandeja de notificaciones del alumno y la
infraestructura de eventos son, en los hechos, la misma feature.

Por eso acá NO se creó un paquete `notifications` (plural) nuevo — hubiera
quedado un choque de nombres confuso con el `notification` ya existente.
Se movieron `Notification`/`NotificationType`/`NotificationService`/
`MeNotificationController`/`NotificationRepository` como
`entity/service/controller/repository` **dentro** de `notification/`,
junto a los eventos y el dispatcher que ya vivían ahí en la raíz del
paquete (mismo patrón que `shared/UseCase.java` conviviendo con
subcarpetas de cada feature). `NotificationService` queda cohesivo, sin
Use Case (2 métodos, un solo actor: el alumno viendo/marcando como leídas
sus propias notificaciones).

`BatchExecutionLog`/`BatchExecutionStatus` NO son de esta feature pese al
nombre genérico — su comentario original decía explícitamente que existen
solo para que `InvoiceOverdueSweepService`/
`EnrollmentBillingComplianceSweepService` (billing) dejen rastro de cada
corrida. Se movieron a `billing/entity`/`billing/repository`, no a
`notification/`.

`Events.java` (entity) quedó sin mover — igual que `StudyProgram`/
`StudyProgramCourse` en `academicstructure`, no tiene repository, service
ni controller, parece legacy sin uso real. Pendiente una decisión explícita
sobre si se elimina.

`EmailService`/`SmtpEmailService`/`FileStorageService` **no** entraron a
esta feature — son infraestructura genérica usada cross-feature
(`EmailService` solo lo llama `identity.usecase.auth.RequestPasswordResetService`,
nada que ver con el sistema de eventos; `FileStorageService` lo usan
enrollment/evaluation/billing/identity) y viven en `shared/mail` y
`shared/storage`.

**Mails de cobranza (`notification.delivery`):** el único `TransactionalEmailGateway`
disponible es `MockTransactionalEmailGateway`, activo con
`app.mail.transactional.provider=mock` (o sin la propiedad). Con cualquier otro valor
no hay bean y la aplicación no arranca (falla rápida, a propósito) hasta que exista un
proveedor real. `EmailDeliveryDispatchJob` despacha solo en días hábiles
(`BusinessDayCalendar`, tabla `holiday`) y dentro de `EmailDispatchWindow.STANDARD`
(09:00–11:00, fin exclusivo), y toma cada fila con `for update skip locked`: un worker
nunca espera a otro. El buzón `GET /notification-deliveries/simulated` existe solo con
los perfiles `local` o `demo`.

**Proveedor `smtp`:** `SmtpTransactionalEmailGateway` envía por el mismo `JavaMailSender` de identidad (su delegado, para no entrar dos veces al circuito `mail`). `MailHourlyBudget`
(`app.mail.hourly-limit`, `app.mail.hourly-reserved-for-identity`) cuenta en una ventana de 60 minutos todo envío por SMTP; los de identidad
nunca se frenan y los del gateway lanzan `MailHourlyLimitExceededException` (un `CircuitOpenException`: difiere sin gastar
intentos ni abrir el circuito). Un 5xx del servidor es `TransactionalEmailRejectedException`; el resto, `TransactionalEmailDeliveryException`.
`SmtpEncryptionBeanPostProcessor` traduce `app.mail.smtp.encryption` (`starttls`/`ssl`/`none`) a las propiedades de Jakarta Mail.
Con `smtp` no hay seguimiento de entrega: los envíos quedan en `SENT`.

**Seguimiento de entrega de correo (E41-C):** hoy no hay proveedor de eventos, así que los envíos quedan en `SENT`.
El puerto `EmailDeliveryEventFeed` se conserva: con `app.mail.transactional.delivery-status-tracking=true` y una
implementación registrada, `EmailDeliveryStatusScheduler` (cada 5 min, `@SchedulerLock`) corre `EmailDeliveryStatusJob`
y `EmailDeliveryEventRecorder` aplica los eventos con la máquina de estados existente, sin retroceder estados.
Lo mismo vale para WhatsApp (`WhatsAppProvider`, `WhatsAppDeliveryEventFeed` y
`app.broadcast.providers.whatsapp.delivery-status-tracking`): sin implementación, el canal figura como no configurado.

`GET /broadcasts/{id}/recipients` suma `deliveryStatus` y `deliveryIssue` (estado y código de la entrega; nulos si el destinatario no tiene entrega). Los lee `BroadcastRecipientDeliveryReader` y los ve quien ya tiene `notification.read_broadcasts`. El motivo en castellano lo arma el frontend a partir del código.

## Transacciones: del caso de uso al compositor (D4, regla R10)

Los casos de uso nuevos no declaran `@Transactional` (regla R10, `transactionsAreDeclaredOnlyInSpecialists`, sin violaciones congeladas: la Épica 22 migró los casos de uso existentes). La transacción la abre un especialista de `service/`, `operation/`, `repository/` o `api/`.

**Plantilla "caso de uso → compositor transaccional"** (un compositor por caso de uso que escribe en más de un lugar):

1. El caso de uso conserva la interfaz `XxxUseCase` y la clase `XxxService` con `@UseCase`, sin `@Transactional`. Queda como guion: valida entradas, llama al compositor y arma la respuesta.
2. El compositor es un bean propio en `service/` del mismo subdominio, clase concreta sin interfaz, nombrado acción + objeto (`RegisterAccountTransaction`, no `Processor`). Lleva `@Transactional` y ejecuta, en orden, todos los pasos de escritura. Nunca se invoca desde un método de su misma clase (el proxy no abriría transacción).
3. Un caso de uso que llama a dos especialistas que escriben, cada uno con su `@Transactional`, produce dos commits: es un bug. Si hay más de una escritura, va un compositor.
4. Los lectores (`<Objeto>Reader`, `readOnly = true`) devuelven records ya resueltos dentro de su transacción. El caso de uso no toca relaciones perezosas.
5. No se cambia ninguna propagación existente (`MANDATORY`, `REQUIRES_NEW`, `NOT_SUPPORTED`). Los colaboradores `MANDATORY` exigen que el compositor haya abierto la transacción.
6. Los eventos síncronos (`@EventListener`) corren en la transacción del publicador: la publicación va dentro del compositor.

**Open-in-view.** `spring.jpa.open-in-view` no está definido en `backend/src/main/resources`: rige el valor por defecto de Spring Boot (`true`), verificado por `AtomicityTestSupportIT.openInViewInterceptorIsRegisteredBecauseNoPropertyDisablesIt`. Efecto: durante una petición HTTP el `EntityManager` sigue abierto en el caso de uso y puede tapar un acceso perezoso fuera de transacción; no se apoyen en eso: los lectores devuelven records resueltos.

**Test de atomicidad.** `AtomicityTestSupport` (`testsupport/`) observa un conjunto de tablas y ejecuta el flujo con un `FailingStep` que falla en el paso N; verifica con `count(*)` que el flujo falló por esa inyección y que no quedó ninguna fila nueva. El test no debe ser `@Transactional` (el soporte lo rechaza): una transacción de test esconde la falta de transacción del flujo. Ejemplo de uso en `AtomicityTestSupportIT`.

## Reglas de arquitectura

Tests ArchUnit en `backend/src/test/java/com/red_escuela/backend/architecture/` (`ArchitectureRules` define las reglas, `ArchitectureTest` las ejecuta sobre las clases de `main`). Fallan el build (`verify`):

- Ningún campo de `..entity..` ni `..dto..` es `BigDecimal`/`Double`/`Float`/`double`/`float` si su nombre sugiere plata, porcentaje o nota (`amount`, `price`, `fee`, `grade`, `score`, ...): usar `Money`, `Percentage` o `Grade`. **Congelada** hoy con las violaciones existentes (precios y notas aún sin migrar).
- Un campo `Percentage` en un `dto` termina en `Percent` o `Rate`.
- `shared` no depende de ningún paquete de feature. **Congelada** (hoy: `shared/mail` y `GlobalExceptionHandler`).
- Un `*Service` en `..usecase..` lleva `@UseCase`; una clase en `..service..` no.

Ciclos entre features, imports de repositorios de otra feature y dependencias de controllers no van con ArchUnit: los cubre Spring Modulith.

Las reglas congeladas usan `FreezingArchRule`; el almacén está en `backend/src/test/resources/archunit-frozen/` (config en `archunit.properties`, con `allowStoreUpdates=false`: una violación nueva falla, una arreglada también hasta actualizar el almacén). Para descongelar: corregir el código y borrar del almacén las líneas de esa violación (o poner `freeze.refreeze=true` en `archunit.properties`, correr el test una vez y volverlo a `false`). Una violación nueva no se congela: se arregla.

## Excepciones

Una excepción de dominio por caso, con nombre descriptivo del problema
(`InvalidPasswordPolicyException`, `RoleNotAssignableByActorException`, nunca un
`BusinessException` genérico con un string). Cada una extiende una de las siete
bases abstractas de `com.red_escuela.backend.shared.exception`, que definen el
status HTTP:

| Base | Status | Body |
|---|---|---|
| `BadRequestException` | 400 | `{ "code": "..." }` |
| `UnauthorizedException` | 401 | vacío |
| `ForbiddenException` | 403 | vacío |
| `NotFoundException` | 404 | vacío |
| `ConflictException` | 409 | `{ "code": "..." }` |
| `TooManyRequestsException` | 429 | vacío |
| `ExternalServiceException` | 502 | vacío |

`shared/exception/GlobalExceptionHandler.java` tiene un `@ExceptionHandler` por base:
una excepción nueva se agrega extendiendo la base que corresponda, **sin tocar el
handler**. Ninguna excepción de dominio extiende `RuntimeException` directo; la
única con handler propio es `InvalidEmailVerificationTokenException` (400 sin
body, a diferencia del resto de los 400).

**Body de error**: desde #123 los 400 y 409 devuelven `{ "code": "..." }`
(`ErrorCodeResponse`), derivado del nombre de la clase concreta
(`InvalidTermDatesException` -> `INVALID_TERM_DATES`). Los 401, 403, 404, 429 y 502
no devuelven body. El frontend arma el mensaje al usuario a partir del status y,
cuando existe, del `code`. No cambies un `code` ni agregues body a otros status sin
confirmar con el usuario: es contrato HTTP.

**Logs**: los 409 (incluidos `IllegalStateException`, `DataIntegrityViolationException`
y `ObjectOptimisticLockingFailureException`) y los `IllegalArgumentException`
loguean en `warn`, los 502 en `error`, con el `code` y el `requestId`/`userId` del MDC.
Los 400, 401, 403, 404 y 429 no loguean. `IllegalStateException` responde 409.

## Migraciones (Flyway)

`src/main/resources/db/migration/V{N}__descripcion_en_snake_case.sql`, `N`
correlativo: `git fetch` y mirá el último `V*.sql` en `origin/develop` **y** en
`origin/master` (y PRs abiertos) antes de crear uno — ya hubo colisiones que rompieron el
CI. Una migración ya aplicada en `master` nunca se renumera. Ver
[workflow.md](workflow.md), sección "Migraciones". `spring.jpa.hibernate.ddl-auto=validate`: el schema SIEMPRE se define en
la migración, nunca se deja que Hibernate lo genere. Constraints de integridad
(NOT NULL, unique, índices parciales de Postgres para reglas tipo "solo un X activo
por Y") van en la migración SQL, no solo a nivel de validación Java.

**Enums persistidos como STRING**: cada columna `@Enumerated(EnumType.STRING)` lleva un CHECK
`<tabla>_<columna>_enum` con exactamente las constantes del enum de Java
(`EnumCheckConstraintsTest` lo exige contra el esquema que migra Flyway). Agregar, quitar o renombrar
una constante exige una migración que reemplace el CHECK (`drop constraint` + `add constraint ... not valid` +
`validate constraint`) y sumar la entrada al bloque de `docs/release/pre-migration-checks.sql`. Las excepciones
deliberadas (CHECK distinto del enum) se declaran con su razón en `INTENTIONAL_DIFFERENCES` del test. Los enums
extensibles de `OpenApiConfig` crecen igual: la migración del CHECK va en el mismo PR que el valor nuevo.

Los CHECK se agregan en dos migraciones por área: `ADD CONSTRAINT ... NOT VALID` (instantáneo) y,
aparte, `VALIDATE CONSTRAINT` (V209/V210 agregan, V211/V212 validan). Flyway corre cada archivo en su
propia transacción, así `VALIDATE` toma SHARE UPDATE EXCLUSIVE y no bloquea escrituras. Cada `ADD` igual
pide ACCESS EXCLUSIVE hasta el COMMIT de su archivo, y la app corre con `lock_timeout` de 10 s
(`application.properties:151`): desplegar estas migraciones con la app parada, o al menos sin transacciones
largas ni el job nocturno vivo, o el `ADD` fallará por timeout.

### Invariantes de horarios e inscripciones en la base (E25 B2)

Segunda red de integridad: el código sigue validando y traduce la violación a su excepción de dominio; la base
rechaza lo que el código se olvide. Todo cambio que afloje una de estas reglas necesita migración y decisión.

| Regla | Constraint | Migración | Excepción de dominio |
|---|---|---|---|
| Una franja `section_schedule_slot` tiene `end_time > start_time` | `chk_schedule_slot_valid_range` | V62 | — |
| Un aula no aloja dos franjas activas que se pisan en el mismo período | `ex_schedule_slot_classroom_overlap` (EXCLUDE gist sobre `classroom_id`, `time_span`, `term_period`, solo `active`) | V463, V470 | `SectionScheduleConflictException` (SQLState 23P01) |
| Un docente no está en dos franjas activas que se pisan | `ex_schedule_slot_instructor_overlap` sobre la proyección `section_schedule_slot_instructor` (triggers) | V470 | `SectionScheduleConflictException` (23P01) |
| Una inscripción a carrera `ENROLLED` o `PAUSED` por alumno y carrera | `uk_program_enrollment_student_program_active` (único parcial) | V474 | `AlreadyEnrolledInProgramException` |
| Una solicitud de constancia pendiente (`PENDING_STAFF` o `PENDING_APPROVAL`) por inscripción | `uq_regular_cert_request_pending_per_enrollment` (único parcial sobre `kind` y la inscripción) | V475, V692 | `ConcurrentRegularCertificateIssueException` |
| Una baja (`WITHDRAWN`) de carrera lleva `withdrawal_effective_date` | `ck_program_enrollment_withdrawn_has_effective_date` (CHECK `NOT VALID`) | V476 | — (lo garantiza `markWithdrawn`) |
| Una carrera `COMPLETED` lleva `completion_date` | `ck_program_enrollment_completed_has_completion_date` (CHECK `NOT VALID`) | V476 | — |
| Una baja de curso registrada (`withdrawal_registered_on` no nula) lleva `withdrawal_effective_date` | `ck_course_enrollment_registered_withdrawal_has_effective_date` (CHECK `NOT VALID`; exceptúa la baja de lista de espera por staff, que no registra `withdrawal_registered_on`) | V479 | — (lo garantiza `markWithdrawn`) |
| El alumno de una inscripción a comisión es el de su inscripción padre (materia y curso) | `fk_subject_section_enrollment_parent_student` y `fk_course_section_enrollment_parent_student` (FK compuesta `NOT VALID` sobre `(id, student_id)` del padre, con `uk_program_enrollment_id_student` y `uk_course_enrollment_id_student`) | V478 | — |

`time_span`, `term_period`, `occupies` y `active` de la franja los mantiene el trigger
`trg_section_schedule_slot_occupancy`; el código no los escribe. Un IT de constraint prueba cada regla en
ambos lados (sin la constraint el test de la versión anterior acepta el duplicado): ver
`SectionScheduleSlotExcludeMigrationTest`, `ProgramEnrollmentActiveUniqueMigrationTest` y
`RegularCertificateRequestPendingUniqueMigrationTest`. Los pre-chequeos de datos previos al deploy están en
`docs/release/pre-migration-checks.sql` (bloques `[V470]`, `[V474]` a `[V479]`). Los CHECK de V476 y V479 quedan `NOT VALID`: protegen
las filas nuevas y no tocan las existentes; el `VALIDATE` va en una migración aparte tras correr los pre-chequeos en
producción (la corrección de datos violadores es decisión de producto). `CourseWaitlistQueue.remove` da de baja sin fecha efectiva ni `withdrawal_registered_on`: V479 lo exceptúa y no se toca, decisión de producto pendiente. Pendientes: el `VALIDATE` de R2 y de R5 (FK compuesta alumno-inscripción padre de V478, `NOT VALID`; se valida aparte tras el pre-chequeo en producción). Informe de origen:
`docs/cell/reports/e25-b2-invariantes.md`.

## Seguridad

`SecurityConfig.java`: todo exige JWT salvo `/auth/**` y `POST /prospects`
(altas públicas). CORS restringido a `app.cors.allowed-origins` (default
`http://localhost:5173`, el puerto de Vite). Rate limiting en memoria (Bucket4j)
solo en `/auth/login` y `/auth/forgot-password` — no hay rate limiting genérico de
API, el resto de los endpoints ya exige JWT válido como barrera.

### Alta de acceso con contraseña temporal (E61-A)

Todo acceso creado por el sistema (personal, primer ADMIN, importación de alumnos) pasa por
`identity.api.TemporaryCredentialsIssuer.issueTemporaryCredentials(personId)`: genera una
contraseña aleatoria (`TemporaryPasswordGenerator`, 14 caracteres sin look-alikes), la guarda
hasheada con `person.must_change_password = true`, revoca las sesiones previas, audita
`TEMPORARY_CREDENTIALS_ISSUED` y manda UN mail (`EmailService.sendTemporaryCredentials`) con el
link `app.frontend.base-url` + `/login` y la contraseña, después del commit y sin persistirla en
ningún evento ni log. Devuelve `IssuedTemporaryCredentials(personId, email)`, nunca la contraseña.
Volver a llamarla sobre la misma persona sirve de reenvío: invalida la contraseña anterior.

Mientras el flag esté activo, `PasswordChangeRequiredFilter` responde `403 PASSWORD_CHANGE_REQUIRED`
a todo salvo `GET /me`, `PUT /me/password` y `/auth/**`. `PUT /me/password` (actual + nueva, con la
política vigente, nueva distinta de la actual) baja el flag, marca el email como verificado y
revoca las sesiones: el front lleva a `/login`. `/auth/forgot-password` sigue siendo solo para quien
olvidó una contraseña propia; al completarla con el código también baja el flag.

La temporal vence a las 24 h (`auth.temporary-password.validity-hours`, columna
`person.temporary_password_expires_at`). Vencida, el login con ella responde `401
TEMPORARY_PASSWORD_EXPIRED` (solo si la contraseña coincide) y la cuenta sigue pendiente
(`must_change_password` queda activo): se reemite con un reset o con «Olvidé mi contraseña». Los
resets pedidos por la institución (personal, alumno) y la confirmación de preinscripción usan la
misma emisión (`TemporaryCredentialsReissuer` para los casos de uso), no el flujo por código.

`JWT_SECRET` no tiene default en `application.properties` a propósito — el boot
falla explícito si falta. Para correr local ver
[docs/context/debugging.md](debugging.md).

## Dominio y DDD

El proyecto ya sigue objetos de dominio reales (`Person`, `Role`,
`SubjectSection`, `AcademicOfferingCycle`-tipo de conceptos), no DTOs anémicos
con lógica en un "manager". Antes de agregar un service nuevo, primero mirá si la
regla de negocio pertenece a un método de la entidad (invariante propio) o si
necesita coordinar varias entidades (ahí sí es un domain service). Para elegir
qué patrón táctico DDD aplicar en un caso concreto, usá la skill `design-patterns`.

## Antes de asumir que un endpoint existe

Varias specs de roadmap ya se escribieron asumiendo endpoints que después
resultaron no existir (ejemplo real: `GET /me` no existía, solo había `PUT /me`,
se agregó recién en la Fase 1 del frontend). **Grepeá el controller real antes de
escribir contra un endpoint** — no confíes en lo que diga una spec vieja de
Obsidian sin verificar.

Permisos extendidos por persona (E70 R22 y R23): `PermissionGate` suma y resta al permiso del rol las extensiones vigentes de `person_permission_extension` (`ADDED` agrega, `REDUCED` quita). La lectura pasa por `PersonPermissionSnapshotCache`, que guarda el snapshot de cada persona 30 segundos: un permiso agregado, quitado o vencido puede tardar hasta 30 s en verse en otra sesión, salvo que se invalide la entrada de esa persona después del commit (lo registra R24). La propiedad `app.person-permissions.enabled` (`PERSON_PERMISSIONS_ENABLED`, por defecto `true`) apaga la evaluación de extensiones.

Roles dinámicos (E70 R20): `/roles` crea (`POST`), edita (`PATCH`), borra (`DELETE`) y restaura la base (`POST /{code}/restore-base`) con `identity.manage_roles`, fijo al Director. Un rol creado no recibe los permisos nuevos de migraciones futuras (D11): una migración que agrega un permiso lo siembra por nombre de rol en `role_permission` y en `role_base_permission`, nunca en los roles creados desde la app. Solo el Director queda habilitado para asignar un rol nuevo (`role_manages`). La clasificación consulta, cambio o plata de cada permiso sale de `PermissionActionKind` y viaja como `kind` en `GET /permissions/catalog`; un permiso nuevo cae en `CHANGE` (o `MONEY` si es de `billing`) salvo que su acción empiece con `read`, `view`, `preview`, `download`, `access_all` o `simulate`.
