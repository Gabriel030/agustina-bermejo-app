# Datos de alumno para la importación por CSV (E63-A)

Estado del código: `origin/develop` @ `83bddc67` (20-dic-2026). Todo lo que sigue sale del código real; las citas son `archivo:línea` relativas a `backend/src/main/java/com/red_escuela/backend/` salvo que se indique otra raíz.

## 1. Resumen para decidir

- **No hay un «importador de alumnos» aparte.** El alumno entra por el bloque `PERSONS` (alumnos **y** docentes, columna `role`), y su carrera y cohorte entran por otro archivo, `PROGRAM_ENROLLMENTS` (`dataimport/domain/ImportEntityType.java:3-16`). Para cargar un alumno completo hacen falta **dos archivos**: personas e inscripciones a carrera. Antes tienen que existir la carrera y el ciclo anual de la cohorte (ver §9.2).
- **Hoy la importación NO crea login.** Crea la persona sin contraseña, sin acceso al sistema y con el mail sin verificar (`identity/api/HistoricalPersonRecorder.java:106-108`) y el módulo tiene prohibido por contrato dar acceso o mandar correos (`dataimport/package-info.java`, rótulo «No hacer»).
- **El login hoy sale de una «oleada de invitaciones»** (módulo `notification/invitation`): un paso aparte, manual, que manda un mail con un link de activación de un solo uso que vence a los 7 días (`identity/api/ActivationTokenIssuer.java:59`, `application.properties:65`); la persona elige su contraseña. **No es** el flujo de E61 (contraseña temporal + cambio obligatorio): eso es lo que implementa la sesión `e61-credenciales` (issue #2525) y todavía está en 0 % (comentario `REPORTE-TABLERO` del #2525).
- **El mail es el dato crítico**: es obligatorio, único y es la única llave de contacto para el login. Un alumno sin mail **no entra al lote** (§4).
- **Importar no se puede si facturación no está en `OFF`** (`dataimport/specialist/ImportBatchProgressRecorder.java:58`). El valor por defecto al aprovisionar es `OFF` (`application.properties:261`), pero hay que **confirmarlo en el servidor** antes de la carga (§9.2).
- **Único cambio de código (20-dic):** se rechaza al importar el mail del alumno igual al de su responsable (§10). La entrega de credenciales queda para E61 (§9.1).

## 2. Qué acepta hoy el importador de personas

Fuente: `dataimport/importer/PersonImportDefinition.java` (PID en adelante). La plantilla descargable es `GET /data-imports/templates/PERSONS` (`dataimport/controller/DataImportController.java:169-172`, archivo `resources/dataimport/templates/PERSONS.csv`).

**La cabecera tiene que ser exacta**: las 29 columnas, sin repetir, sin columnas de más, con mayúsculas y minúsculas tal cual; el orden no importa (`dataimport/specialist/ImportFileStager.java:66, 104-117`). Si falta o sobra una, se rechaza el archivo entero. Las columnas que no se tienen se dejan **vacías**, no se borran.

### 2.1 Columnas de `PERSONS`

| Columna del CSV | ¿Obligatoria? | Formato y ejemplo | Regla de validación (código) | Va a |
|---|---|---|---|---|
| `documentType` | No (vacío = `DNI`) | `DNI`, `PASSPORT` u `OTHER` | Otro valor → `DOCUMENT_TYPE_INVALID` (PID:184) | `person.document_type` |
| `dni` | **Sí** | `30123456` (se aceptan puntos y espacios: `30.123.456`) | Se limpia quitando `.` y espacios (`ImportValueParser.java:23-25`). DNI: 7 u 8 dígitos; pasaporte u otro: 4-20 alfanuméricos (`shared/domain/DocumentType.java:7-9`). Vacío → `DOCUMENT_NUMBER_REQUIRED`; mal formato → `DOCUMENT_NUMBER_INVALID` (PID:190-193) | `person.dni` |
| `firstName` | **Sí** | `Lucía` | No vacío; máx. 255 (PID:77-78, 35) | `person.name` |
| `lastName` | **Sí** | `Fernández` | No vacío; máx. 255 | `person.lastname` |
| `role` | **Sí** | `STUDENT` (alumno) o `INSTRUCTOR` (docente) | Otro valor → `ROLE_INVALID` (PID:81) | rol `ALUMNO` / `DOCENTE` + fila en `student` o perfil de docente |
| `sex` | No | `F`, `M`… | Texto libre, máx. 255; sin validación de valores | `person.sex` |
| `birthDate` | **Sí para alumnos** | `1992-04-18` o `18/04/1992` | Fecha real; no futura; falta → `BIRTH_DATE_REQUIRED` (PID:86-94, 269-276) | `person.birth_date` |
| `email` | **Sí** | `lucia.fernandez@ejemplo.com` | Vacío → `EMAIL_REQUIRED` («quien no tiene queda fuera del lote», PID:199). Formato: `algo@algo` sin espacios (`shared/domain/EmailAddress.java:11`), se pasa a minúsculas. Repetido en el archivo → `EMAIL_DUPLICATED_IN_FILE` (PID:63-70); ya existe en el sistema → `EMAIL_ALREADY_REGISTERED` (PID:114-116) | `person.email` (login) |
| `phone` | No | `3512345678` | Máx. 30 | `person.phone_number` |
| `nationality` | No | `Argentina` | Máx. 255 | `person.nationality` |
| `street`, `city`, `province`, `postalCode` | No | `Av. Colón 1250`, `Córdoba`, `Córdoba`, `5000` | Máx. 255 c/u (en el alta manual calle y ciudad sí son obligatorias: `frontend/src/features/identity/pages/NuevoAlumno.jsx:44,47`) | `address` |
| `legacyFile` | No | `L-4471` | Máx. 255 | legajo anterior |
| `registeredAt` | No (alumnos) | `2021-03-01` o `01/03/2021` | Fecha real, no futura (PID:225-231) | `student.registered_at` (fecha de ingreso al instituto, **no** es la cohorte) |
| `status` | No (vacío = `ACTIVE`) | `ACTIVE` o `INACTIVE` | Otro valor → `STATUS_INVALID` (PID:218-223) | persona `ACTIVE`/`INACTIVE` |
| `withdrawalDate` | No (alumnos) | `2023-12-01` | Fecha real, no futura, no anterior a `registeredAt` (PID:225-235). Con baja la persona queda `INACTIVE` (`HistoricalPersonRecorder.java:109-111`) | `student.withdrawn_at` |
| `guardianFirstName`, `guardianLastName`, `guardianDni`, `guardianRelationship`, `guardianPhone` | **Sí si el alumno es menor de 18** | `Claudia`, `Gómez`, `18765432`, `Madre`, `3514445566` | Falta cualquiera → `GUARDIAN_REQUIRED_FOR_MINOR` (PID:238-243). Mayoría de edad = 18 (`identity/policy/LegalAge.java:7`) | responsable en `student` |
| `guardianDocumentType` | No | `DNI` | Solo se acepta `DNI` (PID:251-254) | — |
| `guardianEmail` | No | `claudia.gomez@ejemplo.com` | Si viene, formato válido (PID:259-266). **Ojo**: si es igual al mail del alumno, la fila se rechaza (`STUDENT_EMAIL_SAME_AS_GUARDIAN`, §10) | responsable en `student` |
| `emergencyContactFirstName`, `emergencyContactLastName`, `emergencyContactRelationship`, `emergencyContactPhone` | **Sí si el alumno es menor de 18** | `Marcos`, `Fernández`, `Hermano`, `3519876543` | Falta cualquiera → `EMERGENCY_CONTACT_REQUIRED_FOR_MINOR` (PID:244-247) | contacto de emergencia |

Reglas generales de texto: se recortan espacios y se colapsan los espacios repetidos (`ImportValueParser.java:16-21`); todo texto de 255 caracteres como máximo y teléfonos de 30 (PID:209-215).

### 2.2 Columnas de `PROGRAM_ENROLLMENTS` (carrera, cohorte, año de ingreso)

Fuente: `dataimport/importer/ProgramEnrollmentImportDefinition.java` (PEID en adelante). Plantilla: `GET /data-imports/templates/PROGRAM_ENROLLMENTS`.

| Columna del CSV | ¿Obligatoria? | Formato y ejemplo | Regla de validación | Va a |
|---|---|---|---|---|
| `documentType` | No (vacío = `DNI`) | `DNI` | Igual que en personas (PEID:100) | une con la persona |
| `dni` | **Sí** | `30123456` | Debe existir en el archivo de personas del lote o ya en el sistema, si no → `STUDENT_NOT_FOUND` (PEID:133-138) | une con la persona |
| `programName` | **Sí** | `Tecnicatura Superior en Administración` | Texto exacto de la carrera ya cargada (bloque `PROGRAMS`); si no existe → `PROGRAM_NOT_FOUND` (PEID:138) | `program_enrollment.program_id` |
| `enrollmentDate` | **Sí** | `2022-03-15` o `15/03/2022` | Fecha real, no futura (PEID:104-112) | fecha de inscripción |
| `status` | **Sí** | `ENROLLED`, `PAUSED`, `COMPLETED`, `WITHDRAWN` | Valor del enum; `COMPLETED`/`WITHDRAWN` exigen `completionDate` (PEID:114-117) | estado de la inscripción |
| `completionDate` | Solo si `COMPLETED`/`WITHDRAWN` | `2024-12-10` | No futura ni anterior a `enrollmentDate` (PEID:118-121) | fecha de egreso o baja |
| `withdrawalDate` | No | `2023-12-01` | Solo con `status=WITHDRAWN` (PEID:122) | baja |
| `cohortYear` | **Sí** | `2022` (entre 1990 y 2100) | No posterior al año actual (PEID:124-126). Exige que exista el **ciclo anual** de esa carrera y año (bloque `TERMS`, `termType=ANNUAL`); si no → `COHORT_ANNUAL_CYCLE_NOT_FOUND` (PEID:139-144) | `program_enrollment.entry_year` (migración `V242__program_enrollment_entry_year.sql`) y cohorte |
| `intake` | **Sí** | `FIRST` o `SECOND` (cuatrimestre de ingreso) | Valor del enum `HistoricalCohortIntake` (`billing/api/HistoricalCohortIntake.java:3-5`) | cohorte (`billing`, inactiva y sin reglas de cobro) |

Un alumno **solo puede tener una inscripción por carrera** (clave `dni|carrera`): repetirla → `PROGRAM_ENROLLMENT_ALREADY_EXISTS` (PEID:92, 160-164). No hay «plan de estudios» por alumno: el plan es de la carrera (bloque `CURRICULUM`); el alumno queda atado a carrera + cohorte.

## 3. Qué pasa con el login hoy

| Pregunta | Respuesta (con cita) |
|---|---|
| ¿Se crea usuario al importar? | Se crea la **persona** con rol `ALUMNO`, pero **sin contraseña, sin acceso (`grantSystemAccess=false`) y sin mail verificado** (`HistoricalPersonRecorder.java:106-108`). No puede iniciar sesión. |
| ¿Se manda mail al importar? | **No.** El módulo tiene prohibido enviar correos o dar acceso (`dataimport/package-info.java`). |
| ¿Cuándo y cómo se manda la invitación? | Cuando alguien con permiso crea una **oleada de invitaciones** sobre un lote ya importado (`POST /invitation-waves`, permiso `notification.manage_invitation_waves`, `notification/invitation/controller/InvitationWaveController.java:99-100`) y la **inicia** (`/start`, permiso `notification.send_invitation_wave`, líneas 155-156). Cada destinatario recibe un link `…/activar?token=…` de un solo uso, vence a los 7 días, y elige su propia contraseña (`notification/invitation/specialist/ActivationInvitationEmailFactory.java:16-33`). |
| ¿A quién NO se le manda? | Sin mail (`NO_EMAIL`), ya activo (`ALREADY_ACTIVE`), no elegible (`NOT_ELIGIBLE`: persona `INACTIVE`, sin mail o sin rol alumno, `ActivationTokenIssuer.java:42-49`), en otra oleada (`IN_OTHER_WAVE`) o con el mismo mail que su responsable (`SHARED_EMAIL`) (`notification/invitation/domain/InvitationExclusionReason.java`; `InvitationRecipientSendTransaction.java:87-91`). **Los alumnos dados de baja (`INACTIVE`) nunca reciben invitación.** |
| Topes | Hasta 5000 destinatarios por oleada (`app.invitation-wave.max-recipients`, `InvitationWaveSettings.java:14`), 3 intentos por destinatario, y el proveedor de mail tiene tope global de **300 mails por día** (`app.broadcast.providers.brevo.daily-limit`, `application.properties:316`): la oleada exige que su tope diario no lo supere (`CreateInvitationWaveService.java:30-34`). Con 600 alumnos activos son al menos 2 días de envío. |
| ¿Se puede deshacer? | El lote se puede deshacer **mientras nadie haya activado la cuenta**; una persona con contraseña o acceso bloquea el deshacer (`HistoricalPersonRecorder.java:137-139, 150-153`). Ver §9.2. |

## 4. Datos imprescindibles para poder crear el login

Para que una persona pueda recibir credenciales hacen falta **todas** estas condiciones (hoy y con E61):

1. **Mail válido y único** en el sistema (y no compartido con su responsable). Es lo que usa el sistema para mandar el acceso.
2. **DNI válido y único** (`documentType` + `dni`): identifica a la persona y evita el alta doble.
3. **Nombre y apellido**.
4. **Rol `STUDENT`**.
5. **Estado `ACTIVE`** sin fecha de baja: los inactivos no reciben credenciales.
6. **Fecha de nacimiento** (obligatoria para alumnos; define si es menor y exige datos del responsable).
7. Si es **menor de 18**: responsable (nombre, apellido, DNI, vínculo, teléfono) y contacto de emergencia (nombre, apellido, vínculo, teléfono). Sin eso la fila se rechaza.
8. Para que entre a **su carrera**: una fila en `PROGRAM_ENROLLMENTS` con carrera, fecha, estado, `cohortYear` e `intake`.

### Alumnos sin mail

Hoy **no hay camino de importación para un alumno sin mail**: la fila queda en error `EMAIL_REQUIRED` y, con «importar solo las filas válidas», se omite (`ImportBatchProgressRecorder.java:61`). Tampoco el alta manual lo admite (`NuevoAlumno.jsx:41`, el mail es obligatorio y se valida como email).

Opciones, con mi recomendación:

| Opción | Consecuencia |
|---|---|
| **A. La secretaría consigue un mail para cada alumno antes de cargar** (recomendada) | El login y la recuperación de contraseña funcionan. Se cargan todos de una sola vez. El mail puede ser de un familiar **si no es el mismo que el del responsable** (sino la fila se rechaza). |
| B. Cargar primero a los que tienen mail y dejar la lista de pendientes en un Excel aparte | Es lo que hace el sistema hoy sin cambios. Los pendientes se dan de alta de a uno con «Nuevo alumno» cuando consigan mail. |
| C. Inventar mails (`dni@instituto…`) | **No recomendado**: mandaría credenciales a una casilla que nadie lee, y es una regla de privacidad y de seguridad del dueño (no la tomo yo). |

## 5. Duplicados

- **Por documento**: la clave natural de una persona es `tipo:número` (`PID:55-60`). Repetida **dentro del archivo** → `DNI_DUPLICATED_IN_FILE` (error en la segunda fila, `ImportBatchValidator.java:116-120`). Ya existente **en el sistema** → estado `CONFLICT`, no se pisa (`PID:109-113`, `ImportBatchValidator.java:199-201`).
- **Por mail**: se compara en minúsculas, dentro del archivo y contra todas las personas del sistema (`PID:63-70, 114-116`).
- **Re-subir el mismo archivo** es seguro: las filas ya cargadas con el mismo contenido quedan `UNCHANGED` (`ImportBatchValidator.java:195-196`); subir un archivo nuevo del mismo bloque reemplaza el anterior mientras el lote no esté cargado (`ImportFileStager.java:68-72`).
- **Un mismo DNI con dos mails** o **dos DNI con el mismo mail** se rechazan: la secretaría debe resolverlo antes (ver hoja del §8).

## 6. Formato del archivo y límites

| Tema | Regla (cita) |
|---|---|
| Codificación | **UTF-8**, con o sin BOM (`ImportCsvParser.java:17, 20-27`). La plantilla se descarga con BOM para que Excel respete los acentos. |
| Separador | Coma o punto y coma: se elige solo el más frecuente en la primera línea (`ImportCsvParser.java:44-48`). Excel en castellano suele guardar con `;` y funciona. |
| Comillas | Estándar: el texto con coma o salto de línea va entre comillas dobles; una comilla se escribe `""` (`ImportCsvParser.java:55-75`). |
| Cabecera | Primera línea, exacta (§2). |
| Fechas | `yyyy-MM-dd` (`2021-03-01`) o `d/M/yyyy` (`1/3/2021`, `01/03/2021`) (`ImportValueParser.java:10-11, 35-47`). Con `/` siempre se lee día/mes/año. |
| Tamaño máx. por archivo | **5 MB** (`app.dataimport.max-file-size`, `application.properties:147`; el límite de subida por archivo es el mismo, `:145`; por pedido 10 MB, `:146`). Se cambia con `DATA_IMPORT_MAX_FILE_SIZE` y `MULTIPART_MAX_FILE_SIZE`. |
| Filas máx. por archivo | **50.000** (`ImportFileStager.java:31`). |
| Tanda de carga | 200 filas por transacción (`ImportBatchCommitter.java:9`). |
| Un archivo por bloque | Cada bloque (`PERSONS`, `PROGRAM_ENROLLMENTS`…) es un archivo aparte dentro del mismo lote. |

Para 5 MB y 29 columnas sobra por cientos de alumnos: el límite real es el tope de mails por día, no el archivo.

## 7. CSV de ejemplo (5 filas, todo ficticio)

No son datos reales (documentos y mails inventados). Verificados a mano contra las reglas de §2; **no los corrí contra el validador** (hay que subirlos a un lote de prueba, §9.2).

**`personas.csv`** (bloque `PERSONS`; se muestran las 29 columnas):

```csv
documentType,dni,firstName,lastName,role,sex,birthDate,email,phone,nationality,street,city,province,postalCode,legacyFile,registeredAt,status,withdrawalDate,guardianFirstName,guardianLastName,guardianDocumentType,guardianDni,guardianRelationship,guardianPhone,guardianEmail,emergencyContactFirstName,emergencyContactLastName,emergencyContactRelationship,emergencyContactPhone
DNI,30111001,Ana,Pérez,STUDENT,F,1992-04-18,ana.perez@ejemplo.com,3510000001,Argentina,Calle Uno 100,Córdoba,Córdoba,5000,L-0001,2024-03-01,ACTIVE,,,,,,,,,Luis,Pérez,Hermano,3510000002
DNI,38222002,Bruno,Gómez,STUDENT,M,2001-09-02,bruno.gomez@ejemplo.com,3510000003,Argentina,Calle Dos 200,Córdoba,Córdoba,5000,,15/03/2025,ACTIVE,,,,,,,,,,,,
DNI,45333003,Carla,Ríos,STUDENT,F,2009-06-30,carla.rios@ejemplo.com,,Argentina,Calle Tres 300,Villa Carlos Paz,Córdoba,5152,,2026-03-02,ACTIVE,,Marta,Ríos,DNI,20444004,Madre,3510000004,marta.rios@ejemplo.com,Marta,Ríos,Madre,3510000004
PASSPORT,AB123456,Diego,Silva,STUDENT,M,1998-12-05,diego.silva@ejemplo.com,3510000005,Uruguay,,,,,,2023-03-01,INACTIVE,2024-07-15,,,,,,,,,,,
DNI,27555005,Elena,Vega,INSTRUCTOR,F,1980-02-11,elena.vega@ejemplo.com,3510000006,Argentina,Calle Cinco 500,Córdoba,Córdoba,5000,,,ACTIVE,,,,,,,,,,,,
```

Qué muestra cada fila: (1) alumna completa con contacto de emergencia; (2) fecha `dd/MM/yyyy` y columnas opcionales vacías; (3) **menor de 18** con responsable y contacto de emergencia obligatorios; (4) alumno con **pasaporte** y baja (queda `INACTIVE`, no recibirá login); (5) **docente** (`INSTRUCTOR`, no necesita fecha de nacimiento ni datos de responsable).

**`inscripciones.csv`** (bloque `PROGRAM_ENROLLMENTS`):

```csv
documentType,dni,programName,enrollmentDate,status,completionDate,withdrawalDate,cohortYear,intake
DNI,30111001,Tecnicatura Superior en Administración,2024-03-01,ENROLLED,,,2024,FIRST
DNI,38222002,Tecnicatura Superior en Administración,15/03/2025,ENROLLED,,,2025,FIRST
DNI,45333003,Tecnicatura Superior en Administración,2026-03-02,ENROLLED,,,2026,FIRST
PASSPORT,AB123456,Tecnicatura Superior en Administración,2023-03-01,WITHDRAWN,2024-07-15,2024-07-15,2023,FIRST
```

Requieren que `Tecnicatura Superior en Administración` exista como carrera y que haya ciclos anuales 2023, 2024, 2025 y 2026 de esa carrera (§8). El docente no lleva inscripción.

## 8. Hoja para la secretaría: «qué columnas tiene que traer la planilla»

> **Planilla de alumnos para cargar al sistema**
>
> Una fila por alumno. Pueden mandarla en Excel o Google Sheets; nosotros la pasamos a CSV. Si algún dato no lo tienen, dejen la celda vacía; pero los marcados con ★ no pueden faltar.
>
> **Del alumno**
> - ★ Tipo de documento (DNI, pasaporte u otro) y ★ número (sin puntos si se puede).
> - ★ Nombre y ★ apellido (como figuran en el legajo).
> - ★ **Correo electrónico propio, que lo lea el alumno, y que no se repita con otro alumno.** Con ese mail va a entrar al sistema: sin mail no se puede dar el acceso. Si es menor, no puede ser el mismo mail que el de su responsable.
> - ★ Fecha de nacimiento (día/mes/año).
> - Teléfono, sexo, nacionalidad, domicilio (calle, ciudad, provincia, código postal), número de legajo anterior.
> - Fecha de ingreso al instituto.
> - Estado: activo o dado de baja; si hay baja, la fecha.
>
> **De su carrera**
> - ★ Nombre de la carrera, **escrito siempre igual** (el mismo texto en toda la planilla).
> - ★ **Año de ingreso** (cohorte) y ★ **cuatrimestre de ingreso** (1.º o 2.º).
> - ★ Fecha de inscripción a la carrera.
> - ★ Situación: cursando, pausado, egresado o dado de baja (con fecha si egresó o se dio de baja).
>
> **Si el alumno es menor de 18 años (todos obligatorios)**
> - Responsable: nombre, apellido, DNI, vínculo (madre, padre, tutor…), teléfono. Correo del responsable (opcional).
> - Contacto de emergencia: nombre, apellido, vínculo, teléfono.
>
> **Antes de mandarla, revisen**: que no haya dos filas con el mismo DNI ni con el mismo mail; que ningún mail esté escrito con errores (`gmial`, espacios, sin `@`); que los menores tengan sus datos de responsable. Los alumnos de baja pueden venir en la planilla, pero **no reciben acceso**.

## 9. Brecha para el login con contraseña temporal (E61) y plan de carga

### 9.1 Qué falta

El importador **no necesita cambios de columnas** para E61: ya trae mail, DNI, rol y estado. Lo que faltaba está del lado de la **entrega del acceso** y es de E61 (#2525): la parte de identidad ya está en `develop` y queda la oleada.

**Contrato pedido a E61 y lo que quedó en `develop`** (E61 lo implementó en #2532 como `TemporaryCredentialsIssuer.issueTemporaryCredentials(personId)`, en `identity/api`; revisado el 21-dic-2026 contra `origin/develop`):

| # | Contrato pedido | Qué hay en `develop` | Estado |
|---|---|---|---|
| 1 | Un emisor con `issue(personId)` que devuelva el mail a mandar, sin guardar el texto claro | `issueTemporaryCredentials(personId)` (`TemporaryCredentialsIssuer.java:49`) **manda el mail él mismo** después del commit (`TemporaryCredentialsMailer`, línea 66) y devuelve solo `IssuedTemporaryCredentials(personId, email)`. La contraseña en claro no se guarda | Cumplido con otra forma: el emisor tiene un camino para alumnos que devuelve la clave en memoria y no manda mail; el mail lo arma la oleada |
| 2 | Mismas precondiciones que `ActivationTokenIssuer` (persona `ACTIVE`, con mail, rol `ALUMNO`, sin contraseña previa) y mismas excepciones | Solo exige mail (`TemporaryCredentialsEmailMissingException`, línea 54). No mira estado, rol ni contraseña previa | **Brecha**: la oleada tiene que seguir clasificando `ALREADY_ACTIVE` y `NOT_ELIGIBLE` antes de llamar al emisor |
| 3 | Contraseña temporal fuerte, `grantSystemAccess=true`, `mustChangePassword=true` (V600) | `mustChangePassword=true` y vencimiento (líneas 58-59). No toca `grantSystemAccess`, y el login no lo exige: alcanza con contraseña y estado `ACTIVE` (`CredentialLoginTransaction.java:70`) | Cumplido para entrar; `grantSystemAccess` no hace falta |
| 4 | Idempotente: reenviar rota la temporal; a quien ya cambió la contraseña, rechaza | Cada llamada rota la temporal y cierra las sesiones abiertas (línea 63). **No rechaza** a quien ya cambió la contraseña: se la pisa con una temporal nueva | **Brecha**: `retry-failed` y reanudar una oleada no pueden llamar al emisor para quien ya activó; lo cubre la misma clasificación del punto 2 |
| 5 | Un solo mail por persona | Un mail con link a `/login` y la contraseña temporal | Cumplido |
| 6 | Vencimiento documentado | `auth.temporary-password.validity-hours=24` (`application.properties:84`); el login rechaza la temporal vencida (`CredentialLoginTransaction.java:78`) | Cumplido, pero 24 horas contra los 7 días del link de hoy (ver pregunta abierta) |
| 7 | No tocar `HistoricalPersonRecorder.record` | Sin cambios de #2532 | Cumplido. Una persona con temporal emitida ya tiene contraseña, así que bloquea el deshacer del lote igual que hoy (§3) |

**Estado de la oleada (22-dic-2026, E61):** la oleada ya entrega contraseña temporal. `TemporaryCredentialsIssuer.issueStudentTemporaryCredentials(personId, validity)` (en `identity/api`) no manda mail: devuelve la clave en memoria y la oleada arma el mail (`TemporaryCredentialsInvitationEmailFactory`) con seguimiento de entrega. Antes de emitir aplica las precondiciones de los puntos 2 y 4: quien ya eligió su contraseña (`password` no nulo y `mustChangePassword=false`) se rechaza con `PersonAlreadyActivatedException` y la oleada lo marca `ACTIVATED` sin tocar su contraseña; persona inactiva, sin mail o sin rol `ALUMNO` se excluye como `NOT_ELIGIBLE`; quien tiene una temporal pendiente se reemite y la anterior deja de servir. Los tokens `/activar` ya enviados siguen funcionando.

**Decisión del dueño (pregunta abierta resuelta):** la temporal de la oleada dura 7 días por defecto y el ADMIN la configura por instituto entre 1 y 30 días (`PUT /invitation-waves/settings`, columna `institution.invitation_temporary_password_validity_days`, V685). La del alta de personal sigue en 24 horas.

**Cambios aditivos en el importador y su entorno (estimación):**

| Cambio | Dónde | Estimación |
|---|---|---|
| Ninguno en columnas ni validaciones del CSV | `dataimport` | 0 |
| Cambiar la fuente del acceso de la oleada: `InvitationActivationTokenRequester` y `ActivationInvitationEmailFactory` pasan a usar el emisor de E61 en vez de `ActivationTokenIssuer` (mantener el link `/activar` para quienes ya tienen invitación) | `notification/invitation` | ~0,5-1 día (S): 2 clases y los tests de la oleada |
| Validar al **importar** que `email` ≠ `guardianEmail` (decidido el 20-dic, ver §10) | `PersonImportDefinition.validateGuardianDocument` | Hecho (XS) |
| Opcional: subir `BROADCAST_BREVO_DAILY_LIMIT` si el proveedor lo permite | variable de entorno | 0 de código |

Decisión: no se toca `notification/invitation` desde E63; el cambio de la oleada lo hace E61.

### 9.2 Plan de carga real

**Antes de empezar**
1. Confirmar con Plataforma que la facturación del instituto está en `OFF` (si no, el commit falla con `BillingModeNotOffException`, `ImportBatchProgressRecorder.java:58`).
2. Confirmar que existe un usuario con los permisos `dataimport.*` y `notification.*_invitation_wave` (el ADMIN).
3. Bajar las plantillas (`/data-imports/templates/{TIPO}`) y confirmar los límites (§6).

**Orden** (cada bloque referencia a los anteriores; el validador lo exige: `ImportBatchValidator.java:123-130`)

| Paso | Bloque | Qué se carga |
|---|---|---|
| 0 | **Feriados** | No son un bloque del importador: los carga el ADMIN en el calendario (E61, punto 4). Que estén antes de abrir comisiones y asistencia |
| 1 | `PROGRAMS` | Carreras |
| 2 | `SUBJECTS` | Materias |
| 3 | `CURRICULUM` (+ `PREREQUISITES`) | Plan de estudios y correlativas |
| 4 | `TERMS` | Ciclos: años y cuatrimestres; **hace falta un ciclo `ANNUAL` por cada año de cohorte** |
| 5 | `PERSONS` | Docentes y alumnos |
| 6 | `PROGRAM_ENROLLMENTS` | Carrera + cohorte de cada alumno |
| 7 | (después, solo si hay historia) `SECTIONS`, `SECTION_ENROLLMENTS`, `GRADE_ITEMS`, `ATTENDANCES`, `GRADUATIONS`, `MIRROR_PAYERS` | Fuera del alcance de esta planilla |

Carreras, materias, plan y correlativas son estructura y **se conservan aunque se deshaga el lote** (`ImportRollbackTransaction.java:41-42`): cargarlas bien la primera vez.

**Corrida de prueba con 10 alumnos**
1. Crear un lote «PRUEBA 10 alumnos» y subir `PERSONS` y `PROGRAM_ENROLLMENTS` con 10 filas reales que incluyan: un menor, un adulto, un docente, un alumno de baja y un mail con error a propósito.
2. **Validar** (`POST /data-imports/{id}/validate`). El resultado debe dar 9 filas válidas y 1 error con el código esperado (`EMAIL_INVALID`). Descargar el reporte (`GET /data-imports/{id}/report.csv`).
3. **Importar solo las filas válidas** (`commit` con `onlyValidRows=true`), no sellar.
4. Verificar en el padrón: 9 alumnos/docentes, con carrera y cohorte, **sin acceso al sistema** (no pueden loguearse todavía).
5. Con E61 ya mergeado: crear una oleada chica sobre ese lote (2-3 destinatarios con mails propios del equipo) y comprobar mail, contraseña temporal y cambio obligatorio.
6. **Deshacer el lote** (`GET /data-imports/{id}/rollback-preview` y `POST …/rollback` escribiendo la palabra de confirmación) **antes** de activar ninguna cuenta; verificar que el padrón vuelve a estar vacío.

**Cómo revertir un lote**
- Mientras nadie haya activado la cuenta: `rollback-preview` (muestra qué se borra) y después `rollback` con la palabra de confirmación (`DataImportController.java:150-161`). Se borran personas, inscripciones y todo lo creado por el lote, **menos** carreras, materias, plan y correlativas.
- **Después de que una persona entró o recibió acceso, ya no se puede deshacer esa persona** (`HistoricalPersonRecorder.java:137-139`) y el rollback del lote se frena con «ya tiene acceso al sistema». La corrección pasa a ser a mano (baja y alta desde la pantalla).
- **Sellar** el lote (`/seal`, confirma con palabra) lo deja definitivo (`ImportBatch.java:89-91, 104-108`): hacerlo recién después de verificar y de que la mayoría haya entrado.
- Lo que no se puede deshacer nunca es un mail ya enviado: por eso la invitación va **después** de verificar el padrón, nunca junto con la importación.

**Qué verificar después de la carga real**
- Cantidades: filas del reporte contra la planilla de la secretaría (personas y inscripciones por carrera y por cohorte).
- Ningún alumno con carrera pero sin cohorte, ninguna carrera con cero alumnos inesperada.
- Menores: que tengan responsable y contacto de emergencia.
- Bajas: que figuren inactivas.
- Padrón: pedir a la secretaría 5 alumnos al azar para comparar fila por fila.
- Antes de invitar: la oleada informa cuántos quedan excluidos por `NO_EMAIL`, `SHARED_EMAIL` o `NOT_ELIGIBLE`: **revisar esa lista** (descargable con `GET /invitation-waves/{id}/report.csv`).
- Después de invitar: seguir la oleada (enviados, fallidos, rebotes), reintentar fallidos y repartir en días según el tope de 300 mails.

## 10. Decisiones del dueño (20-dic-2026)

- **Alumnos sin mail: no se cargan.** El mail es obligatorio y único (opción A); la secretaría tiene que conseguirlo antes de cargar. No se inventan mails.
- **Mail del alumno igual al de su responsable: se rechaza al importar** con el código `STUDENT_EMAIL_SAME_AS_GUARDIAN` (columna `email`), en vez de descubrirlo recién al enviar la invitación (`SHARED_EMAIL`). Está implementado en `PersonImportDefinition.validateGuardianDocument`.
