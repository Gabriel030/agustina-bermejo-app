# E70 · Roles dinámicos: alta y baja de roles, permisos por rol (dinero incluido), pantallas definidas en base de datos y varios roles por persona

> Estado: **aprobada por Gabriel el 23-dic con cambios** (D1–D13 decididas, ver sección 3; D13 cambió y se sumó D14). No hay código. Issue de la épica: #2698.
> **Sin mockup** (indicación de Gabriel, 23-dic): la pantalla «Roles y permisos» que ya existe se mantiene y se le suman controles chicos con los componentes existentes: «Nuevo rol», «Quitar rol», el indicador de permisos ampliados o reducidos y «Restaurar base» (sección 9).
> **Enmienda del 1-ene-2027:** el dueño aprobó mockups que reemplazan lo anterior para crear y editar roles (R20, R21, R21b: https://claude.ai/artifact/9mGfecgvpZnEziDSoyccY6) y para los roles de una persona (R19: https://claude.ai/artifact/YXE8yKBhTXLxjwmdzWaUay). Donde este documento diga «sin mockup», rigen esos mockups y sus decisiones, comentadas en #2698.
> Base verificada: `origin/develop` `8e8803acc` del 23-dic-2026. Los tres anexos del #2698 se hicieron sobre `ef8877670`; lo que difiere está marcado.
> Migraciones: el número se toma **justo antes de mergear** (`scripts/next-migration.sh`; hoy daría V685). Esta spec no reserva bloque.

## 1. Qué se pide y alcance

Gabriel pidió (22-dic) que el Director pueda, **sin cambios de código**: (1) crear y quitar roles; (2) modificar los permisos de cada rol, **incluidos los de dinero**; (3) con eso, definir qué pantallas ve cada rol; (4) asignar más de un rol a una persona. Cada pantalla valida rol **y** permisos de la grilla, ambos salidos de la base. El rol **Alumno** queda fijo. Las acciones de dinero dejan de estar fijas al Director (reemplaza la decisión de #1108).

Dentro: modelo de rol con rasgos, `role_permission` con clave foránea, herencia del Subdirector materializada, cierre de todo lo que hoy queda abierto para un rol desconocido, alcance de datos «limitado por defecto, `*_all` lo amplía», permiso en cada ruta y acción del front, URLs de staff sin prefijo de rol, destinatarios de avisos por permiso, permisos de dinero explícitos, varios roles por persona, permisos base por rol con las personalizaciones del Director guardadas aparte (D14), API de alta, edición y baja de roles, la pantalla existente alimentada por esa API y, en esa misma pantalla, «Nuevo rol» (copia permisos de otro rol), «Quitar rol», el indicador de diferencias con la base y «Restaurar base».

Fuera: el rol Alumno (sigue fijo y fuera de la grilla, DC-43); `PLATFORM_ADMIN` y `/platform/**` (siguen fijos); cambiar quién recibe qué aviso más allá de lo decidido en D6; ampliar el catálogo de permisos por motivos ajenos a la épica; los arreglos puntuales del Director #2694 y #2697 (no esperan a esta épica).

## 2. Contexto verificado (`origin/develop` `8e8803acc`, 23-dic-2026)

Lo que **ya sirve** y se reutiliza:

- `person_role` es muchos a muchos (PK `person_id, role_id`; `role_id` con `on delete restrict`: no se puede borrar un rol asignado).
- `shared/permission/PermissionGate.java` suma los permisos de **todos** los roles; `PermissionSnapshotCache` (TTL 30 s, por instancia) se invalida tras commit en `PermissionGridEditor`; el token lleva la lista `roles`; `/me/permissions` devuelve la unión.
- 670 de 915 endpoints usan `@RequiresPermission[WithoutInheritance]`. `PermissionGridRoles.names()` ya lee la tabla `role`: un rol nuevo aparecería solo en la grilla del backend.
- Auditoría de cambios sensibles (`recordPermissionSensitiveChanged`, `sensitiveConfirmed`) y `director_irrevocable`.
- Herramientas de red de seguridad: `security/AuthorizationMatrix*` (matriz endpoint × rol), `architecture/PermissionGateCoverageTest`, `PermissionRules`, `BillingRoleDecisionClassificationTest`; en el front `routes/__snapshots__`, `routeTable.test.jsx`, `menuAccess.test.jsx`, `permissionMenu.test.jsx`.

Lo que **impide** un rol dinámico (reverificado hoy):

| # | Hallazgo | Evidencia (comando o archivo) |
|---|---|---|
| H1 | Un rol nuevo quedaría **sin restricción** (fail-open): asistencia, libro de clase y asistencia docente solo acotan si el rol es `DOCENTE`; montos solo se ocultan a `PRECEPTOR`; el alcance de situación de pago (#2064, hecho en #2431) solo acota a «PRECEPTOR sin otro rol»; el front concede la pantalla si el rol no está en `PERMISSION_FILTERED_ROLES` o no tiene entrada en el JSON | `AttendanceController.java`, `ClassBookController.java`, `TeacherAttendanceController.java`, `shared/module/PreceptorAmountsVisibilityPolicy.java`, `billing/collections/service/PreceptorEnrollmentScopeGuard.java`, `frontend/src/routes/permissionGating.js` |
| H2 | Un rol nuevo quedaría **sin funcionar** (fail-closed): no es «personal», nadie puede asignarlo, no aparece en listados, no recibe avisos, no admite `billing.*`, no tiene árbol de rutas en el front | `StaffRoleAssignmentPolicy.STAFF_ROLES`, `StaffVisibilityPolicy`, `NotificationTopic`, `PermissionRoleEligibility`, `frontend/src/routes/roleConfig.js` |
| H3 | `role_permission.role` es texto sin FK a `role` (V285): renombrar o borrar un rol huerfaniza permisos y crear otro con el mismo nombre los hereda | V285 |
| H4 | `audit_log.actor_role` es `varchar(30)` y `role.name` admite 50: un rol de 31+ caracteres rompe toda operación auditada de esa persona | V243, V5 |
| H5 | Quitar `fixed_to_director` deja revocable `identity.manage_permission_grid` (su irrevocabilidad sale de ese flag, no de `director_irrevocable`, que V515 puso solo en 7 lecturas de billing) | V534, V515, `PermissionGridEditor` |
| H6 | La herencia Subdirector → Administrativo existe solo en código (`RoleInheritance`) y en el front (`withSubdirectorInheritance`); la grilla no la muestra | `shared/permission/RoleInheritance.java`, `frontend/src/routes/featureRoutes.jsx` |
| H7 | «Un solo rol de personal» asumido con `findFirst()` sobre un `Set` (no determinista): autoriza altas, bajas y reactivaciones sobre un rol al azar | `StaffRoleAssignmentPolicy.resolveStaffRole`, `StaffSearchReader`, `StaffReactivator`, `WithdrawStaffTransaction`, `ChangeStaffRoleTransaction` |
| H8 | El front decide pantallas, menú y acciones por el **segmento de la URL** (rol activo), el backend por la **unión**: con dos roles se contradicen | `hooks/useActiveRole.js`, `lib/activeRole.js` |
| H9 | `DOCENTE` está fijo en `/me/*` por decisión DC-48 (9-dic) y la épica lo libera: esta spec **reemplaza DC-48** (ver D7) | `docs/cell/decisions.md` |

Cifras reproducibles hoy (distintas de las del anexo, que contaba también constantes y seeds):

```
git grep -nE '"(DIRECTOR|SUBDIRECTOR|ADMINISTRATIVO|PRECEPTOR|DOCENTE|ALUMNO|PLATFORM_ADMIN)"|hasRole\(|Role\.(DIRECTOR|SUBDIRECTOR|ADMINISTRATIVO|PRECEPTOR|DOCENTE|ALUMNO)' -- backend/src/main/java | wc -l     # 131
git grep -n 'currentActorIsDirector' -- backend/src/main/java | wc -l                                                       # 32
git grep -nE "roles: \[" -- frontend/src/features | wc -l                                                                # 366 (incluye líneas de tests y mocks; el anexo contó 172 declaraciones de ruta)
```

La clasificación por línea (anexo de backend, 140 líneas) es la que se usa en la sección 5; el número exacto no importa: lo que importa es que la **baja de la línea base** llegue a cero (sección 5.4). Hoy `git grep hasRole(` da `ALUMNO` ×36, `DOCENTE` ×10 y `PLATFORM_ADMIN` ×1.

Corrección a los anexos: la V674 duplicada que mencionaba el anexo de modelo **ya no existe** en develop (hoy hay una sola, `V674__person_created_at.sql`; la última es `V684`).

## 3. Decisiones de Gabriel

Sin respuesta, los workers **no avanzan en lo que bloquea**. Todas llevan recomendación. Las D1–D7 son las del #2698; D8–D13 aparecieron al bajar el diseño y D14 la pidió Gabriel al aprobar. **Gabriel las resolvió el 23-dic: rige el bloque «Resueltas» de abajo, no la columna «Recomendación»**, y quedan registradas como filas DC en `docs/cell/decisions.md`.

| # | Decisión | Opciones | Recomendación | Bloquea |
|---|---|---|---|---|
| D1 | Quien tiene un permiso de dinero delegado, ¿aplica directo o sigue generando solicitud al Director? | (a) permiso aparte por familia de operación, **apagado por defecto**; (b) quien tiene el permiso de la operación aplica directo; (c) todo sigue siendo solicitud | (a). Se siembra a Director y Subdirector (lo que hoy hacen) y a nadie más. `decide_authorization_request` manda para decidir y se mantiene «no aprobar lo propio» | R10, R11a-c, R12, R15c |
| D2 | ¿Se liberan también los permisos fijos que no son de facturación (4 de CRM, 2 de inscripción, `read_permission_grid`)? | (a) sí, salvo administrar roles y grilla; (b) solo dinero | (a): pasan a `sensitive = true`; quedan fijos `manage_permission_grid` y los nuevos `manage_roles` / `assign_roles` | R12 |
| D3 | ¿Subdirector pasa a rol común, sin herencia? | (a) copia independiente de Administrativo con los permisos materializados; (b) conserva `parent_role_id` | (a). Excepción: no copiar `identity.read_student_withdrawal_reason` (hoy `allowsWithoutInheritance`) | R2 |
| D4 | Docente y preceptor a la vez: con permisos sumados ve todo lo del preceptor, no solo sus comisiones. Hoy manda `isTeacher` y lo restringe | (a) alcance efectivo = el más amplio de los roles que otorgan el permiso; (b) mantener la restricción docente | (a). Es un cambio de comportamiento: va declarado en el PR de R3 | R3, R18 |
| D5 | Menú de quien tiene varios roles | (a) unificado con la unión de permisos, sin selector entre roles de staff (solo Alumno / Staff / Plataforma); (b) selector de rol activo | (a). Elimina las contradicciones de H8 | R16, R17, R19 |
| D6 | Destinatarios de avisos | (a) por permiso (`RecipientsByPermission`); (b) tabla tópico → rol configurable | (b) si no se quiere cambiar quién recibe qué: el Director tiene todos los permisos y pasaría a recibir avisos de secretaría (`HOLIDAY_CALENDAR_ADMINISTRATION`, `CLOSURE_SECRETARIAT`, `ENROLLMENT_SECRETARIAT`). Híbrido propuesto: permiso específico «recibir aviso» por tópico sembrado a los roles actuales | R8 |
| D7 | ¿Qué rol puede asignar cuál? | (a) tabla `role_manages(actor, objetivo)` editable por el Director, sembrada idéntica a hoy, nunca puede gestionar Director ni Platform Admin; (b) permiso `assign_roles` genérico | (a), más la regla «solo roles cuyos permisos sean subconjunto de los propios». Con esto `DOCENTE` deja de ser rol fijo (reemplaza DC-48) | R1, R5, R18, R20 |
| D8 | Los GET de catálogo hoy abiertos a **cualquier autenticado** (cursos, programas, materias, comisiones, planes, grupos de electivas, períodos, feriados, `informative-sessions`, `payment-config`, `qr-image`; 35+7 endpoints) | (a) lista blanca explícita `@OpenToAuthenticated` verificada por ArchUnit, porque el Alumno los necesita; (b) un permiso de lectura por catálogo | (a) para lo que el Alumno usa; (b) solo para los que no (`payment-config`, `qr-image` a revisar) | R7 |
| D9 | ¿Se puede otorgar o quitar el rol Director desde la app del instituto? | (a) no (hoy `requireNotDirector`); (b) sí, con invariante «nunca sin Director activo» | (a) en esta épica; el primer Director sigue naciendo por plataforma | R18, R20 |
| D10 | ¿Alumno puede convivir con roles de personal? (hoy sí) | (a) sí, como hoy; (b) no | (a). El rol Alumno sigue fijo y no se puede quitar ni dar desde esta pantalla | R18 |
| D11 | ¿Un rol creado después recibe los permisos nuevos de migraciones futuras? | (a) no: solo los roles de sistema los reciben; al crear, «copiar de»; (b) sí, con un «rol base» | (a). Es lo que hoy hace toda migración (siembra por nombre); se documenta en `docs/context/backend.md` en R20 | R20 |
| D12 | Nombre visible del Director: el front muestra «ADMIN» en la grilla y «Director» en el resto | (a) «Director» en todas partes; (b) «Admin» | (a). Es `label` editable de un rol de sistema | R1 |
| D13 | ¿La pantalla «Roles y permisos» gana controles de alta y baja de roles? | (a) solo por API; (b) sí, en la pantalla | **Resuelta (b), con cambio del 23-dic:** el Director crea y quita roles desde la pantalla actual con «Nuevo rol» (copia los permisos de otro rol) y «Quitar rol». No lleva mockup y va como rebanada propia, R21b, justo después de la pantalla alimentada por datos y no al final | R21b |
| D14 | Permisos base por rol y personalización del Director | (a) base más diferencias guardadas aparte; (b) un solo conjunto sin referencia | **Resuelta (a):** cada rol tiene una lista de permisos base (para los roles actuales, la que tienen hoy; para un rol nuevo, la del rol del que se copió). El Director agrega o quita sobre esa base y eso queda como personalización separada. La pantalla muestra por rol cuántos permisos están ampliados y cuántos reducidos, marca cada permiso que difiere y ofrece «Restaurar base» por rol (sección 4.6) | R1, R20, R21b |

**Resueltas por Gabriel el 23-dic (rigen sobre la columna «Recomendación»):** D1 aplicar sin aprobación es un permiso aparte, apagado por defecto. D2 se liberan todos los permisos fijos del Director salvo administrar roles y la grilla. D3 el Subdirector pasa a copia independiente. D4 se mantiene la propuesta (alcance efectivo más amplio; cambio de comportamiento declarado en R3). D5 menú unificado. D6 avisos híbridos: por permiso y ajustables por el Director desde la grilla (cada tópico tiene su permiso «recibir aviso», sembrado a los roles actuales). D7 tabla `role_manages` más la regla de subconjunto; reemplaza DC-48. D8 lista blanca explícita para lo que usa el Alumno; lo demás pide permiso. D9 el rol Director no se da ni se quita desde la app. D10 el Alumno convive con roles de personal. D11 un rol nuevo copia al crear y no hereda permisos de migraciones futuras. D12 se muestra «Director» y no «ADMIN». D13 y D14 como en sus filas.

## 4. Modelo propuesto

### 4.1 Tabla `role` (todo **PROPUESTA** hasta la aprobación)

| Columna | Qué es |
|---|---|
| `name` (existente) | **Código inmutable**, único, `^[A-Z][A-Z0-9_]{2,29}$` (máximo 30: cabe en `audit_log.actor_role` aunque no se amplíe; igual R1 lo amplía a 50) |
| `label` | Nombre visible editable (hasta 60). Inicial: el que muestra la app hoy (D12) |
| `description` | Existente |
| `system` | `true` para DIRECTOR, ALUMNO, PLATFORM_ADMIN: no se renombra el código, no se borra, no pierde `manage_permission_grid` |
| `staff` | Es personal (reemplaza `STAFF_ROLES` y `PermissionRoleEligibility` cuando es `false` para Alumno) |
| `teaches` | Puede dictar comisiones: crea perfil de instructor y es elegible como docente (`CreateStaffTransaction`, selectores de docente) |
| `admits_preceptor_assignment` | Admite asignación de comisiones/cohortes y coberturas (`AssignPreceptorTransaction`, `CreatePreceptorCoverageTransaction`, `PreceptorCoverageReassigner`, `StaffSetupCounter`) |
| `assignable_as_owner` | Puede ser responsable de prospecto o de caso de cobranza (reemplaza `ProspectAssigneePolicy` y `CollectionCaseKeeper.ELIGIBLE_ROLES`) |
| `money_access` | `NONE` / `OPERATIONAL` / `FINANCE`: reemplaza los dos escalones de `PermissionRoleEligibility` (`BILLING_STAFF_ROLES` = D, S, A, P; `BILLING_FINANCE_ROLES` = D, S, A para 3 lecturas) |
| `display_order` | Orden en selectores, grilla y listados (reemplaza `ROLE_ORDER` y la prioridad de `ReceiptUploader`) |
| `version` | Concurrencia optimista al editar |

`role_permission`: columna `role_id bigint` con FK a `role(id)` `on delete cascade` y `unique (role_id, permission_id)`; `role varchar` se conserva hasta la contracción (R20-bis) y se rellena por nombre. Si el relleno deja huérfanos, **la migración aborta**.

`role_manages(actor_role_id, target_role_id)`: PK compuesta, FKs. Reemplaza `CREATABLE_ROLES_BY_ROLE` y `VISIBLE_ROLES_BY_ROLE`. Sembrada idéntica a hoy: ADMINISTRATIVO y SUBDIRECTOR → DOCENTE, PRECEPTOR; DIRECTOR → DOCENTE, PRECEPTOR, ADMINISTRATIVO, SUBDIRECTOR. Nunca puede apuntar a DIRECTOR ni PLATFORM_ADMIN (check de aplicación y test).

Datos sembrados a los roles actuales (la migración **reproduce** lo que hoy hace el código):

| Rol | system | staff | teaches | admits_preceptor_assignment | assignable_as_owner | money_access |
|---|---|---|---|---|---|---|
| DIRECTOR | sí | sí | no | no | sí | FINANCE |
| SUBDIRECTOR | no | sí | no | no | sí | FINANCE |
| ADMINISTRATIVO | no | sí | no | no | sí | FINANCE |
| PRECEPTOR | no | sí | no | sí | sí | OPERATIONAL |
| DOCENTE | no | sí | sí | no | no | NONE |
| ALUMNO | sí | no | no | no | no | NONE |
| PLATFORM_ADMIN | sí | no | no | no | no | NONE |

(Los rasgos de DIRECTOR salen de `ProspectAssigneePolicy`, `PermissionRoleEligibility` y `StaffRoleAssignmentPolicy` leídos hoy; R1 agrega un test que compara cada columna con la constante de código que reemplaza **antes** de borrarla.)

### 4.2 Permisos nuevos (nombres **PROPUESTA**, se fijan en la rebanada que los crea)

- Alcance total: `attendance.access_all_sections`, `announcement.access_all_sections`, `billing.read_payment_standing_all`, `billing.view_amounts`, `catalog.view_prices_when_billing_off`, `billing.view_all_authorization_requests` (o se usa `decide_authorization_request`).
- Dinero sin aprobación, uno por familia (D1): precios y configuración; descuentos, exenciones y becas; notas de crédito y anulaciones; reembolsos; cobro y cobro retroactivo (`billing.register_backdated_payment`); excepciones de bloqueo por deuda y cohortes.
- Administración de roles: `identity.manage_roles`, `identity.assign_roles` (fijos al Director, `director_irrevocable`, `sensitive`).
- Recepción de avisos por tópico (D6, si se elige la variante híbrida).
- Permisos de lectura que hoy no existen por pantalla (Oferta académica, Gestión académica, Períodos, Aulas, Turnos, Feriados, Avisos, Reuniones informativas, Inscriptos): se **identifican en R14** contra el backend; no se asume que exista uno por pantalla.

### 4.3 Alcance de datos: «limitado por defecto, `*_all` lo amplía»

El permiso habilita la acción. Sin el permiso de alcance total del recurso, el usuario ve la **unión de sus vínculos en datos**: comisiones que dicta ∪ asignaciones y coberturas de preceptor ∪ tribunales de mesa ∪ pedidos propios. No se mira el nombre del rol, no hay tabla nueva y falla cerrado. Es el patrón que ya usan `attendance.read_all_change_requests` y `evaluation.read_all_exam_boards`. Un `DataScopeResolver` en `shared` devuelve `{unrestricted, sectionIds, cohortIds}` (generaliza `AttendanceRiskScope`). Alternativa descartada: tabla `role_scope(role, recurso, ALL|ASSIGNED|TEACHING|OWN)`, porque duplica la grilla y `ASSIGNED`/`TEACHING` no son niveles sino fuentes que se suman.

Con varios roles (D4, enmendada por DC-194): la persona entra con un rol activo y el alcance es el de ese rol; no se suman permisos ni alcances entre roles.

**Enmienda DC-194 (23-dic).** Gabriel reemplazó DC-130: quien tiene varios roles elige el rol activo con un selector y ve solo los permisos de ese rol, sin unión. Dentro de cada rol, una persona puede tener permisos extendidos propios (ampliados o reducidos respecto del rol base). Efecto en las rebanadas: R3 no afirma nada sobre varios roles; R17 (menú), R18 (autorización «por todos los roles» → por el rol activo; token con rol activo) y R19 (selector de rol activo) se rediseñan, y los permisos extendidos por persona necesitan su propia rebanada y su modelado (pendiente de spec). Las frases de esta spec sobre unión de permisos entre roles quedan sin efecto.

### 4.4 Protecciones del Director (se conservan y refuerzan)

1. Solo el Director edita la grilla: se mantienen el permiso fijo y el chequeo `ROLE_DIRECTOR` de `PermissionGridEditor`.
2. `role.system = true` en DIRECTOR: no se borra, no se renombra el código, no pierde `manage_permission_grid` (hoy lo cubre `DirectorFixedPermissionNotRevocableException`; R12 agrega `director_irrevocable = true` a `identity.manage_permission_grid` y `identity.read_permission_grid`).
3. Nunca queda sin Director activo: `LastActiveDirectorException` ya existe y el invariante se aplica a toda asignación múltiple.
4. Nadie asigna más de lo que puede: `role_manages` y subconjunto de permisos (D7). PLATFORM_ADMIN invisible y no asignable.
5. No se borra un rol con personas asignadas: la FK lo impide; el backend lo valida antes y responde 409 legible con el conteo. El backend valida siempre.
6. Cada endpoint nuevo exige `reason` y audita; se amplían `ck_audit_log_action` y `ck_audit_log_entity_type` (patrón dinámico al final de V285) con `ROLE_CREATED`, `ROLE_UPDATED`, `ROLE_DELETED`, `PERSON_ROLES_CHANGED`.

### 4.5 Sesiones y caché

Un cambio de **permisos** impacta en ≤30 s (TTL del `PermissionSnapshotCache`, invalidado tras commit en la instancia que escribe). Un cambio de **asignaciones** revoca las sesiones de la persona (`sessionRevoker.revokeAllSessions`, como `ChangeStaffRoleTransaction`). Alta, edición y baja de rol invalidan el caché. Con varias instancias el TTL de 30 s sigue siendo el techo (límite conocido, se documenta).

### 4.6 Permisos base y personalización (D14, **PROPUESTA** de modelado)

Dos conjuntos por rol, con un solo sentido de lectura:

- `role_base_permission(role_id, permission_id)`: la **base**. Para los 7 roles actuales la siembra la migración con lo que tienen hoy (idéntica a `role_permission`). Para un rol nuevo se copia **al crearlo** desde los permisos efectivos del rol de origen en ese momento; después la base de un rol solo cambia por una migración (D11: un rol nuevo no hereda permisos futuros, así que una migración solo agrega a la base de los roles que ya existen).
- `role_permission(role_id, permission_id)`: el conjunto **efectivo** que ya leen `PermissionGate`, el caché y el JWT. No cambia su lectura ni su forma.

La personalización no se guarda como una tercera tabla: es la **diferencia calculada** entre los dos conjuntos, así que no puede quedar desfasada. `ampliados = efectivo − base` y `reducidos = base − efectivo`. Cada cambio de la grilla sigue escribiendo `role_permission` con su motivo y su auditoría, como hoy.

Reglas:

1. Un permiso fijo (candado) nunca difiere de la base: no se puede quitar ni agregar.
2. «Restaurar base» de un rol: deja `role_permission` igual a `role_base_permission` en una sola transacción, con motivo obligatorio, auditoría (qué se agregó y qué se quitó), invalidación del caché y revocación de sesiones afectadas, igual que cualquier cambio de la grilla. Si al restaurar se **agregan** permisos sensibles, pide la misma confirmación de sensibles.
3. Si una migración agrega el permiso P a un rol, lo inserta en la base **y** en el efectivo (nunca queda como diferencia).
4. Borrar un rol borra su base y su efectivo (`on delete cascade`).
5. La API expone por rol `addedCount` y `removedCount`, y por celda `differsFromBase` con `ADDED`, `REMOVED` o nada. El indicador y la marca salen de esos campos; la pantalla no calcula nada.

## 5. Estrategia para reemplazar los usos de nombres de rol

### 5.1 Qué se hace con cada categoría (clasificación del anexo de backend)

| Cat. | Qué es | Líneas | Reemplazo |
|---|---|---|---|
| a | Control de acceso por nombre | 26 | `@RequiresPermission` o rasgo; el DOCENTE de `/me/teaching-*` y `/me/evaluation-config` pasa a `teaches` o a un permiso `*.own` (R6) |
| b | Alcance de datos por nombre | 12 | `DataScopeResolver` + permiso `*_all` (R3, R4, R5) |
| c | Destinatarios de avisos | 19 | `RecipientsByPermission` o tabla tópico → rol, según D6 (R8) |
| d | Semántica fija legítima (Alumno, Director, Platform Admin) | 58 | **Se queda**, pero detrás de una única clase `FixedRoles` (constantes `STUDENT`, `DIRECTOR`, `PLATFORM_ADMIN`) |
| d' | Rasgo del rol atado al nombre («dicta», «admite asignación», «es personal») | 13 | Atributo de `role` (R5, R9, R12) |
| e | Seed y demo | 12 | Se quedan; se mueven a un `SeedRoles` en `demo`/`specialist` y la regla los exime por paquete |

Consumidores indirectos que no suman en la tabla pero hay que cubrir: «¿es Director/Subdirector?» (32 llamadas a `currentActorIsDirector[OrSubdirector]`, vía `requestedByDirector` / `DirectorApprovable`: la rebanada grande, R10/R11); la herencia (`RoleAuthorityExpander`, `PermissionGate`, `PersonRecipientFinder`, `StaffRoleSegmentStrategy`, `AuditTrail`, R2); y los `findFirst()` (R18).

### 5.2 Orden: de lo que falla abierto a lo que solo se ve feo

1. Primero lo **fail-open** (b y las visibilidades): son el riesgo de seguridad y bloquean todo alta de roles.
2. Después los rasgos (d') y las listas de identidad, para que un rol nuevo funcione.
3. Después control de acceso (a) y destinatarios (c).
4. Dinero al final del backend, partido en tres PR, porque cambia quién puede aplicar sin aprobación.
5. El front sigue el orden de la sección 6 y no empieza a quitar prefijos de rol hasta que cada ruta tenga su permiso.

### 5.3 Cada reemplazo es una **paridad**

Toda rebanada de reemplazo deja el comportamiento idéntico para los 7 roles sembrados y lo prueba con la foto de R0: se siembran los permisos o rasgos nuevos **exactamente** a quienes hoy pasan la regla (por ejemplo `billing.apply_*_without_approval` → DIRECTOR y SUBDIRECTOR; `decide_authorization_request` → DIRECTOR; `register_backdated_payment` → DIRECTOR). El único cambio de comportamiento declarado es D4.

### 5.4 Cómo se evita que vuelvan (línea base que baja)

- `architecture/PermissionRules` hoy prohíbe `hasRole` y `ROLE_*` pero **no** el literal suelto `"DIRECTOR"`. R0 crea `RoleNameLiteralRule` con `FreezingArchRule` y una lista de excepciones por paquete (`FixedRoles`, `SeedRoles`, migraciones). Cada rebanada **solo baja** la línea base congelada (`archunit-frozen/`, autorizado solo para bajas por DC-43).
- Del lado del front, un test de Vitest que falla si aparece una cadena de rol de staff (`'DIRECTOR'`, `'PRECEPTOR'`, …) en `frontend/src` fuera de una lista permitida (`lib/fixedRoles.js`, tests, mocks); línea base congelada que baja igual.
- **Puerta de preparación** (clave para «no dejar un rol a medio funcionar»): R0 crea `backend/src/test/resources/role-readiness-gaps.txt`, una lista de brechas conocidas (una por línea: «un rol vacío ve asistencia de todas las comisiones», «un rol vacío no aparece en la grilla», …), y un test `DynamicRoleReadinessIT` que falla si la lista **no coincide** con el comportamiento real. Cada rebanada borra las líneas que cierra. El endpoint de alta de roles (R20) **no compila a master** mientras la lista tenga una línea: el test de arquitectura `RoleCreationRequiresNoOpenGapsTest` lo exige. Así no existe un instante en que un rol se pueda crear y quede a medias.

## 6. Plan de rebanadas

### 6.1 Principios

1. **Ninguna rebanada permite crear roles** hasta R20. Hasta ahí el sistema tiene los mismos 7 roles y cada rebanada solo cambia **de dónde sale** la decisión, no la decisión.
2. Cada rebanada es mergeable sola, deja la CI verde y el comportamiento observable idéntico, con su test de paridad.
3. Expand → migrate → contract: nada se borra hasta que lo nuevo lleva un release en producción (R20-bis).
4. Un solo dueño por archivo entre rebanadas en paralelo (columna «Archivos»).

### 6.2 Grafo de dependencias y paralelismo

```
R0 ─┬─ R1 ─┬─ R2 ───────────────────────────────┐
    │      ├─ R3 ─ R4 ─ R10 ─ R11a/b/c ─ R12 ───┤
    │      ├─ R5 ─┬─ R6                         │
    │      │      ├─ R9                         ├─ R20 ─ R21 ─ R21b ─ R20-bis
    │      │      └─ R18 ─────────────┐         │
    │      ├─ R7                      │         │
    │      └─ R8 (necesita D6)        │         │
    └─ R13 (contrato /me y /roles; después de R2, R7) ─ R14 ─┬─ R15a/b/c ─┤
                                                             ├─ R16 ─ R17 ─ R19 (necesita R18)
```

- **Paralelo seguro:** R2, R3, R5, R7 después de R1; R6 y R9 después de R5; R8 aparte de todo. R15a/b/c entre sí (dominios distintos).
- **Cuellos:** R1 (todo cuelga), R14 (todo el front), R10→R11→R12 (dinero, secuencial).
- **Archivos compartidos:** `PermissionRoleEligibility` (R5 lo lee, R12 lo reemplaza: R12 espera a R5); `routes/featureRoutes.jsx` (R2 front y R14: R14 espera a R2); `NotificationTopic` solo R8.

### 6.3 Rebanadas

Convención común: cada una pide ≤100k tokens y un objetivo con valor observable. **Verificación backend** = `backend/dev-test` (o el comando de `docs/context/testing.md` que corresponda) + `./mvnw spotless:apply`; **front** = `npx vitest run <ruta>`, lint y build. Todas incluyen el test de paridad de R0 en verde.

**R0 · Fotos de paridad y puerta de preparación** (solo tests)
- Depende de: —. Paralelo con: nada (todo parte de acá).
- Objetivo: congelar el comportamiento actual para que cada rebanada lo reproduzca.
- Archivos: `backend/src/test/**/security/RolePermissionSnapshotIT` (nuevo: permisos efectivos por rol **con herencia**, en archivo `role-effective-permissions.json`), `DynamicRoleReadinessIT`, `role-readiness-gaps.txt`, `architecture/RoleNameLiteralRule` y su archivo congelado; front: `routes/roleRouteMatrix.test.jsx` (ruta × rol × visible, incluida subruta y Subdirector heredado) y el test de cadenas de rol.
- Fuera: cualquier cambio en `src/main`.
- Criterios: (1) `RolePermissionSnapshotIT` compara por **conjunto** `(rol, permission.code)` y falla si se agrega o quita uno; (2) hay test de que una grilla **editada** por el Director se refleja en la foto; (3) `role-readiness-gaps.txt` lista al menos las brechas H1 y H2 y el IT falla si una brecha deja de ser cierta sin borrarse la línea; (4) la matriz del front falla al cambiar un solo `roles:`.
- Verificación: `backend/dev-test`; `npx vitest run src/routes`.

**R1 · Modelo expand** (migración)
- Depende de: R0 y D12. Paralelo con: nada.
- Objetivo: columnas nuevas de `role`, `role_permission.role_id`, `role_manages`, ampliar `audit_log.actor_role` a 50, `role_base_permission` sembrada idéntica a `role_permission` (4.6), sembrado idéntico (4.1). **Ningún acceso cambia; el código sigue leyendo por nombre.**
- Archivos: `db/migration/V<n>__role_model.sql`, entidades `Role`, `RolePermission`, repositorios de `identity`.
- Fuera: endpoints, lectura de rasgos por el código, borrar `role_permission.role`.
- Criterios: (1) IT de migración: base en la versión previa → foto `(role, code)` → migrar → igualdad exacta por conjunto; (2) si hay huérfanos la migración aborta (test con una fila huérfana); (3) un test por rasgo compara el valor sembrado con la constante de código que lo reemplazará; (4) `RolePermissionSnapshotIT` sigue verde; (5) para los 7 roles `role_base_permission` es igual por conjunto a `role_permission` y la diferencia calculada es vacía.
- Verificación: `backend/dev-test`, `scripts/next-migration.sh --check <n>`.

**R2 · Materializar la herencia del Subdirector** (D3)
- Depende de: R1. Paralelo con: R3, R5, R7.
- Objetivo: copiar a `role_permission` de SUBDIRECTOR los permisos de ADMINISTRATIVO (menos `read_student_withdrawal_reason`) y borrar `RoleInheritance` y sus 5 consumidores; la grilla muestra la verdad.
- Archivos: migración, `shared/permission/RoleInheritance.java`, `config/RoleAuthorityExpander.java`, `PermissionGate.java`, `identity/api/PersonRecipientFinder.java`, `StaffRoleSegmentStrategy.java`, `shared/audit/service/AuditTrail.java`, `config/JwtAuthenticationFilter.java`.
- Fuera: el `withSubdirectorInheritance` del front (R14).
- Criterios: (1) foto de R0 idéntica; (2) `git grep RoleInheritance -- backend/src/main` sin resultados; (3) Subdirector no ve el motivo de baja (test); (4) test de sabotaje: quitar un permiso a Administrativo **no** se lo quita a Subdirector (ahora son copias).
- Verificación: `backend/dev-test`.

**R3 · Alcance de datos I: asistencia y anuncios**
- Depende de: R1. Paralelo con: R2, R5, R7.
- Objetivo: `DataScopeResolver` en `shared`; `attendance.access_all_sections` y `announcement.access_all_sections` sembrados a quienes hoy ven todo; sin el permiso se ve la unión de vínculos.
- Archivos: `shared/scope/DataScopeResolver`, `AttendanceController`, `ClassBookController`, `TeacherAttendanceController`, `AnnouncementController` (`isLegacyStaff`), `announcement/specialist/SectionMembershipChecker`, migración de permisos, `role-readiness-gaps.txt`.
- Fuera: montos y situación de pago (R4); `hasRole('DOCENTE')` de `/me` (R6).
- Criterios: (1) un rol de prueba **sin permisos** ve cero comisiones en los cuatro controllers; (2) el resolver decide solo por los permisos y vínculos de las authorities de la autenticación, sin mirar nombres de rol; qué authorities lleva quien tiene varios roles lo fija la rebanada del rol activo (DC-194), no esta; (3) los 7 roles sembrados: foto idéntica salvo ese caso; (4) se borran las brechas correspondientes.
- Verificación: `backend/dev-test`.

**R4 · Alcance de datos II: montos, precios y situación de pago**
- Depende de: R3. Paralelo con: R5, R7.
- Objetivo: reemplazar `PreceptorAmountsVisibilityPolicy`, `CatalogPriceVisibilityPolicy` y la condición de `PreceptorEnrollmentScopeGuard` por `billing.view_amounts`, `catalog.view_prices_when_billing_off`, `billing.read_payment_standing_all`; un rol con `read_payment_standing` y sin `_all` queda acotado a sus vínculos (cierra #2064 para roles dinámicos).
- Archivos: `shared/module/*Visibility*`, `billing/collections/service/PreceptorEnrollmentScopeGuard`, `PreceptorEnrollmentScopeGuardIT`, `identity/specialist/PermissionGridEditor` (elegibilidad, solo lo necesario para #2431), migración.
- Fuera: quitar `fixed_to_director` (R12).
- Criterios: (1) `PreceptorEnrollmentScopeGuardIT` verde sin mirar el nombre; (2) rol nuevo con `read_payment_standing` ve 404 fuera de su alcance; (3) migración detecta grants `billing.*` previos a Docente/Alumno (lo que #2431 dejó sin revocar) y los **lista** sin revocarlos (decisión posterior, ver 9).
- Verificación: `backend/dev-test`.

**R5 · Rasgos en identity**
- Depende de: R1. Paralelo con: R2, R3, R7.
- Objetivo: `STAFF_ROLES`, `CREATABLE_ROLES_BY_ROLE`, `VISIBLE_ROLES_BY_ROLE`, creación de perfil de instructor, asignación y cobertura de preceptor, conteos de puesta a punto: todo leído de los rasgos y de `role_manages`.
- Archivos: `identity/specialist/StaffRoleAssignmentPolicy`, `identity/policy/StaffVisibilityPolicy`, `identity/api/StaffSearchReader`, `StaffSetupCounter`, `CohortResponsibleAssigner`, `HistoricalPersonRecorder`, `identity/service/{AssignPreceptorTransaction,CreatePreceptorCoverageTransaction,CreateStaffTransaction,StaffRoleChangeImpactReader,ChangeStaffRoleTransaction}`, `specialist/PreceptorCoverageReassigner`.
- Fuera: eliminar `findFirst()` (R18); `PermissionRoleEligibility` (R12).
- Criterios: (1) foto idéntica; (2) un rol de prueba con `staff = true` y `teaches = true` aparece en listados, se puede asignar por quien tiene `role_manages`, y recibe perfil de instructor; (3) `git grep STAFF_ROLES CREATABLE_ROLES_BY_ROLE VISIBLE_ROLES_BY_ROLE -- backend/src/main` sin resultados.
- Verificación: `backend/dev-test`.

**R6 · Docente por rasgo y novedades**
- Depende de: R5. Paralelo con: R9.
- Objetivo: las 10 `@PreAuthorize("hasRole('DOCENTE')")` pasan a `teaches` (decisión D7: reemplaza DC-48); audiencia de novedades (`SaveNewsItemRequest`, `NewsItemRecorder`) admite cualquier rol y el check `V599:21` se reemplaza por FK.
- Archivos: `MeTeachingSectionController`, `MeSectionEvaluationConfigController`, `MeTeachingSectionProgressController`, `announcement/dto/SaveNewsItemRequest`, `NewsItemRecorder`, migración, `architecture/PermissionRules` (retirar la exención de DOCENTE).
- Fuera: la UI de novedades.
- Criterios: (1) un rol de prueba con `teaches` accede a los `/me/teaching-*`; sin `teaches` recibe 403; (2) `git grep "hasRole('DOCENTE')" -- backend/src/main` sin resultados.
- Verificación: `backend/dev-test`.

**R7 · Endpoints sin permiso: denegar por defecto** (D8)
- Depende de: R1. Paralelo con: R2, R3, R5.
- Objetivo: los 35+7 endpoints de catálogo abiertos a cualquier autenticado pasan a lista blanca explícita `@OpenToAuthenticated` o a permiso de lectura; `PermissionGateCoverageTest` falla ante un endpoint nuevo sin anotación.
- Archivos: controllers de academicstructure/enrollment/billing de lectura de catálogo, `architecture/PermissionGateCoverageTest`, migración de permisos de lectura si D8(b).
- Fuera: los 112 `/me/**` (siguen por propiedad; su verificación endpoint por endpoint **no está hecha**: es un criterio de aceptación de esta rebanada), los 20 de plataforma y los 34 públicos.
- Criterios: (1) test: cada endpoint no público tiene permiso o `@OpenToAuthenticated`; (2) los 112 `/me/**` figuran en un informe del PR con «propiedad resuelta en: <clase>» (comando que lo genera); (3) un rol vacío solo accede a lo de la lista blanca.
- Verificación: `backend/dev-test`.

**R8 · Destinatarios de avisos por permiso o tabla** (#2066, D6)
- Depende de: R1 y D6. Paralelo con: todo lo demás del backend.
- Objetivo: reemplazar `NotificationTopic` (13 tópicos) y los listeners por destinatarios resueltos según D6; «tu propuesta» al solicitante.
- Archivos: `notification/domain/NotificationTopic`, `broadcast/audience/specialist/StaffRoleSegmentStrategy`, `BillingOperationNotificationListener`, `CertificateExceptionNotificationListener`, `PreceptorCoverageExpiredNotificationListener`, `PreceptorWithdrawnNotificationListener`, migración.
- Fuera: el cliente (`notificationDestination.js`, R17).
- Criterios: (1) para cada tópico los destinatarios son **idénticos** a hoy con los 7 roles sembrados (test por tópico); (2) el Director **no** recibe los tres avisos de secretaría; (3) un rol nuevo con el permiso recibe el aviso.
- Verificación: `backend/dev-test`.

**R9 · Responsables de prospecto y de cobranza**
- Depende de: R5. Paralelo con: R6.
- Objetivo: `ProspectAssigneePolicy`, `ProspectAssignableStaffReader`, `CollectionCaseKeeper` leen `assignable_as_owner`.
- Archivos: los tres, más sus tests.
- Criterios: (1) foto idéntica; (2) `git grep ELIGIBLE_ROLES -- backend/src/main` sin resultados.
- Verificación: `backend/dev-test`.

**R10 · Dinero I: autorización por permiso**
- Depende de: R3, R4. Paralelo con: R9.
- Objetivo: `AuthorizationRole` y `DirectorAuthorizationHandler` pasan a `decide_authorization_request`; `authorization_request.required_role` → `required_permission` (migrar los pendientes y el check V210); `AuthorizationCallerAccess` por permiso; se mantiene «no aprobar lo propio».
- Archivos: `billing/operation/AuthorizationRole`, `billing/authorization/service/*`, migración, `AuthorizationRequestEndpointsGuardTest`.
- Fuera: «aplicar sin aprobación» (R11).
- Criterios: (1) los pedidos pendientes migrados se resuelven igual; (2) quien tiene el permiso y es el solicitante recibe 403 al decidir; (3) foto idéntica.
- Verificación: `backend/dev-test`; contrato: si cambia, `contracts/openapi.json` + mocks + `domainErrorMessages.js` en el mismo PR y etiqueta `contract-break-approved` (la pide el coordinador).

**R11a/b/c · Dinero II: «aplica sin aprobación» por familia** (D1)
- Depende de: R10 (R11b y R11c de R11a no). Paralelo: a, b y c entre sí si no comparten archivo.
- a: precios, configuración, recordatorios, cohortes. b: descuentos, exenciones, notas de crédito, anulaciones. c: pagos, cobro retroactivo (`CashPaymentDateWithinAdministrativeWindowPolicy`), reembolsos, bloqueo por deuda (`DebtBlockExceptionManager`).
- Objetivo: reemplazar `requestedByDirector` / `currentActorIsDirectorOrSubdirector` (`BillingActorResolver`: Director **o** Subdirector; `PaymentActorResolver`: solo Director: **se respetan ambas diferencias**) por el permiso de la familia, sembrado a quienes hoy aplican sin aprobación.
- Archivos: los resolvers y los use cases de la familia, migración de permisos (con `sensitive = true`), `BillingRoleDecisionClassificationTest`, `docs/billing/decision-registry.md` (D-165, D-229, D-300, D-563).
- Fuera: quitar `fixed_to_director` (R12), el front (R15c).
- Criterios: (1) por operación: quien tenía aplicación directa sigue; quien no la tenía sigue generando solicitud; (2) un rol de prueba con el permiso aplica directo; (3) `git grep currentActorIsDirector -- backend/src/main` baja a cero al cerrar la última (c).
- Verificación: `backend/dev-test` y los IT de billing.

**R12 · Soltar los permisos fijos y la elegibilidad**
- Depende de: R5, R11a-c, D2. Paralelo con: nada.
- Objetivo: `PermissionRoleEligibility` pasa a `money_access`/`staff`; `director_irrevocable = true` en `manage_permission_grid` y `read_permission_grid`; se quita `fixed_to_director` de los permisos de dinero (y los de D2); pasan a `sensitive = true`; se actualizan las descripciones «Solo el Director; no se puede delegar». **La migración no agrega ningún grant: solo vuelve editables las celdas.**
- Archivos: migración, `identity/specialist/PermissionRoleEligibility`, `PermissionGridEditor`, `PermissionGridRoles`, descripciones, tests reescritos: `BillingFixedToDirectorPermissionsIT`, `PermissionGridDelegationIT`, `DelegatedBillingRoleFailSafeIT`, `DirectorPermissionSeedIT` (el Director sigue teniendo todo), `ScreenPermissionsMappingIT`, `PermissionGateCoverageTest`.
- Criterios: (1) el Director no puede quitarse `manage_permission_grid` ni `read_permission_grid` (test); (2) conceder un permiso de dinero exige `sensitiveConfirmed` y deja `PERMISSION_SENSITIVE_CHANGED`; (3) `docs/release/permission-modes-runbook.md`, `docs/context/cell.md` y `docs/api/error-catalog.md` actualizados.
- Verificación: `backend/dev-test`.

**R13 · Contrato `/me` y lectura de roles**
- Depende de: R2, R7. Paralelo con: R12.
- Objetivo: `/me` devuelve cada rol con `code`, `label`, `display_order` y rasgos; endpoint de lectura `GET /roles` (todos, con conteo de personas) para listados y grilla; `GET /staff` y el resto aún con un rol (la lista llega en R18).
- Archivos: `identity/controller`, DTOs, `contracts/openapi.json`, mocks, `domainErrorMessages.js`.
- Criterios: (1) contrato regenerado sin diff inesperado; (2) el front actual sigue funcionando con la forma nueva (campos agregados, no cambiados).
- Verificación: `backend/dev-test` + `npx vitest run src/api`; si es contract-break, etiqueta vía coordinador.

**R14 · Front: permiso en cada ruta y gate fail-closed**
- Depende de: R13 y R2 (front). Paralelo con: R12.
- Objetivo: objeto de ruta `{ path, permission | anyOf | public }` para las 94 declaraciones de staff sin entrada (subrutas incluidas); `screenPermissions.json` desaparece o se genera; estados «cargando» y «error» propios; **sin entrada = denegado**; se borra `PERMISSION_FILTERED_ROLES`; el menú de Preceptor y de Docente filtra por permisos (hoy no lo hace, H0.4 del anexo).
- Archivos: `routes/permissionGating.js`, `featureRoutes.jsx`, `features/*/routes.jsx`, `layouts/PreceptorLayout.jsx`, `DocenteLayout.jsx`, `routes/screenPermissions.json`.
- Fuera: quitar prefijos (R16); acciones (R15).
- Criterios: (1) la matriz de R0: **cada rol actual ve exactamente lo mismo**; (2) un rol de prueba sin permisos no ve ninguna ruta de staff; (3) test: toda ruta de staff declara permiso o `public` explícito (`inicio`, `calendario`); (4) no queda ítem de menú que lleve a «No tenés acceso».
- Verificación: `npx vitest run src/routes`; lint y build.

**R15a/b/c · Front: acciones por permiso** (`useCan(code)`)
- Depende de: R14 (R15c además de R11a-c). Paralelo: a, b y c entre sí.
- a: identidad e inscripción (`LegajoAlumno`, `PadronAlumnos`, `enrollmentChanges.js`, lista de espera, equivalencias). b: evaluación, asistencia y títulos (mesas, cierres, constancias, plantillas, firmantes, WhatsApp). c: billing («ejecuta vs propone»: el backend devuelve `executesImmediately`, que ya existe en una vista previa; bandeja de autorizaciones por un solo permiso).
- Objetivo: la tabla A del anexo de frontend, sin lista de roles en componentes.
- Criterios: (1) en cada archivo tocado `git grep -nE "roleBase|isDirector|roles\.includes" ` baja a cero; (2) sabotaje: quitar un permiso oculta la acción; (3) paridad por rol.
- Verificación: `npx vitest run src/features/<dominio>`; lint y build.

**R16 · Front: direcciones de staff sin prefijo de rol**
- Depende de: R14. Paralelo con: R15.
- Objetivo: un solo árbol de staff (`/inicio`, `/alumnos/:id`, `/precios`, `/aprobaciones[/:tipo[/:id]]`…) con un `StaffLayout`; `/alumno/*` y `/platform_admin/*` se mantienen (el backend genera `/alumno/pagos` y las URLs de retorno de Mercado Pago); redirección de `/{director|subdirector|administrativo|preceptor|docente}/*` al mismo path sin prefijo conservando `search` y `hash`; se eliminan `useRoleBasePath`, los prefijos de breadcrumbs y de notificaciones; se unifican los duplicados (Gestión académica, Aprobaciones; Inicio queda para R17).
- Archivos: `AppRouter.jsx`, `roleConfig.js`, `ProtectedRoute.jsx`, `layouts/*`, `hooks/useBreadcrumb.jsx`, `features/notifications/lib/notificationDestination.js`, `academic-structure/hooks/useRoleBasePath.js` y sus ~30 consumidores, los 9 e2e con URL de rol.
- Fuera: menú e Inicio (R17).
- Criterios: (1) cada URL vieja redirige (test sobre la tabla completa) y conserva query; (2) enlaces persistidos (avisos, novedades `linkUrl`, correos) siguen resolviendo: se verifica por redirección, y la búsqueda de enlaces armados por partes **está pendiente** (no verificada) y es parte del PR; (3) `git grep useRoleBasePath` sin resultados; (4) e2e verdes.
- Verificación: `npx vitest run src/routes`, `npx playwright test` de los 9 e2e afectados, lint y build.

**R17 · Front: menú, Inicio, ayuda y primeros pasos desde permisos**
- Depende de: R16, D5. Paralelo con: R15.
- Objetivo: un catálogo único de ítems de menú filtrado por permiso (`ROLE_MENU` por rol y layouts por rol desaparecen); Inicio por bloques, cada tarjeta declara su permiso y el bloque docente sale de «dicta comisiones»; ayuda por `screens` visibles; primeros pasos por permiso; títulos y rótulos de rol desde `/me`.
- Archivos: `routes/roleMenu.js`, `navModel.js`, `layouts/*`, `workspace/*` (Inicio), `lib/helpAccess.js`, `features/help/*`, `features/onboarding/lib/setupSteps.js`, `lib/activeRole.js`, `pages/RolePicker.jsx`.
- Criterios: (1) el menú de cada rol actual es el mismo que hoy (matriz de R0 extendida a menú); (2) un rol de prueba con un solo permiso ve un solo ítem; (3) `git grep ROLE_MENU` sin resultados.
- Verificación: `npx vitest run src/routes src/features/workspace src/features/help`; lint y build.

**R18a · Rol activo en la autenticación (DC-194)**
- El access token lleva `roles` y `activeRole`; la única autoridad de la sesión es la del rol activo. `POST /auth/refresh` acepta `activeRole` y el front lo manda con el rol de la URL.
- Sin `activeRole`, o con uno que la persona no tiene, queda el primero por `display_order` (Plataforma al final).

**R18b · Varios roles de personal: backend**
- Depende de: R18a, R5, D9, D10.
- Objetivo: «fijar el conjunto de roles» en vez de cambiar uno; se eliminan todos los `findFirst()` de rol; `StaffRoleChangeImpactReader` compara por rol; `GET /staff` y DTOs devuelven `roles: []`; auditoría guarda todos los roles; `LastActiveDirectorException` en toda asignación; `requireCanAssign` se evalúa por cada rol agregado.
- Archivos: `identity/service/*Staff*`, `StaffRoleAssignmentPolicy`, `StaffSearchReader`, `StaffReactivator`, `WithdrawStaffTransaction`, `EmailChangeReviewer`, `shared/audit/service/AuditTrail`, `billing/invoice/dto/ReceiptUploader`, DTOs de staff, `contracts/openapi.json`, mocks.
- Criterios: (1) `git grep -n "findFirst()" -- backend/src/main/java/**/identity` sin hallazgos sobre roles; (2) persona con dos roles: autoriza solo por el activo; (3) nunca queda sin Director activo; (4) el chequeo de docencia activa se dispara al quitar el rol que habilita dictar.
- Verificación: `backend/dev-test`; **contract-break**: etiqueta `contract-break-approved` vía coordinador.

**R19 · Varios roles: front**
- Depende de: R17, R18. Paralelo con: R20.
- Objetivo: alta de personal y «Cambiar rol» con selección múltiple; listados y filtros con varios roles; **DC-194 reemplaza a D5: se agrega un selector de rol activo** (quien tiene varios roles entra con uno y ve solo sus permisos, sin unión; la pantalla del selector pasa por ux-advisor y mockup aprobado antes de codificar) (antes se retiraba el selector entre roles de staff, D5: queda solo Alumno / Staff / Plataforma).
- Archivos: `AltaPersonalModal.jsx`, `ChangeStaffRoleDialog.jsx`, `useChangeStaffRole.js`, `GestionPersonal.jsx`, `LegajoPersonal.jsx`, `PermissionsByPersonTab.jsx`, `PersonFilterBanner.jsx`, `RolePicker.jsx`, `RoleSwitcher.jsx`, `RoleSync.jsx`.
- Criterios: (1) persona con dos roles: elige el rol activo y ve solo sus permisos y su menú (DC-194); (2) el aviso de impacto compara el rol activo antes y después; (3) paridad para quien tiene un rol.
- Verificación: `npx vitest run src/features/permissions src/features/identity`; lint y build.

**R20 · API de alta, edición y baja de roles** (va **último** en backend)
- Depende de: R2, R3, R4, R5, R6, R7, R8, R9, R12, R18 y la lista `role-readiness-gaps.txt` **vacía**. Paralelo con: R19.
- Objetivo: crear, copiar de otro rol (la base del nuevo es el efectivo del origen, 4.6), editar etiqueta/rasgos/descripción, borrar; devolver `addedCount`, `removedCount` y `differsFromBase` y exponer «restaurar base» por rol (4.6); `identity.manage_roles` y `assign_roles` fijos al Director; auditoría con `reason`; invalidación del caché; 409 legible al borrar con personas; `role.system` no editable ni borrable; `PermissionRules` ampliado para que no vuelvan los literales; `docs/context/backend.md` documenta D11.
- Archivos: `identity/controller/RoleController` (nuevo), casos de uso y especialistas, migración de los dos permisos y de `ck_audit_log_*`, `contracts/openapi.json`, mocks, `domainErrorMessages.js`, `PermissionRules`.
- Criterios: (1) rol nuevo **vacío** no accede a nada (test sobre la matriz de endpoints completa); (2) rol copiado = mismos accesos, alcances incluidos; (3) no se borra con personas (409); no se edita ni borra uno `system`; (4) el Director no puede quedarse sin `manage_permission_grid`; (5) quien asigna no puede asignar más de lo que tiene; (6) `RoleCreationRequiresNoOpenGapsTest` y la línea base de literales en cero; (7) agregar un permiso a un rol suma 1 a `addedCount` y marca la celda `ADDED`; quitar uno de la base suma 1 a `removedCount` y marca `REMOVED`; volver al valor de la base borra la marca; (8) restaurar base deja el efectivo igual a la base, con motivo y auditoría, y revoca sesiones afectadas; (9) un permiso fijo no puede diferir de la base.
- Verificación: `backend/dev-test`; contrato nuevo, ver R10.

**R21 · Pantalla «Roles y permisos» existente alimentada por datos** (sin diseño nuevo)
- Depende de: R19, R20. Paralelo con: nada.
- Objetivo: la pantalla de hoy (`PermissionsPage`: grilla módulo × rol y «Por persona») **no cambia de diseño**. Solo deja de depender de listas en código: las columnas de la grilla, los rótulos de rol, el orden y el aviso de impacto vienen de `GET /roles`; un rol creado por la API (R20) aparece como columna, se edita con las mismas celdas y se asigna desde «Por persona». Las celdas fijas conservan su candado.
- Archivos: `features/permissions/**` (solo lectura de columnas y rótulos), `permissions/lib/permissionGrid.js` (`GRID_ROLES` fuera; hoy descarta las columnas que no conoce), `audit/lib/auditLabels`, `broadcasts/lib/broadcastWizard.js`, `news/lib/newsItems.js`, `people-search/lib/peopleSearch.js`, `help/lib/helpTasks.js`.
- Fuera: los controles nuevos (R21b), rediseño de la grilla.
- Criterios: (1) con el seed de 7 roles la pantalla se ve y se comporta idéntica (los tests de `PermissionsPage` y `PermissionCell` no cambian); (2) e2e: un rol creado por API aparece como columna, el Director le da un permiso, lo asigna a una persona y esa persona ve esa pantalla y solo esa; (3) `git grep -nE "GRID_ROLES|AUDIT_ROLE_CODES|STAFF_ROLE_LABELS" -- frontend/src` sin resultados.
- Verificación: `npx vitest run src/features/permissions`, Playwright del e2e, lint y build.

**R21b · «Nuevo rol», «Quitar rol» y permisos base en la pantalla** (con el mockup aprobado el 1-ene-2027; ver la enmienda del encabezado)
- Depende de: R20, R21. Paralelo con: nada.
- Objetivo: en la pantalla actual, el Director (permiso `identity.manage_roles`): (1) **«Nuevo rol»**: abre un diálogo con código, etiqueta, descripción, rasgos y «Copiar permisos de» otro rol; al crear, el rol aparece como columna con la base del rol de origen; (2) **«Quitar rol»** por columna, con confirmación y motivo; si el rol tiene personas, explica el 409 y no borra; (3) **indicador por rol** en el encabezado de la columna con la cantidad de permisos ampliados y reducidos sobre la base; (4) **marca en cada celda** que difiere de la base (agregado o quitado), con texto accesible y no solo color; (5) **«Restaurar base»** por rol, con la confirmación y el motivo de los cambios de la grilla. Todo con componentes existentes del catálogo (`docs/context/components.md`) y los criterios `docs/context/ui-criterios.md`; el alta y la edición de un rol usan los mismos tres pasos (datos, permisos por módulo, grilla completa) del mockup aprobado, con las acciones de plata restringidas por defecto (P57 y P60).
- Archivos: `features/permissions/**` (diálogos y encabezado de columna), `hooks` de roles, `domainErrorMessages.js`, mocks MSW. Backend no cambia: usa la API de R20.
- Fuera: edición masiva de rasgos y reordenar columnas.
- Criterios: (1) con el seed de 7 roles y sin cambios no hay indicadores ni marcas; (2) dar un permiso a un rol muestra «+1» en su encabezado y la marca en la celda; quitar uno de la base muestra «−1»; volver al valor original los borra; (3) «Restaurar base» deja el rol sin diferencias, con motivo y sin permitir que un rol sin motivo se restaure; (4) «Nuevo rol» copiando de PRECEPTOR deja marcados en el diálogo los permisos del origen salvo los de plata, que se marcan uno por uno (P60); la base del rol nuevo es la lista completa del origen, así que, si no se marcan, la columna nueva los muestra como quitados (indicador «−N» y marca en cada celda) y «Restaurar base» los otorga (enmienda del 1-ene-2027); (5) «Quitar rol» con personas asignadas muestra el motivo en castellano y no borra; sin personas, borra y la columna desaparece; (6) los roles de sistema no muestran «Quitar rol»; (7) lectores de pantalla anuncian las diferencias; móvil según P1..P20; (8) e2e (Playwright): crear rol copiado, ampliarlo, ver el indicador, restaurar, quitarlo.
- Verificación: `npx vitest run src/features/permissions`, Playwright del e2e, lint y build; el PR pasa por `revision-pantalla` contra el mockup aprobado.

**Enmienda del 1-ene-2027 (criterio 4 de R21b).** El texto anterior pedía «una columna con los mismos permisos y sin indicadores». Se reemplaza para describir lo implementado en R21 (PR #3254) según el mockup aprobado y P60: las acciones de plata no se copian solas.

**R20-bis · Contracción** (un release después de R21 en producción)
- Objetivo: borrar `role_permission.role` y el código de compatibilidad.
- Criterios: la versión anterior del backend ignora los roles creados: un rollback **con roles ya creados** deja a esas personas sin acceso (queda escrito en el runbook).

### 6.4 Qué pasa si se frena a mitad de camino

Entre R0 y R19 no existe forma de crear un rol (R20 es la primera que lo permite y R21b le suma los controles en la pantalla), así que el sistema nunca tiene un rol a medio funcionar. Lo que se gana en cada paso es independiente: R2 (herencia visible), R3/R4 (cierra el fail-open para el día que existan roles), R7 (deny por defecto), R10–R12 (dinero delegable desde la grilla; sin creación de roles, la grilla ya sirve para repartir dinero entre los roles existentes), R14 (pantallas por permiso), R18/R19 (varios roles).

## 7. Migración de los roles fijos actuales a datos

Precisión: «mismos accesos» no es solo `role_permission`. Es la unión de grilla + herencia + `hasRole` + reglas por nombre + rutas del front. Por eso la migración se hace en cinco pasos desplegables, cada uno con su foto.

1. **Foto previa (R0):** permisos efectivos por rol con herencia, matriz endpoint × rol (`AuthorizationMatrix*`, `MatrixRole`, `MappedEndpointCatalog`) y ruta × rol del front.
2. **Expand (R1):** columnas nuevas, `role_base_permission` sembrada idéntica a `role_permission`; `role_permission.role_id` nullable con relleno por nombre; aborto si hay huérfanos; FK y unique; se mantiene `role`.
3. **Herencia (R2):** se materializa y se borra `RoleInheritance` **en el mismo release**.
4. **Reglas por nombre → permisos y rasgos (R3–R12):** cada permiso o rasgo nuevo se siembra a quienes hoy pasan la regla; la migración **no agrega grants a nadie más**.
5. **Contract (R20-bis).**

Casos particulares:

- **SUBDIRECTOR:** copia de ADMINISTRATIVO salvo `identity.read_student_withdrawal_reason`. Hoy hay dos criterios distintos de «Director o Subdirector» (con y sin Subdirector); se respetan ambos (R11).
- **Permisos de dinero:** se vuelven editables recién en R12, con `sensitive = true`; los fijos que quedan (administrar roles y grilla) con `director_irrevocable`.
- **Pantallas:** cada ruta de personal obtiene un permiso, derivado de las listas `roles:` actuales; se pasa a denegar por defecto solo cuando la cobertura es total (R14). Varias pantallas no tienen permiso propio y necesitarán códigos nuevos: se listan en el PR de R14.
- **Grants huérfanos de #2431:** R4 los detecta y los lista; revocarlos es decisión posterior.
- **Roles creados después:** no reciben permisos de migraciones futuras (D11).

Tests de la migración: IT con la base en la versión previa → foto → migrar → **igualdad exacta por conjunto** (no por cantidad), incluida una grilla editada por el Director; matriz idéntica antes y después para los 7 `MatrixRole`; sabotaje (dar o quitar un permiso cambia endpoint, pantalla, menú y aviso); rol vacío no accede a nada; rol copiado accede a lo mismo; multi-rol (unión, alcance más amplio, `findFirst` eliminado, nunca sin Director).

Rollback: el esquema viejo se conserva hasta R20-bis, así que cada paso es reversible salvo después de crear roles (la versión anterior los ignora; esas personas quedan sin acceso).

## 8. Riesgos y no verificado

| Riesgo | Mitigación |
|---|---|
| Escalada: quien puede asignar roles se asigna uno más poderoso | `role_manages` y subconjunto de permisos (D7); el Director no se asigna desde la app (D9) |
| Un rol de dinero recibe permisos sin alcance | R4 antes que R12; rasgo `money_access` |
| Dos instancias con caché de 30 s: una concede mientras la otra aún niega | límite conocido, TTL máximo documentado |
| El Director recibe avisos que hoy no recibe | D6 |
| Enlaces persistidos con prefijo de rol (avisos, correos, novedades) | redirecciones de R16 y barrido pendiente |
| MFA solo para PLATFORM_ADMIN | sin impacto |

**No verificado:** propiedad de datos de los 112 `/me/**` (criterio de R7); qué expone `GET /payment-config`; conteos de permisos contra una base real (≈289–297 por parseo de migraciones); contenido real de la grilla en staging y producción; que exista un permiso de lectura por cada pantalla de staff (se resuelve en R14); enlaces armados por partes o guardados en datos; manifest PWA y service worker fuera de `src`; qué cubren hoy los snapshots de `routes/__snapshots__`. Ningún test se corrió para escribir esta spec.

## 9. Pantalla: se mantiene y suma controles chicos

Por indicación de Gabriel (23-dic) esta épica **no lleva mockup** y no rediseña «Roles y permisos»: la pantalla actual (grilla módulo × rol con candados, barra de cambios, motivo obligatorio, confirmación de sensibles y vista «Por persona») se mantiene tal cual. El problema que se resuelve es de datos: hoy un rol nuevo no podría aparecer, ni recibir permisos, ni ver ninguna pantalla porque los roles viven en listas del código. Con R1–R20 los roles, sus rasgos y su acceso a pantallas (vía los permisos de cada ruta, R14) viven en la base, y R21 hace que la pantalla de hoy los lea de ahí.

Lo que se suma en R21b (D13 y D14 del 23-dic; diseño según el mockup aprobado el 1-ene-2027): «Nuevo rol» (copia permisos de otro rol), «Quitar rol», el indicador por rol de permisos ampliados y reducidos, la marca en cada celda que difiere de la base y «Restaurar base». Se construyen con componentes existentes y los criterios P1..P20. Lo que sigue **fuera** y necesitaría diseño aprobado aparte: edición masiva de rasgos, reordenar columnas y la asignación de varios roles en Personal más allá de lo mínimo de R19.

Diseño versionado: R21b agrega controles a una pantalla, así que corresponde el PR en `Gabriel030/agustina-bermejo-design` con la skill `actualizar-diseno-tras-cambio-de-pantalla` (regla del repo); se abre junto con el PR de R21b.
