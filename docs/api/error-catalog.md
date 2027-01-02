# Catálogo de errores y política de reintentos

> Generado por `ErrorCatalogTest`. No se edita a mano: `./mvnw test -Dtest=ErrorCatalogTest -Derror-catalog.write=true`.

## Cuerpo estándar

Todo error de la API sale con `{"code": "...", "retryable": true|false, "requestId": "...", "violations": [...], "details": {...}}`. `code` es estable (derivado del nombre de la excepción o fijo para los transversales), `retryable` indica si repetir el mismo pedido puede tener éxito, `requestId` (opcional) correlaciona con el log y `violations` (opcional) trae las reglas de negocio violadas y `details` (opcional, aditivo) trae datos estables del error: `PENDING_DEBT` informa `totalDue` (monto adeudado) e `installmentCount` (cuotas pendientes). Un `429` o `503` incluye además el header `Retry-After` en segundos. Los mensajes de las excepciones son internos y no se envían: el front traduce por `code`. Un `404` de una excepción que no declara código sale sin cuerpo a propósito (anti-enumeración: un recurso ajeno es indistinguible de uno inexistente).

## Política de reintentos

| HTTP | Reintentable | Por qué |
|---|---|---|
| 400 | no | El pedido es inválido; repetirlo igual falla igual |
| 401 | no | Hay que autenticarse o renovar el token antes de repetir |
| 403 | no | Los permisos no cambian por esperar |
| 404 | no | El recurso no existe |
| 409 | no | Conflicto con el estado persistido; hay que releer y decidir |
| 429 | sí | Límite de tasa; esperar `Retry-After` |
| 500 | no | Defecto del servidor; repetirlo repite el defecto |
| 502 | sí | Falla de un servicio externo (por ejemplo Mercado Pago), transitoria |
| 503 | sí | Servicio externo protegido por circuit breaker abierto (`EXTERNAL_SERVICE_UNAVAILABLE`); esperar `Retry-After` |
| 504 | sí | Reservado: hoy el backend no lo emite; si lo emite un proxy, se reintenta |

Regla del front (decisión del 3-nov-2026): GET, PUT y DELETE reintentables; POST solo con `Idempotency-Key`; máximo 3 intentos con espera exponencial y jitter, solo ante errores de red o 502, 503 y 504.

## Errores transversales

| Código | HTTP | Reintentable | Origen | Por qué |
|---|---|---|---|---|
| `ILLEGAL_ARGUMENT` | 400 | no | Argumento ilegal no previsto por el dominio | El pedido es inválido; repetirlo igual falla igual |
| `INVALID_PARAMETER_TYPE` | 400 | no | Parámetro de ruta o query con tipo incorrecto | El pedido es inválido; repetirlo igual falla igual |
| `MALFORMED_REQUEST_BODY` | 400 | no | JSON ilegible o con tipos incorrectos | El pedido es inválido; repetirlo igual falla igual |
| `MAX_UPLOAD_SIZE_EXCEEDED` | 400 | no | Archivo mayor al límite | El archivo es demasiado grande; repetirlo igual falla igual |
| `VALIDATION_FAILED` | 400 | no | Bean Validation del cuerpo | El pedido es inválido; repetirlo igual falla igual |
| `TOKEN_EXPIRED` | 401 | no | Token vencido o inválido (filtro de seguridad) | Hay que renovar el token con el refresh; el mismo pedido sin renovar falla igual |
| `UNAUTHENTICATED` | 401 | no | Falta el token (filtro de seguridad) | Hay que autenticarse; el cliente decide si renueva sesión |
| `FORBIDDEN` | 403 | no | Rol insuficiente (filtro de seguridad) | Los permisos no cambian por esperar |
| `PASSWORD_CHANGE_REQUIRED` | 403 | no | La cuenta tiene contraseña temporal y no la cambió (filtro de seguridad) | Hay que cambiar la contraseña en PUT /me/password; hasta entonces el resto de la API responde igual |
| `CONCURRENT_MODIFICATION` | 409 | no | Otro usuario modificó el mismo registro | Hay que releer el registro antes de reintentar; repetir a ciegas pisa cambios ajenos |
| `DATA_INTEGRITY_VIOLATION` | 409 | no | Restricción de base de datos violada | Choca con el estado persistido; hay que releer y decidir |
| `ILLEGAL_STATE` | 409 | no | Estado ilegal no previsto por el dominio | Choca con el estado persistido; hay que releer y decidir |
| `LOCK_CONFLICT` | 409 | sí | Deadlock, espera de bloqueo vencida o fallo de serialización en la base | Otra operación tenía tomados los mismos registros; repetir el mismo pedido suele funcionar |
| `INTERNAL_ERROR` | 500 | no | Error inesperado o integridad de datos rota | Es un defecto del servidor y repetir el mismo pedido lo repite; el detalle queda solo en el log |
| `DATABASE_BUSY` | 503 | sí | Consulta cancelada por superar el tiempo máximo de la base | La base está ocupada; repetir tras el Retry-After puede funcionar |

## Errores de dominio

Cada excepción concreta del backend. El código sale del nombre de la clase; las que caen en el handler genérico (500) se informan como `INTERNAL_ERROR` y su detalle queda solo en el log.

### HTTP 400

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `ACADEMIC_RESOLUTION_EFFECTIVE_BEFORE_ISSUE` | no | `AcademicResolutionEffectiveBeforeIssueException` | academicstructure |
| `ACADEMIC_RESOLUTION_REFERENCE_NOT_FOUND` | no | `AcademicResolutionReferenceNotFoundException` | academicstructure |
| `ACADEMIC_RESOLUTION_SELF_REFERENCE` | no | `AcademicResolutionSelfReferenceException` | academicstructure |
| `ACTIVATION_TOKEN_EXPIRED` | no | `ActivationTokenExpiredException` | identity |
| `ACTIVATION_TOKEN_INVALID` | no | `ActivationTokenInvalidException` | identity |
| `ADMISSION_WINDOW_CLOSED` | no | `AdmissionWindowClosedException` | enrollment |
| `AMBIGUOUS_COURSE_EDITION` | no | `AmbiguousCourseEditionException` | enrollment |
| `AMBIGUOUS_SECTION` | no | `AmbiguousSectionException` | enrollment |
| `ANNUAL_UPFRONT_IDEMPOTENCY_KEY_INVALID` | no | `AnnualUpfrontIdempotencyKeyInvalidException` | billing |
| `ANNUAL_UPFRONT_RECEIPT_AMOUNT_MUST_BE_TOTAL` | no | `AnnualUpfrontReceiptAmountMustBeTotalException` | billing |
| `ANNUAL_UPFRONT_RECEIPT_LATE` | no | `AnnualUpfrontReceiptLateException` | billing |
| `ANNUAL_UPFRONT_RECEIPT_MUST_BE_ALONE` | no | `AnnualUpfrontReceiptMustBeAloneException` | billing |
| `ANNUAL_UPFRONT_TERMS_NOT_ACCEPTED` | no | `AnnualUpfrontTermsNotAcceptedException` | billing |
| `APPLICATION_DECISION_IDEMPOTENCY_KEY_INVALID` | no | `ApplicationDecisionIdempotencyKeyInvalidException` | enrollment |
| `APPLICATION_DOCUMENT_TOO_LARGE` | no | `ApplicationDocumentTooLargeException` | enrollment |
| `ATTENDANCE_STATUS_NOT_RECORDABLE` | no | `AttendanceStatusNotRecordableException` | attendance |
| `BANK_TRANSFER_DETAILS_REQUIRED` | no | `BankTransferDetailsRequiredException` | billing |
| `BILLING_RECIPIENT_CUIT_REQUIRED` | no | `BillingRecipientCuitRequiredException` | billing |
| `BILLING_RECIPIENT_DNI_REQUIRES_FINAL_CONSUMER` | no | `BillingRecipientDniRequiresFinalConsumerException` | billing |
| `BIRTH_DATE_REQUIRED` | no | `BirthDateRequiredException` | identity |
| `BRANDING_FILE_UNREADABLE` | no | `BrandingFileUnreadableException` | platform |
| `BROADCAST_BODY_REQUIRED` | no | `BroadcastBodyRequiredException` | notification |
| `BROADCAST_CONTENT_WITH_TEMPLATE` | no | `BroadcastContentWithTemplateException` | notification |
| `BROADCAST_TEMPLATE_MISMATCH` | no | `BroadcastTemplateMismatchException` | notification |
| `CANCELLATION_REASON_REQUIRED` | no | `CancellationReasonRequiredException` | billing |
| `CASH_PAYMENT_AMOUNT_INVALID` | no | `CashPaymentAmountInvalidException` | billing |
| `CASH_PAYMENT_BACKDATE_REASON_INVALID` | no | `CashPaymentBackdateReasonInvalidException` | billing |
| `CASH_PAYMENT_BACKDATE_REASON_REQUIRED` | no | `CashPaymentBackdateReasonRequiredException` | billing |
| `CASH_PAYMENT_DATE_TOO_OLD` | no | `CashPaymentDateTooOldException` | billing |
| `CASH_PAYMENT_RECEIPT_NUMBER_INVALID` | no | `CashPaymentReceiptNumberInvalidException` | billing |
| `CERTIFICATE_EXCEPTION_DECISION_REASON_INVALID` | no | `CertificateExceptionDecisionReasonInvalidException` | graduation |
| `CERTIFICATE_EXCEPTION_REASON_INVALID` | no | `CertificateExceptionReasonInvalidException` | graduation |
| `CHANGE_REASON_REQUIRED` | no | `ChangeReasonRequiredException` | billing |
| `CHARGEBACK_DATE_INVALID` | no | `ChargebackDateInvalidException` | billing |
| `CHARGEBACK_REFERENCE_INVALID` | no | `ChargebackReferenceInvalidException` | billing |
| `CHAT_REVIEW_REASON_INVALID` | no | `ChatReviewReasonInvalidException` | chat |
| `CIRCULAR_PREREQUISITE` | no | `CircularPrerequisiteException` | academicstructure |
| `CLASS_DATE_AFTER_TERM_END` | no | `ClassDateAfterTermEndException` | attendance |
| `CLASS_DATE_BEFORE_TERM_START` | no | `ClassDateBeforeTermStartException` | attendance |
| `CLASS_DATE_IN_FUTURE` | no | `ClassDateInFutureException` | attendance |
| `CLASS_DAY_WITHOUT_SCHEDULE_SLOT` | no | `ClassDayWithoutScheduleSlotException` | attendance |
| `CLASS_ON_HOLIDAY` | no | `ClassOnHolidayException` | attendance |
| `CLASS_ON_WEEKEND` | no | `ClassOnWeekendException` | attendance |
| `CLASS_SESSION_CORRECTION_REASON_INVALID` | no | `ClassSessionCorrectionReasonInvalidException` | attendance |
| `CLASS_SESSION_CORRECTION_REASON_REQUIRED` | no | `ClassSessionCorrectionReasonRequiredException` | attendance |
| `COHORT_RESPONSIBLE_REQUIRED` | no | `CohortResponsibleRequiredException` | identity |
| `COLLECTION_SORT_INVALID` | no | `CollectionSortInvalidException` | crm |
| `CONSENT_CATEGORY_NOT_OPTIONAL` | no | `ConsentCategoryNotOptionalException` | notification |
| `CONSENT_CATEGORY_REPEATED` | no | `ConsentCategoryRepeatedException` | notification |
| `CONSENT_SOURCE_NOT_ACCEPTED` | no | `ConsentSourceNotAcceptedException` | notification |
| `COURSE_EDITION_DATES_NOT_ALLOWED` | no | `CourseEditionDatesNotAllowedException` | academicstructure |
| `COURSE_EDITION_NOT_AVAILABLE` | no | `CourseEditionNotAvailableException` | enrollment |
| `CREDITS_NOT_ALLOWED` | no | `CreditsNotAllowedException` | academicstructure |
| `CREDIT_NOTE_JUSTIFICATION_REQUIRED` | no | `CreditNoteJustificationRequiredException` | billing |
| `CREDIT_NOTE_LINES_INVALID` | no | `CreditNoteLinesInvalidException` | billing |
| `CURRENCY_MISMATCH` | no | `CurrencyMismatchException` | billing |
| `CURRENCY_MISMATCH` | no | `CurrencyMismatchException` | billing |
| `CURRENCY_MISMATCH` | no | `CurrencyMismatchException` | shared |
| `CURRENCY_REQUIRED` | no | `CurrencyRequiredException` | billing |
| `CURRICULAR_YEAR_OUT_OF_RANGE` | no | `CurricularYearOutOfRangeException` | academicstructure |
| `CURRICULUM_PLAN_MAPPING_PLANS_MISMATCH` | no | `CurriculumPlanMappingPlansMismatchException` | academicstructure |
| `CURRICULUM_PLAN_MAPPING_SUBJECT_OUTSIDE_PLAN` | no | `CurriculumPlanMappingSubjectOutsidePlanException` | academicstructure |
| `CYCLE_DECISION_IDEMPOTENCY_KEY_INVALID` | no | `CycleDecisionIdempotencyKeyInvalidException` | academicstructure |
| `CYCLE_INCOMPLETE` | no | `CycleIncompleteException` | academicstructure |
| `DIRECTOR_APPROVAL_SUBJECT_REQUIRED` | no | `DirectorApprovalSubjectRequiredException` | enrollment |
| `DISCOUNT_BUDGET_SORT_INVALID` | no | `DiscountBudgetSortInvalidException` | crm |
| `DISCOUNT_CLOSURE_REASON_REQUIRED` | no | `DiscountClosureReasonRequiredException` | billing |
| `DISCOUNT_OFFER_SORT_INVALID` | no | `DiscountOfferSortInvalidException` | crm |
| `DISCOUNT_TYPE_NOT_IN_CATALOG` | no | `DiscountTypeNotInCatalogException` | billing |
| `DNI_ALREADY_EXISTS` | no | `DniAlreadyExistsException` | identity |
| `DNI_REQUIRED` | no | `DniRequiredException` | enrollment |
| `DUPLICATE_PROMOTION_BENEFIT_FEE_TYPE` | no | `DuplicatePromotionBenefitFeeTypeException` | billing |
| `EFFECTIVE_FROM_BEFORE_NEXT_DAY` | no | `EffectiveFromBeforeNextDayException` | billing |
| `ELECTIVE_GROUP_NOT_ASSIGNED` | no | `ElectiveGroupNotAssignedException` | academicstructure |
| `EMAIL_ALREADY_EXISTS` | no | `EmailAlreadyExistsException` | identity |
| `EMPTY_AUDIENCE` | no | `EmptyAudienceException` | announcement |
| `ENROLLMENT_CHANGE_REASON_INVALID` | no | `EnrollmentChangeReasonInvalidException` | enrollment |
| `ENROLLMENT_CHANGE_REASON_REQUIRED` | no | `EnrollmentChangeReasonRequiredException` | enrollment |
| `ENROLLMENT_FEE_NOT_PAID` | no | `EnrollmentFeeNotPaidException` | enrollment |
| `ENROLLMENT_FEE_NOT_PAID_FOR_TERM` | no | `EnrollmentFeeNotPaidForTermException` | enrollment |
| `ENROLLMENT_WINDOW_CLOSED` | no | `EnrollmentWindowClosedException` | enrollment |
| `EVALUATION_DATE_ON_HOLIDAY` | no | `EvaluationDateOnHolidayException` | evaluation |
| `EVALUATION_DATE_ON_SUNDAY` | no | `EvaluationDateOnSundayException` | evaluation |
| `EVALUATION_DATE_OUTSIDE_TERM` | no | `EvaluationDateOutsideTermException` | evaluation |
| `EVENT_DEAD_LETTER_REASON_INVALID` | no | `EventDeadLetterReasonInvalidException` | shared |
| `EXAM_BOARD_DATE_IN_PAST` | no | `ExamBoardDateInPastException` | evaluation |
| `EXAM_BOARD_DATE_ON_WEEKEND` | no | `ExamBoardDateOnWeekendException` | evaluation |
| `EXAM_BOARD_MANUAL_REGISTRATION_REASON_REQUIRED` | no | `ExamBoardManualRegistrationReasonRequiredException` | evaluation |
| `EXAM_BOARD_REGISTRATION_END_AFTER_EXAM` | no | `ExamBoardRegistrationEndAfterExamException` | evaluation |
| `EXAM_BOARD_REGISTRATION_WINDOW_CLOSED` | no | `ExamBoardRegistrationWindowClosedException` | evaluation |
| `EXAM_BOARD_SUBJECT_MISMATCH` | no | `ExamBoardSubjectMismatchException` | evaluation |
| `EXAM_BOARD_TRIBUNAL_DUPLICATE_INSTRUCTOR` | no | `ExamBoardTribunalDuplicateInstructorException` | evaluation |
| `EXAM_BOARD_TRIBUNAL_PRESIDENT_REQUIRED` | no | `ExamBoardTribunalPresidentRequiredException` | evaluation |
| `EXAM_DATE_ON_HOLIDAY` | no | `ExamDateOnHolidayException` | evaluation |
| `FEATURE_CHANGE_NOT_SUPPORTED_FROM_PANEL` | no | `FeatureChangeNotSupportedFromPanelException` | platform |
| `FEATURE_CHANGE_REASON_INVALID` | no | `FeatureChangeReasonInvalidException` | platform |
| `FEATURE_VALUE_INVALID` | no | `FeatureValueInvalidException` | platform |
| `FEEDBACK_ATTACHMENT_REQUEST_INVALID` | no | `FeedbackAttachmentRequestInvalidException` | feedback |
| `FEEDBACK_INVALID` | no | `FeedbackInvalidException` | feedback |
| `FINAL_CALL_NOT_AFTER_LAST_EXAM` | no | `FinalCallNotAfterLastExamException` | evaluation |
| `FINAL_EXAM_REQUIRES_REGULAR_STUDENT` | no | `FinalExamRequiresRegularStudentException` | evaluation |
| `FINAL_GRADE_REQUIRES_EXAM_BOARD` | no | `FinalGradeRequiresExamBoardException` | evaluation |
| `GATEWAY_CURRENCY_NOT_SUPPORTED` | no | `GatewayCurrencyNotSupportedException` | billing |
| `GOOGLE_REAUTHENTICATION_EXPIRED` | no | `GoogleReauthenticationExpiredException` | identity |
| `GOOGLE_REAUTHENTICATION_FAILED` | no | `GoogleReauthenticationFailedException` | identity |
| `GRADE_ITEM_OUTSIDE_CONFIGURED_SLOTS` | no | `GradeItemOutsideConfiguredSlotsException` | evaluation |
| `GRADE_ITEM_TYPE_NOT_PUBLISHABLE` | no | `GradeItemTypeNotPublishableException` | evaluation |
| `GRADE_PUBLICATION_SLOT_INCOMPLETE` | no | `GradePublicationSlotIncompleteException` | evaluation |
| `GRADE_ROUNDING_YEAR_IN_THE_PAST` | no | `GradeRoundingYearInThePastException` | evaluation |
| `GUARDIAN_EMAIL_SAME_AS_STUDENT` | no | `GuardianEmailSameAsStudentException` | identity |
| `GUARDIAN_REQUIRED_FOR_MINOR` | no | `GuardianRequiredForMinorException` | identity |
| `IDEMPOTENCY_KEY_INVALID` | no | `IdempotencyKeyInvalidException` | billing |
| `IMPORT_CONFIRMATION_INVALID` | no | `ImportConfirmationInvalidException` | dataimport |
| `IMPORT_FILE_INVALID_HEADER` | no | `ImportFileInvalidHeaderException` | dataimport |
| `IMPORT_FILE_UNREADABLE` | no | `ImportFileUnreadableException` | dataimport |
| `IMPORT_TOO_MANY_ROWS` | no | `ImportTooManyRowsException` | dataimport |
| `INCOMPLETE_SUBJECT` | no | `IncompleteSubjectException` | academicstructure |
| `INSTALLMENT_COUNT_ONLY_FOR_MONTHLY_INSTALLMENTS` | no | `InstallmentCountOnlyForMonthlyInstallmentsException` | billing |
| `INVALID_ADVANCE_PRICE` | no | `InvalidAdvancePriceException` | billing |
| `INVALID_AD_HOC_FEE_TYPE` | no | `InvalidAdHocFeeTypeException` | billing |
| `INVALID_ANNUAL_UPFRONT_SETTINGS` | no | `InvalidAnnualUpfrontSettingsException` | billing |
| `INVALID_BILLING_DOCUMENT_NUMBER` | no | `InvalidBillingDocumentNumberException` | billing |
| `INVALID_BILLING_RUN_RANGE` | no | `InvalidBillingRunRangeException` | billing |
| `INVALID_BRANDING_IMAGE` | no | `InvalidBrandingImageException` | identity |
| `INVALID_CERTIFICATE_CODE` | no | `InvalidCertificateCodeException` | graduation |
| `INVALID_CLOSURE_EXCEPTION_REASON` | no | `InvalidClosureExceptionReasonException` | evaluation |
| `INVALID_CLOSURE_EXPORT_FORMAT` | no | `InvalidClosureExportFormatException` | evaluation |
| `INVALID_CLOSURE_REOPEN_REASON` | no | `InvalidClosureReopenReasonException` | evaluation |
| `INVALID_COLLECTION_REMINDER_SCHEDULE` | no | `InvalidCollectionReminderScheduleException` | billing |
| `INVALID_COLLECTION_REMINDER_SETTINGS` | no | `InvalidCollectionReminderSettingsException` | billing |
| `INVALID_CONFIGURATION_VALUES` | no | `InvalidConfigurationValuesException` | billing |
| `INVALID_COREQUISITE` | no | `InvalidCorequisiteException` | academicstructure |
| `INVALID_COURSE_EDITION_DATES` | no | `InvalidCourseEditionDatesException` | academicstructure |
| `INVALID_CREDIT_NOTE_REASON` | no | `InvalidCreditNoteReasonException` | billing |
| `INVALID_CUIT` | no | `InvalidCuitException` | billing |
| `INVALID_CURRENT_PASSWORD` | no | `InvalidCurrentPasswordException` | identity |
| `INVALID_CURRICULUM_PLAN_DATES` | no | `InvalidCurriculumPlanDatesException` | academicstructure |
| `INVALID_DATE_RANGE` | no | `InvalidDateRangeException` | shared |
| `INVALID_DISCOUNT_DEFINITION` | no | `InvalidDiscountDefinitionException` | billing |
| `INVALID_DOCUMENT_NUMBER` | no | `InvalidDocumentNumberException` | shared |
| `INVALID_ELECTIVE_RANGE` | no | `InvalidElectiveRangeException` | academicstructure |
| `INVALID_EMAIL_ADDRESS` | no | `InvalidEmailAddressException` | shared |
| `INVALID_EMAIL_VERIFICATION_TOKEN` | no | `InvalidEmailVerificationTokenException` | shared |
| `INVALID_ENROLLMENT_FEE_CONFIGURATION` | no | `InvalidEnrollmentFeeConfigurationException` | billing |
| `INVALID_EVALUATION_DATE` | no | `InvalidEvaluationDateException` | evaluation |
| `INVALID_EVALUATION_SCHEME` | no | `InvalidEvaluationSchemeException` | evaluation |
| `INVALID_EXAM_BOARD_FINAL_GRADE_ENTRY` | no | `InvalidExamBoardFinalGradeEntryException` | evaluation |
| `INVALID_EXAM_BOARD_REGISTRATION_WINDOW` | no | `InvalidExamBoardRegistrationWindowException` | evaluation |
| `INVALID_EXAM_BOARD_REOPEN_REASON` | no | `InvalidExamBoardReopenReasonException` | evaluation |
| `INVALID_EXAM_REGISTRATION_RECIPIENT` | no | `InvalidExamRegistrationRecipientException` | graduation |
| `INVALID_FORECAST_REQUEST` | no | `InvalidForecastRequestException` | billing |
| `INVALID_GRADE` | no | `InvalidGradeException` | shared |
| `INVALID_GRADE_CORRECTION_REASON` | no | `InvalidGradeCorrectionReasonException` | evaluation |
| `INVALID_GRADE_ITEM_WEIGHT` | no | `InvalidGradeItemWeightException` | evaluation |
| `INVALID_GRADING_RULE_SET` | no | `InvalidGradingRuleSetException` | evaluation |
| `INVALID_GUARDIAN_CONFIRMATION_TOKEN` | no | `InvalidGuardianConfirmationTokenException` | identity |
| `INVALID_IMAGE` | no | `InvalidImageException` | shared |
| `INVALID_ISSUANCE_SETTINGS` | no | `InvalidIssuanceSettingsException` | billing |
| `INVALID_JUSTIFICATION_INPUT` | no | `InvalidJustificationInputException` | attendance |
| `INVALID_LATE_PAYMENT_SETTINGS` | no | `InvalidLatePaymentSettingsException` | billing |
| `INVALID_MARKETING_DISCOUNT` | no | `InvalidMarketingDiscountException` | billing |
| `INVALID_METRICS_RANGE` | no | `InvalidMetricsRangeException` | platform |
| `INVALID_MONTH_RANGE` | no | `InvalidMonthRangeException` | billing |
| `INVALID_MONTH_RANGE` | no | `InvalidMonthRangeException` | notification |
| `INVALID_PASSKEY_CHALLENGE` | no | `InvalidPasskeyChallengeException` | identity |
| `INVALID_PASSWORD_POLICY` | no | `InvalidPasswordPolicyException` | identity |
| `INVALID_PAYMENT_PLAN_SCOPE` | no | `InvalidPaymentPlanScopeException` | billing |
| `INVALID_PERCENTAGE` | no | `InvalidPercentageException` | shared |
| `INVALID_PLAN_MAPPING_ROW` | no | `InvalidPlanMappingRowException` | academicstructure |
| `INVALID_PREREQUISITE` | no | `InvalidPrerequisiteException` | academicstructure |
| `INVALID_PRICE_AMOUNT` | no | `InvalidPriceAmountException` | billing |
| `INVALID_PROGRAM_SUBJECT_CATEGORY` | no | `InvalidProgramSubjectCategoryException` | academicstructure |
| `INVALID_REGISTRATION_WINDOW` | no | `InvalidRegistrationWindowException` | academicstructure |
| `INVALID_RESOLVED_APPLICATION_STATUS` | no | `InvalidResolvedApplicationStatusException` | enrollment |
| `INVALID_ROLE_CODE` | no | `InvalidRoleCodeException` | identity |
| `INVALID_ROUTE_QUERY` | no | `InvalidRouteQueryException` | platform |
| `INVALID_SCHOLARSHIP_PERIOD` | no | `InvalidScholarshipPeriodException` | billing |
| `INVALID_SECTION_CHANGE` | no | `InvalidSectionChangeException` | enrollment |
| `INVALID_SECTION_EVALUATION_CONFIG_TRANSITION` | no | `InvalidSectionEvaluationConfigTransitionException` | evaluation |
| `INVALID_SECTION_OVERRIDES` | no | `InvalidSectionOverridesException` | enrollment |
| `INVALID_SEGMENT_CRITERION` | no | `InvalidSegmentCriterionException` | notification |
| `INVALID_SHIFT_RANGES` | no | `InvalidShiftRangesException` | academicstructure |
| `INVALID_STAFF_ROLE` | no | `InvalidStaffRoleException` | identity |
| `INVALID_STUDENT_DISCOUNT` | no | `InvalidStudentDiscountException` | billing |
| `INVALID_SUPERVISION` | no | `InvalidSupervisionException` | organization |
| `INVALID_TEACHER_REPORT_PERIOD` | no | `InvalidTeacherReportPeriodException` | attendance |
| `INVALID_TERM_DATES` | no | `InvalidTermDatesException` | academicstructure |
| `INVALID_UI_STATE_KEY` | no | `InvalidUiStateKeyException` | identity |
| `INVALID_WINDOW_CONFIGURATION` | no | `InvalidWindowConfigurationException` | enrollment |
| `INVALID_YEAR_BILLING_CONFIGURATION` | no | `InvalidYearBillingConfigurationException` | billing |
| `INVITATION_RECIPIENT_DELIVERY_REQUIRED` | no | `InvitationRecipientDeliveryRequiredException` | notification |
| `LEGACY_RECEIPT_HAS_NO_VERIFIABLE_PAYMENT` | no | `LegacyReceiptHasNoVerifiablePaymentException` | billing |
| `LEGAL_ACCEPTANCE_REQUIRED` | no | `LegalAcceptanceRequiredException` | identity |
| `MAX_EXAM_ATTEMPTS_EXCEEDED` | no | `MaxExamAttemptsExceededException` | evaluation |
| `MFA_CODE_REJECTED` | no | `MfaCodeRejectedException` | identity |
| `MINOR_GUARDIAN_REQUIRED` | no | `MinorGuardianRequiredException` | identity |
| `MONTHLY_RUN_CANCELLATION_NOT_CONFIRMED` | no | `MonthlyRunCancellationNotConfirmedException` | billing |
| `MONTHLY_RUN_CANCELLATION_REASON_INVALID` | no | `MonthlyRunCancellationReasonInvalidException` | billing |
| `NEGATIVE_ADJUSTMENT_AMOUNT` | no | `NegativeAdjustmentAmountException` | shared |
| `NEGATIVE_MONEY_AMOUNT` | no | `NegativeMoneyAmountException` | shared |
| `NEWS_ITEM_AUDIENCE_REQUIRED` | no | `NewsItemAudienceRequiredException` | announcement |
| `NEWS_ITEM_AUDIENCE_ROLE_UNKNOWN` | no | `NewsItemAudienceRoleUnknownException` | announcement |
| `NEWS_ITEM_VISIBILITY_RANGE_INVALID` | no | `NewsItemVisibilityRangeInvalidException` | announcement |
| `NEW_PASSWORD_SAME_AS_CURRENT` | no | `NewPasswordSameAsCurrentException` | identity |
| `NOT_ELIGIBLE_FOR_GRADUATION` | no | `NotEligibleForGraduationException` | graduation |
| `NO_EVALUATION_SCHEME` | no | `NoEvaluationSchemeException` | evaluation |
| `OFFERING_LIST_PRICE_NOT_POSITIVE` | no | `OfferingListPriceNotPositiveException` | academicstructure |
| `ORGANISM_KIND_REQUIRED` | no | `OrganismKindRequiredException` | graduation |
| `ORGANISM_REFERENCE_INVALID` | no | `OrganismReferenceInvalidException` | graduation |
| `PAYMENT_DATE_IN_FUTURE` | no | `PaymentDateInFutureException` | billing |
| `PAYMENT_PROMISE_AMOUNT_INVALID` | no | `PaymentPromiseAmountInvalidException` | crm |
| `PAYMENT_PROMISE_DATE_IN_PAST` | no | `PaymentPromiseDateInPastException` | crm |
| `PAYMENT_REJECTION_REASON_REQUIRED` | no | `PaymentRejectionReasonRequiredException` | billing |
| `PAYMENT_REJECTION_REASON_TOO_LONG` | no | `PaymentRejectionReasonTooLongException` | billing |
| `PAYMENT_REVIEW_NOTE_TOO_LONG` | no | `PaymentReviewNoteTooLongException` | billing |
| `PERSON_PERMISSION_CONFIRMATION_REQUIRED` | no | `PersonPermissionConfirmationRequiredException` | identity |
| `PERSON_PERMISSION_EXPIRY_NOT_FUTURE` | no | `PersonPermissionExpiryNotFutureException` | identity |
| `PERSON_PERMISSION_EXPIRY_REQUIRED` | no | `PersonPermissionExpiryRequiredException` | identity |
| `PLAN_CORRECTION_INVALID` | no | `PlanCorrectionInvalidException` | academicstructure |
| `PLAN_TRANSITION_DECISION_REASON_REQUIRED` | no | `PlanTransitionDecisionReasonRequiredException` | enrollment |
| `PLAN_TRANSITION_PLANS_MISMATCH` | no | `PlanTransitionPlansMismatchException` | enrollment |
| `PLATFORM_FEEDBACK_REQUEST_INVALID` | no | `PlatformFeedbackRequestInvalidException` | feedback |
| `PRECEPTOR_ASSIGNMENT_TARGET_INVALID` | no | `PreceptorAssignmentTargetInvalidException` | identity |
| `PRECEPTOR_COVERAGE_DATES_INVALID` | no | `PreceptorCoverageDatesInvalidException` | identity |
| `PRECEPTOR_COVERAGE_SAME_PERSON` | no | `PreceptorCoverageSamePersonException` | identity |
| `PRECEPTOR_COVERAGE_START_IN_PAST` | no | `PreceptorCoverageStartInPastException` | identity |
| `PRECEPTOR_COVERAGE_TARGETS_REQUIRED` | no | `PreceptorCoverageTargetsRequiredException` | identity |
| `PREREQUISITE_NOT_MET` | no | `PrerequisiteNotMetException` | enrollment |
| `PRICE_FILTER_CONFLICT` | no | `PriceFilterConflictException` | billing |
| `PROGRAM_ENROLLMENT_COHORT_REQUIRED` | no | `ProgramEnrollmentCohortRequiredException` | enrollment |
| `PROGRAM_ENROLLMENT_REQUIRED` | no | `ProgramEnrollmentRequiredException` | enrollment |
| `PROSPECT_ASSIGNEE_NOT_ELIGIBLE` | no | `ProspectAssigneeNotEligibleException` | enrollment |
| `PROSPECT_LIST_SORT_INVALID` | no | `ProspectListSortInvalidException` | enrollment |
| `PROSPECT_LOSS_REASON_REQUIRED` | no | `ProspectLossReasonRequiredException` | enrollment |
| `PROSPECT_STAGE_NOT_SELECTABLE` | no | `ProspectStageNotSelectableException` | enrollment |
| `RECEIPT_INVOICE_CURRENCY_MISMATCH` | no | `ReceiptInvoiceCurrencyMismatchException` | billing |
| `REFUND_AMOUNT_INVALID` | no | `RefundAmountInvalidException` | billing |
| `REFUND_COMPLETION_INVALID` | no | `RefundCompletionInvalidException` | billing |
| `REFUND_DESTINATION_INVALID` | no | `RefundDestinationInvalidException` | billing |
| `REFUND_DESTINATION_REQUIRED` | no | `RefundDestinationRequiredException` | billing |
| `REFUND_FAILURE_REASON_INVALID` | no | `RefundFailureReasonInvalidException` | billing |
| `REJECTION_REASON_INVALID` | no | `RejectionReasonInvalidException` | graduation |
| `REJECTION_REASON_REQUIRED` | no | `RejectionReasonRequiredException` | billing |
| `RELEASE_NOTE_ROLE_NOT_HELD` | no | `ReleaseNoteRoleNotHeldException` | releasenotes |
| `REQUEST_FIELD_OUT_OF_RANGE` | no | `RequestFieldOutOfRangeException` | shared |
| `REQUEST_FIELD_REQUIRED` | no | `RequestFieldRequiredException` | shared |
| `REQUEST_FIELD_TOO_LONG` | no | `RequestFieldTooLongException` | shared |
| `REQUEST_LIST_TOO_LARGE` | no | `RequestListTooLargeException` | shared |
| `REQUIRED_APPLICATION_DOCUMENTS_MISSING` | no | `RequiredApplicationDocumentsMissingException` | enrollment |
| `RETROACTIVE_EFFECTIVE_DATE` | no | `RetroactiveEffectiveDateException` | billing |
| `REVOCATION_REASON_INVALID` | no | `RevocationReasonInvalidException` | graduation |
| `REVOCATION_REASON_REQUIRED` | no | `RevocationReasonRequiredException` | billing |
| `SCHEDULED_DATE_IN_THE_PAST` | no | `ScheduledDateInThePastException` | announcement |
| `SCHOLARSHIP_ONLY_FOR_MONTHLY_INSTALLMENTS` | no | `ScholarshipOnlyForMonthlyInstallmentsException` | billing |
| `SECTION_CAPACITY_EXCEEDS_CLASSROOM` | no | `SectionCapacityExceedsClassroomException` | academicstructure |
| `SECTION_SHIFT_REQUIRED` | no | `SectionShiftRequiredException` | academicstructure |
| `SEGMENT_NOT_AVAILABLE_FOR_SECTION` | no | `SegmentNotAvailableForSectionException` | announcement |
| `SLOT_OUTSIDE_SHIFT` | no | `SlotOutsideShiftException` | academicstructure |
| `STANDING_EVIDENCE_INVALID` | no | `StandingEvidenceInvalidException` | graduation |
| `STANDING_EVIDENCE_REQUIRED` | no | `StandingEvidenceRequiredException` | graduation |
| `STANDING_NOT_CONFIRMED` | no | `StandingNotConfirmedException` | graduation |
| `STUDENT_AGE_RANGE_INVALID` | no | `StudentAgeRangeInvalidException` | identity |
| `STUDENT_CURRENT_ACCOUNT_CURRENCY_MISMATCH` | no | `StudentCurrentAccountCurrencyMismatchException` | billing |
| `STUDENT_LIST_SORT_INVALID` | no | `StudentListSortInvalidException` | identity |
| `STUDENT_NOT_ACTIVE` | no | `StudentNotActiveException` | identity |
| `STUDENT_NOT_CONFIRMED` | no | `StudentNotConfirmedException` | identity |
| `STUDENT_NOT_REGULAR` | no | `StudentNotRegularException` | evaluation |
| `SUBJECT_EVALUATION_SCHEME_REQUIRED` | no | `SubjectEvaluationSchemeRequiredException` | academicstructure |
| `SUBJECT_NOT_IN_PROGRAM_PLAN` | no | `SubjectNotInProgramPlanException` | enrollment |
| `SYLLABUS_KIND_MISMATCH` | no | `SyllabusKindMismatchException` | academicstructure |
| `SYLLABUS_SELF_ASSOCIATION` | no | `SyllabusSelfAssociationException` | academicstructure |
| `TEACHER_REPORT_INSTRUCTOR_REQUIRED` | no | `TeacherReportInstructorRequiredException` | attendance |
| `TEMPLATE_SUBJECT_REQUIRED` | no | `TemplateSubjectRequiredException` | notification |
| `TEMPORARY_CREDENTIALS_EMAIL_MISSING` | no | `TemporaryCredentialsEmailMissingException` | identity |
| `TERM_DATES_REQUIRED` | no | `TermDatesRequiredException` | shared |
| `TERM_ENROLLMENT_WINDOW_OUTSIDE_TERM` | no | `TermEnrollmentWindowOutsideTermException` | academicstructure |
| `TERM_ENROLLMENT_WINDOW_REQUIRED` | no | `TermEnrollmentWindowRequiredException` | shared |
| `TERM_YEAR_MISMATCH` | no | `TermYearMismatchException` | academicstructure |
| `UNKNOWN_AUDIENCE_SEGMENT` | no | `UnknownAudienceSegmentException` | announcement |
| `UNKNOWN_METRIC` | no | `UnknownMetricException` | platform |
| `UNSUPPORTED_CURRENCY` | no | `UnsupportedCurrencyException` | shared |
| `UNSUPPORTED_FILE_TYPE` | no | `UnsupportedFileTypeException` | shared |
| `VERIFIED_PAYMENT_AMOUNT_INVALID` | no | `VerifiedPaymentAmountInvalidException` | billing |
| `VERIFIED_PAYMENT_CURRENCY_MISMATCH` | no | `VerifiedPaymentCurrencyMismatchException` | billing |
| `WAITLIST_REASON_REQUIRED` | no | `WaitlistReasonRequiredException` | enrollment |
| `WITHDRAWAL_DATE_OUT_OF_ALLOWED_RANGE` | no | `WithdrawalDateOutOfAllowedRangeException` | enrollment |

### HTTP 401

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `INVALID_CREDENTIALS` | no | `InvalidCredentialsException` | identity |
| `INVALID_GOOGLE_TOKEN` | no | `InvalidGoogleTokenException` | identity |
| `INVALID_INSTITUTE_CREDENTIAL` | no | `InvalidInstituteCredentialException` | platform |
| `INVALID_MFA_CHALLENGE` | no | `InvalidMfaChallengeException` | identity |
| `INVALID_MFA_CODE` | no | `InvalidMfaCodeException` | identity |
| `INVALID_MP_WEBHOOK_SIGNATURE` | no | `InvalidMpWebhookSignatureException` | billing |
| `INVALID_PASSKEY` | no | `InvalidPasskeyException` | identity |
| `INVALID_PASSWORD_RESET_TOKEN` | no | `InvalidPasswordResetTokenException` | identity |
| `INVALID_REFRESH_TOKEN` | no | `InvalidRefreshTokenException` | identity |
| `PASSKEY_PASSWORD_REQUIRED` | no | `PasskeyPasswordRequiredException` | identity |
| `TEMPORARY_PASSWORD_EXPIRED` | no | `TemporaryPasswordExpiredException` | identity |

### HTTP 403

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `AUTHORIZATION_INBOX_ACCESS_DENIED` | no | `AuthorizationInboxAccessDeniedException` | billing |
| `AUTHORIZATION_REQUEST_ACCESS_DENIED` | no | `AuthorizationRequestAccessDeniedException` | billing |
| `BILLING_RECIPIENT_MINOR_NOT_ALLOWED` | no | `BillingRecipientMinorNotAllowedException` | billing |
| `COURSE_EDITION_DATES_REQUIRE_DIRECTION` | no | `CourseEditionDatesRequireDirectionException` | academicstructure |
| `COURSE_SUSPENSION_REQUIRES_DIRECTION` | no | `CourseSuspensionRequiresDirectionException` | academicstructure |
| `DEBT_BLOCK_EXCEPTION_GRANTED_BY_DIRECTOR` | no | `DebtBlockExceptionGrantedByDirectorException` | billing |
| `DISCOUNT_OFFER_ABOVE_APPROVAL_THRESHOLD` | no | `DiscountOfferAboveApprovalThresholdException` | crm |
| `DISCOUNT_OFFER_SELF_APPROVAL` | no | `DiscountOfferSelfApprovalException` | crm |
| `EMAIL_NOT_VERIFIED` | no | `EmailNotVerifiedException` | identity |
| `EXCEPTION_WITHDRAW_NOT_ALLOWED` | no | `ExceptionWithdrawNotAllowedException` | graduation |
| `NOT_SECTION_LEAD_INSTRUCTOR` | no | `NotSectionLeadInstructorException` | evaluation |
| `OWN_AUTHORIZATION_REQUEST_DECISION` | no | `OwnAuthorizationRequestDecisionException` | billing |
| `PERMISSION_GRID_FORBIDDEN` | no | `PermissionGridForbiddenException` | identity |
| `PERSON_PERMISSION_NOT_HELD_BY_ACTOR` | no | `PersonPermissionNotHeldByActorException` | identity |
| `PERSON_PERMISSION_SELF_CHANGE` | no | `PersonPermissionSelfChangeException` | identity |
| `PLAN_MAPPING_NOT_SEGREGATED` | no | `PlanMappingNotSegregatedException` | academicstructure |
| `PLAN_TRANSITION_NOT_SEGREGATED` | no | `PlanTransitionNotSegregatedException` | enrollment |
| `REFRESH_CSRF_REJECTED` | no | `RefreshCsrfRejectedException` | identity |
| `ROLE_EXCEEDS_ACTOR_PERMISSIONS` | no | `RoleExceedsActorPermissionsException` | identity |
| `ROLE_NOT_ASSIGNABLE_BY_ACTOR` | no | `RoleNotAssignableByActorException` | identity |
| `SUBJECT_DEBT_BLOCK_CHANGE_FORBIDDEN` | no | `SubjectDebtBlockChangeForbiddenException` | academicstructure |

### HTTP 404

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `ABSENCE_TYPE_NOT_FOUND` | no | `AbsenceTypeNotFoundException` | attendance |
| `ACADEMIC_RESOLUTION_NOT_FOUND` | no | `AcademicResolutionNotFoundException` | academicstructure |
| `ANNOUNCEMENT_NOT_FOUND` | no | `AnnouncementNotFoundException` | announcement |
| `ANNUAL_UPFRONT_BILLING_TEMPLATE_NOT_FOUND` | no | `AnnualUpfrontBillingTemplateNotFoundException` | billing |
| `ANNUAL_UPFRONT_ENROLLMENT_NOT_FOUND` | no | `AnnualUpfrontEnrollmentNotFoundException` | billing |
| `ANNUAL_UPFRONT_REQUEST_NOT_FOUND` | no | `AnnualUpfrontRequestNotFoundException` | billing |
| `ANNUAL_UPFRONT_TERMS_NOT_FOUND` | no | `AnnualUpfrontTermsNotFoundException` | billing |
| `APPLICATION_DOCUMENT_NOT_FOUND` | no | `ApplicationDocumentNotFoundException` | enrollment |
| `APPROVED_SUBJECTS_CERTIFICATE_NOT_FOUND` | no | `ApprovedSubjectsCertificateNotFoundException` | graduation |
| `ATTENDANCE_CHANGE_REQUEST_NOT_FOUND` | no | `AttendanceChangeRequestNotFoundException` | attendance |
| `ATTENDANCE_NOT_FOUND` | no | `AttendanceNotFoundException` | attendance |
| `AUTHORIZATION_REQUEST_NOT_FOUND` | no | `AuthorizationRequestNotFoundException` | billing |
| `BILLING_RUN_STEP_NOT_FOUND` | no | `BillingRunStepNotFoundException` | billing |
| `BRANDING_NOT_FOUND` | no | `BrandingNotFoundException` | identity |
| `BROADCAST_NOT_FOUND` | no | `BroadcastNotFoundException` | notification |
| `CALENDAR_FEED_NOT_FOUND` | no | `CalendarFeedNotFoundException` | academicrecord |
| `CAMPAIGN_NOT_FOUND` | no | `CampaignNotFoundException` | crm |
| `CERTIFICATE_EXCEPTION_NOT_FOUND` | no | `CertificateExceptionNotFoundException` | graduation |
| `CERTIFICATE_NOT_FOUND` | no | `CertificateNotFoundException` | graduation |
| `CHARGEBACK_NOT_FOUND` | no | `ChargebackNotFoundException` | billing |
| `CHAT_CONVERSATION_NOT_FOUND` | no | `ChatConversationNotFoundException` | chat |
| `CLASSROOM_NOT_FOUND` | no | `ClassroomNotFoundException` | academicstructure |
| `CLASS_SESSION_NOT_FOUND` | no | `ClassSessionNotFoundException` | attendance |
| `CLOSURE_EXCEPTION_NOT_FOUND` | no | `ClosureExceptionNotFoundException` | evaluation |
| `CLOSURE_NOT_FOUND` | no | `ClosureNotFoundException` | evaluation |
| `CLOSURE_STUDENT_NOT_FOUND` | no | `ClosureStudentNotFoundException` | evaluation |
| `COLLECTION_TASK_NOT_FOUND` | no | `CollectionTaskNotFoundException` | enrollment |
| `CONFIGURATION_VERSION_NOT_FOUND` | no | `ConfigurationVersionNotFoundException` | billing |
| `COREQUISITE_NOT_FOUND` | no | `CorequisiteNotFoundException` | academicstructure |
| `COURSE_ENROLLMENT_NOT_FOUND` | no | `CourseEnrollmentNotFoundException` | enrollment |
| `COURSE_NOT_FOUND` | no | `CourseNotFoundException` | academicstructure |
| `COURSE_SUBJECT_NOT_FOUND` | no | `CourseSubjectNotFoundException` | academicstructure |
| `COURSE_WITHDRAWAL_REQUEST_NOT_FOUND` | no | `CourseWithdrawalRequestNotFoundException` | enrollment |
| `CREDIT_NOTE_INVOICE_NOT_FOUND` | no | `CreditNoteInvoiceNotFoundException` | billing |
| `CURRICULUM_PLAN_MAPPING_NOT_FOUND` | no | `CurriculumPlanMappingNotFoundException` | academicstructure |
| `CURRICULUM_PLAN_NOT_FOUND` | no | `CurriculumPlanNotFoundException` | academicstructure |
| `CYCLE_NOT_FOUND` | no | `CycleNotFoundException` | academicstructure |
| `DEBT_BLOCK_EXCEPTION_NOT_FOUND` | no | `DebtBlockExceptionNotFoundException` | billing |
| `DEBT_BLOCK_STUDENT_NOT_FOUND` | no | `DebtBlockStudentNotFoundException` | billing |
| `DEBT_EXCEPTION_NOT_FOUND` | no | `DebtExceptionNotFoundException` | graduation |
| `DIRECTOR_APPROVAL_REQUEST_NOT_FOUND` | no | `DirectorApprovalRequestNotFoundException` | enrollment |
| `DIRECTOR_NOT_FOUND` | no | `DirectorNotFoundException` | identity |
| `DISCOUNT_BUDGET_NOT_FOUND` | no | `DiscountBudgetNotFoundException` | crm |
| `DISCOUNT_DEFINITION_NOT_FOUND` | no | `DiscountDefinitionNotFoundException` | billing |
| `DISCOUNT_OFFER_NOT_FOUND` | no | `DiscountOfferNotFoundException` | crm |
| `DISCOUNT_SCOPE_OFFERING_NOT_FOUND` | no | `DiscountScopeOfferingNotFoundException` | billing |
| `ELECTIVE_GROUP_NOT_FOUND` | no | `ElectiveGroupNotFoundException` | academicstructure |
| `ENROLLMENT_FEE_EXEMPTION_NOT_FOUND` | no | `EnrollmentFeeExemptionNotFoundException` | enrollment |
| `ENROLLMENT_NOT_FOUND_FOR_DISCOUNT` | no | `EnrollmentNotFoundForDiscountException` | billing |
| `ENROLLMENT_PAYMENT_STANDING_NOT_FOUND` | no | `EnrollmentPaymentStandingNotFoundException` | billing |
| `EVALUATION_SCHEME_NOT_FOUND` | no | `EvaluationSchemeNotFoundException` | evaluation |
| `EVENT_DEAD_LETTER_NOT_FOUND` | no | `EventDeadLetterNotFoundException` | shared |
| `EXAM_BOARD_GRADE_CHANGE_NOT_FOUND` | no | `ExamBoardGradeChangeNotFoundException` | evaluation |
| `EXAM_BOARD_NOT_FOUND` | no | `ExamBoardNotFoundException` | evaluation |
| `EXAM_BOARD_REGISTRATION_NOT_FOUND` | no | `ExamBoardRegistrationNotFoundException` | evaluation |
| `EXAM_CERTIFICATE_NOT_FOUND` | no | `ExamCertificateNotFoundException` | graduation |
| `EXAM_REGISTRATION_CERTIFICATE_NOT_FOUND` | no | `ExamRegistrationCertificateNotFoundException` | graduation |
| `FEEDBACK_DISABLED` | no | `FeedbackDisabledException` | feedback |
| `GOOGLE_ACCOUNT_NOT_LINKED` | no | `GoogleAccountNotLinkedException` | identity |
| `GRADE_ITEM_NOT_FOUND` | no | `GradeItemNotFoundException` | evaluation |
| `GRADING_RULE_SET_NOT_FOUND` | no | `GradingRuleSetNotFoundException` | evaluation |
| `GRADUATION_CERTIFICATE_NOT_FOUND` | no | `GraduationCertificateNotFoundException` | graduation |
| `GRADUATION_REQUEST_NOT_FOUND` | no | `GraduationRequestNotFoundException` | graduation |
| `HOLIDAY_NOT_FOUND` | no | `HolidayNotFoundException` | academicstructure |
| `IMPORT_BATCH_NOT_FOUND` | no | `ImportBatchNotFoundException` | dataimport |
| `IMPORT_INSTITUTION_NOT_FOUND` | no | `ImportInstitutionNotFoundException` | dataimport |
| `INFORMATIVE_SESSION_NOT_FOUND` | no | `InformativeSessionNotFoundException` | enrollment |
| `INFORMATIVE_SESSION_REGISTRANT_NOT_FOUND` | no | `InformativeSessionRegistrantNotFoundException` | enrollment |
| `INSTITUTE_NOT_FOUND` | no | `InstituteNotFoundException` | platform |
| `INSTITUTION_NOT_FOUND` | no | `InstitutionNotFoundException` | identity |
| `INSTRUCTOR_NOT_FOUND` | no | `InstructorNotFoundException` | academicstructure |
| `INTERMEDIATE_TITLE_CERTIFICATE_NOT_FOUND` | no | `IntermediateTitleCertificateNotFoundException` | graduation |
| `INTERMEDIATE_TITLE_CERTIFICATE_REQUEST_NOT_FOUND` | no | `IntermediateTitleCertificateRequestNotFoundException` | graduation |
| `INTERMEDIATE_TITLE_NOT_FOUND` | no | `IntermediateTitleNotFoundException` | academicstructure |
| `INVALID_UNSUBSCRIBE_TOKEN` | no | `InvalidUnsubscribeTokenException` | notification |
| `INVITATION_WAVE_IMPORT_BATCH_NOT_FOUND` | no | `InvitationWaveImportBatchNotFoundException` | notification |
| `INVITATION_WAVE_NOT_FOUND` | no | `InvitationWaveNotFoundException` | notification |
| `INVOICE_NOT_FOUND` | no | `InvoiceNotFoundException` | billing |
| `MESSAGE_TEMPLATE_NOT_FOUND` | no | `MessageTemplateNotFoundException` | notification |
| `MIRROR_MARKING_UNAVAILABLE` | no | `MirrorMarkingUnavailableException` | billing |
| `MIRROR_PAYER_ENROLLMENT_NOT_FOUND` | no | `MirrorPayerEnrollmentNotFoundException` | billing |
| `MIRROR_PAYER_NOT_FOUND` | no | `MirrorPayerNotFoundException` | billing |
| `MIRROR_PAYER_STUDENT_NOT_FOUND` | no | `MirrorPayerStudentNotFoundException` | billing |
| `MONTHLY_INVOICE_RUN_ITEM_NOT_FOUND` | no | `MonthlyInvoiceRunItemNotFoundException` | billing |
| `MONTHLY_INVOICE_RUN_NOT_FOUND` | no | `MonthlyInvoiceRunNotFoundException` | billing |
| `MONTHLY_RUN_CANCELLATION_PREVIEW_NOT_FOUND` | no | `MonthlyRunCancellationPreviewNotFoundException` | billing |
| `NEWS_ITEM_NOT_FOUND` | no | `NewsItemNotFoundException` | announcement |
| `NIGHTLY_BILLING_RUN_NOT_FOUND` | no | `NightlyBillingRunNotFoundException` | billing |
| `NOTIFICATION_DELIVERY_NOT_FOUND` | no | `NotificationDeliveryNotFoundException` | notification |
| `NOTIFICATION_NOT_FOUND` | no | `NotificationNotFoundException` | notification |
| `NOT_EXAM_BOARD_TRIBUNAL_MEMBER` | no | `NotExamBoardTribunalMemberException` | evaluation |
| `NOT_OWN_ENROLLMENT` | no | `NotOwnEnrollmentException` | billing |
| `NOT_OWN_SECTION` | no | `NotOwnSectionException` | academicstructure |
| `NOT_SECTION_INSTRUCTOR` | no | `NotSectionInstructorException` | announcement |
| `NO_ACTIVE_LATE_PAYMENT_SETTINGS` | no | `NoActiveLatePaymentSettingsException` | billing |
| `PASSKEY_NOT_AVAILABLE` | no | `PasskeyNotAvailableException` | identity |
| `PASSKEY_NOT_FOUND` | no | `PasskeyNotFoundException` | identity |
| `PAYMENT_ALLOCATION_NOT_FOUND` | no | `PaymentAllocationNotFoundException` | billing |
| `PAYMENT_GATEWAY_NOT_FOUND` | no | `PaymentGatewayNotFoundException` | billing |
| `PAYMENT_NOT_FOUND` | no | `PaymentNotFoundException` | billing |
| `PAYMENT_PLAN_OPTION_NOT_FOUND` | no | `PaymentPlanOptionNotFoundException` | billing |
| `PAYMENT_RECEIPT_FILE_NOT_FOUND` | no | `PaymentReceiptFileNotFoundException` | billing |
| `PAYMENT_RECEIPT_NOT_FOUND` | no | `PaymentReceiptNotFoundException` | billing |
| `PERSON_NOT_FOUND` | no | `PersonNotFoundException` | identity |
| `PERSON_PERMISSION_EXTENSION_NOT_FOUND` | no | `PersonPermissionExtensionNotFoundException` | identity |
| `PLAN_TRANSITION_BATCH_NOT_FOUND` | no | `PlanTransitionBatchNotFoundException` | enrollment |
| `PLAN_TRANSITION_CANDIDATE_NOT_FOUND` | no | `PlanTransitionCandidateNotFoundException` | enrollment |
| `PLATFORM_FEEDBACK_ATTACHMENT_NOT_FOUND` | no | `PlatformFeedbackAttachmentNotFoundException` | feedback |
| `PLATFORM_FEEDBACK_ENTRY_NOT_FOUND` | no | `PlatformFeedbackEntryNotFoundException` | feedback |
| `PLATFORM_FEEDBACK_NOT_FOUND` | no | `PlatformFeedbackNotFoundException` | feedback |
| `PRECEPTOR_ASSIGNMENT_NOT_FOUND` | no | `PreceptorAssignmentNotFoundException` | identity |
| `PRECEPTOR_ASSIGNMENT_SECTION_NOT_FOUND` | no | `PreceptorAssignmentSectionNotFoundException` | identity |
| `PRECEPTOR_COVERAGE_NOT_FOUND` | no | `PreceptorCoverageNotFoundException` | identity |
| `PREREQUISITE_NOT_FOUND` | no | `PrerequisiteNotFoundException` | academicstructure |
| `PRICE_NOT_FOUND` | no | `PriceNotFoundException` | billing |
| `PRICE_VERSION_NOT_FOUND` | no | `PriceVersionNotFoundException` | billing |
| `PROCEDURE_DOCUMENT_NOT_FOUND` | no | `ProcedureDocumentNotFoundException` | graduation |
| `PROGRAM_COHORT_NOT_FOUND` | no | `ProgramCohortNotFoundException` | academicstructure |
| `PROGRAM_ENROLLMENT_APPLICATION_NOT_FOUND` | no | `ProgramEnrollmentApplicationNotFoundException` | enrollment |
| `PROGRAM_ENROLLMENT_NOT_FOUND` | no | `ProgramEnrollmentNotFoundException` | enrollment |
| `PROGRAM_NOT_FOUND` | no | `ProgramNotFoundException` | academicstructure |
| `PROGRAM_SUBJECT_NOT_FOUND` | no | `ProgramSubjectNotFoundException` | academicstructure |
| `PROGRAM_YEAR_BILLING_TEMPLATE_NOT_FOUND` | no | `ProgramYearBillingTemplateNotFoundException` | enrollment |
| `PROMOTION_NOT_FOUND` | no | `PromotionNotFoundException` | billing |
| `PROSPECT_NOT_FOUND` | no | `ProspectNotFoundException` | enrollment |
| `PROSPECT_TASK_NOT_FOUND` | no | `ProspectTaskNotFoundException` | enrollment |
| `RECEIPT_INVOICE_OF_ANOTHER_ACCOUNT` | no | `ReceiptInvoiceOfAnotherAccountException` | billing |
| `REFUND_NOT_FOUND` | no | `RefundNotFoundException` | billing |
| `REGULAR_CERTIFICATE_NOT_FOUND` | no | `RegularCertificateNotFoundException` | graduation |
| `REGULAR_CERTIFICATE_REQUEST_NOT_FOUND` | no | `RegularCertificateRequestNotFoundException` | graduation |
| `REGULAR_ENROLLMENT_NOT_FOUND` | no | `RegularEnrollmentNotFoundException` | graduation |
| `REINSTATEMENT_NOT_FOUND` | no | `ReinstatementNotFoundException` | attendance |
| `REMINDER_SCHEDULE_TARGET_NOT_FOUND` | no | `ReminderScheduleTargetNotFoundException` | billing |
| `ROLE_NOT_FOUND` | no | `RoleNotFoundException` | identity |
| `SECTION_ENROLLMENT_NOT_FOUND` | no | `SectionEnrollmentNotFoundException` | enrollment |
| `SECTION_EVALUATION_CONFIG_NOT_FOUND` | no | `SectionEvaluationConfigNotFoundException` | evaluation |
| `SECTION_INSTRUCTOR_NOT_FOUND` | no | `SectionInstructorNotFoundException` | academicstructure |
| `SECTION_NOT_FOUND` | no | `SectionNotFoundException` | academicstructure |
| `SERVICE_API_KEY_NOT_FOUND` | no | `ServiceApiKeyNotFoundException` | website |
| `SESSION_NOT_FOUND` | no | `SessionNotFoundException` | identity |
| `SIGNATORY_NOT_FOUND` | no | `SignatoryNotFoundException` | graduation |
| `STUDENT_DISCOUNT_NOT_FOUND` | no | `StudentDiscountNotFoundException` | billing |
| `STUDENT_NOT_FOUND` | no | `StudentNotFoundException` | identity |
| `SUBJECT_EQUIVALENCE_NOT_FOUND` | no | `SubjectEquivalenceNotFoundException` | enrollment |
| `SUBJECT_NOT_FOUND` | no | `SubjectNotFoundException` | academicstructure |
| `SYLLABUS_DRAFT_NOT_FOUND` | no | `SyllabusDraftNotFoundException` | academicstructure |
| `SYLLABUS_NOT_FOUND` | no | `SyllabusNotFoundException` | academicstructure |
| `SYLLABUS_VERSION_NOT_FOUND` | no | `SyllabusVersionNotFoundException` | academicstructure |
| `TEMPLATE_IMAGE_NOT_FOUND` | no | `TemplateImageNotFoundException` | graduation |
| `TEMPLATE_VERSION_NOT_FOUND` | no | `TemplateVersionNotFoundException` | graduation |
| `TERM_NOT_FOUND` | no | `TermNotFoundException` | academicstructure |
| `UI_STATE_NOT_FOUND` | no | `UiStateNotFoundException` | identity |
| `UNKNOWN_METRIC_PANEL` | no | `UnknownMetricPanelException` | billing |
| `WAITLIST_QUEUE_NOT_FOUND` | no | `WaitlistQueueNotFoundException` | enrollment |
| `WHATSAPP_TEMPLATE_MAPPING_NOT_FOUND` | no | `WhatsappTemplateMappingNotFoundException` | notification |

### HTTP 409

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `ABSENCE_TYPE_INACTIVE` | no | `AbsenceTypeInactiveException` | attendance |
| `ABSENCE_TYPE_IN_USE` | no | `AbsenceTypeInUseException` | attendance |
| `ABSENCE_TYPE_NAME_TAKEN` | no | `AbsenceTypeNameTakenException` | attendance |
| `ACADEMIC_RESOLUTION_NUMBER_TAKEN` | no | `AcademicResolutionNumberTakenException` | academicstructure |
| `ACTIVE_SERVICE_KEY_LIMIT_EXCEEDED` | no | `ActiveServiceKeyLimitExceededException` | website |
| `ACTIVE_TERM_ALREADY_EXISTS` | no | `ActiveTermAlreadyExistsException` | academicstructure |
| `ADMIN_COMMAND_ALREADY_PENDING` | no | `AdminCommandAlreadyPendingException` | platform |
| `ADMISSION_FEE_AWAITING_PAYMENT` | no | `AdmissionFeeAwaitingPaymentException` | enrollment |
| `ADVANCE_ENROLLMENT_FEE_NOT_AVAILABLE` | no | `AdvanceEnrollmentFeeNotAvailableException` | billing |
| `ALREADY_ENROLLED_IN_COURSE` | no | `AlreadyEnrolledInCourseException` | enrollment |
| `ALREADY_ENROLLED_IN_PROGRAM` | no | `AlreadyEnrolledInProgramException` | enrollment |
| `ALREADY_ENROLLED_IN_SUBJECT` | no | `AlreadyEnrolledInSubjectException` | enrollment |
| `ALREADY_HAS_PENDING_APPLICATION` | no | `AlreadyHasPendingApplicationException` | enrollment |
| `ALREADY_REGISTERED_FOR_INFORMATIVE_SESSION` | no | `AlreadyRegisteredForInformativeSessionException` | enrollment |
| `ALREADY_REGISTERED_IN_ANOTHER_EXAM_BOARD` | no | `AlreadyRegisteredInAnotherExamBoardException` | evaluation |
| `ALREADY_REGISTERED_IN_EXAM_BOARD` | no | `AlreadyRegisteredInExamBoardException` | evaluation |
| `ANNOUNCEMENT_ALREADY_SENT` | no | `AnnouncementAlreadySentException` | announcement |
| `ANNOUNCEMENT_EXPIRY_IN_THE_PAST` | no | `AnnouncementExpiryInThePastException` | announcement |
| `ANNUAL_UPFRONT_OF_PROGRAM_MUST_USE_REQUEST_ENDPOINT` | no | `AnnualUpfrontOfProgramMustUseRequestEndpointException` | billing |
| `ANNUAL_UPFRONT_PAYMENT_ALREADY_INITIATED` | no | `AnnualUpfrontPaymentAlreadyInitiatedException` | billing |
| `ANNUAL_UPFRONT_PAYMENT_EXPIRED` | no | `AnnualUpfrontPaymentExpiredException` | billing |
| `ANNUAL_UPFRONT_PLAN_CANNOT_BE_CHANGED` | no | `AnnualUpfrontPlanCannotBeChangedException` | billing |
| `ANNUAL_UPFRONT_REQUEST_REJECTED` | no | `AnnualUpfrontRequestRejectedException` | billing |
| `ANNUAL_UPFRONT_TERMS_OUTDATED` | no | `AnnualUpfrontTermsOutdatedException` | billing |
| `APPLICATION_DECISION_IDEMPOTENCY_KEY_CONFLICT` | no | `ApplicationDecisionIdempotencyKeyConflictException` | enrollment |
| `APPLICATION_DOCUMENTS_INCOMPLETE` | no | `ApplicationDocumentsIncompleteException` | enrollment |
| `APPLICATION_DOCUMENTS_LOCKED` | no | `ApplicationDocumentsLockedException` | enrollment |
| `APPROVED_SUBJECTS_CERTIFICATE_NOT_AVAILABLE` | no | `ApprovedSubjectsCertificateNotAvailableException` | graduation |
| `ATTENDANCE_ALREADY_RECORDED` | no | `AttendanceAlreadyRecordedException` | attendance |
| `ATTENDANCE_CHANGE_REQUEST_NOT_DECIDED` | no | `AttendanceChangeRequestNotDecidedException` | attendance |
| `ATTENDANCE_DECISION_REVERT_WINDOW_EXPIRED` | no | `AttendanceDecisionRevertWindowExpiredException` | attendance |
| `ATTENDANCE_JUSTIFICATION_NOT_DECIDED` | no | `AttendanceJustificationNotDecidedException` | attendance |
| `AUTHORIZATION_PENDING` | no | `AuthorizationPendingException` | billing |
| `BILLING_ACTIVATION_BLOCKED_BY_COHORTS_WITHOUT_TEMPLATE` | no | `BillingActivationBlockedByCohortsWithoutTemplateException` | platform |
| `BILLING_CONFIGURATION_FROZEN` | no | `BillingConfigurationFrozenException` | billing |
| `BILLING_MODE_NOT_OFF` | no | `BillingModeNotOffException` | dataimport |
| `CAMPAIGN_ENDED` | no | `CampaignEndedException` | crm |
| `CAMPAIGN_NOT_ACTIVE` | no | `CampaignNotActiveException` | crm |
| `CAMPAIGN_NOT_ATTRIBUTABLE` | no | `CampaignNotAttributableException` | crm |
| `CAMPAIGN_NOT_DRAFT` | no | `CampaignNotDraftException` | crm |
| `CAMPAIGN_STALE` | no | `CampaignStaleException` | crm |
| `CANNOT_CHANGE_AUDIENCE_OF_SENT_ANNOUNCEMENT` | no | `CannotChangeAudienceOfSentAnnouncementException` | announcement |
| `CANNOT_JUSTIFY` | no | `CannotJustifyException` | attendance |
| `CANNOT_WITHDRAW` | no | `CannotWithdrawException` | enrollment |
| `CASH_PAYMENT_PREVIEW_OUTDATED` | no | `CashPaymentPreviewOutdatedException` | billing |
| `CERTIFICATE_EXCEPTION_ALREADY_OPEN` | no | `CertificateExceptionAlreadyOpenException` | graduation |
| `CERTIFICATE_EXPIRED` | no | `CertificateExpiredException` | graduation |
| `CERTIFICATE_PDF_INTEGRITY_MISMATCH` | no | `CertificatePdfIntegrityMismatchException` | graduation |
| `CERTIFICATE_REVOKED` | no | `CertificateRevokedException` | graduation |
| `CHANNEL_NOT_AVAILABLE` | no | `ChannelNotAvailableException` | notification |
| `CHANNEL_NOT_ENABLED` | no | `ChannelNotEnabledException` | notification |
| `CHARGEBACK_ALREADY_REVERSED` | no | `ChargebackAlreadyReversedException` | billing |
| `CHARGEBACK_MUST_BE_FOR_THE_FULL_AMOUNT` | no | `ChargebackMustBeForTheFullAmountException` | billing |
| `CHARGE_REJECTED` | no | `ChargeRejectedException` | billing |
| `CLASSROOM_CAPACITY_BELOW_SECTIONS` | no | `ClassroomCapacityBelowSectionsException` | academicstructure |
| `CLASSROOM_INACTIVE` | no | `ClassroomInactiveException` | academicstructure |
| `CLASSROOM_IN_USE` | no | `ClassroomInUseException` | academicstructure |
| `CLASSROOM_NAME_TAKEN` | no | `ClassroomNameTakenException` | academicstructure |
| `CLASS_SESSION_ALREADY_CANCELED` | no | `ClassSessionAlreadyCanceledException` | attendance |
| `CLASS_SESSION_CANCELED` | no | `ClassSessionCanceledException` | attendance |
| `CLOSURE_ALREADY_CLOSED` | no | `ClosureAlreadyClosedException` | evaluation |
| `CLOSURE_ALREADY_CONFIRMED` | no | `ClosureAlreadyConfirmedException` | evaluation |
| `CLOSURE_BEFORE_TERM_END` | no | `ClosureBeforeTermEndException` | evaluation |
| `CLOSURE_EXCEPTION_ALREADY_GRANTED` | no | `ClosureExceptionAlreadyGrantedException` | evaluation |
| `CLOSURE_NOT_AVAILABLE` | no | `ClosureNotAvailableException` | evaluation |
| `CLOSURE_NOT_CLOSED` | no | `ClosureNotClosedException` | evaluation |
| `CLOSURE_NOT_CONFIRMED` | no | `ClosureNotConfirmedException` | evaluation |
| `CLOSURE_NOT_REOPENABLE` | no | `ClosureNotReopenableException` | evaluation |
| `CLOSURE_SNAPSHOT_NOT_RECALCULABLE` | no | `ClosureSnapshotNotRecalculableException` | evaluation |
| `COHORT_ADMISSION_WINDOW_CLOSED` | no | `CohortAdmissionWindowClosedException` | enrollment |
| `COHORT_PROMOTION_ALREADY_ACQUIRED` | no | `CohortPromotionAlreadyAcquiredException` | billing |
| `COLLECTION_CASE_ALREADY_ASSIGNED` | no | `CollectionCaseAlreadyAssignedException` | crm |
| `COLLECTION_CASE_STALE` | no | `CollectionCaseStaleException` | crm |
| `COMMISSION_CLOSURE_PENDING_GRADE_PUBLICATION` | no | `CommissionClosurePendingGradePublicationException` | evaluation |
| `CONCURRENT_REGULAR_CERTIFICATE_ISSUE` | no | `ConcurrentRegularCertificateIssueException` | graduation |
| `COREQUISITE_ALREADY_EXISTS` | no | `CorequisiteAlreadyExistsException` | academicstructure |
| `COURSE_ADMISSION_ALREADY_CHARGED` | no | `CourseAdmissionAlreadyChargedException` | enrollment |
| `COURSE_ADMISSION_CHARGE_REJECTED` | no | `CourseAdmissionChargeRejectedException` | enrollment |
| `COURSE_CYCLE_NOT_READY` | no | `CourseCycleNotReadyException` | academicstructure |
| `COURSE_EDITION_ALREADY_STARTED` | no | `CourseEditionAlreadyStartedException` | academicstructure |
| `COURSE_EDITION_CAPACITY_BELOW_ENROLLED` | no | `CourseEditionCapacityBelowEnrolledException` | academicstructure |
| `COURSE_EDITION_PRICE_NOT_CHANGEABLE` | no | `CourseEditionPriceNotChangeableException` | billing |
| `COURSE_EDITION_START_LOCKED_BY_INSTALLMENTS` | no | `CourseEditionStartLockedByInstallmentsException` | academicstructure |
| `COURSE_EDITION_WITH_OWN_PRICE` | no | `CourseEditionWithOwnPriceException` | billing |
| `COURSE_NOT_AVAILABLE` | no | `CourseNotAvailableException` | enrollment |
| `COURSE_PAYMENT_PLAN_ALREADY_SET` | no | `CoursePaymentPlanAlreadySetException` | billing |
| `COURSE_REGISTRATION_ALREADY_CLOSED` | no | `CourseRegistrationAlreadyClosedException` | academicstructure |
| `COURSE_SUSPENSION_BLOCKED` | no | `CourseSuspensionBlockedException` | academicstructure |
| `COURSE_SUSPENSION_NOT_AVAILABLE` | no | `CourseSuspensionNotAvailableException` | academicstructure |
| `COURSE_UPFRONT_TERMS_NOT_ACCEPTED` | no | `CourseUpfrontTermsNotAcceptedException` | billing |
| `COURSE_WEB_SLUG_TAKEN` | no | `CourseWebSlugTakenException` | academicstructure |
| `COURSE_WITHDRAWAL_ALREADY_REQUESTED` | no | `CourseWithdrawalAlreadyRequestedException` | enrollment |
| `COURSE_WITHDRAWAL_NOT_REQUESTABLE` | no | `CourseWithdrawalNotRequestableException` | enrollment |
| `COURSE_WITHDRAWAL_REQUEST_ALREADY_RESOLVED` | no | `CourseWithdrawalRequestAlreadyResolvedException` | enrollment |
| `CREDIT_NOTE_DIRECTOR_APPROVAL_REQUIRED` | no | `CreditNoteDirectorApprovalRequiredException` | billing |
| `CREDIT_NOTE_DISTRIBUTION_MISMATCH` | no | `CreditNoteDistributionMismatchException` | billing |
| `CREDIT_NOTE_EXCEEDS_CREDITABLE_AMOUNT` | no | `CreditNoteExceedsCreditableAmountException` | billing |
| `CREDIT_NOTE_ISSUING_REJECTED` | no | `CreditNoteIssuingRejectedException` | billing |
| `CREDIT_NOTE_REFUND_EXCEEDS_PAID_AMOUNT` | no | `CreditNoteRefundExceedsPaidAmountException` | billing |
| `CURRENT_ACCOUNT_ENTRY_SOURCE_MISMATCH` | no | `CurrentAccountEntrySourceMismatchException` | billing |
| `CURRICULUM_PLAN_CREDITS_INSUFFICIENT` | no | `CurriculumPlanCreditsInsufficientException` | academicstructure |
| `CURRICULUM_PLAN_LOCKED` | no | `CurriculumPlanLockedException` | academicstructure |
| `CURRICULUM_PLAN_MAPPING_DRAFT_EXISTS` | no | `CurriculumPlanMappingDraftExistsException` | academicstructure |
| `CURRICULUM_PLAN_MAPPING_INVALID` | no | `CurriculumPlanMappingInvalidException` | academicstructure |
| `CURRICULUM_PLAN_MAPPING_NOT_EDITABLE` | no | `CurriculumPlanMappingNotEditableException` | academicstructure |
| `CURRICULUM_PLAN_NOT_OPEN_FOR_NEW_STUDENTS` | no | `CurriculumPlanNotOpenForNewStudentsException` | academicstructure |
| `CURRICULUM_PLAN_WITHOUT_SUBJECTS` | no | `CurriculumPlanWithoutSubjectsException` | academicstructure |
| `CYCLE_ALREADY_IN_PROGRESS` | no | `CycleAlreadyInProgressException` | academicstructure |
| `CYCLE_DECISION_IDEMPOTENCY_KEY_CONFLICT` | no | `CycleDecisionIdempotencyKeyConflictException` | academicstructure |
| `CYCLE_HAS_SECTIONS` | no | `CycleHasSectionsException` | academicstructure |
| `CYCLE_NOT_EDITABLE` | no | `CycleNotEditableException` | academicstructure |
| `CYCLE_NOT_PENDING_APPROVAL` | no | `CycleNotPendingApprovalException` | academicstructure |
| `DEBT_BLOCK_EXCEPTION_ALREADY_ACTIVE` | no | `DebtBlockExceptionAlreadyActiveException` | billing |
| `DEBT_BLOCK_EXCEPTION_ALREADY_REVOKED` | no | `DebtBlockExceptionAlreadyRevokedException` | billing |
| `DEBT_BLOCK_EXCEPTION_NOT_NEEDED` | no | `DebtBlockExceptionNotNeededException` | billing |
| `DEBT_BLOCK_EXCEPTION_REQUEST_ALREADY_PENDING` | no | `DebtBlockExceptionRequestAlreadyPendingException` | billing |
| `DEBT_BLOCK_EXCEPTION_TERM_ALREADY_ENDED` | no | `DebtBlockExceptionTermAlreadyEndedException` | billing |
| `DEBT_EXCEPTION_ALREADY_USED` | no | `DebtExceptionAlreadyUsedException` | graduation |
| `DEBT_EXCEPTION_EXPIRED` | no | `DebtExceptionExpiredException` | graduation |
| `DIRECTOR_ALREADY_EXISTS` | no | `DirectorAlreadyExistsException` | identity |
| `DIRECTOR_APPROVAL_REQUEST_ALREADY_ACTIVE` | no | `DirectorApprovalRequestAlreadyActiveException` | enrollment |
| `DIRECTOR_FIXED_PERMISSION_NOT_REVOCABLE` | no | `DirectorFixedPermissionNotRevocableException` | identity |
| `DIRECTOR_ROLE_NOT_CHANGEABLE` | no | `DirectorRoleNotChangeableException` | identity |
| `DISCOUNT_BUDGET_CEILING_REACHED` | no | `DiscountBudgetCeilingReachedException` | crm |
| `DISCOUNT_BUDGET_ENTRY_EXCEEDS_HELD` | no | `DiscountBudgetEntryExceedsHeldException` | crm |
| `DISCOUNT_BUDGET_EXCEPTION_NOT_NEEDED` | no | `DiscountBudgetExceptionNotNeededException` | crm |
| `DISCOUNT_BUDGET_EXCEPTION_REASON_REQUIRED` | no | `DiscountBudgetExceptionReasonRequiredException` | crm |
| `DISCOUNT_BUDGET_LIMIT_BELOW_COMMITTED` | no | `DiscountBudgetLimitBelowCommittedException` | crm |
| `DISCOUNT_BUDGET_PERIOD_OVERLAP` | no | `DiscountBudgetPeriodOverlapException` | crm |
| `DISCOUNT_BUDGET_STALE` | no | `DiscountBudgetStaleException` | crm |
| `DISCOUNT_DEFINITION_CLOSED` | no | `DiscountDefinitionClosedException` | billing |
| `DISCOUNT_EXCEEDS_LINE_AMOUNT` | no | `DiscountExceedsLineAmountException` | billing |
| `DISCOUNT_INVOICE_TYPE_MISMATCH` | no | `DiscountInvoiceTypeMismatchException` | billing |
| `DISCOUNT_OFFER_ALREADY_OPEN` | no | `DiscountOfferAlreadyOpenException` | crm |
| `DISCOUNT_OFFER_BUDGET_MISSING` | no | `DiscountOfferBudgetMissingException` | crm |
| `DISCOUNT_OFFER_COST_UNAVAILABLE` | no | `DiscountOfferCostUnavailableException` | crm |
| `DISCOUNT_OFFER_NOT_ELIGIBLE` | no | `DiscountOfferNotEligibleException` | crm |
| `DISCOUNT_OFFER_NOT_REQUESTED` | no | `DiscountOfferNotRequestedException` | crm |
| `DISCOUNT_OFFER_OVER_BUDGET` | no | `DiscountOfferOverBudgetException` | crm |
| `DISCOUNT_OFFER_PROSPECT_LOST` | no | `DiscountOfferProspectLostException` | crm |
| `DISCOUNT_OFFER_REASON_REQUIRED` | no | `DiscountOfferReasonRequiredException` | crm |
| `DISCOUNT_OFFER_STALE` | no | `DiscountOfferStaleException` | crm |
| `DOCUMENT_REQUIRES_PAYMENTS_UP_TO_DATE` | no | `DocumentRequiresPaymentsUpToDateException` | graduation |
| `DRAFT_CANNOT_BE_SCHEDULED_BY_UPDATE` | no | `DraftCannotBeScheduledByUpdateException` | announcement |
| `DRAFT_NOT_PENDING` | no | `DraftNotPendingException` | billing |
| `DUE_DATE_BEFORE_ISSUE_DATE` | no | `DueDateBeforeIssueDateException` | billing |
| `DUPLICATE_CHARGE` | no | `DuplicateChargeException` | billing |
| `DUPLICATE_INVOICE_CHARGE` | no | `DuplicateInvoiceChargeException` | billing |
| `ELECTIVE_GROUP_ALREADY_EXISTS` | no | `ElectiveGroupAlreadyExistsException` | academicstructure |
| `ELECTIVE_GROUP_IN_USE` | no | `ElectiveGroupInUseException` | academicstructure |
| `ELECTIVE_RANGE_LOCKED` | no | `ElectiveRangeLockedException` | academicstructure |
| `EMAIL_ALREADY_VERIFIED` | no | `EmailAlreadyVerifiedException` | identity |
| `EMAIL_CHANGE_NEEDS_OWNER_EMAIL` | no | `EmailChangeNeedsOwnerEmailException` | identity |
| `EMAIL_CHANGE_PENDING_BY_OWNER` | no | `EmailChangePendingByOwnerException` | identity |
| `EMAIL_VERIFICATION_ADDRESS_MISSING` | no | `EmailVerificationAddressMissingException` | identity |
| `EMPTY_AUDIENCE` | no | `EmptyAudienceException` | notification |
| `ENROLLMENT_ALREADY_REINSTATED` | no | `EnrollmentAlreadyReinstatedException` | attendance |
| `ENROLLMENT_FEE_ALREADY_ISSUED` | no | `EnrollmentFeeAlreadyIssuedException` | billing |
| `ENROLLMENT_FEE_EXEMPTION_ALREADY_EXISTS` | no | `EnrollmentFeeExemptionAlreadyExistsException` | enrollment |
| `ENROLLMENT_FEE_EXEMPTION_ALREADY_REVOKED` | no | `EnrollmentFeeExemptionAlreadyRevokedException` | enrollment |
| `ENROLLMENT_FEE_EXEMPTION_NOT_NEEDED` | no | `EnrollmentFeeExemptionNotNeededException` | enrollment |
| `ENROLLMENT_NOT_ACTIVE` | no | `EnrollmentNotActiveException` | enrollment |
| `ENROLLMENT_NOT_FREE_BY_ABSENCES` | no | `EnrollmentNotFreeByAbsencesException` | attendance |
| `EQUIVALENCE_ALREADY_ACTIVE` | no | `EquivalenceAlreadyActiveException` | enrollment |
| `EQUIVALENCE_ALREADY_VOIDED` | no | `EquivalenceAlreadyVoidedException` | enrollment |
| `EVALUATION_SCHEME_IN_USE` | no | `EvaluationSchemeInUseException` | evaluation |
| `EXAM_BOARD_CANCELED` | no | `ExamBoardCanceledException` | evaluation |
| `EXAM_BOARD_CAPACITY_BELOW_REGISTERED` | no | `ExamBoardCapacityBelowRegisteredException` | evaluation |
| `EXAM_BOARD_CLOSED` | no | `ExamBoardClosedException` | evaluation |
| `EXAM_BOARD_FINAL_GRADE_ROW_REJECTED` | no | `ExamBoardFinalGradeRowRejectedException` | evaluation |
| `EXAM_BOARD_FULL` | no | `ExamBoardFullException` | evaluation |
| `EXAM_BOARD_GRADE_CHANGE_NOT_PENDING` | no | `ExamBoardGradeChangeNotPendingException` | evaluation |
| `EXAM_BOARD_GRADE_CHANGE_PENDING` | no | `ExamBoardGradeChangePendingException` | evaluation |
| `EXAM_BOARD_HAS_GRADES` | no | `ExamBoardHasGradesException` | evaluation |
| `EXAM_BOARD_HAS_PENDING_GRADE_CHANGES` | no | `ExamBoardHasPendingGradeChangesException` | evaluation |
| `EXAM_BOARD_NOT_CLOSED` | no | `ExamBoardNotClosedException` | evaluation |
| `EXAM_BOARD_NOT_YET_TAKEN` | no | `ExamBoardNotYetTakenException` | evaluation |
| `EXAM_BOARD_REGISTRATION_AFTER_EXAM_DATE` | no | `ExamBoardRegistrationAfterExamDateException` | evaluation |
| `EXAM_BOARD_REGISTRATION_NOT_WITHDRAWABLE` | no | `ExamBoardRegistrationNotWithdrawableException` | evaluation |
| `EXAM_BOARD_REGISTRATION_WITHDRAWN` | no | `ExamBoardRegistrationWithdrawnException` | evaluation |
| `EXAM_BOARD_REGISTRATION_WITHOUT_FINAL_GRADE` | no | `ExamBoardRegistrationWithoutFinalGradeException` | evaluation |
| `EXAM_BOARD_TRIBUNAL_MEMBER_ALREADY_ASSIGNED` | no | `ExamBoardTribunalMemberAlreadyAssignedException` | evaluation |
| `EXAM_BOARD_WITHOUT_TRIBUNAL` | no | `ExamBoardWithoutTribunalException` | evaluation |
| `EXAM_CERTIFICATE_ALREADY_ISSUED` | no | `ExamCertificateAlreadyIssuedException` | graduation |
| `EXAM_CERTIFICATE_NOT_REVOCABLE` | no | `ExamCertificateNotRevocableException` | graduation |
| `EXCEPTION_ALREADY_CONSUMED` | no | `ExceptionAlreadyConsumedException` | graduation |
| `EXCEPTION_NOT_APPROVED` | no | `ExceptionNotApprovedException` | graduation |
| `EXCEPTION_TARGET_MISMATCH` | no | `ExceptionTargetMismatchException` | graduation |
| `FEATURE_ALREADY_IN_REQUESTED_STATE` | no | `FeatureAlreadyInRequestedStateException` | platform |
| `FINAL_EXAM_BLOCKED_BY_ABSENCES` | no | `FinalExamBlockedByAbsencesException` | evaluation |
| `FINAL_EXAM_PREREQUISITES_NOT_APPROVED` | no | `FinalExamPrerequisitesNotApprovedException` | evaluation |
| `FINAL_EXAM_REGISTRATION_BLOCKED_BY_DEBT` | no | `FinalExamRegistrationBlockedByDebtException` | billing |
| `FORECAST_SNAPSHOT_ALREADY_SAVED` | no | `ForecastSnapshotAlreadySavedException` | billing |
| `GLOBAL_ACCOUNT_INCONSISTENCY` | no | `GlobalAccountInconsistencyException` | billing |
| `GRADE_CORRECTION_NO_CHANGE` | no | `GradeCorrectionNoChangeException` | evaluation |
| `GRADE_CORRECTION_PERIOD_ENDED` | no | `GradeCorrectionPeriodEndedException` | evaluation |
| `GRADE_ITEM_ALREADY_REACHES_RECOVERY_CEILING` | no | `GradeItemAlreadyReachesRecoveryCeilingException` | evaluation |
| `GRADE_ITEM_ALREADY_RECOVERED` | no | `GradeItemAlreadyRecoveredException` | evaluation |
| `GRADE_ITEM_ALREADY_SUBMITTED` | no | `GradeItemAlreadySubmittedException` | evaluation |
| `GRADE_ITEM_NOT_PUBLISHED` | no | `GradeItemNotPublishedException` | evaluation |
| `GRADE_ITEM_NOT_RECOVERABLE` | no | `GradeItemNotRecoverableException` | evaluation |
| `GRADE_ITEM_PENDING_AUTHORIZATION_LOCKED` | no | `GradeItemPendingAuthorizationLockedException` | evaluation |
| `GRADE_ITEM_PUBLISHED_LOCKED` | no | `GradeItemPublishedLockedException` | evaluation |
| `GRADE_ITEM_SUBMISSION_NOT_PENDING` | no | `GradeItemSubmissionNotPendingException` | evaluation |
| `GRADE_PUBLICATION_CIRCUIT_IS_DIRECT` | no | `GradePublicationCircuitIsDirectException` | evaluation |
| `GRADE_PUBLICATION_REQUIRES_AUTHORIZATION` | no | `GradePublicationRequiresAuthorizationException` | evaluation |
| `GRADING_RULE_SET_HAS_NO_DRAFT` | no | `GradingRuleSetHasNoDraftException` | evaluation |
| `GRADING_RULE_SET_INCOMPATIBLE_WITH_SCHEME` | no | `GradingRuleSetIncompatibleWithSchemeException` | academicstructure |
| `GRADING_RULE_SET_NOT_PUBLISHED` | no | `GradingRuleSetNotPublishedException` | evaluation |
| `GRADING_RULE_SET_NO_UPCOMING_CYCLE` | no | `GradingRuleSetNoUpcomingCycleException` | evaluation |
| `GRADING_RULE_SET_RETIRED` | no | `GradingRuleSetRetiredException` | evaluation |
| `GRADING_RULE_SET_REVISION_MISMATCH` | no | `GradingRuleSetRevisionMismatchException` | evaluation |
| `GRADUATION_CERTIFICATE_ALREADY_ISSUED` | no | `GraduationCertificateAlreadyIssuedException` | graduation |
| `GRADUATION_CERTIFICATE_BLOCKED_BY_DEBT` | no | `GraduationCertificateBlockedByDebtException` | graduation |
| `GRADUATION_CERTIFICATE_NOT_AVAILABLE` | no | `GraduationCertificateNotAvailableException` | graduation |
| `GRADUATION_CERTIFICATE_NOT_ELIGIBLE` | no | `GraduationCertificateNotEligibleException` | graduation |
| `GRADUATION_CERTIFICATE_NOT_REVOCABLE` | no | `GraduationCertificateNotRevocableException` | graduation |
| `GRADUATION_CERTIFICATE_REVIEW_REQUIRED` | no | `GraduationCertificateReviewRequiredException` | graduation |
| `GRADUATION_CERTIFICATE_REVOKED` | no | `GraduationCertificateRevokedException` | graduation |
| `GRADUATION_REQUEST_ALREADY_ACTIVE` | no | `GraduationRequestAlreadyActiveException` | graduation |
| `GRADUATION_REQUIREMENTS_NOT_MET` | no | `GraduationRequirementsNotMetException` | graduation |
| `GUARDIAN_ACCEPTANCE_REQUIRED` | no | `GuardianAcceptanceRequiredException` | identity |
| `GUARDIAN_CONFIRMATION_NOT_APPLICABLE` | no | `GuardianConfirmationNotApplicableException` | identity |
| `HISTORICAL_ATTENDANCE_REFERENCE_MISSING` | no | `HistoricalAttendanceReferenceMissingException` | attendance |
| `HISTORICAL_CLOSURE_MISSING` | no | `HistoricalClosureMissingException` | evaluation |
| `HISTORICAL_COHORT_REFERENCE_MISSING` | no | `HistoricalCohortReferenceMissingException` | billing |
| `HISTORICAL_DISCARD_BLOCKED` | no | `HistoricalDiscardBlockedException` | shared |
| `HISTORICAL_ENROLLMENT_REFERENCE_MISSING` | no | `HistoricalEnrollmentReferenceMissingException` | enrollment |
| `HISTORICAL_FINAL_DATE_BEFORE_ENROLLMENT` | no | `HistoricalFinalDateBeforeEnrollmentException` | enrollment |
| `HISTORICAL_GRADE_REFERENCE_MISSING` | no | `HistoricalGradeReferenceMissingException` | evaluation |
| `HISTORICAL_PERSON_EMAIL_TAKEN` | no | `HistoricalPersonEmailTakenException` | identity |
| `HISTORICAL_REFERENCE_MISSING` | no | `HistoricalReferenceMissingException` | academicstructure |
| `HOLIDAYS_NOT_LOADED_FOR_YEAR` | no | `HolidaysNotLoadedForYearException` | academicstructure |
| `HOLIDAY_ALREADY_EXISTS` | no | `HolidayAlreadyExistsException` | academicstructure |
| `IDEMPOTENCY_KEY_CONFLICT` | no | `IdempotencyKeyConflictException` | billing |
| `IDEMPOTENCY_KEY_REUSED` | no | `IdempotencyKeyReusedException` | platform |
| `IDENTICAL_COURSE_EDITION_DRAFT` | no | `IdenticalCourseEditionDraftException` | academicstructure |
| `ILLEGAL_ANNUAL_UPFRONT_REQUEST_TRANSITION` | no | `IllegalAnnualUpfrontRequestTransitionException` | billing |
| `ILLEGAL_AUTHORIZATION_REQUEST_TRANSITION` | no | `IllegalAuthorizationRequestTransitionException` | billing |
| `ILLEGAL_BILLING_RUN_TRANSITION` | no | `IllegalBillingRunTransitionException` | billing |
| `ILLEGAL_BROADCAST_STATUS_TRANSITION` | no | `IllegalBroadcastStatusTransitionException` | notification |
| `ILLEGAL_CERTIFICATE_EXCEPTION_TRANSITION` | no | `IllegalCertificateExceptionTransitionException` | graduation |
| `ILLEGAL_CONFIGURATION_VERSION_STATUS_TRANSITION` | no | `IllegalConfigurationVersionStatusTransitionException` | billing |
| `ILLEGAL_DISCOUNT_DEFINITION_TRANSITION` | no | `IllegalDiscountDefinitionTransitionException` | billing |
| `ILLEGAL_ENROLLMENT_PAYMENT_STATUS_TRANSITION` | no | `IllegalEnrollmentPaymentStatusTransitionException` | billing |
| `ILLEGAL_INVOICE_DOCUMENT_STATUS_TRANSITION` | no | `IllegalInvoiceDocumentStatusTransitionException` | billing |
| `ILLEGAL_INVOICE_PAYMENT_STATUS_TRANSITION` | no | `IllegalInvoicePaymentStatusTransitionException` | billing |
| `ILLEGAL_NOTIFICATION_DELIVERY_STATUS_TRANSITION` | no | `IllegalNotificationDeliveryStatusTransitionException` | notification |
| `ILLEGAL_PAYMENT_STATUS_TRANSITION` | no | `IllegalPaymentStatusTransitionException` | billing |
| `ILLEGAL_PRICE_VERSION_STATUS_TRANSITION` | no | `IllegalPriceVersionStatusTransitionException` | billing |
| `ILLEGAL_REFUND_STATUS_TRANSITION` | no | `IllegalRefundStatusTransitionException` | billing |
| `ILLEGAL_STUDENT_DISCOUNT_TRANSITION` | no | `IllegalStudentDiscountTransitionException` | billing |
| `IMPORT_ALREADY_RUNNING` | no | `ImportAlreadyRunningException` | dataimport |
| `IMPORT_BATCH_STATE_INVALID` | no | `ImportBatchStateInvalidException` | dataimport |
| `IMPORT_NOT_VALIDATED` | no | `ImportNotValidatedException` | dataimport |
| `IMPORT_ROLLBACK_BLOCKED` | no | `ImportRollbackBlockedException` | dataimport |
| `INCOMPLETE_SECTION_EVALUATION_CONFIG` | no | `IncompleteSectionEvaluationConfigException` | evaluation |
| `INCOMPLETE_SECTION_SETUP` | no | `IncompleteSectionSetupException` | enrollment |
| `INSTITUTE_ALREADY_REGISTERED` | no | `InstituteAlreadyRegisteredException` | platform |
| `INSTITUTE_SETTING_ALREADY_IN_REQUESTED_STATE` | no | `InstituteSettingAlreadyInRequestedStateException` | platform |
| `INSTRUCTOR_ALREADY_ASSIGNED` | no | `InstructorAlreadyAssignedException` | academicstructure |
| `INSTRUCTOR_SCHEDULE_CONFLICT` | no | `InstructorScheduleConflictException` | academicstructure |
| `INSUFFICIENT_ACCOUNT_CREDIT` | no | `InsufficientAccountCreditException` | billing |
| `INTERMEDIATE_TITLE_CERTIFICATE_ALREADY_ISSUED` | no | `IntermediateTitleCertificateAlreadyIssuedException` | graduation |
| `INTERMEDIATE_TITLE_CERTIFICATE_NOT_REVOCABLE` | no | `IntermediateTitleCertificateNotRevocableException` | graduation |
| `INTERMEDIATE_TITLE_CERTIFICATE_REQUEST_ALREADY_OPEN` | no | `IntermediateTitleCertificateRequestAlreadyOpenException` | graduation |
| `INTERMEDIATE_TITLE_CERTIFICATE_REQUEST_NOT_PENDING` | no | `IntermediateTitleCertificateRequestNotPendingException` | graduation |
| `INVALID_ATTENDANCE_CHANGE_REQUEST_STATE` | no | `InvalidAttendanceChangeRequestStateException` | attendance |
| `INVALID_BILLING_MODE_TRANSITION` | no | `InvalidBillingModeTransitionException` | platform |
| `INVALID_CURRICULUM_PLAN_TRANSITION` | no | `InvalidCurriculumPlanTransitionException` | academicstructure |
| `INVALID_DIRECTOR_APPROVAL_REQUEST_STATE` | no | `InvalidDirectorApprovalRequestStateException` | enrollment |
| `INVALID_GRADUATION_CERTIFICATE_REVIEW_DECISION` | no | `InvalidGraduationCertificateReviewDecisionException` | graduation |
| `INVALID_GRADUATION_REQUEST_STATE` | no | `InvalidGraduationRequestStateException` | graduation |
| `INVALID_PAYMENT_RECEIPT_STATE` | no | `InvalidPaymentReceiptStateException` | billing |
| `INVALID_PROGRAM_ENROLLMENT_APPLICATION_STATE` | no | `InvalidProgramEnrollmentApplicationStateException` | enrollment |
| `INVALID_TRANSITION_CONFIRMATION` | no | `InvalidTransitionConfirmationException` | platform |
| `INVITATION_PERSON_ALREADY_INVITED` | no | `InvitationPersonAlreadyInvitedException` | notification |
| `INVITATION_RECIPIENT_INVALID_TRANSITION` | no | `InvitationRecipientInvalidTransitionException` | notification |
| `INVITATION_SEND_DEFERRED` | no | `InvitationSendDeferredException` | notification |
| `INVITATION_WAVE_HAS_OPEN_RECIPIENTS` | no | `InvitationWaveHasOpenRecipientsException` | notification |
| `INVITATION_WAVE_INVALID_TRANSITION` | no | `InvitationWaveInvalidTransitionException` | notification |
| `INVITATION_WAVE_NOT_RUNNING` | no | `InvitationWaveNotRunningException` | notification |
| `INVITATION_WAVE_TOO_MANY_RECIPIENTS` | no | `InvitationWaveTooManyRecipientsException` | notification |
| `INVITATION_WAVE_WITHOUT_RECIPIENTS` | no | `InvitationWaveWithoutRecipientsException` | notification |
| `INVOICE_ALREADY_ATTACHED` | no | `InvoiceAlreadyAttachedException` | billing |
| `INVOICE_ALREADY_UNDER_REVIEW` | no | `InvoiceAlreadyUnderReviewException` | billing |
| `INVOICE_ATTACHMENT_MISMATCH` | no | `InvoiceAttachmentMismatchException` | billing |
| `INVOICE_ISSUING_REJECTED` | no | `InvoiceIssuingRejectedException` | billing |
| `INVOICE_LINES_ENROLLMENT_MISMATCH` | no | `InvoiceLinesEnrollmentMismatchException` | billing |
| `INVOICE_LINE_NOT_ALLOWED_FOR_INVOICE_TYPE` | no | `InvoiceLineNotAllowedForInvoiceTypeException` | billing |
| `INVOICE_NOT_PAYABLE` | no | `InvoiceNotPayableException` | billing |
| `ISSUED_INVOICE_CANNOT_BE_MODIFIED` | no | `IssuedInvoiceCannotBeModifiedException` | billing |
| `JUSTIFICATION_DEADLINE_EXPIRED` | no | `JustificationDeadlineExpiredException` | attendance |
| `LAST_ACTIVE_ADMIN` | no | `LastActiveAdminException` | platform |
| `LAST_ACTIVE_DIRECTOR` | no | `LastActiveDirectorException` | identity |
| `LAST_DIGITAL_PAYMENT_METHOD_REQUIRED` | no | `LastDigitalPaymentMethodRequiredException` | platform |
| `LAST_EXAM_BOARD_TRIBUNAL_MEMBER` | no | `LastExamBoardTribunalMemberException` | evaluation |
| `LATE_FEE_CORRECTION_REJECTED` | no | `LateFeeCorrectionRejectedException` | billing |
| `LATE_FEE_ISSUING_REJECTED` | no | `LateFeeIssuingRejectedException` | billing |
| `LEGACY_RECEIPT_PENDING_ON_INVOICE` | no | `LegacyReceiptPendingOnInvoiceException` | billing |
| `MANUAL_ISSUANCE_OUTSIDE_CURRENT_MONTH` | no | `ManualIssuanceOutsideCurrentMonthException` | billing |
| `MANUAL_ISSUANCE_REQUIRES_SIMULATION` | no | `ManualIssuanceRequiresSimulationException` | billing |
| `MFA_ALREADY_ENABLED` | no | `MfaAlreadyEnabledException` | identity |
| `MFA_NOT_AVAILABLE` | no | `MfaNotAvailableException` | identity |
| `MFA_NOT_ENABLED` | no | `MfaNotEnabledException` | identity |
| `MFA_REQUIRED_BY_ROLE` | no | `MfaRequiredByRoleException` | identity |
| `MIRROR_PAYER_ALREADY_ENDED` | no | `MirrorPayerAlreadyEndedException` | billing |
| `MIRROR_PAYER_ALREADY_MARKED` | no | `MirrorPayerAlreadyMarkedException` | billing |
| `MONTHLY_INVOICE_RUN_ALREADY_EXISTS` | no | `MonthlyInvoiceRunAlreadyExistsException` | billing |
| `MONTHLY_INVOICE_RUN_NOT_AWAITING_REVIEW` | no | `MonthlyInvoiceRunNotAwaitingReviewException` | billing |
| `MONTHLY_RUN_CANCELLATION_NOT_ALLOWED` | no | `MonthlyRunCancellationNotAllowedException` | billing |
| `MONTHLY_RUN_CANCELLATION_PREVIEW_EXPIRED` | no | `MonthlyRunCancellationPreviewExpiredException` | billing |
| `MONTHLY_RUN_CANCELLATION_PREVIEW_STALE` | no | `MonthlyRunCancellationPreviewStaleException` | billing |
| `NIGHTLY_BILLING_NOT_COMPLETED` | no | `NightlyBillingNotCompletedException` | billing |
| `NOT_REGULAR` | no | `NotRegularException` | graduation |
| `NO_ACTIVE_PAYMENT_PLAN` | no | `NoActivePaymentPlanException` | billing |
| `NO_DEBT_TO_EXCEPT` | no | `NoDebtToExceptException` | graduation |
| `NO_EFFECTIVE_CONFIGURATION` | no | `NoEffectiveConfigurationException` | billing |
| `NO_EFFECTIVE_PRICE` | no | `NoEffectivePriceException` | billing |
| `NO_PENDING_GRADES_TO_PUBLISH` | no | `NoPendingGradesToPublishException` | evaluation |
| `OUTSTANDING_DEBT_BLOCKS_REENROLLMENT` | no | `OutstandingDebtBlocksReenrollmentException` | billing |
| `OVERDUE_DEBT_BLOCKS_EXAM_FEE` | no | `OverdueDebtBlocksExamFeeException` | billing |
| `OVERDUE_DEBT_BLOCKS_NEW_ENROLLMENT` | no | `OverdueDebtBlocksNewEnrollmentException` | billing |
| `OWN_EXCEPTION_DECISION` | no | `OwnExceptionDecisionException` | graduation |
| `PARTIAL_PAYMENT_NOT_ALLOWED` | no | `PartialPaymentNotAllowedException` | billing |
| `PASSKEY_ALREADY_REGISTERED` | no | `PasskeyAlreadyRegisteredException` | identity |
| `PASSKEY_LIMIT_REACHED` | no | `PasskeyLimitReachedException` | identity |
| `PASSKEY_NAME_TAKEN` | no | `PasskeyNameTakenException` | identity |
| `PAYMENT_ALLOCATION_REJECTED` | no | `PaymentAllocationRejectedException` | billing |
| `PAYMENT_ALREADY_APPROVED` | no | `PaymentAlreadyApprovedException` | billing |
| `PAYMENT_ALREADY_REFUNDED` | no | `PaymentAlreadyRefundedException` | billing |
| `PAYMENT_EXCEEDS_INVOICE_BALANCE` | no | `PaymentExceedsInvoiceBalanceException` | billing |
| `PAYMENT_GATEWAY_CAPABILITY_NOT_SUPPORTED` | no | `PaymentGatewayCapabilityNotSupportedException` | billing |
| `PAYMENT_GATEWAY_UNAVAILABLE` | no | `PaymentGatewayUnavailableException` | billing |
| `PAYMENT_HAS_PENDING_REFUND` | no | `PaymentHasPendingRefundException` | billing |
| `PAYMENT_PLAN_OPTION_MISMATCH` | no | `PaymentPlanOptionMismatchException` | billing |
| `PAYMENT_RECEIPT_ALREADY_PENDING` | no | `PaymentReceiptAlreadyPendingException` | billing |
| `PAYMENT_RECEIPT_ALREADY_REVIEWED` | no | `PaymentReceiptAlreadyReviewedException` | billing |
| `PENDING_BANK_TRANSFER_ON_INVOICE` | no | `PendingBankTransferOnInvoiceException` | billing |
| `PENDING_COURSEWORK` | no | `PendingCourseworkException` | evaluation |
| `PENDING_COURSE_ENROLLMENT_APPLICATION` | no | `PendingCourseEnrollmentApplicationException` | enrollment |
| `PENDING_DEBT` | no | `PendingDebtException` | graduation |
| `PERSON_ALREADY_ACTIVATED` | no | `PersonAlreadyActivatedException` | identity |
| `PERSON_NOT_ELIGIBLE_FOR_ACTIVATION` | no | `PersonNotEligibleForActivationException` | identity |
| `PERSON_PERMISSION_EXTENSION_ALREADY_EXISTS` | no | `PersonPermissionExtensionAlreadyExistsException` | identity |
| `PLAN_CORRECTION_STALE_PREVIEW` | no | `PlanCorrectionStalePreviewException` | academicstructure |
| `PLAN_HAS_OPEN_TRANSFER_BATCH` | no | `PlanHasOpenTransferBatchException` | academicstructure |
| `PLAN_MAPPING_NOT_PUBLISHED` | no | `PlanMappingNotPublishedException` | enrollment |
| `PLAN_MAPPING_NOT_SUBMITTED` | no | `PlanMappingNotSubmittedException` | academicstructure |
| `PLAN_TRANSITION_APPLY_DISABLED` | no | `PlanTransitionApplyDisabledException` | enrollment |
| `PLAN_TRANSITION_BATCH_NOT_APPROVED` | no | `PlanTransitionBatchNotApprovedException` | enrollment |
| `PLAN_TRANSITION_BATCH_NOT_EDITABLE` | no | `PlanTransitionBatchNotEditableException` | enrollment |
| `PLAN_TRANSITION_BATCH_NOT_PREVIEWABLE` | no | `PlanTransitionBatchNotPreviewableException` | enrollment |
| `PLAN_TRANSITION_BATCH_NOT_PREVIEWED` | no | `PlanTransitionBatchNotPreviewedException` | enrollment |
| `PLAN_TRANSITION_BATCH_NOT_SUBMITTED` | no | `PlanTransitionBatchNotSubmittedException` | enrollment |
| `PLAN_TRANSITION_CANDIDATE_BLOCKED` | no | `PlanTransitionCandidateBlockedException` | enrollment |
| `PLAN_TRANSITION_CANDIDATE_NOT_APPLICABLE` | no | `PlanTransitionCandidateNotApplicableException` | enrollment |
| `PLAN_TRANSITION_DECISIONS_PENDING` | no | `PlanTransitionDecisionsPendingException` | enrollment |
| `PLATFORM_FEEDBACK_STATUS_TRANSITION_INVALID` | no | `PlatformFeedbackStatusTransitionInvalidException` | feedback |
| `POSSIBLE_DUPLICATE_BANK_TRANSFER` | no | `PossibleDuplicateBankTransferException` | billing |
| `PRECEPTOR_ASSIGNMENT_ALREADY_EXISTS` | no | `PreceptorAssignmentAlreadyExistsException` | identity |
| `PRECEPTOR_COVERAGE_BATCH_TOO_LARGE` | no | `PreceptorCoverageBatchTooLargeException` | identity |
| `PRECEPTOR_COVERAGE_DESTINATION_INVALID` | no | `PreceptorCoverageDestinationInvalidException` | identity |
| `PRECEPTOR_COVERAGE_HOLDER_NOT_ACTIVE` | no | `PreceptorCoverageHolderNotActiveException` | identity |
| `PRECEPTOR_COVERAGE_NOT_CANCELLABLE` | no | `PreceptorCoverageNotCancellableException` | identity |
| `PRECEPTOR_COVERAGE_NOT_ENDABLE` | no | `PreceptorCoverageNotEndableException` | identity |
| `PRECEPTOR_COVERAGE_OVERLAP` | no | `PreceptorCoverageOverlapException` | identity |
| `PRECEPTOR_COVERAGE_REPLACEMENT_ALREADY_ASSIGNED` | no | `PreceptorCoverageReplacementAlreadyAssignedException` | identity |
| `PRECEPTOR_COVERAGE_REPLACEMENT_NOT_ACTIVE` | no | `PreceptorCoverageReplacementNotActiveException` | identity |
| `PRECEPTOR_COVERAGE_TARGET_NOT_ASSIGNED_TO_HOLDER` | no | `PreceptorCoverageTargetNotAssignedToHolderException` | identity |
| `PRECEPTOR_COVERAGE_TARGET_NOT_UNCOVERED` | no | `PreceptorCoverageTargetNotUncoveredException` | identity |
| `PRECEPTOR_ROLE_REQUIRED` | no | `PreceptorRoleRequiredException` | identity |
| `PREREQUISITE_ALREADY_EXISTS` | no | `PrerequisiteAlreadyExistsException` | academicstructure |
| `PRICE_CHANGED_CONCURRENTLY` | no | `PriceChangedConcurrentlyException` | billing |
| `PROGRAM_COHORT_ALREADY_EXISTS` | no | `ProgramCohortAlreadyExistsException` | academicstructure |
| `PROGRAM_COHORT_ALREADY_OPEN` | no | `ProgramCohortAlreadyOpenException` | academicstructure |
| `PROGRAM_COHORT_BILLING_TEMPLATE_REQUIRED` | no | `ProgramCohortBillingTemplateRequiredException` | academicstructure |
| `PROGRAM_COHORT_DEACTIVATED` | no | `ProgramCohortDeactivatedException` | academicstructure |
| `PROGRAM_COHORT_HAS_ENROLLMENTS` | no | `ProgramCohortHasEnrollmentsException` | academicstructure |
| `PROGRAM_COHORT_NOT_READY` | no | `ProgramCohortNotReadyException` | academicstructure |
| `PROGRAM_ENROLLMENT_COHORT_ALREADY_SET` | no | `ProgramEnrollmentCohortAlreadySetException` | enrollment |
| `PROGRAM_ENROLLMENT_COHORT_PROGRAM_MISMATCH` | no | `ProgramEnrollmentCohortProgramMismatchException` | enrollment |
| `PROGRAM_ENROLLMENT_COHORT_SUGGESTION_MISSING` | no | `ProgramEnrollmentCohortSuggestionMissingException` | enrollment |
| `PROGRAM_ENROLLMENT_MISSING_COHORT` | no | `ProgramEnrollmentMissingCohortException` | billing |
| `PROGRAM_ENROLLMENT_PLAN_MISMATCH` | no | `ProgramEnrollmentPlanMismatchException` | enrollment |
| `PROGRAM_HAS_ENROLLED_STUDENTS` | no | `ProgramHasEnrolledStudentsException` | academicstructure |
| `PROGRAM_NOT_AVAILABLE` | no | `ProgramNotAvailableException` | enrollment |
| `PROGRAM_SUBJECT_ALREADY_EXISTS` | no | `ProgramSubjectAlreadyExistsException` | academicstructure |
| `PROGRAM_YEAR_BILLING_TEMPLATE_MISMATCH` | no | `ProgramYearBillingTemplateMismatchException` | enrollment |
| `PROGRAM_YEAR_BILLING_TEMPLATE_NOT_NEXT_YEAR` | no | `ProgramYearBillingTemplateNotNextYearException` | billing |
| `PROMOTIONAL_CONSENT_DISABLED` | no | `PromotionalConsentDisabledException` | notification |
| `PROMOTION_ALREADY_CLOSED` | no | `PromotionAlreadyClosedException` | billing |
| `PROPOSAL_ALREADY_OPEN` | no | `ProposalAlreadyOpenException` | billing |
| `PROPOSAL_EXPIRED` | no | `ProposalExpiredException` | billing |
| `PROPOSAL_NO_LONGER_OPEN` | no | `ProposalNoLongerOpenException` | billing |
| `PROSPECT_ALREADY_ASSIGNED` | no | `ProspectAlreadyAssignedException` | enrollment |
| `PROSPECT_ALREADY_CONFIRMED` | no | `ProspectAlreadyConfirmedException` | identity |
| `PROSPECT_ENROLLED_STAGE_LOCKED` | no | `ProspectEnrolledStageLockedException` | enrollment |
| `PROSPECT_FOLLOW_UP_STALE` | no | `ProspectFollowUpStaleException` | enrollment |
| `PUBLISHED_GRADES_INCOMPLETE` | no | `PublishedGradesIncompleteException` | evaluation |
| `PUBLISHED_NEWS_ITEM_LIMIT_REACHED` | no | `PublishedNewsItemLimitReachedException` | announcement |
| `RECEIPT_INVOICE_NOT_PAYABLE` | no | `ReceiptInvoiceNotPayableException` | billing |
| `RECEIPT_MUST_COVER_OLDEST_INVOICES_FIRST` | no | `ReceiptMustCoverOldestInvoicesFirstException` | billing |
| `RECEIPT_TRANSFER_DATE_MISMATCH` | no | `ReceiptTransferDateMismatchException` | billing |
| `RECOVERY_QUOTA_EXCEEDED` | no | `RecoveryQuotaExceededException` | evaluation |
| `REFUND_BLOCKED_BY_OVERDUE_DEBT` | no | `RefundBlockedByOverdueDebtException` | billing |
| `REFUND_EXCEEDS_AVAILABLE_AMOUNT` | no | `RefundExceedsAvailableAmountException` | billing |
| `REFUND_METHOD_MISMATCH` | no | `RefundMethodMismatchException` | billing |
| `REFUND_REQUEST_NOT_PENDING` | no | `RefundRequestNotPendingException` | billing |
| `REGISTRANT_EMAIL_ALREADY_VERIFIED` | no | `RegistrantEmailAlreadyVerifiedException` | enrollment |
| `REGULAR_CERTIFICATE_ALREADY_ISSUED` | no | `RegularCertificateAlreadyIssuedException` | graduation |
| `REGULAR_CERTIFICATE_NOT_REVOCABLE` | no | `RegularCertificateNotRevocableException` | graduation |
| `REGULAR_CERTIFICATE_REQUEST_NOT_PENDING` | no | `RegularCertificateRequestNotPendingException` | graduation |
| `REINSTATEMENT_LIMIT_REACHED` | no | `ReinstatementLimitReachedException` | attendance |
| `REINSTATEMENT_NOT_CONFIGURED` | no | `ReinstatementNotConfiguredException` | attendance |
| `ROLE_ALREADY_EXISTS` | no | `RoleAlreadyExistsException` | identity |
| `ROLE_CHANGED_SINCE_READ` | no | `RoleChangedSinceReadException` | identity |
| `ROLE_HAS_PEOPLE` | no | `RoleHasPeopleException` | identity |
| `RUN_ITEM_NOT_RETRYABLE` | no | `RunItemNotRetryableException` | billing |
| `SCHOLARSHIP_NOT_AVAILABLE_WITH_ANNUAL_UPFRONT` | no | `ScholarshipNotAvailableWithAnnualUpfrontException` | billing |
| `SCHOLARSHIP_START_BEFORE_NEXT_INSTALLMENT` | no | `ScholarshipStartBeforeNextInstallmentException` | billing |
| `SECTION_CLOSURE_CLOSED` | no | `SectionClosureClosedException` | academicstructure |
| `SECTION_CODE_ALREADY_EXISTS` | no | `SectionCodeAlreadyExistsException` | academicstructure |
| `SECTION_EVALUATION_SCHEME_LOCKED` | no | `SectionEvaluationSchemeLockedException` | academicstructure |
| `SECTION_FULL` | no | `SectionFullException` | enrollment |
| `SECTION_HAS_ACTIVE_ENROLLMENTS` | no | `SectionHasActiveEnrollmentsException` | academicstructure |
| `SECTION_HAS_RECORDS` | no | `SectionHasRecordsException` | enrollment |
| `SECTION_LAST_INSTRUCTOR_REMOVAL` | no | `SectionLastInstructorRemovalException` | academicstructure |
| `SECTION_MODIFICATION_ALREADY_PENDING` | no | `SectionModificationAlreadyPendingException` | academicstructure |
| `SECTION_MODIFICATION_CYCLE_CLOSED` | no | `SectionModificationCycleClosedException` | academicstructure |
| `SECTION_MODIFICATION_NOT_PENDING` | no | `SectionModificationNotPendingException` | academicstructure |
| `SECTION_NOT_OPEN_FOR_ENROLLMENT` | no | `SectionNotOpenForEnrollmentException` | academicstructure |
| `SECTION_SCHEDULE_CONFLICT` | no | `SectionScheduleConflictException` | academicstructure |
| `SECTION_SCHEDULE_OVERLAP` | no | `SectionScheduleOverlapException` | enrollment |
| `SECTION_SCHEDULE_REQUIRES_APPROVAL` | no | `SectionScheduleRequiresApprovalException` | academicstructure |
| `SECTION_WITHDRAWAL_TERM_ENDED` | no | `SectionWithdrawalTermEndedException` | enrollment |
| `SEGMENT_NOT_AVAILABLE` | no | `SegmentNotAvailableException` | notification |
| `SESSION_FULL` | no | `SessionFullException` | enrollment |
| `SHIFT_CHANGE_LEAVES_SECTIONS_WITHOUT_SHIFT` | no | `ShiftChangeLeavesSectionsWithoutShiftException` | academicstructure |
| `SHIFT_INACTIVE` | no | `ShiftInactiveException` | academicstructure |
| `SIGNATORY_INACTIVE` | no | `SignatoryInactiveException` | graduation |
| `SIGNATORY_NOT_ALLOWED_FOR_DOCUMENT_TYPE` | no | `SignatoryNotAllowedForDocumentTypeException` | graduation |
| `STAFF_HAS_ACTIVE_TEACHING_ASSIGNMENTS` | no | `StaffHasActiveTeachingAssignmentsException` | identity |
| `STAFF_PASSWORD_RESET_BLOCKED` | no | `StaffPasswordResetBlockedException` | identity |
| `STAFF_ROLE_UNCHANGED` | no | `StaffRoleUnchangedException` | identity |
| `STALE_EDIT` | no | `StaleEditException` | evaluation |
| `STALE_FEATURE_VERSION` | no | `StaleFeatureVersionException` | platform |
| `STALE_INSTITUTE_SETTING_VERSION` | no | `StaleInstituteSettingVersionException` | platform |
| `STUDENT_DISCOUNT_OVERLAP` | no | `StudentDiscountOverlapException` | billing |
| `STUDENT_DISCOUNT_PROPOSAL_EXPIRED` | no | `StudentDiscountProposalExpiredException` | billing |
| `STUDENT_DOCUMENT_ALREADY_EXISTS` | no | `StudentDocumentAlreadyExistsException` | identity |
| `STUDENT_DOCUMENT_MISSING` | no | `StudentDocumentMissingException` | graduation |
| `STUDENT_EXAM_BOARD_OVERLAP` | no | `StudentExamBoardOverlapException` | evaluation |
| `STUDENT_FREE_BY_ABSENCES` | no | `StudentFreeByAbsencesException` | evaluation |
| `STUDENT_HAS_ACTIVE_ENROLLMENTS` | no | `StudentHasActiveEnrollmentsException` | identity |
| `STUDENT_HAS_DEBT` | no | `StudentHasDebtException` | graduation |
| `STUDENT_NOT_WITHDRAWN` | no | `StudentNotWithdrawnException` | identity |
| `STUDENT_WITHOUT_DEBT` | no | `StudentWithoutDebtException` | graduation |
| `SUBJECT_ALREADY_APPROVED` | no | `SubjectAlreadyApprovedException` | enrollment |
| `SUBJECT_ALREADY_EXISTS` | no | `SubjectAlreadyExistsException` | academicstructure |
| `SUBJECT_ALREADY_REGULAR` | no | `SubjectAlreadyRegularException` | enrollment |
| `SUBJECT_APPROVED_BY_EQUIVALENCE` | no | `SubjectApprovedByEquivalenceException` | enrollment |
| `SUBJECT_CRITICAL_FIELDS_LOCKED` | no | `SubjectCriticalFieldsLockedException` | academicstructure |
| `SUBJECT_ENROLLMENT_BLOCKED_BY_DEBT` | no | `SubjectEnrollmentBlockedByDebtException` | billing |
| `SUBJECT_EVALUATION_SCHEME_LOCKED` | no | `SubjectEvaluationSchemeLockedException` | academicstructure |
| `SUBJECT_INVALID_TRANSITION` | no | `SubjectInvalidTransitionException` | academicstructure |
| `SUBJECT_IN_PROGRESS` | no | `SubjectInProgressException` | enrollment |
| `SUBJECT_IS_PREREQUISITE_OF_ACTIVE_SUBJECT` | no | `SubjectIsPrerequisiteOfActiveSubjectException` | academicstructure |
| `SUBJECT_NOT_ASSIGNABLE_TO_PLAN` | no | `SubjectNotAssignableToPlanException` | academicstructure |
| `SUBJECT_NOT_IN_ENROLLMENT_PLAN` | no | `SubjectNotInEnrollmentPlanException` | enrollment |
| `SUBJECT_NOT_OFFERABLE_IN_PROGRAM_PLAN` | no | `SubjectNotOfferableInProgramPlanException` | academicstructure |
| `SUBJECT_NOT_OPENABLE_FOR_SECTIONS` | no | `SubjectNotOpenableForSectionsException` | academicstructure |
| `SUBJECT_RECURRENCE_INCOMPATIBLE_WITH_TERM` | no | `SubjectRecurrenceIncompatibleWithTermException` | academicstructure |
| `SUBJECT_REGULAR` | no | `SubjectRegularException` | enrollment |
| `SYLLABUS_DRAFT_ALREADY_EXISTS` | no | `SyllabusDraftAlreadyExistsException` | academicstructure |
| `SYLLABUS_NOT_ASSOCIATED` | no | `SyllabusNotAssociatedException` | academicstructure |
| `SYLLABUS_OWN_PROGRAM_CANNOT_BE_REPLACED` | no | `SyllabusOwnProgramCannotBeReplacedException` | academicstructure |
| `SYLLABUS_READ_ONLY_ASSOCIATED` | no | `SyllabusReadOnlyAssociatedException` | academicstructure |
| `SYLLABUS_SOURCE_WITHOUT_PROGRAM` | no | `SyllabusSourceWithoutProgramException` | academicstructure |
| `SYLLABUS_UNITS_WITHOUT_TITLE` | no | `SyllabusUnitsWithoutTitleException` | academicstructure |
| `SYLLABUS_VERSION_PUBLISHED` | no | `SyllabusVersionPublishedException` | academicstructure |
| `SYLLABUS_WITHOUT_PUBLISHED_VERSION` | no | `SyllabusWithoutPublishedVersionException` | academicstructure |
| `SYSTEM_ROLE_NOT_EDITABLE` | no | `SystemRoleNotEditableException` | identity |
| `TEMPLATE_NOTHING_TO_DISCARD` | no | `TemplateNothingToDiscardException` | graduation |
| `TEMPLATE_NOTHING_TO_PUBLISH` | no | `TemplateNothingToPublishException` | graduation |
| `TERM_ENROLLMENT_OVERRIDE_CLOSED` | no | `TermEnrollmentOverrideClosedException` | enrollment |
| `TERM_HAS_ACTIVE_ENROLLMENTS` | no | `TermHasActiveEnrollmentsException` | academicstructure |
| `TERM_NOT_OPEN_FOR_OFFERING` | no | `TermNotOpenForOfferingException` | academicstructure |
| `UNKNOWN_GUARDED_MODULE` | no | `UnknownGuardedModuleException` | platform |
| `UPFRONT_WINDOW_CLOSED` | no | `UpfrontWindowClosedException` | billing |
| `USERNAME_ALREADY_EXISTS` | no | `UsernameAlreadyExistsException` | identity |
| `VERSION_ALREADY_EFFECTIVE` | no | `VersionAlreadyEffectiveException` | billing |
| `WAITLIST_CANDIDATE_NOT_ELIGIBLE` | no | `WaitlistCandidateNotEligibleException` | enrollment |
| `WAITLIST_ENTRY_NOT_WAITING` | no | `WaitlistEntryNotWaitingException` | enrollment |
| `WAITLIST_NO_FREE_SEAT` | no | `WaitlistNoFreeSeatException` | enrollment |
| `WAITLIST_REMOVAL_BLOCKED_BY_PENDING_RECEIPT` | no | `WaitlistRemovalBlockedByPendingReceiptException` | enrollment |
| `WHATSAPP_DAILY_LIMIT_UNCHANGED` | no | `WhatsappDailyLimitUnchangedException` | platform |
| `WHATSAPP_PROVIDER_NOT_CONFIGURED` | no | `WhatsappProviderNotConfiguredException` | platform |
| `WHATSAPP_TEMPLATE_MAPPING_ALREADY_EXISTS` | no | `WhatsappTemplateMappingAlreadyExistsException` | notification |
| `WHATSAPP_TEMPLATE_NOT_APPROVED` | no | `WhatsappTemplateNotApprovedException` | notification |
| `WITHDRAWAL_REDUCTION_REJECTED` | no | `WithdrawalReductionRejectedException` | billing |

### HTTP 413

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `FEEDBACK_ATTACHMENT_TOO_LARGE` | no | `FeedbackAttachmentTooLargeException` | feedback |
| `IMPORT_FILE_TOO_LARGE` | no | `ImportFileTooLargeException` | dataimport |
| `UI_STATE_VALUE_TOO_LARGE` | no | `UiStateValueTooLargeException` | identity |

### HTTP 415

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `FEEDBACK_ATTACHMENT_TYPE_UNSUPPORTED` | no | `FeedbackAttachmentTypeUnsupportedException` | feedback |

### HTTP 422

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `APPROVED_SUBJECTS_GRADE_UNAVAILABLE` | no | `ApprovedSubjectsGradeUnavailableException` | graduation |
| `ATTENDANCE_NOT_ABSENCE` | no | `AttendanceNotAbsenceException` | attendance |
| `CAMPAIGN_DEFINITION_TYPE_NOT_ALLOWED` | no | `CampaignDefinitionTypeNotAllowedException` | crm |
| `CAMPAIGN_DEFINITION_UNAVAILABLE` | no | `CampaignDefinitionUnavailableException` | crm |
| `CAMPAIGN_OUTSIDE_DEFINITION_WINDOW` | no | `CampaignOutsideDefinitionWindowException` | crm |
| `CAMPAIGN_PERIOD_INVALID` | no | `CampaignPeriodInvalidException` | crm |
| `CAMPAIGN_SCOPE_INVALID` | no | `CampaignScopeInvalidException` | crm |
| `CHAT_PARTICIPANT_NOT_ALLOWED` | no | `ChatParticipantNotAllowedException` | chat |
| `CLASS_HOUR_MINUTES_REQUIRED` | no | `ClassHourMinutesRequiredException` | academicstructure |
| `CLASS_SESSION_OBSERVATIONS_TOO_LONG` | no | `ClassSessionObservationsTooLongException` | attendance |
| `CLASS_SESSION_TOPIC_TOO_LONG` | no | `ClassSessionTopicTooLongException` | attendance |
| `COLLECTION_ASSIGNEE_NOT_ELIGIBLE` | no | `CollectionAssigneeNotEligibleException` | crm |
| `DISCOUNT_BUDGET_CURRENCY_MISMATCH` | no | `DiscountBudgetCurrencyMismatchException` | crm |
| `DISCOUNT_BUDGET_ENTRY_AMOUNT_INVALID` | no | `DiscountBudgetEntryAmountInvalidException` | crm |
| `DISCOUNT_BUDGET_LIMIT_INVALID` | no | `DiscountBudgetLimitInvalidException` | crm |
| `DISCOUNT_OFFER_SCOPE_INVALID` | no | `DiscountOfferScopeInvalidException` | crm |
| `DISCOUNT_OFFER_TERMS_INVALID` | no | `DiscountOfferTermsInvalidException` | crm |
| `DISCOUNT_OFFER_TYPE_NOT_OFFERABLE` | no | `DiscountOfferTypeNotOfferableException` | crm |
| `DOCUMENT_OPERATION_PENDING` | no | `DocumentOperationPendingException` | graduation |
| `DUPLICATE_PERMISSION_GRID_CHANGE` | no | `DuplicatePermissionGridChangeException` | identity |
| `EQUIVALENCE_DOCUMENT_INVALID` | no | `EquivalenceDocumentInvalidException` | enrollment |
| `EQUIVALENCE_REASON_INVALID` | no | `EquivalenceReasonInvalidException` | enrollment |
| `EXAM_BOARD_TRIBUNAL_INSTRUCTOR_INACTIVE` | no | `ExamBoardTribunalInstructorInactiveException` | evaluation |
| `EXAM_BOARD_TRIBUNAL_INSTRUCTOR_NOT_QUALIFIED` | no | `ExamBoardTribunalInstructorNotQualifiedException` | evaluation |
| `EXAM_CERTIFICATE_BOARD_NOT_HELD` | no | `ExamCertificateBoardNotHeldException` | graduation |
| `EXAM_CERTIFICATE_REGISTRATION_NOT_ELIGIBLE` | no | `ExamCertificateRegistrationNotEligibleException` | graduation |
| `EXPORT_ROW_LIMIT_EXCEEDED` | no | `ExportRowLimitExceededException` | shared |
| `FEEDBACK_ATTACHMENT_MISMATCH` | no | `FeedbackAttachmentMismatchException` | feedback |
| `FEEDBACK_TOO_MANY_ATTACHMENTS` | no | `FeedbackTooManyAttachmentsException` | feedback |
| `FIXED_TO_DIRECTOR_PERMISSION_NOT_EDITABLE` | no | `FixedToDirectorPermissionNotEditableException` | identity |
| `FUTURE_DATE` | no | `FutureDateException` | enrollment |
| `INFORMATIVE_SESSION_ALREADY_STARTED` | no | `InformativeSessionAlreadyStartedException` | enrollment |
| `INFORMATIVE_SESSION_CAPACITY_BELOW_REGISTRATIONS` | no | `InformativeSessionCapacityBelowRegistrationsException` | enrollment |
| `INFORMATIVE_SESSION_NOT_SCHEDULED` | no | `InformativeSessionNotScheduledException` | enrollment |
| `INFORMATIVE_SESSION_NOT_STARTED` | no | `InformativeSessionNotStartedException` | enrollment |
| `INTERMEDIATE_TITLE_CERTIFICATE_PENDING_PAYMENTS` | no | `IntermediateTitleCertificatePendingPaymentsException` | graduation |
| `INTERMEDIATE_TITLE_NOT_ELIGIBLE` | no | `IntermediateTitleNotEligibleException` | graduation |
| `INTERMEDIATE_TITLE_NOT_IN_PLAN` | no | `IntermediateTitleNotInPlanException` | graduation |
| `INTERMEDIATE_TITLE_SUBJECT_OUTSIDE_PLAN` | no | `IntermediateTitleSubjectOutsidePlanException` | academicstructure |
| `INTERMEDIATE_TITLE_WITHOUT_REQUIREMENTS` | no | `IntermediateTitleWithoutRequirementsException` | academicstructure |
| `INVALID_CLASS_HOUR_MINUTES` | no | `InvalidClassHourMinutesException` | academicstructure |
| `INVALID_INTERMEDIATE_TITLE_VALIDITY` | no | `InvalidIntermediateTitleValidityException` | academicstructure |
| `INVALID_SCORE` | no | `InvalidScoreException` | enrollment |
| `MISSING_REQUIRED_VARIABLE` | no | `MissingRequiredVariableException` | notification |
| `NOTHING_TO_EXPORT` | no | `NothingToExportException` | shared |
| `NOT_AN_ANNUAL_UPFRONT_DEFINITION` | no | `NotAnAnnualUpfrontDefinitionException` | billing |
| `PERMISSION_ROLE_NOT_ELIGIBLE` | no | `PermissionRoleNotEligibleException` | identity |
| `PERSON_PERMISSION_NOT_EXTENDABLE` | no | `PersonPermissionNotExtendableException` | identity |
| `PERSON_PERMISSION_REDUNDANT` | no | `PersonPermissionRedundantException` | identity |
| `PERSON_PERMISSION_ROLE_NOT_ASSIGNED` | no | `PersonPermissionRoleNotAssignedException` | identity |
| `PERSON_PERMISSION_ROLE_NOT_EXTENDABLE` | no | `PersonPermissionRoleNotExtendableException` | identity |
| `PERSON_PERMISSION_TARGET_INACTIVE` | no | `PersonPermissionTargetInactiveException` | identity |
| `PROCEDURE_NOT_ELIGIBLE` | no | `ProcedureNotEligibleException` | graduation |
| `REGISTRANT_WITHOUT_STUDENT_RECORD` | no | `RegistrantWithoutStudentRecordException` | enrollment |
| `REINSTATEMENT_REASON_REQUIRED` | no | `ReinstatementReasonRequiredException` | attendance |
| `REINSTATEMENT_REASON_TOO_LONG` | no | `ReinstatementReasonTooLongException` | attendance |
| `REPORT_SIGNATORIES_DUPLICATED` | no | `ReportSignatoriesDuplicatedException` | reports |
| `REPORT_SIGNATORY_NOT_AVAILABLE` | no | `ReportSignatoryNotAvailableException` | reports |
| `SENSITIVE_PERMISSION_CONFIRMATION_REQUIRED` | no | `SensitivePermissionConfirmationRequiredException` | identity |
| `SIGNATORY_DUPLICATED_IN_TEMPLATE` | no | `SignatoryDuplicatedInTemplateException` | graduation |
| `SIGNATORY_ROLE_INVALID` | no | `SignatoryRoleInvalidException` | graduation |
| `SIGNATORY_SIGNATURE_INVALID` | no | `SignatorySignatureInvalidException` | graduation |
| `STUDENT_EMAIL_CHANGE_GOOGLE_ACCOUNT` | no | `StudentEmailChangeGoogleAccountException` | identity |
| `SUBJECT_NOT_IN_PLAN` | no | `SubjectNotInPlanException` | enrollment |
| `TEACHER_JUSTIFICATION_REASON_REQUIRED` | no | `TeacherJustificationReasonRequiredException` | attendance |
| `TEACHER_JUSTIFICATION_REASON_TOO_LONG` | no | `TeacherJustificationReasonTooLongException` | attendance |
| `TEMPLATE_IMAGE_INVALID` | no | `TemplateImageInvalidException` | graduation |
| `TEMPLATE_INCOMPLETE` | no | `TemplateIncompleteException` | graduation |
| `TEMPLATE_PERSON_NOT_FOUND` | no | `TemplatePersonNotFoundException` | notification |
| `TEMPLATE_SIGNATURE_MISSING` | no | `TemplateSignatureMissingException` | graduation |
| `TEMPLATE_UNKNOWN_MARKER` | no | `TemplateUnknownMarkerException` | graduation |
| `UNKNOWN_PERMISSION_CODE` | no | `UnknownPermissionCodeException` | identity |
| `UNKNOWN_PERMISSION_MODULE` | no | `UnknownPermissionModuleException` | identity |
| `UNKNOWN_PERMISSION_ROLE` | no | `UnknownPermissionRoleException` | identity |
| `UNKNOWN_TEMPLATE_VARIABLE` | no | `UnknownTemplateVariableException` | notification |

### HTTP 423

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `SESSION_LOCKED` | no | `SessionLockedException` | identity |

### HTTP 429

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `EMAIL_VERIFICATION_RESEND_TOO_SOON` | sí | `EmailVerificationResendTooSoonException` | identity |
| `FEEDBACK_BACKLOG_FULL` | sí | `FeedbackBacklogFullException` | feedback |
| `FEEDBACK_RATE_LIMITED` | sí | `FeedbackRateLimitedException` | feedback |
| `GUARDIAN_CONFIRMATION_RESEND_LIMIT` | sí | `GuardianConfirmationResendLimitException` | identity |
| `ISSUANCE_LIMIT_REACHED` | sí | `IssuanceLimitReachedException` | graduation |
| `MFA_TEMPORARILY_LOCKED` | sí | `MfaTemporarilyLockedException` | identity |
| `RATE_LIMIT_EXCEEDED` | sí | `RateLimitExceededException` | identity |
| `REGISTRANT_EMAIL_RESEND_TOO_SOON` | sí | `RegistrantEmailResendTooSoonException` | enrollment |
| `REQUEST_RATE_LIMIT_EXCEEDED` | sí | `RequestRateLimitExceededException` | shared |

### HTTP 500

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `INTERNAL_ERROR` | no | `CreditNoteSourceIntegrityException` | billing |
| `INTERNAL_ERROR` | no | `EmailDeliveryException` | shared |
| `INTERNAL_ERROR` | no | `FeatureNotProvisionedException` | platform |
| `INTERNAL_ERROR` | no | `GraduationCertificateIntegrityBrokenException` | graduation |
| `INTERNAL_ERROR` | no | `InstituteSettingNotProvisionedException` | platform |
| `INTERNAL_ERROR` | no | `InvalidBackupStatusFileException` | platform |
| `INTERNAL_ERROR` | no | `InvalidInvoiceAmountsException` | billing |
| `INTERNAL_ERROR` | no | `InvoiceStatusInconsistentWithAmountsException` | billing |
| `INTERNAL_ERROR` | no | `MessageRejectedException` | platform |
| `INTERNAL_ERROR` | no | `MfaChallengeRequiredException` | identity |
| `INTERNAL_ERROR` | no | `PaymentSourceIntegrityException` | billing |
| `INTERNAL_ERROR` | no | `UnsupportedGatewayOperationException` | billing |
| `INTERNAL_ERROR` | no | `WhatsAppProviderRejectedException` | notification |
| `INTERNAL_ERROR` | no | `WhatsAppProviderUnavailableException` | notification |

### HTTP 502

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `GOOGLE_SERVICE_UNAVAILABLE` | sí | `GoogleServiceUnavailableException` | identity |
| `MERCADO_PAGO_GATEWAY` | sí | `MercadoPagoGatewayException` | billing |
| `TRANSACTIONAL_EMAIL_DELIVERY` | sí | `TransactionalEmailDeliveryException` | shared |
| `TRANSACTIONAL_EMAIL_REJECTED` | sí | `TransactionalEmailRejectedException` | shared |

### HTTP 503

| Código | Reintentable | Excepción | Módulo |
|---|---|---|---|
| `EXTERNAL_SERVICE_UNAVAILABLE` | sí | `BulkheadFullException` | shared |
| `EXTERNAL_SERVICE_UNAVAILABLE` | sí | `CalendarProviderUnavailableException` | academicrecord |
| `EXTERNAL_SERVICE_UNAVAILABLE` | sí | `CircuitOpenException` | shared |
| `EXTERNAL_SERVICE_UNAVAILABLE` | sí | `MailHourlyLimitExceededException` | shared |

## Idempotencia de las escrituras

Se asume idempotentes por contrato HTTP los PUT y DELETE. Los POST y PATCH de abajo se clasifican por su manejo de `Idempotency-Key`: `obligatoria` (el backend la exige), `opcional` (la acepta; sin clave un reintento puede duplicar el efecto) o `no` (no la lee; un reintento puede duplicar el efecto).

### Idempotency-Key obligatoria

| Método | Ruta | Handler |
|---|---|---|
| POST | `/me/program-enrollments/{id}/annual-upfront-requests` | `AnnualUpfrontRequestController#requestAnnualUpfront` |
| POST | `/monthly-invoice-runs/{monthlyRunId}/draft-invoices/approvals` | `MonthlyInvoiceRunController#approveDraftInvoices` |

### Idempotency-Key opcional

| Método | Ruta | Handler |
|---|---|---|
| POST | `/academic-offering-cycles/{id}/approve` | `AcademicOfferingCycleController#approve` |
| POST | `/academic-offering-cycles/{id}/reject` | `AcademicOfferingCycleController#reject` |
| POST | `/course-enrollments/{id}/invoices/ad-hoc` | `EnrollmentAdHocInvoiceController#createCourseAdHocInvoice` |
| POST | `/invoices/{invoiceId}/credit-notes` | `CreditNoteController#issueOrRequestCreditNote` |
| POST | `/me/bank-transfer-receipts` | `BankTransferReceiptSubmissionController#submitOwnReceipt` |
| POST | `/me/course-enrollments` | `MeEnrollmentController#enrollInCourse` |
| POST | `/me/refund-requests` | `RefundController#requestOwnRefund` |
| POST | `/platform/provisioning/first-director` | `PlatformProvisioningController#provisionFirstDirector` |
| POST | `/program-enrollment-applications/{id}/approve` | `ProgramEnrollmentApplicationController#approve` |
| POST | `/program-enrollment-applications/{id}/reject` | `ProgramEnrollmentApplicationController#reject` |
| POST | `/program-enrollments/{id}/invoices/ad-hoc` | `EnrollmentAdHocInvoiceController#createProgramAdHocInvoice` |
| POST | `/students/{studentId}/annual-upfront-requests/{requestId}/cash-payment` | `AnnualUpfrontCashPaymentController#registerAnnualUpfrontCashPayment` |
| POST | `/students/{studentId}/bank-transfer-receipts` | `BankTransferReceiptSubmissionController#submitReceiptOnBehalfOfStudent` |
| POST | `/students/{studentId}/cash-payments` | `StudentPaymentController#registerCashPayment` |
| POST | `/students/{studentId}/refund-requests` | `RefundController#requestRefundOnBehalfOfStudent` |

### Idempotency-Key no

| Método | Ruta | Handler |
|---|---|---|
| POST | `/academic-offering-cycles` | `AcademicOfferingCycleController#create` |
| POST | `/academic-offering-cycles/{id}/close-registration` | `AcademicOfferingCycleController#closeCourseRegistration` |
| POST | `/academic-offering-cycles/{id}/sections` | `AcademicOfferingCycleController#createSection` |
| POST | `/academic-offering-cycles/{id}/submit` | `AcademicOfferingCycleController#submit` |
| POST | `/academic-offering-cycles/{id}/suspend` | `CourseSuspensionController#suspendCourseEdition` |
| POST | `/academic-resolutions` | `AcademicResolutionController#create` |
| POST | `/announcements/{id}/publish` | `AnnouncementController#publish` |
| POST | `/announcements/{id}/unschedule` | `AnnouncementController#unschedule` |
| POST | `/annual-upfront-terms/versions` | `AnnualUpfrontTermsController#publishNewTermsVersion` |
| POST | `/approve-email-change` | `OwnerEmailChangeApprovalController#approveEmailChange` |
| POST | `/approved-subjects-certificates/{id}/revoke` | `ApprovedSubjectsCertificateController#revoke` |
| POST | `/attendance/absence-types` | `AbsenceTypeController#create` |
| POST | `/attendance/change-requests/{id}/approve` | `AttendanceChangeRequestController#approve` |
| POST | `/attendance/change-requests/{id}/reject` | `AttendanceChangeRequestController#reject` |
| POST | `/attendance/change-requests/{id}/revert` | `AttendanceChangeRequestController#revert` |
| POST | `/attendance/{id}/approve-justification` | `AttendanceController#approveJustification` |
| POST | `/attendance/{id}/change-requests` | `AttendanceChangeRequestController#create` |
| POST | `/attendance/{id}/justification-proof` | `AttendanceController#submitJustificationProof` |
| POST | `/attendance/{id}/justify` | `AttendanceController#justify` |
| POST | `/attendance/{id}/reject-justification` | `AttendanceController#rejectJustification` |
| POST | `/attendance/{id}/revert-justification-decision` | `AttendanceJustificationController#revertJustificationDecision` |
| POST | `/auth/activate` | `AuthController#activateAccount` |
| POST | `/auth/activation-token/status` | `AuthController#checkActivationTokenStatus` |
| POST | `/auth/forgot-password` | `AuthController#forgotPassword` |
| POST | `/auth/google` | `AuthController#loginWithGoogle` |
| POST | `/auth/google/register` | `AuthController#registerWithGoogle` |
| POST | `/auth/legal/guardian-confirmation` | `LegalDocumentController#confirmGuardianAcceptance` |
| POST | `/auth/lock` | `SessionRelockController#lock` |
| POST | `/auth/login` | `AuthController#login` |
| POST | `/auth/logout` | `AuthController#logout` |
| POST | `/auth/mfa/enrollment/confirm` | `MfaController#confirmEnrollment` |
| POST | `/auth/mfa/enrollment/start` | `MfaController#startEnrollment` |
| POST | `/auth/mfa/verify` | `MfaController#verify` |
| POST | `/auth/passkey/login/options` | `PasskeyController#startLogin` |
| POST | `/auth/passkey/login/verify` | `PasskeyController#finishLogin` |
| POST | `/auth/refresh` | `AuthController#refresh` |
| POST | `/auth/register` | `AuthController#register` |
| POST | `/auth/reset-password` | `AuthController#resetPassword` |
| POST | `/auth/unlock` | `SessionRelockController#unlock` |
| POST | `/auth/verify-reset-code` | `AuthController#verifyResetCode` |
| POST | `/authorization-requests/{id}/approve` | `AuthorizationRequestController#approve` |
| POST | `/authorization-requests/{id}/reject` | `AuthorizationRequestController#reject` |
| POST | `/authorization-requests/{id}/withdraw` | `AuthorizationRequestController#withdraw` |
| POST | `/bank-transfer-receipts/{id}/approve` | `BankTransferReceiptController#approve` |
| POST | `/bank-transfer-receipts/{id}/reject` | `BankTransferReceiptController#reject` |
| POST | `/billing-configuration/ANNUAL_UPFRONT/programs/{programId}/terms/{termId}/changes` | `AnnualUpfrontSettingsController#proposeOrPublishChange` |
| POST | `/billing-configuration/ANNUAL_UPFRONT/programs/{programId}/terms/{termId}/validation` | `AnnualUpfrontSettingsController#validateChange` |
| POST | `/billing-configuration/COLLECTION_REMINDERS/topics/COLLECTION_REMINDERS/changes` | `CollectionReminderSettingsController#proposeOrPublishChange` |
| POST | `/billing-configuration/COLLECTION_REMINDERS/topics/COLLECTION_REMINDERS/validation` | `CollectionReminderSettingsController#validateChange` |
| POST | `/billing-configuration/EXAM_RIGHT/topics/EXAM_RIGHT/changes` | `ExamRightRuleController#proposeOrPublishChange` |
| POST | `/billing-configuration/EXAM_RIGHT/topics/EXAM_RIGHT/validation` | `ExamRightRuleController#validateChange` |
| POST | `/billing-configuration/collection-reminder-schedules/{group}/changes` | `CollectionReminderScheduleController#proposeGroupChange` |
| POST | `/billing-configuration/collection-reminder-schedules/{group}/exceptions/{targetId}/changes` | `CollectionReminderScheduleController#proposeExceptionChange` |
| POST | `/billing-configuration/collection-reminder-schedules/{group}/exceptions/{targetId}/removal` | `CollectionReminderScheduleController#proposeExceptionRemoval` |
| POST | `/billing-configuration/collection-reminder-schedules/{group}/exceptions/{targetId}/validation` | `CollectionReminderScheduleController#validateExceptionChange` |
| POST | `/billing-configuration/collection-reminder-schedules/{group}/validation` | `CollectionReminderScheduleController#validateGroupChange` |
| POST | `/billing-runs/executions` | `BillingRunController#executeTodaysNightlyRun` |
| POST | `/billing/forecast/snapshots` | `BillingForecastSnapshotController#saveSnapshot` |
| POST | `/broadcasts` | `BroadcastDraftController#createBroadcastDraft` |
| POST | `/broadcasts/audience-preview` | `BroadcastAudienceController#previewBroadcastAudience` |
| POST | `/broadcasts/{id}/cancel` | `BroadcastLifecycleController#cancelBroadcast` |
| POST | `/broadcasts/{id}/confirm` | `BroadcastLifecycleController#confirmBroadcast` |
| POST | `/campaigns` | `CampaignController#createCampaign` |
| POST | `/campaigns/{id}/activate` | `CampaignController#activateCampaign` |
| POST | `/campaigns/{id}/attributions` | `CampaignController#attributeProspect` |
| POST | `/campaigns/{id}/end` | `CampaignController#endCampaign` |
| POST | `/cancel-email-change` | `CancelEmailChangeController#cancelEmailChange` |
| POST | `/certificate-exceptions` | `CertificateExceptionController#request` |
| POST | `/certificate-exceptions/direct` | `CertificateExceptionController#createDirect` |
| POST | `/certificate-exceptions/{id}/approve` | `CertificateExceptionController#approve` |
| POST | `/certificate-exceptions/{id}/reject` | `CertificateExceptionController#reject` |
| POST | `/certificate-exceptions/{id}/withdraw` | `CertificateExceptionController#withdraw` |
| POST | `/certificate-signatories` | `CertificateSignatoryController#create` |
| POST | `/certificate-signatories/{id}/activate` | `CertificateSignatoryController#activate` |
| POST | `/certificate-signatories/{id}/deactivate` | `CertificateSignatoryController#deactivate` |
| POST | `/certificate-templates/documents/{documentType}/images` | `DocumentCertificateTemplateController#uploadImage` |
| POST | `/certificate-templates/documents/{documentType}/preview` | `DocumentCertificateTemplateController#preview` |
| POST | `/certificate-templates/documents/{documentType}/publish` | `DocumentCertificateTemplateController#publish` |
| POST | `/certificate-templates/{kind}/images` | `CertificateTemplateController#uploadImage` |
| POST | `/certificate-templates/{kind}/preview` | `CertificateTemplateController#preview` |
| POST | `/certificate-templates/{kind}/publish` | `CertificateTemplateController#publish` |
| POST | `/chargebacks/{chargebackId}/reversal` | `PaymentReversalController#reverseChargeback` |
| POST | `/chargebacks/{chargebackId}/reversal/preview` | `PaymentReversalPreviewController#previewChargebackReversal` |
| POST | `/classrooms` | `ClassroomController#create` |
| POST | `/classrooms/{id}/deactivate` | `ClassroomController#deactivate` |
| POST | `/classrooms/{id}/reactivate` | `ClassroomController#reactivate` |
| POST | `/cohorts/{id}/deactivate` | `ProgramCohortController#deactivateProgramCohort` |
| PATCH | `/cohorts/{id}/entry-fee-discount` | `ProgramYearBillingTemplateController#updateEntryFeeDiscount` |
| POST | `/cohorts/{id}/open` | `ProgramCohortController#openProgramCohort` |
| POST | `/cohorts/{id}/reactivate` | `ProgramCohortController#reactivateProgramCohort` |
| POST | `/collection-cases/{studentId}/contacts` | `CollectionCaseController#registerCollectionContact` |
| POST | `/collection-cases/{studentId}/take` | `CollectionCaseController#takeCollectionCase` |
| POST | `/collection-cases/{studentId}/tasks` | `CollectionCaseController#createCollectionTask` |
| POST | `/collection-cases/{studentId}/tasks/{taskId}/complete` | `CollectionCaseController#completeCollectionTask` |
| POST | `/collection-reminders/impact` | `CollectionReminderImpactController#getImpact` |
| POST | `/conversations` | `ChatController#startConversation` |
| POST | `/conversations/{conversationId}/messages` | `ChatController#sendMessage` |
| POST | `/conversations/{conversationId}/read` | `ChatController#markMessagesAsRead` |
| POST | `/conversations/{conversationId}/reviews` | `ChatController#reviewConversation` |
| POST | `/course-enrollments/{id}/payment-plan` | `PaymentPlanSelectionController#selectForCourse` |
| POST | `/course-enrollments/{id}/student-discounts` | `StudentDiscountController#grantForCourseEnrollment` |
| POST | `/course-enrollments/{id}/student-discounts/preview` | `StudentDiscountController#previewForCourseEnrollment` |
| POST | `/course-enrollments/{id}/withdraw` | `StaffEnrollmentChangeController#withdrawCourse` |
| POST | `/course-section-enrollments/{id}/grade-items` | `GradeItemController#loadCourseEnrollmentGrade` |
| POST | `/course-section-enrollments/{id}/withdraw` | `StaffEnrollmentChangeController#withdrawCourseModule` |
| POST | `/course-section-evaluation-configs/{courseSectionId}/approve` | `CourseSectionEvaluationConfigController#approve` |
| POST | `/course-section-evaluation-configs/{courseSectionId}/reject` | `CourseSectionEvaluationConfigController#reject` |
| POST | `/course-sections/{id}/activate` | `CourseSectionController#reactivate` |
| POST | `/course-sections/{id}/attendance` | `AttendanceController#loadCourseSectionAttendance` |
| PATCH | `/course-sections/{id}/class-sessions/{date}` | `ClassBookController#updateCourseSectionClassSessionNotes` |
| POST | `/course-sections/{id}/class-sessions/{date}/cancel` | `AttendanceController#cancelCourseSectionClassSession` |
| POST | `/course-sections/{id}/closure/approve` | `CommissionClosureController#approveCourseSectionClosure` |
| POST | `/course-sections/{id}/closure/confirm` | `CommissionClosureController#confirmCourseSectionClosure` |
| POST | `/course-sections/{id}/closure/reopen` | `CommissionClosureController#reopenCourseSectionClosure` |
| POST | `/course-sections/{id}/deactivate` | `CourseSectionController#deactivate` |
| POST | `/course-sections/{id}/grade-items/authorize` | `GradePublicationAuthorizationController#authorizeCourseSectionGradeItem` |
| POST | `/course-sections/{id}/grade-items/publish` | `GradePublicationController#publishCourseSectionGradeItem` |
| POST | `/course-sections/{id}/grade-items/return` | `GradePublicationAuthorizationController#returnCourseSectionGradeItem` |
| POST | `/course-sections/{id}/grade-items/submit` | `GradePublicationAuthorizationController#submitCourseSectionGradeItem` |
| POST | `/course-sections/{id}/instructors` | `CourseSectionController#assignInstructor` |
| POST | `/course-sections/{id}/modification-request` | `CourseSectionModificationController#requestCourseSectionModification` |
| POST | `/course-sections/{id}/modification-request/approve` | `CourseSectionModificationController#approveCourseSectionModification` |
| POST | `/course-sections/{id}/modification-request/preview` | `CourseSectionModificationController#previewCourseSectionModification` |
| POST | `/course-sections/{id}/modification-request/reject` | `CourseSectionModificationController#rejectCourseSectionModification` |
| POST | `/course-sections/{sectionId}/announcements` | `AnnouncementController#createForCourseSection` |
| POST | `/course-sections/{sectionId}/audience-preview` | `AnnouncementController#previewForCourseSection` |
| POST | `/course-subjects/{id}/activate` | `CourseSubjectController#reactivate` |
| POST | `/course-subjects/{id}/deactivate` | `CourseSubjectController#deactivate` |
| POST | `/course-subjects/{id}/syllabus/draft-from-current` | `CourseSubjectSyllabusController#createDraftFromCurrent` |
| POST | `/course-subjects/{id}/syllabus/publish` | `CourseSubjectSyllabusController#publish` |
| POST | `/course-withdrawal-requests/{id}/confirm` | `CourseWithdrawalRequestController#confirm` |
| POST | `/course-withdrawal-requests/{id}/reject` | `CourseWithdrawalRequestController#reject` |
| POST | `/courses` | `CourseController#create` |
| POST | `/courses/{courseId}/edition-prices/changes` | `CourseEditionPriceController#changeCourseEditionPrices` |
| POST | `/courses/{courseId}/edition-prices/preview` | `CourseEditionPriceController#previewCourseEditionPrices` |
| POST | `/courses/{id}/activate` | `CourseController#reactivate` |
| POST | `/courses/{id}/deactivate` | `CourseController#deactivate` |
| POST | `/courses/{id}/payment-plan-options` | `PaymentPlanOptionController#createForCourse` |
| POST | `/courses/{id}/promotions` | `PromotionController#createForCourse` |
| POST | `/courses/{id}/subjects` | `CourseSubjectController#addModule` |
| POST | `/curriculum-plan-mappings/{id}/publish` | `CurriculumPlanMappingController#publish` |
| POST | `/curriculum-plan-mappings/{id}/refresh-proposals` | `CurriculumPlanMappingController#refreshProposals` |
| POST | `/curriculum-plan-mappings/{id}/return` | `CurriculumPlanMappingController#returnToDraft` |
| POST | `/curriculum-plan-mappings/{id}/submit` | `CurriculumPlanMappingController#submit` |
| POST | `/curriculum-plans/{id}/activate` | `CurriculumPlanController#activate` |
| POST | `/curriculum-plans/{id}/corrections` | `PlanCorrectionController#confirm` |
| POST | `/curriculum-plans/{id}/corrections/preview` | `PlanCorrectionController#preview` |
| POST | `/curriculum-plans/{id}/expire` | `CurriculumPlanController#expire` |
| POST | `/curriculum-plans/{id}/mappings` | `CurriculumPlanMappingController#create` |
| POST | `/curriculum-plans/{id}/subjects` | `CurriculumPlanController#addSubject` |
| POST | `/curriculum-plans/{planId}/intermediate-titles` | `CurriculumPlanIntermediateTitleController#create` |
| POST | `/data-imports` | `DataImportController#createBatch` |
| POST | `/data-imports/{id}/commit` | `DataImportController#commitBatch` |
| POST | `/data-imports/{id}/files/{entityType}` | `DataImportController#uploadFile` |
| POST | `/data-imports/{id}/retry` | `DataImportController#retryBatch` |
| POST | `/data-imports/{id}/rollback` | `DataImportController#rollbackBatch` |
| POST | `/data-imports/{id}/seal` | `DataImportController#sealBatch` |
| POST | `/data-imports/{id}/validate` | `DataImportController#validateBatch` |
| POST | `/debt-block-exceptions/{id}/revoke` | `DebtBlockController#revokeException` |
| POST | `/director-approval-requests` | `DirectorApprovalRequestController#request` |
| POST | `/director-approval-requests/{id}/approve` | `DirectorApprovalRequestController#approve` |
| POST | `/director-approval-requests/{id}/reject` | `DirectorApprovalRequestController#reject` |
| POST | `/discount-budgets` | `DiscountBudgetController#createDiscountBudget` |
| POST | `/discount-definitions` | `DiscountDefinitionController#createDiscountDefinition` |
| POST | `/discount-definitions/validation` | `DiscountDefinitionController#validateDiscountDefinition` |
| POST | `/discount-definitions/{id}/annual-upfront-replacement` | `AnnualUpfrontDefinitionReplacementController#replaceDefinition` |
| POST | `/discount-definitions/{id}/closure` | `DiscountDefinitionController#closeDiscountDefinition` |
| POST | `/discount-offers` | `DiscountOfferController#requestDiscountOffer` |
| POST | `/discount-offers/estimate` | `DiscountOfferController#estimateDiscountOffer` |
| POST | `/discount-offers/{id}/approve` | `DiscountOfferController#approveDiscountOffer` |
| POST | `/discount-offers/{id}/approve-exception` | `DiscountOfferController#approveDiscountOfferException` |
| POST | `/discount-offers/{id}/reject` | `DiscountOfferController#rejectDiscountOffer` |
| POST | `/document-debt-exceptions` | `DocumentDebtExceptionController#issue` |
| POST | `/elective-groups` | `ElectiveGroupController#create` |
| POST | `/email-change-preview` | `OwnerEmailChangeApprovalController#previewEmailChange` |
| POST | `/enrollment-fee-exemptions/{id}/revoke` | `EnrollmentFeeController#revoke` |
| POST | `/evaluation-schemes` | `EvaluationSchemeController#create` |
| POST | `/exam-board-registrations/{id}/withdraw` | `ExamBoardRegistrationController#withdraw` |
| POST | `/exam-boards` | `ExamBoardController#create` |
| POST | `/exam-boards/{id}/cancel` | `ExamBoardChangeController#cancel` |
| POST | `/exam-boards/{id}/close` | `ExamBoardController#close` |
| POST | `/exam-boards/{id}/exam-certificates/batch` | `ExamBoardCertificateController#issueBatch` |
| POST | `/exam-boards/{id}/grade-changes/{changeId}/authorize` | `ExamBoardGradeChangeController#authorize` |
| POST | `/exam-boards/{id}/grade-changes/{changeId}/reject` | `ExamBoardGradeChangeController#reject` |
| POST | `/exam-boards/{id}/manual-registrations` | `ManualExamBoardRegistrationController#register` |
| POST | `/exam-boards/{id}/registrations` | `ExamBoardRegistrationController#register` |
| POST | `/exam-boards/{id}/registrations/{registrationId}/final-correction` | `ExamBoardGradeChangeController#correctFinalGrade` |
| POST | `/exam-boards/{id}/reopen` | `ExamBoardChangeController#reopen` |
| POST | `/exam-boards/{id}/reschedule` | `ExamBoardChangeController#reschedule` |
| POST | `/exam-boards/{id}/tribunal` | `ExamBoardController#assignTribunal` |
| POST | `/exam-certificates/{id}/revoke` | `ExamCertificateController#revoke` |
| POST | `/fee-simulations` | `FeeSimulationController#simulateFee` |
| POST | `/feedback` | `FeedbackController#submitFeedback` |
| POST | `/grade-items/{id}/corrections` | `GradeCorrectionController#correctPublishedGrade` |
| POST | `/grade-items/{id}/recovery` | `ExamRecoveryController#recordExamRecovery` |
| POST | `/grade-publication/inbox/authorize` | `GradePublicationInboxController#authorizeAll` |
| POST | `/grading-rule-sets` | `GradingRuleSetController#create` |
| POST | `/grading-rule-sets/simulations` | `GradingRuleSimulationController#simulate` |
| POST | `/grading-rule-sets/{id}/copy` | `GradingRuleSetController#copy` |
| POST | `/grading-rule-sets/{id}/publish` | `GradingRuleSetController#publish` |
| POST | `/grading-rule-sets/{id}/retire` | `GradingRuleSetController#retire` |
| POST | `/graduation-certificate-reviews/batch` | `GraduationCertificateReviewController#decideBatch` |
| POST | `/graduation-certificate-reviews/{graduationRequestId}/disable` | `GraduationCertificateReviewController#disable` |
| POST | `/graduation-certificate-reviews/{graduationRequestId}/enable` | `GraduationCertificateReviewController#enable` |
| POST | `/graduation-certificates` | `GraduationCertificateController#issue` |
| POST | `/graduation-certificates/batch` | `GraduationCertificateController#issueBatch` |
| POST | `/graduation-certificates/preview` | `GraduationCertificateController#preview` |
| POST | `/graduation-certificates/{id}/reissue` | `GraduationCertificateController#reissue` |
| POST | `/graduation-certificates/{id}/revoke` | `GraduationCertificateController#revoke` |
| POST | `/graduation-requests/{id}/approve` | `GraduationRequestController#approve` |
| POST | `/graduation-requests/{id}/reject` | `GraduationRequestController#reject` |
| POST | `/graduation-requests/{id}/verify-debt` | `GraduationRequestController#verifyDebt` |
| POST | `/holidays` | `HolidayController#create` |
| POST | `/informative-sessions` | `InformativeSessionController#create` |
| POST | `/informative-sessions/{id}/cancel` | `InformativeSessionController#cancel` |
| POST | `/informative-sessions/{id}/register` | `MeInformativeSessionController#register` |
| POST | `/informative-sessions/{id}/registrants/{registrantId}/email-verification/resend` | `InformativeSessionController#resendEmailVerification` |
| POST | `/informative-sessions/{id}/registrants/{registrantId}/prospect` | `InformativeSessionController#passToFunnel` |
| POST | `/institute-settings/notifications/whatsapp/templates` | `WhatsAppTemplateMappingController#createMapping` |
| POST | `/intermediate-title-certificate-requests/{id}/approve` | `IntermediateTitleCertificateController#approve` |
| POST | `/intermediate-title-certificate-requests/{id}/reject` | `IntermediateTitleCertificateController#reject` |
| POST | `/intermediate-title-certificates/{id}/revoke` | `IntermediateTitleCertificateController#revoke` |
| POST | `/invitation-waves` | `InvitationWaveController#createInvitationWave` |
| POST | `/invitation-waves/{id}/cancel` | `InvitationWaveController#cancelInvitationWave` |
| POST | `/invitation-waves/{id}/pause` | `InvitationWaveController#pauseInvitationWave` |
| POST | `/invitation-waves/{id}/resume` | `InvitationWaveController#resumeInvitationWave` |
| POST | `/invitation-waves/{id}/retry-failed` | `InvitationWaveController#retryFailedInvitations` |
| POST | `/invitation-waves/{id}/start` | `InvitationWaveController#startInvitationWave` |
| POST | `/invoices/{invoiceId}/cancellations` | `InvoiceCancellationController#cancelOrRequestInvoiceCancellation` |
| POST | `/invoices/{invoiceId}/cancellations/preview` | `InvoiceCancellationController#previewInvoiceCancellation` |
| POST | `/late-payment-settings` | `LatePaymentSettingsController#create` |
| POST | `/me/announcements/{id}/read` | `MeAnnouncementController#markRead` |
| POST | `/me/annual-upfront-requests/{id}/discard` | `AnnualUpfrontRequestController#discardAnnualUpfrontRequest` |
| POST | `/me/approved-subjects-certificates` | `MeApprovedSubjectsCertificateController#request` |
| POST | `/me/attendance/{id}/justify` | `MeAcademicRecordController#justifyMyAbsence` |
| POST | `/me/avatar` | `PersonController#uploadAvatar` |
| POST | `/me/calendar/feed/token` | `MeCalendarFeedController#rotateMyCalendarFeedToken` |
| POST | `/me/certificate-exceptions` | `MeCertificateExceptionController#request` |
| POST | `/me/course-enrollments/{id}/withdrawal-requests` | `MeCourseWithdrawalRequestController#create` |
| POST | `/me/course-section-evaluation-configs/{courseSectionId}/submit` | `MeSectionEvaluationConfigController#submitCourseSectionForApproval` |
| POST | `/me/course-withdrawal-requests/{id}/cancel` | `MeCourseWithdrawalRequestController#cancel` |
| POST | `/me/debt-block-exception-requests` | `MeDebtBlockExceptionRequestController#requestException` |
| POST | `/me/documents/{type}` | `MeOwnDocumentController#generate` |
| POST | `/me/email-verification/resend` | `OwnEmailVerificationController#resend` |
| POST | `/me/exam-board-registrations` | `MeExamBoardRegistrationController#register` |
| POST | `/me/exam-board-registrations/{id}/withdraw` | `MeExamBoardRegistrationController#withdraw` |
| POST | `/me/invoices/{id}/bank-transfer-receipts` | `MeInvoiceController#uploadReceipt` |
| POST | `/me/invoices/{id}/course-upfront-terms` | `MeCourseUpfrontTermsController#acceptCourseUpfrontTerms` |
| POST | `/me/invoices/{id}/mp-preference` | `MeInvoiceController#createMpPreference` |
| POST | `/me/legal-acceptances` | `LegalDocumentController#acceptCurrentDocuments` |
| POST | `/me/legal-acceptances/guardian-confirmation/resend` | `LegalDocumentController#resendGuardianConfirmation` |
| POST | `/me/mfa/disable` | `MfaController#disable` |
| POST | `/me/mfa/enrollment/confirm` | `MfaController#confirmSelfEnrollment` |
| POST | `/me/mfa/enrollment/start` | `MfaController#startSelfEnrollment` |
| POST | `/me/mfa/recovery-codes/regenerate` | `MfaController#regenerateRecoveryCodes` |
| POST | `/me/notifications/{id}/read` | `MeNotificationController#markAsRead` |
| POST | `/me/passkeys/registration/options` | `PasskeyController#startRegistration` |
| POST | `/me/passkeys/registration/verify` | `PasskeyController#finishRegistration` |
| PATCH | `/me/passkeys/{id}` | `PasskeyController#rename` |
| POST | `/me/program-enrollment-applications` | `ProgramEnrollmentApplicationController#request` |
| POST | `/me/program-enrollment-applications/with-documents` | `ProgramEnrollmentApplicationWithDocumentsController#requestWithDocuments` |
| POST | `/me/program-enrollment-applications/{id}/documents` | `ProgramEnrollmentApplicationController#addDocument` |
| POST | `/me/program-enrollments/{id}/advance-enrollment-fee` | `AdvanceEnrollmentFeeController#requestForMe` |
| POST | `/me/program-enrollments/{id}/graduation-request` | `MeGraduationRequestController#request` |
| POST | `/me/program-enrollments/{id}/intermediate-titles/{titleId}/certificate-requests` | `MeIntermediateTitleCertificateController#request` |
| POST | `/me/refund-requests/preview` | `RefundPreviewController#previewOwnRefund` |
| POST | `/me/regular-certificates` | `MeRegularCertificateController#submit` |
| POST | `/me/section-enrollments` | `MeEnrollmentController#enroll` |
| POST | `/me/section-enrollments/{id}/change-section` | `MeEnrollmentController#changeMySection` |
| POST | `/me/section-enrollments/{id}/withdraw` | `MeEnrollmentController#withdraw` |
| POST | `/me/section-evaluation-configs/{sectionId}/submit` | `MeSectionEvaluationConfigController#submitForApproval` |
| POST | `/message-templates` | `MessageTemplateController#createMessageTemplate` |
| POST | `/message-templates/render-preview` | `MessageTemplateController#renderTemplatePreview` |
| POST | `/monthly-invoice-runs/manual-issuances` | `ManualMonthlyInvoiceIssuanceController#issueMonthlyInvoicesManually` |
| POST | `/monthly-invoice-runs/simulations` | `MonthlyInvoiceSimulationController#simulateMonthlyInvoices` |
| POST | `/monthly-invoice-runs/{monthlyRunId}/cancellation-previews` | `MonthlyRunCancellationController#preview` |
| POST | `/monthly-invoice-runs/{monthlyRunId}/cancellations` | `MonthlyRunCancellationController#cancel` |
| POST | `/monthly-invoice-runs/{monthlyRunId}/draft-invoices/discards` | `MonthlyInvoiceRunController#discardDraftInvoices` |
| POST | `/monthly-invoice-runs/{monthlyRunId}/items/{itemId}/retries` | `MonthlyInvoiceRunController#retryItem` |
| POST | `/news-items` | `NewsItemController#create` |
| POST | `/news-items/{id}/publish` | `NewsItemController#publish` |
| POST | `/news-items/{id}/withdraw` | `NewsItemController#withdraw` |
| POST | `/payment-config/qr` | `PaymentGatewayConfigController#uploadQr` |
| POST | `/payments/mp-webhook` | `MpWebhookController#webhook` |
| POST | `/payments/{paymentId}/approval-revocation` | `PaymentReversalController#revokeBankTransferApproval` |
| POST | `/payments/{paymentId}/approval-revocation/preview` | `PaymentReversalPreviewController#previewApprovalRevocation` |
| POST | `/payments/{paymentId}/chargebacks` | `PaymentReversalController#registerChargeback` |
| POST | `/payments/{paymentId}/chargebacks/preview` | `PaymentReversalPreviewController#previewChargebackRegistration` |
| POST | `/plan-transition-batches` | `PlanTransitionBatchController#create` |
| POST | `/plan-transition-batches/{id}/apply` | `PlanTransitionBatchController#apply` |
| POST | `/plan-transition-batches/{id}/approve` | `PlanTransitionBatchController#approve` |
| POST | `/plan-transition-batches/{id}/candidates/{candidateId}/apply` | `PlanTransitionBatchController#applyCandidate` |
| POST | `/plan-transition-batches/{id}/preview` | `PlanTransitionBatchController#generatePreview` |
| POST | `/plan-transition-batches/{id}/return` | `PlanTransitionBatchController#returnToReview` |
| POST | `/plan-transition-batches/{id}/submit` | `PlanTransitionBatchController#submit` |
| POST | `/platform/event-dead-letters/{publicationId}/replay` | `PlatformEventDeadLetterController#replayEventDeadLetter` |
| POST | `/platform/website/service-keys` | `PlatformServiceApiKeyController#issueServiceApiKey` |
| POST | `/preceptor-assignments` | `PreceptorAssignmentController#assign` |
| POST | `/preceptor-coverage/reassign` | `PreceptorCoverageController#reassign` |
| POST | `/preceptor-coverages` | `PreceptorReplacementController#create` |
| POST | `/preceptor-coverages/{id}/cancel` | `PreceptorReplacementController#cancel` |
| POST | `/preceptor-coverages/{id}/end` | `PreceptorReplacementController#end` |
| POST | `/price-versions/{priceVersionId}/cancellation` | `PriceController#cancelScheduledPriceVersion` |
| POST | `/prices/{priceId}/versions` | `PriceController#publishPriceVersion` |
| POST | `/prices/{priceId}/versions/impact` | `PriceController#getPriceChangeImpact` |
| POST | `/prices/{priceId}/versions/validation` | `PriceController#validatePriceChange` |
| POST | `/program-enrollments/{id}/advance-billing-year` | `ProgramEnrollmentController#advanceAcademicYear` |
| POST | `/program-enrollments/{id}/advance-enrollment-fee` | `AdvanceEnrollmentFeeController#requestForStudent` |
| POST | `/program-enrollments/{id}/cohort` | `ProgramEnrollmentCohortController#complete` |
| POST | `/program-enrollments/{id}/enrollment-fee-exemptions` | `EnrollmentFeeController#grant` |
| POST | `/program-enrollments/{id}/equivalences` | `SubjectEquivalenceController#record` |
| POST | `/program-enrollments/{id}/equivalences/{equivalenceId}/void` | `SubjectEquivalenceController#voidEquivalence` |
| POST | `/program-enrollments/{id}/intermediate-titles/{titleId}/certificate-requests` | `IntermediateTitleCertificateController#request` |
| POST | `/program-enrollments/{id}/payment-plan` | `PaymentPlanSelectionController#selectForProgram` |
| POST | `/program-enrollments/{id}/plan-change` | `SubjectEquivalenceController#changePlan` |
| POST | `/program-enrollments/{id}/section-enrollments` | `SubjectSectionEnrollmentController#enroll` |
| POST | `/program-enrollments/{id}/student-discounts` | `StudentDiscountController#grantForProgramEnrollment` |
| POST | `/program-enrollments/{id}/student-discounts/preview` | `StudentDiscountController#previewForProgramEnrollment` |
| POST | `/program-enrollments/{id}/withdraw` | `StaffEnrollmentChangeController#withdrawProgram` |
| POST | `/program-section-enrollments/{id}/reinstatement` | `ReinstatementController#reinstate` |
| POST | `/program-sections/{id}/activate` | `SubjectSectionController#reactivate` |
| POST | `/program-sections/{id}/attendance` | `AttendanceController#loadProgramSectionAttendance` |
| PATCH | `/program-sections/{id}/class-sessions/{date}` | `ClassBookController#updateProgramSectionClassSessionNotes` |
| POST | `/program-sections/{id}/class-sessions/{date}/cancel` | `AttendanceController#cancelProgramSectionClassSession` |
| POST | `/program-sections/{id}/closure/approve` | `CommissionClosureController#approveProgramSectionClosure` |
| POST | `/program-sections/{id}/closure/confirm` | `CommissionClosureController#confirmProgramSectionClosure` |
| POST | `/program-sections/{id}/closure/reopen` | `CommissionClosureController#reopenProgramSectionClosure` |
| POST | `/program-sections/{id}/deactivate` | `SubjectSectionController#deactivate` |
| POST | `/program-sections/{id}/grade-items/authorize` | `GradePublicationAuthorizationController#authorizeProgramSectionGradeItem` |
| POST | `/program-sections/{id}/grade-items/publish` | `GradePublicationController#publishProgramSectionGradeItem` |
| POST | `/program-sections/{id}/grade-items/return` | `GradePublicationAuthorizationController#returnProgramSectionGradeItem` |
| POST | `/program-sections/{id}/grade-items/submit` | `GradePublicationAuthorizationController#submitProgramSectionGradeItem` |
| POST | `/program-sections/{id}/instructors` | `SubjectSectionController#assignInstructor` |
| POST | `/program-subjects/{id}/activate` | `ProgramSubjectController#reactivate` |
| POST | `/program-subjects/{id}/corequisites` | `ProgramSubjectController#addCorequisite` |
| POST | `/program-subjects/{id}/deactivate` | `ProgramSubjectController#deactivate` |
| POST | `/program-subjects/{id}/prerequisites` | `ProgramSubjectController#addPrerequisite` |
| POST | `/program-subjects/{id}/prerequisites/bulk` | `ProgramSubjectPrerequisiteController#addInBulk` |
| POST | `/programs` | `ProgramController#create` |
| POST | `/programs/{id}/activate` | `ProgramController#reactivate` |
| POST | `/programs/{id}/curriculum-plans` | `CurriculumPlanController#create` |
| POST | `/programs/{id}/deactivate` | `ProgramController#deactivate` |
| POST | `/programs/{id}/elective-groups` | `ElectiveGroupController#assignToProgram` |
| POST | `/programs/{id}/payment-plan-options` | `PaymentPlanOptionController#createForProgram` |
| POST | `/programs/{id}/promotions` | `PromotionController#createForProgram` |
| POST | `/programs/{id}/subjects` | `ProgramSubjectController#addSubject` |
| POST | `/programs/{id}/year-billing-templates` | `ProgramYearBillingTemplateController#create` |
| POST | `/programs/{programId}/terms/{termId}/cohorts` | `ProgramCohortController#createProgramTermCohort` |
| POST | `/promotions/{id}/close` | `PromotionController#close` |
| POST | `/prospect-tasks/{taskId}/completion` | `ProspectActivityController#completeTask` |
| POST | `/prospects` | `ProspectController#createProspect` |
| POST | `/prospects/by-staff` | `ProspectStaffController#createProspectByStaff` |
| POST | `/prospects/{id}/applications` | `ProspectFunnelController#startApplication` |
| POST | `/prospects/{id}/confirm` | `ProspectController#confirm` |
| POST | `/prospects/{id}/contacts` | `ProspectActivityController#registerContact` |
| POST | `/prospects/{id}/documents` | `ProspectController#addDocument` |
| POST | `/prospects/{id}/follow-up/claim` | `ProspectActivityController#claim` |
| POST | `/prospects/{id}/send-verification` | `ProspectController#sendVerification` |
| POST | `/prospects/{id}/tasks` | `ProspectActivityController#createTask` |
| POST | `/public/monitoring/tunnel` | `SentryTunnelController#forwardEnvelope` |
| POST | `/public/unsubscribe/{token}` | `PublicUnsubscribeController#confirmUnsubscribe` |
| POST | `/refunds/{refundId}/completion` | `RefundController#completeRefund` |
| POST | `/refunds/{refundId}/failure` | `RefundController#failRefund` |
| POST | `/regular-certificate-requests/{id}/reject` | `RegularCertificateRequestController#reject` |
| POST | `/regular-certificates` | `RegularCertificateController#issue` |
| POST | `/regular-certificates/{id}/revoke` | `RegularCertificateController#revoke` |
| POST | `/roles` | `RoleController#create` |
| PATCH | `/roles/{code}` | `RoleController#update` |
| POST | `/roles/{code}/restore-base` | `RoleController#restoreBase` |
| POST | `/section-enrollments/{id}/change-section` | `StaffEnrollmentChangeController#changeSubjectSection` |
| POST | `/section-enrollments/{id}/grade-items` | `GradeItemController#loadProgramEnrollmentGrade` |
| POST | `/section-enrollments/{id}/withdraw` | `StaffEnrollmentChangeController#withdrawSubject` |
| POST | `/section-evaluation-configs/{sectionId}/approve` | `SectionEvaluationConfigController#approve` |
| POST | `/section-evaluation-configs/{sectionId}/reject` | `SectionEvaluationConfigController#reject` |
| POST | `/staff` | `StaffController#createStaff` |
| POST | `/staff/{id}/permissions` | `PersonPermissionController#grantPermission` |
| POST | `/staff/{id}/permissions/restore` | `PersonPermissionController#restorePermissions` |
| POST | `/staff/{id}/reactivate` | `StaffController#reactivate` |
| POST | `/staff/{id}/reset-password` | `StaffController#resetPassword` |
| POST | `/staff/{id}/withdraw` | `StaffController#withdraw` |
| POST | `/student-discounts/{id}/revocation` | `StudentDiscountController#revokeStudentDiscount` |
| POST | `/students/{id}/course-enrollments` | `CourseEnrollmentController#enroll` |
| POST | `/students/{id}/email-verification/resend` | `StudentEmailVerificationController#resend` |
| POST | `/students/{id}/program-enrollments` | `ProgramEnrollmentController#enroll` |
| POST | `/students/{id}/reactivate` | `StudentController#reactivate` |
| POST | `/students/{id}/reset-password` | `StudentController#resetPassword` |
| POST | `/students/{id}/withdraw` | `StudentController#withdraw` |
| POST | `/students/{studentId}/cash-payments/preview` | `StudentPaymentController#previewCashPayment` |
| POST | `/students/{studentId}/current-account/allocations` | `CurrentAccountAllocationController#allocateCredit` |
| POST | `/students/{studentId}/current-account/allocations/{allocationId}/undo` | `PaymentReversalController#undoAllocation` |
| POST | `/students/{studentId}/debt-block-exceptions` | `DebtBlockController#grantException` |
| POST | `/students/{studentId}/refund-requests/preview` | `RefundPreviewController#previewRefundOnBehalfOfStudent` |
| POST | `/subject-sections/{id}/modification-request` | `AcademicOfferingCycleController#requestSectionModification` |
| POST | `/subject-sections/{id}/modification-request/approve` | `AcademicOfferingCycleController#approveSectionModification` |
| POST | `/subject-sections/{id}/modification-request/preview` | `SectionModificationPreviewController#previewSectionModification` |
| POST | `/subject-sections/{id}/modification-request/reject` | `AcademicOfferingCycleController#rejectSectionModification` |
| POST | `/subject-sections/{sectionId}/announcements` | `AnnouncementController#createForSubjectSection` |
| POST | `/subject-sections/{sectionId}/audience-preview` | `AnnouncementController#previewForSubjectSection` |
| POST | `/subjects` | `SubjectController#create` |
| POST | `/subjects/evaluation-scheme-assignments` | `SubjectEvaluationSchemeAssignmentController#assign` |
| POST | `/subjects/evaluation-scheme-assignments/preview` | `SubjectEvaluationSchemeAssignmentController#preview` |
| POST | `/subjects/grading-rule-set-assignments` | `GradingRuleSetAssignmentController#assignToSubjects` |
| POST | `/subjects/grading-rule-set-assignments/preview` | `GradingRuleSetAssignmentController#previewSubjects` |
| POST | `/subjects/{id}/activate` | `SubjectController#reactivate` |
| POST | `/subjects/{id}/approve` | `SubjectController#approve` |
| POST | `/subjects/{id}/deactivate` | `SubjectController#deactivate` |
| POST | `/subjects/{id}/reject` | `SubjectController#reject` |
| POST | `/subjects/{id}/submit-for-approval` | `SubjectController#submitForApproval` |
| POST | `/subjects/{id}/syllabus/draft-from-current` | `SubjectSyllabusController#createDraftFromCurrent` |
| POST | `/subjects/{id}/syllabus/publish` | `SubjectSyllabusController#publish` |
| POST | `/terms` | `TermController#create` |
| POST | `/terms/{id}/activate` | `TermController#reactivate` |
| POST | `/terms/{id}/deactivate` | `TermController#deactivate` |
| POST | `/terms/{id}/enrollment/clear-override` | `TermController#removeOverride` |
| POST | `/terms/{id}/enrollment/close` | `TermController#closeEnrollment` |
| POST | `/terms/{id}/enrollment/open` | `TermController#openEnrollment` |
| POST | `/waitlists/{kind}/entries/{enrollmentId}/prioritize` | `WaitlistController#prioritize` |
| POST | `/waitlists/{kind}/entries/{enrollmentId}/promote` | `WaitlistController#promote` |
| POST | `/waitlists/{kind}/entries/{enrollmentId}/remove` | `WaitlistController#remove` |
| POST | `/year-billing-templates/{id}/cohorts` | `ProgramYearBillingTemplateController#createCohort` |
| PATCH | `/year-billing-templates/{id}/configuration` | `ProgramYearBillingTemplateController#updateConfiguration` |

