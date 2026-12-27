# La grilla de permisos como única fuente de autorización

Desde P1108 R14 (9-dic-2026) los modos `LEGACY`, `SHADOW` y `ENFORCE` ya no existen: la grilla de permisos (`role_permission`) decide siempre y no hay regla vieja a la que volver. `legacyRoles`, `PermissionMode`, el editor de modos y los endpoints `PUT /permissions/modes`, `GET /permissions/discrepancies` y `GET /permissions/discrepancies/summary` se borraron, y la respuesta de `GET`/`PUT /permissions/grid` ya no trae `modes`. Todo lo de `/permissions/*` es solo para el Director; el Subdirector solo lee el catálogo y la grilla.

## Migraciones irreversibles

- **V528** borró todas las filas de `permission_module_mode` y dejó `ENFORCE` en todos los módulos (billing incluido). No hay `down`.
- **V536** borra las tablas `permission_module_mode` y `permission_discrepancy_counter` y los permisos `identity.manage_permission_modes` e `identity.read_permission_discrepancies` (y sus filas de `role_permission`). No hay `down`. Antes de desplegar, correr el bloque `[V536]` de `docs/release/pre-migration-checks.sql`: lista los modos distintos de `ENFORCE` y los contadores de discrepancias que se descartan (desde V528 no debería haber ninguno). No gana acceso nadie: V536 solo quita permisos y datos de diagnóstico.

## Rollback

Ya no se puede volver un módulo a una regla vieja desde la API. Los cambios de acceso se revierten editando la grilla (`PUT /permissions/grid`, solo el Director) o, si hace falta deshacer un deploy, revirtiendo la versión: V528 y V536 no se deshacen, así que la base no vuelve a un código anterior a V528 sin restaurar un respaldo.

## El Director

El Director conserva todos los permisos de la grilla de forma implícita (decisión de Gabriel): tiene una fila de `role_permission` por cada permiso del catálogo (`DirectorPermissionSeedIT`), incluidos los de otros módulos. Desde E70 R12 (V753) solo quedan fijos al Director (`fixed_to_director`) la administración de la grilla, los permisos por persona, el cambio de rol del personal, el certificado de egreso importado y el organigrama: no se delegan. `manage_permission_grid` y `read_permission_grid` son además `director_irrevocable`: el Director no puede quitárselos. Los demás permisos de dinero y de la antigua lista solo-Director (CRM, aprobaciones de inscripción, reglas de bloqueo por deuda) pasaron a `sensitive = true` y son delegables a roles con acceso al dinero (billing) o de personal (el resto); conceder uno exige `sensitiveConfirmed` y deja `PERMISSION_SENSITIVE_CHANGED`. La migración no agregó ningún grant: solo habilitó las celdas. Como la grilla es la única fuente, el Director pasó a poder ejecutar acciones que la regla vieja le negaba (escrituras de asistencia, aprobaciones de inscripción, `reset-password`, elegir plan de pago, entre otras: DC-49).

## Historial por tanda (referencia)

Las notas siguientes describen cada migración de módulo a la grilla; las menciones a modos Legado o Sombra son históricas.

### Attendance

Endpoints que hoy deniegan al Director y pasarían a permitirlo en Activo:

- POST /program-sections/{id}/attendance y POST /course-sections/{id}/attendance (attendance.record)
- GET /program-sections/{id}/roster y GET /course-sections/{id}/roster (attendance.record)
- GET /program-sections/{id}/class-sessions/{date} y GET /course-sections/{id}/class-sessions/{date} (attendance.record)
- POST /program-sections/{id}/class-sessions/{date}/cancel y POST /course-sections/{id}/class-sessions/{date}/cancel (attendance.cancel_class_session)
- POST /attendance/{id}/justify (attendance.justify)
- POST /attendance/{id}/justification-proof (attendance.submit_justification_proof)
- GET /attendance/justifications y GET /attendance/{id}/justification-attachment (attendance.read_justifications)
- POST /attendance/{id}/approve-justification y POST /attendance/{id}/reject-justification (attendance.review_justification)
- POST /attendance/{id}/change-requests y GET /me/attendance-change-requests (attendance.request_change)
- GET /attendance/change-requests (attendance.read_change_requests)
- POST /attendance/change-requests/{id}/approve y POST /attendance/change-requests/{id}/reject (attendance.review_change_request)

Los endpoints de lectura de historial, informe de ausencias, exportación y asistencia por inscripción ya permiten al Director y no cambian.

### Graduation

Endpoint que hoy deniega al Director y pasaría a permitirlo en Activo:

- POST /graduation-requests/{id}/verify-debt (graduation.verify_debt)

Los permisos certificate.* usados por los certificados de egreso y sus plantillas pertenecen al módulo certificate: su modo se configura aparte del de graduation, pero conviene prender graduation y certificate juntos en Activo, porque el egreso y sus certificados se usan en un mismo circuito. Las rutas de alumno y las públicas no usan la grilla. Los permisos certificate.revoke, certificate.issue y certificate.templates_manage pasan a ser sensibles.

Constancias, tanda A (configuración y plantillas, módulo certificate): plantillas de constancias de examen y de materias aprobadas (certificate.templates_view y certificate.templates_manage), firmantes y sus firmas (certificate.signers_view y certificate.signers_manage), configuración de emisión de esas constancias (certificate.document_settings_view y certificate.document_settings_manage) y configuración de la constancia de alumno regular (certificate.regular_settings_view y certificate.regular_settings_manage). Las reglas vigentes eran Administrativo y Director para leer, y solo Director para escribir, así que el Director conserva el acceso y Activo no le cambia nada. Los cuatro permisos de gestión (más signers_manage, que ya existía) son sensibles y no se siembran a ningún rol: se delegan desde la grilla. La previsualización de plantillas (POST .../preview) queda con su regla condicional y fuera de la grilla, igual que la de las plantillas de egreso.

Constancias, tanda B (emisión, excepciones y revocación, módulo certificate, V434): 20 endpoints. Desde R10 estas reglas viven solo en la grilla (V434 las sembró; sin `legacyRoles`): Legado y Sombra ya no existen para este módulo y el Director conserva todo.

- Excepciones de constancia (`/certificate-exceptions`): ver y detalle (certificate.exceptions_view), pedir (certificate.exceptions_request) y retirar (certificate.exceptions_withdraw) para Administrativo y Director; crear directa (certificate.exceptions_create_direct), aprobar (certificate.exceptions_approve) y rechazar (certificate.exceptions_reject) Director y Subdirector (V655, decisión del dueño del 21-dic-2026), sensibles; crear directa sigue solo del Director.
- Constancia de alumno regular: elegibilidad, listado y detalle (certificate.regular_view), emisión (certificate.issue, existente), PDF (certificate.download, existente) y revocación (certificate.revoke, existente, solo Director). Pedidos de constancia: listar (certificate.regular_requests_view) y rechazar (certificate.regular_requests_reject), Administrativo y Director.
- Constancias de examen: candidatos de una mesa (certificate.exam_candidates_view), PDF de una constancia de examen (certificate.exam_download) y emisión en lote (certificate.exam_issue_batch, sensible) para Docente, Administrativo y Director. Revocar constancias de examen y de materias aprobadas usa certificate.revoke (solo Director).
- Caso isDirector: en GET /certificate-exceptions y GET /certificate-exceptions/{id} el controller pregunta a la compuerta por certificate.exceptions_view_all (V533, sensible, sembrado solo al Director) y el caso de uso decide el alcance de los datos: quien lo tiene ve todas las excepciones (que incluyen deuda de todos los alumnos) y el resto solo las propias. Un rol que reciba certificate.exceptions_view pero no exceptions_view_all se comporta como Administrativo (solo lo propio).
- Fuera de la grilla, por regla condicional: POST /document-debt-exceptions, GET /document-debt-exceptions y GET /document-debt-exceptions/{id}/pdf (excepciones de deuda para documentos). La regla vigente es Director, o Administrativo que no sea Subdirector; como el Subdirector hereda las autoridades de Administrativo, `legacyRoles` no puede expresar la exclusión y migrarlos le abriría la emisión al Subdirector. Hoy usan @RequiresPermissionWithoutInheritance con document.debt-exception.issue (el Subdirector queda excluido porque no hereda). Mueven plata (autorizan emitir documentos con deuda).
- Fuera de la grilla: las rutas de alumno (/me/*) y las públicas.
- Sensibles nuevos de esta tanda: certificate.exceptions_create_direct, certificate.exceptions_approve, certificate.exceptions_reject, certificate.exam_issue_batch y (R10) certificate.exceptions_view_all.
- Vista previa de plantillas (R10): ver la versión publicada exige certificate.templates_view; el borrador exige además certificate.templates_preview_draft (sembrado al Director).

### Identity

Endpoints que hoy deniegan al Director y pasarían a permitirlo en Activo:

- Ninguno: identity ya no tiene `legacyRoles` y no hay discrepancia que medir. `POST /students/{id}/reset-password` (identity.reset_student_password) solo lo permitían Preceptor y Administrativo y ahora el Director también lo tiene por la semilla (V515), un cambio ya aceptado en #1216.

El resto de los endpoints migrados de identity ya permitían al Director y no cambian.

### Enrollment

Endpoints que hoy deniegan al Director y pasarían a permitirlo en Activo:

- GET /program-enrollment-applications, /pending, /history, /{id}, /{id}/approval-check y /{id}/documents/{documentId}/file (enrollment.read_program_applications)
- POST /program-enrollment-applications/{id}/approve y /reject (enrollment.review_program_application)
- POST /program-enrollments/{id}/advance-billing-year (enrollment.advance_billing_year)
- POST /program-enrollments/{id}/invoices/ad-hoc y POST /course-enrollments/{id}/invoices/ad-hoc (enrollment.create_ad_hoc_invoice)
- POST /director-approval-requests (enrollment.request_director_approval)

Los endpoints del alumno (/me/*), el alta pública de interesados y las decisiones sobre pedidos de aprobación (listar, ver, aprobar, rechazar) quedan fuera de la grilla.

### Billing (tanda A2)

Lecturas y previews sin efecto del staff sobre entidades con plata (16 permisos `billing.*`, V381, 40 endpoints). Las escrituras, la cobranza, los recordatorios, los reportes y las corridas quedan en otras tandas, y el módulo ya no arranca en LEGACY (Activo por defecto desde V528). Ningún permiso es sensible. Alumno (`/me/*`), webhook de Mercado Pago, configuración de pagos, plan de pagos, cohortes y los términos del pago anual `current` y `versions/{n}` (mixtos) quedan fuera.

Ningún endpoint de esta tanda deniega hoy al Director: las reglas vigentes son Administrativo y Director, o solo Director. Pasar el módulo a Activo no cambia su resultado.

Permisos que hoy solo permite el Director y no se siembran para ningún otro rol (se delegan desde la grilla):

- POST /payments/{id}/approval-revocation/preview (billing.preview_approval_revocation)
- GET /annual-upfront-terms/versions (billing.read_annual_upfront_terms_versions)

Detalle de la migración: las reglas de los services (`@PreAuthorize`) de los métodos de staff de estos endpoints se movieron a `legacyRoles` del controller; en Activo un `@PreAuthorize` en el service anularía la grilla. Los métodos de alumno de los services compartidos conservan su regla.

### Academicstructure

Endpoints que hoy deniegan al Director y pasarían a permitirlo en Activo:

- POST /programs, PUT /programs/{id}, POST /programs/{id}/subjects, PUT /program-subjects/{id}, POST y DELETE de prerrequisitos y correquisitos de materias de carrera, POST/PUT /elective-groups y POST/DELETE /programs/{id}/elective-groups (academicstructure.manage_programs)
- POST /courses, PUT /courses/{id}, POST /courses/{id}/subjects y PUT /course-subjects/{id} (academicstructure.manage_courses)
- POST activate/deactivate de carreras y materias de carrera (academicstructure.change_program_status)
- POST activate/deactivate de cursos y materias de curso (academicstructure.change_course_status)
- PUT /programs/{id}/catalog-visibility y PUT /courses/{id}/catalog-visibility (academicstructure.change_catalog_visibility)
- POST /holidays y PUT /holidays/{id} (academicstructure.manage_holidays); DELETE /holidays/{id} (academicstructure.delete_holiday)
- POST /subjects, PUT /subjects/{id} y POST /subjects/{id}/submit-for-approval (academicstructure.manage_subjects)
- POST /academic-offering-cycles, POST /academic-offering-cycles/{id}/sections y POST /academic-offering-cycles/{id}/submit (academicstructure.manage_offering_cycle)
- POST /classrooms y POST /classrooms/{id}/deactivate (academicstructure.manage_classrooms)
- POST /subject-sections/{id}/modification-request y /modification-request/preview (academicstructure.request_section_modification)
- PUT /program-sections/{id} y PUT /course-sections/{id} (academicstructure.manage_sections)
- POST activate/deactivate de comisiones de materias y de cursos (academicstructure.change_section_status)
- POST /program-sections/{id}/instructors y /course-sections/{id}/instructors (academicstructure.assign_section_instructor)
- DELETE /program-sections/{id}/instructors/{assignmentId} y /course-sections/{id}/instructors/{assignmentId} (academicstructure.remove_section_instructor)

El resto de los endpoints migrados de academicstructure ya permite al Director y no cambia. Las decisiones exclusivas del Director (aprobar o rechazar ciclos de oferta, materias y pedidos de cambio de horario, ver los pedidos pendientes y definir los rangos de turnos) quedan como permisos sin concesiones a otros roles: el Director las conserva.

Las lecturas abiertas a cualquier usuario autenticado (listados y detalles de carreras, cursos, materias, comisiones, ciclos, aulas, feriados, períodos y rangos de turnos) y GET /me/teaching-sections quedan fuera de la grilla.

### Evaluation

Endpoints que hoy deniegan al Director y pasarían a permitirlo en Activo:

- POST /exam-boards, POST /exam-boards/{id}/tribunal, POST /exam-boards/{id}/reschedule, POST /exam-boards/{id}/registrations y POST /exam-board-registrations/{id}/withdraw (evaluation.manage_exam_boards)
- POST /exam-boards/{id}/cancel (evaluation.cancel_exam_board): hoy el Director no puede cancelar mesas; en Activo sí
- POST /exam-boards/{id}/close (evaluation.close_exam_board)
- PUT /exam-boards/{id}/final-grades (evaluation.record_exam_board_final_grades)
- POST /section-enrollments/{id}/grade-items y POST /course-section-enrollments/{id}/grade-items (evaluation.load_grade_item)
- POST /program-sections/{id}/grade-items/publish y POST /course-sections/{id}/grade-items/publish (evaluation.publish_grades)
- POST /grade-items/{id}/recovery (evaluation.record_exam_recovery)
- GET /program-sections/{id}/grade-grid y GET /course-sections/{id}/grade-grid (evaluation.read_grade_grid)
- POST /program-sections/{id}/closure/confirm, POST /course-sections/{id}/closure/confirm y los PUT closure/students/{enrollmentId}/observation (evaluation.confirm_commission_closure)
- POST /program-sections/{id}/closure/approve y POST /course-sections/{id}/closure/approve (evaluation.approve_commission_closure)

Los endpoints del alumno (/me/*) y la configuración de evaluación del docente (/me/section-evaluation-configs) quedan fuera de la grilla. El resto de los endpoints migrados de evaluation ya permiten al Director y no cambian.

De esos endpoints, load_grade_item, publish_grades, record_exam_recovery, read_grade_grid, confirm_commission_closure (confirmar y observación) y record_exam_board_final_grades dejan pasar al Director en Activo, pero el handler resuelve el instructor actual y, si el Director no tiene ficha de instructor, falla con InstructorNotFoundException (404): en la práctica sigue sin poder hacer acciones de docente salvo que tenga esa ficha. Esto viene de la resolución del instructor actual (currentInstructorId): el Director sin ficha de instructor no pasa en Activo lo que dependa de ella. requireCurrentInstructorOf, en cambio, deja pasar al Director sin ficha, así que no entra en este caso.

### Billing (tanda A1: lecturas, cobranza y configuración de recordatorios)

Todos los endpoints migrados permiten hoy al Director (reglas AD, solo Director o Administrativo, Director y Preceptor), así que ningún endpoint de esta tanda cambia de resultado para el Director en Activo. El módulo sigue en Legado y billing no está completo: el resto de los endpoints (plata, corridas con efecto, alumno /me, webhook, planes de pago, términos de pago anual) llegan en las tandas siguientes.

Migrados (33 endpoints, permisos billing.*): payment-standing de inscripciones (read_payment_standing, con Preceptor), su historial, contact-list, impact, configuración y cronogramas de recordatorios (read_reminder_config y manage_reminder_config), métricas, tablero financiero, deudores (read_debtors, solo Director, sin grant a otros roles), billing-overview de un alumno, alertas de configuración, corridas nocturnas y mensuales (lecturas, read_billing_runs), simulación de corrida mensual (simulate_monthly_run, persiste una corrida simulada sin emitir facturas) y late-payment-settings/current.

manage_reminder_config queda no sensible porque solo propone y valida cambios: la aprobación, que sí tiene efecto, queda fuera de esta tanda y no se puede autoaprobar. Pasaría a ser sensible solo si una tanda futura pusiera la publicación directa bajo ese permiso.

### Billing (tanda B2: corridas, descuentos, promociones, precios, plantillas, recargos, pasarela y aprobaciones)

Los 29 endpoints migrados (V410, 20 permisos billing.*) mueven plata o cambian su configuración, por eso los 20 permisos son sensibles: delegarlos exige la confirmación de sensible. El Director conserva todos en Activo: ningún endpoint de la tanda le está denegado hoy, así que no cambia de resultado en ninguno. Alumno y administrador de plataforma quedan fuera de la grilla; el Subdirector hereda lo de Administrativo.

Seed a Administrativo (reglas AD): retry_draft_invoice_items, approve_draft_invoices, discard_draft_invoices, manage_discount_definition (crear y cerrar), grant_student_discount (carrera y curso), revoke_student_discount, propose_price_change (POST /prices/{id}/versions), manage_year_billing_cohorts (crear cohorte y descuento de matrícula), withdraw_authorization_request y request_advance_enrollment_fee (mostrador, no el /me del alumno).

Decisiones exclusivas del Director, sin grants y no delegables (fijas al Director desde V431): run_billing (POST /billing-runs/executions), issue_monthly_invoices_manually, manage_promotion (crear y cerrar), cancel_price_version, manage_payment_plan_options, manage_year_billing_template (crear y configurar), set_late_payment_settings, manage_payment_gateway (PUT /payment-config y QR), decide_authorization_request (aprobar y rechazar) y publish_annual_upfront_terms.

decide_authorization_request fue exclusivo del Director (fixed_to_director, V431) hasta E70 R12 (V753): hoy PUT /permissions/grid lo delega con sensitiveConfirmed y la pantalla de permisos le muestra la casilla. El servicio además exige el rol Director para decidir y que quien decide no sea quien pidió; la bandeja completa también es del Director (un Administrativo solo ve las suyas).

Delegar billing.approve_draft_invoices hace que el delegado aplique el cambio directo, sin segunda aprobación. manage_payment_gateway, set_late_payment_settings, run_billing e issue_monthly_invoices_manually eran solo del Director (fijos desde V431) y desde V753 son delegables con confirmación sensible. Lo que decide si algo se aplica directo o queda como solicitud pendiente depende hoy del rol Director real (resolvers de actor), no de la grilla: un delegado no Director de manage_year_billing_cohorts genera una solicitud pendiente. El Issue #1254 está resuelto (PRs #1768 a #1771) y billing pasó a Activo con el resto de los módulos en V528.

Fuera de esta tanda: /me/*, webhook de Mercado Pago, GET payment-config/qr-image, POST payment-plan (Administrativo o Alumno), cohortes y términos de pago anual de lectura (mixtos con Alumno), previews y lecturas (A1/A2) y cobros y devoluciones (B1).

### Billing (tanda B1: cobros, reversas, reembolsos, notas de crédito y anulaciones)

Los 13 permisos de esta tanda son SENSIBLES: delegarlos o revocarlos desde la grilla exige confirmación explícita y queda auditado como evento destacado. Migrados (14 endpoints): pago en efectivo (register_cash_payment), pago anual adelantado en efectivo (register_annual_upfront_cash_payment), carga de comprobante por el staff (submit_bank_transfer_receipt), aprobar y rechazar comprobantes (review_bank_transfer_receipt), revocar aprobación de un pago (revoke_payment_approval, solo Director en Legado, sin grant a otros roles), contracargos y su reversa (register_chargeback, reverse_chargeback), reembolsos (request_refund, complete_refund, fail_refund), nota de crédito (issue_credit_note), anulación de factura (cancel_invoice) y aplicación del saldo a favor (allocate_account_credit).

Ningún endpoint de esta tanda cambia de resultado para el Director en Activo: todas las reglas vigentes lo permiten. Quedan fuera los previews (tanda A2), /me, el webhook de la pasarela y la tanda B2. Se quitó el @PreAuthorize de los métodos de staff de los services; los métodos de alumno de SubmitBankTransferReceiptService y RequestRefundService conservan el suyo. El módulo sigue en Legado.

## Billing: estado

Efecto fail-safe de los permisos de dinero delegados (Issue #1254): el fail-safe vale solo para las operaciones que pasan por DirectorApprovable / currentActorIsDirector, donde un rol delegado actúa como Administrativo y nunca aplica directo: descuentos (manage_discount_definition, grant_student_discount, revoke_student_discount), versiones de precio (propose_price_change), reembolsos (request_refund), notas de crédito (issue_credit_note), anulaciones (cancel_invoice) y el descuento de matrícula de cohortes fuera del predeterminado (manage_year_billing_cohorts: crear o editar la cohorte aplica directo, solo ese descuento pide solicitud). Esos dejan una solicitud pendiente de aprobación del Director; register_cash_payment con fecha de más de 5 días atrás se rechaza (solo el Director). Los demás permisos delegables aplican directo, sin aprobación, y su descripción lo dice (V431): allocate_account_credit, complete_refund, fail_refund, register_chargeback, reverse_chargeback, review_bank_transfer_receipt, register_annual_upfront_cash_payment, approve_draft_invoices, discard_draft_invoices, retry_draft_invoice_items y request_advance_enrollment_fee. submit_bank_transfer_receipt y withdraw_authorization_request operan sobre lo propio. Los 11 permisos sin flujo de aprobación son fijos al Director (fixed_to_director, no delegables; PUT /permissions/grid responde 422 FIXED_TO_DIRECTOR_PERMISSION_NOT_EDITABLE al concederlos, revocarlos sigue permitido, y la pantalla no muestra casilla): decide_authorization_request, run_billing, issue_monthly_invoices_manually, manage_promotion, cancel_price_version, manage_payment_plan_options, manage_year_billing_template, set_late_payment_settings, manage_payment_gateway, publish_annual_upfront_terms y revoke_payment_approval. Limitación conocida: AuthorizationCallerAccess.scopeOfCurrentCaller solo admite Director y Administrativo, así que un delegado PRECEPTOR, SUBDIRECTOR o DOCENTE crea la solicitud pero no puede verla ni retirarla (falla cerrado). `DelegatedBillingRoleFailSafeIT`, `BillingFixedToDirectorPermissionsIT` y `PermissionGridDelegationIT` verifican todo esto; el Director sigue pudiendo ejecutarlos en Activo.

Desde E70 R11 quién aplica sin aprobación ya no se decide por rol sino por cuatro permisos sensibles: `billing.apply_pricing_and_configuration_without_approval` (V730), `billing.apply_adjustments_without_approval` (V731), `billing.apply_refunds_and_debt_blocks_without_approval` y `billing.register_backdated_cash_payment` (V752). Los tres primeros se siembran a Director y Subdirector; el de pagos retroactivos solo al Director, como antes. Un rol sin el permiso sigue creando una solicitud (o, en pagos, se rechaza el pago de más de 5 días atrás).

Billing ya está en Activo por defecto (V528); el Issue #1254 (el resultado de aplicar directo o dejar pendiente depende del rol Director real y no de la grilla) está resuelto. Sus 33 permisos monetarios sensibles son los 13 de B1 más los 20 de B2; los de lectura (A1 y A2) no. Todo endpoint de billing sin `@RequiresPermission` está en una lista explícita por endpoint de `PermissionGateCoverageTest` y son 33 endpoints: `/me/*` de alumno, webhook de Mercado Pago, mixtos (ADMINISTRATIVO o ALUMNO, cohorts GET, términos del pago anual `current` y `versions/{n}` con ALUMNO, ADMINISTRATIVO o DIRECTOR) y lecturas sin rol (payment-config GET, qr-image y listProgramCohorts). El test falla si aparece uno nuevo sin gate.

GET /payment-config y GET /payment-config/qr-image son visibles para cualquier usuario autenticado salvo el administrador de plataforma, por decisión de producto (el alumno necesita CBU y QR para pagar); por eso están en `BILLING_ENDPOINTS_WITHOUT_GRID_RULE` y no llevan `@RequiresPermission`. Cambiar CBU o QR sigue siendo `billing.manage_payment_gateway`, solo Director. `PaymentConfigReadRuleTest` fija esta regla contra la matriz de autorización.

## Academicrecord

El módulo no tiene permisos en la grilla: sus cinco controllers son del alumno (/me/*) o públicos con token (/public/calendar/{token}.ics). No hay migración de permisos ni cambio de resultado para el Director en ENFORCE.

## Announcement

Sin permisos en la grilla y sin migración, por decisión de Gabriel (24-nov). Sus dos endpoints son del alumno: `GET /me/announcements` y `POST /me/announcements/{id}/read` (`MeAnnouncementController`). No llevan `@RequiresPermission` y están exentos por endpoint en `CONTROLLERS_WITHOUT_ROLE_RULE` de `PermissionGateCoverageTest`. La exención es permanente: el servicio acota cada consulta y cada lectura al alumno autenticado (solo sus comunicados y sus destinatarios), así que no hace falta un permiso `announcement.read_own`. Ninguna fila de la grilla cambia de resultado ni se migra; las filas de `authorization-matrix.csv` documentan la regla real de cada rol.
