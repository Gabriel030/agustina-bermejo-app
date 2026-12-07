import { contractExample, contractPage } from '../visual/contractStub.js';

const PERMISSION_CATALOG_MODULES = [
  {
    module: 'enrollment',
    permissions: [
      { code: 'ENROLLMENT_CREATE', description: 'Inscribir alumnos', directorIrrevocable: false, fixedToDirector: false, sensitive: false },
      { code: 'ENROLLMENT_WITHDRAW', description: 'Dar de baja inscripciones', directorIrrevocable: false, fixedToDirector: false, sensitive: true },
    ],
  },
  {
    module: 'attendance',
    permissions: [{ code: 'ATTENDANCE_RECORD', description: 'Tomar asistencia', directorIrrevocable: false, fixedToDirector: false, sensitive: false }],
  },
  {
    module: 'graduation',
    permissions: [
      { code: 'GRADUATION_VERIFY', description: 'Verificar egresos', directorIrrevocable: false, fixedToDirector: false, sensitive: false },
      { code: 'GRADUATION_APPROVE', description: 'Aprobar egresos', directorIrrevocable: true, fixedToDirector: true, sensitive: true },
    ],
  },
  {
    module: 'audit',
    permissions: [{ code: 'AUDIT_READ', description: 'Consultar la auditoría', directorIrrevocable: true, fixedToDirector: true, sensitive: false }],
  },
];

const PERMISSION_GRID_ROLES = [
  { role: 'DIRECTOR', permissionCodes: ['ENROLLMENT_CREATE', 'ENROLLMENT_WITHDRAW', 'ATTENDANCE_RECORD', 'GRADUATION_VERIFY', 'GRADUATION_APPROVE', 'AUDIT_READ'] },
  { role: 'SUBDIRECTOR', permissionCodes: ['ENROLLMENT_CREATE', 'ATTENDANCE_RECORD', 'GRADUATION_VERIFY', 'GRADUATION_APPROVE'] },
  { role: 'ADMINISTRATIVO', permissionCodes: ['ENROLLMENT_CREATE', 'GRADUATION_VERIFY'] },
  { role: 'PRECEPTOR', permissionCodes: ['ENROLLMENT_CREATE', 'ATTENDANCE_RECORD'] },
  { role: 'DOCENTE', permissionCodes: ['ATTENDANCE_RECORD'] },
];

const PERMISSION_MODES_BY_MODULE = {
  enrollment: 'ENFORCE',
  attendance: 'ENFORCE',
  graduation: 'SHADOW',
  audit: 'LEGACY',
};

export const PERMISSION_CATALOG = { modules: PERMISSION_CATALOG_MODULES };

export const PERMISSION_GRID = {
  editable: true,
  roles: PERMISSION_GRID_ROLES,
  modes: PERMISSION_CATALOG_MODULES.flatMap(({ module }) =>
    PERMISSION_GRID_ROLES.map(({ role }) => ({ module, role, mode: PERMISSION_MODES_BY_MODULE[module] })),
  ),
};

export const PERMISSION_DISCREPANCIES_SUMMARY = {
  modules: PERMISSION_CATALOG_MODULES.map(({ module }) => ({ module, count: module === 'graduation' ? 2 : 0 })),
};

export const STUDENT_RECORD = {
  ...contractExample('/students/{id}'),
  id: 9,
  personId: 109,
  nombre: 'Mateo',
  apellido: 'Fernández',
  dni: '39876543',
  legajo: '1042',
  email: 'mateo.fernandez@ejemplo.com',
  emailVerified: true,
  emailEditable: true,
  onboardingStatus: 'CONFIRMADO',
  status: 'ACTIVE',
  registeredAt: '2026-03-02T10:00:00Z',
  withdrawnAt: null,
  minor: false,
  username: 'mateo.fernandez@ejemplo.com',
};

export const STUDENT_PROGRAM_ENROLLMENTS = [
  { id: 41, studentId: 9, programId: 3, programName: 'Tecnicatura en Enfermería', status: 'ACTIVE', enrollmentDate: '2026-03-02', completionDate: null },
];

export const STUDENT_SECTION_ENROLLMENTS = [
  {
    id: 301,
    programEnrollmentId: 41,
    sectionId: 5,
    sectionName: 'Comisión A',
    subjectId: 11,
    subjectCode: 'ENF-101',
    subjectName: 'Enfermería Básica',
    curricularYear: 1,
    curricularTerm: 'FIRST',
    schedule: 'Lunes y miércoles 18:00 a 21:00',
    instructorTitular: 'Laura Giménez',
    instructorAdjunto: 'Esteban Staib',
    status: 'ENROLLED',
    attemptNumber: 1,
    enrolledAt: '2026-03-02T10:00:00Z',
    droppedAt: null,
    finalGradeType: null,
    finalScore: null,
    finalExamEligibility: null,
  },
];

export const EXAM_BOARD_REGISTRATIONS = [
  {
    id: 1,
    enrollmentId: 41,
    status: 'REGISTERED',
    score: null,
    examBoard: {
      id: 1,
      subjectId: 11,
      subjectName: 'Anatomía y Fisiología I',
      courseSubjectId: 21,
      courseSubjectName: 'Tecnicatura en Enfermería',
      termId: 7,
      examDate: '2026-12-14T09:00:00',
      registrationStart: '2026-11-25T00:00:00',
      registrationEnd: '2026-12-10T00:00:00',
      status: 'OPEN',
      classroom: 'Aula 3',
      tribunal: [],
      tribunalInstructorIds: [71, 72],
      canceledAt: null,
      cancelReason: null,
      rescheduledFrom: null,
    },
  },
];

const procedureEligibility = (type) => ({ type, eligible: true, enrollmentId: 41, reasons: [], summary: null });

export const PROCEDURE_ELIGIBILITY_BY_TYPE = {
  '/me/procedures/REGULAR_STUDENT_CERTIFICATE/eligibility': procedureEligibility('REGULAR_STUDENT_CERTIFICATE'),
  '/me/procedures/APPROVED_SUBJECTS_CERTIFICATE/eligibility': procedureEligibility('APPROVED_SUBJECTS_CERTIFICATE'),
  '/me/procedures/EXAM_REGISTRATION_CERTIFICATE/eligibility': procedureEligibility('EXAM_REGISTRATION_CERTIFICATE'),
  '/me/procedures/EXAM_CERTIFICATE/eligibility': procedureEligibility('EXAM_CERTIFICATE'),
};

export const REGULAR_CERTIFICATE_ELIGIBILITY = {
  kind: 'PROGRAM',
  enrollmentId: 41,
  regular: true,
  institutionallyRegular: true,
  attendanceControlled: false,
  billingMode: 'COMPLETE',
  paymentStanding: 'VERIFIED',
  reasons: [],
};

export const AUDIENCE_SEGMENTS = [
  { key: 'ALL', label: 'Todos los alumnos', count: 40, instanceCount: null, needsInstances: false, needsThreshold: false },
  { key: 'MUST_TAKE_FINAL', label: 'Deben rendir final', count: 6, instanceCount: null, needsInstances: false, needsThreshold: false },
];

export const AUDIENCE_PREVIEW = {
  count: 6,
  hasUngradedInstances: false,
  label: 'Deben rendir final',
  students: [],
  totalInSection: 40,
};

const CERTIFICATE_TEMPLATE_CONTENT = {
  instituteName: 'Instituto Ejemplo',
  title: 'Técnico en Enfermería',
  introText: 'Certifica que el/la estudiante ha completado el plan de estudios.',
  dictationText: 'Se expide el presente a solicitud del interesado.',
  approvalText: 'Aprobado por Resolución 123/2026.',
  footerLegend: 'Documento de ejemplo.',
  qrLabel: 'Verificar',
  logoImageId: 1,
  signatory1Id: 1,
  signatory2Id: 2,
  firstSigner: null,
  secondSigner: null,
};

export const CERTIFICATE_TEMPLATE_PROGRAM = {
  kind: 'PROGRAM',
  hasUnpublishedChanges: true,
  published: { id: 1, versionNumber: 1, basedOnVersionNumber: null, status: 'PUBLISHED', publishedAt: '2026-10-01T10:00:00Z', publishedBy: 'Marta Vega', updatedAt: '2026-10-01T10:00:00Z', content: CERTIFICATE_TEMPLATE_CONTENT },
  draft: { id: 2, versionNumber: 2, basedOnVersionNumber: 1, status: 'DRAFT', publishedAt: null, publishedBy: null, updatedAt: '2026-11-24T10:00:00Z', content: { ...CERTIFICATE_TEMPLATE_CONTENT, introText: 'Certifica que el/la estudiante aprobó el plan de estudios.' } },
};

export const GRADUATION_ELIGIBILITY = {
  programEnrollmentId: 41,
  programName: 'Tecnicatura en Enfermería',
  eligible: true,
  graduated: false,
  accumulatedCredits: 42,
  requiredCredits: 42,
  pendingMandatorySubjects: [],
  unfulfilledElectiveGroups: [],
  request: null,
};

const GRADUATION_REQUESTS_BY_STATUS = {
  REQUESTED: [
    { id: 1, studentId: 9, studentName: 'Mateo Fernández', programEnrollmentId: 41, programName: 'Tecnicatura en Enfermería', status: 'REQUESTED', requestedAt: '2026-11-18T10:00:00', decidedAt: null, rejectionReason: null },
    { id: 2, studentId: 3, studentName: 'Camila Rojas', programEnrollmentId: 43, programName: 'Tecnicatura en Enfermería', status: 'REQUESTED', requestedAt: '2026-11-21T10:00:00', decidedAt: null, rejectionReason: null },
  ],
};

export const GRADUATION_REQUESTS_QUEUE = (url) => GRADUATION_REQUESTS_BY_STATUS[url.searchParams.get('status')] ?? [];

export const HOLIDAYS_2026 = [
  { id: 1, date: '2026-12-08', name: 'Inmaculada Concepción', type: 'NATIONAL', scope: 'BOTH', description: '', attendanceAffectedDates: [], affected: [] },
  { id: 2, date: '2026-12-24', name: 'Día no laborable', type: 'NON_WORKING_DAY', scope: 'CLASSES', description: 'Cierre del ciclo', attendanceAffectedDates: [], affected: [] },
  { id: 3, date: '2026-12-25', name: 'Navidad', type: 'NATIONAL', scope: 'BOTH', description: '', attendanceAffectedDates: [], affected: [] },
];

export const HOLIDAYS_BY_YEAR = (url) => (url.searchParams.get('year') === '2026' ? HOLIDAYS_2026 : []);

export const TERMS = contractPage('/terms', [
  { id: 7, year: 2026, type: 'FIRST_SEMESTER', description: '1.er cuatrimestre 2026', status: 'ACTIVE', startDate: '2026-03-02', endDate: '2026-07-10', enrollmentStart: '2026-01-20', enrollmentEnd: '2026-02-27', enrollmentOpen: false, enrollmentOverride: null },
  { id: 8, year: 2026, type: 'SECOND_SEMESTER', description: '2.º cuatrimestre 2026', status: 'ACTIVE', startDate: '2026-08-03', endDate: '2026-12-04', enrollmentStart: '2026-07-13', enrollmentEnd: '2026-08-07', enrollmentOpen: true, enrollmentOverride: 'OPEN' },
]);

const academicOfferingCycle = (overrides) => ({
  courseId: null,
  courseName: null,
  createdAt: '2026-11-20T10:00:00Z',
  createdByName: 'Laura Giménez',
  decidedAt: null,
  decidedByName: null,
  rejectionReason: null,
  programId: 3,
  programName: 'Tecnicatura en Enfermería',
  sectionCount: 6,
  submittedAt: '2026-11-24T10:00:00Z',
  submittedByName: 'Laura Giménez',
  termName: '1.er cuatrimestre 2027',
  termId: 9,
  ...overrides,
});

export const CYCLES_PENDING_APPROVAL = contractPage('/academic-offering-cycles', [
  academicOfferingCycle({ id: 15, status: 'PENDING_APPROVAL' }),
  academicOfferingCycle({ id: 16, status: 'PENDING_APPROVAL', programId: null, programName: null, courseId: 12, courseName: 'Primeros auxilios', sectionCount: 2, termName: 'Verano 2027', termId: 10 }),
]);

export const CYCLES_APPROVED = contractPage('/academic-offering-cycles', [
  academicOfferingCycle({ id: 14, status: 'APPROVED', decidedAt: '2026-11-26T10:00:00Z', decidedByName: 'Ana Pérez' }),
]);

export const BROADCASTS_PAGE = contractPage('/broadcasts', [
  { id: 7, name: 'Recordatorio de cuotas de diciembre', category: 'INSTITUTIONAL', channel: 'EMAIL', status: 'COMPLETED', createdAt: '2026-11-20T10:00:00Z', createdByName: 'Laura Giménez', confirmedAt: '2026-11-20T11:00:00Z', confirmedByName: 'Laura Giménez', recipientCounts: {} },
  { id: 8, name: 'Inicio de cursada 2027', category: 'INSTITUTIONAL', channel: 'WHATSAPP_LINK', status: 'DRAFT', createdAt: '2026-11-25T10:00:00Z', createdByName: 'Marta Vega', confirmedAt: null, confirmedByName: null, recipientCounts: {} },
]);

export const INVITATION_WAVES_PAGE = contractPage('/invitation-waves', [
  { id: 1, name: 'Oleada 1 · Ingresantes 2027', status: 'RUNNING', batchSize: 50, dailyCap: 200, intervalMinutes: 60, eligibleCount: 180, invitableCount: 160, excludedTotal: 20, excludedByReason: {}, queuedTotal: 90, sentTotal: 60, activatedTotal: 12, failedTotal: 0, createdAt: '2026-11-20T10:00:00Z', createdByPersonId: 71, importBatchId: null, importBatchName: null, startedAt: '2026-11-21T09:00:00Z', completedAt: null, cancelledAt: null, cancelledByPersonId: null, pausedAt: null, pausedByPersonId: null, nextRunAt: '2026-11-25T16:00:00Z', resumedAt: null, resumedByPersonId: null, startedByPersonId: 71 },
  { id: 2, name: 'Oleada 2 · Lista de espera', status: 'DRAFT', batchSize: 50, dailyCap: 200, intervalMinutes: 60, eligibleCount: 40, invitableCount: 40, excludedTotal: 0, excludedByReason: {}, queuedTotal: 0, sentTotal: 0, activatedTotal: 0, failedTotal: 0, createdAt: '2026-11-24T10:00:00Z', createdByPersonId: 71, importBatchId: null, importBatchName: null, startedAt: null, completedAt: null, cancelledAt: null, cancelledByPersonId: null, pausedAt: null, pausedByPersonId: null, nextRunAt: null, resumedAt: null, resumedByPersonId: null, startedByPersonId: null },
]);

export const AUDIT_LOG_PAGE = {
  items: [
    { id: 1, occurredAt: '2026-11-24T10:12:00Z', actorName: 'Laura Giménez', actorPersonId: 71, actorRole: 'PRECEPTOR', action: 'ENROLLMENT_WITHDRAWN', entityType: 'ENROLLMENT', entityId: 41, beforeValue: 'ACTIVE', afterValue: 'WITHDRAWN', reason: 'Baja a pedido del alumno' },
    { id: 2, occurredAt: '2026-11-24T11:40:00Z', actorName: 'Marta Vega', actorPersonId: 73, actorRole: 'ADMINISTRATIVO', action: 'GRADUATION_VERIFIED', entityType: 'GRADUATION_REQUEST', entityId: 1, beforeValue: 'REQUESTED', afterValue: 'ADMIN_VERIFIED', reason: 'Documentación completa' },
  ],
  page: 0,
  size: 20,
  totalElements: 2,
};

export const BACKUPS_STATUS = {
  state: 'OK',
  generatedAt: '2026-11-25T12:00:00Z',
  alerts: [],
  disk: { path: '/var/backups/agustina', freeBytes: 180000000000, totalBytes: 250000000000 },
  lastRestoreTest: { ranAt: '2026-11-24T03:00:00Z', result: 'PASSED', failureCode: null },
  summary: { consecutiveFailures: 0, hoursSinceLastCompleteBackup: 3, lastCompleteBackupAt: '2026-11-25T09:00:00Z', potentialLossHours: 3, targetRpoHours: 24 },
  tiers: [
    { tier: 'INTRADAY', label: 'Cada 6 horas', takenAt: '2026-11-25T12:00:00Z', dumpSizeBytes: 52000000, filesSizeBytes: 8000000, fileNames: ['intraday-1.dump'], kept: 4, verification: 'VERIFIED' },
    { tier: 'DAILY', label: 'Diario', takenAt: '2026-11-25T03:00:00Z', dumpSizeBytes: 52000000, filesSizeBytes: 8000000, fileNames: ['daily-1.dump'], kept: 14, verification: 'VERIFIED' },
    { tier: 'WEEKLY', label: 'Semanal', takenAt: '2026-11-22T03:00:00Z', dumpSizeBytes: 51000000, filesSizeBytes: 8000000, fileNames: ['weekly-1.dump'], kept: 8, verification: 'VERIFIED' },
  ],
};

export const PLATFORM_FEATURES = contractPage('/platform/features', [
  { code: 'BILLING', enabled: true, mode: 'FULL', lastReason: 'Activado en la puesta en marcha', updatedAt: '2026-11-01T10:00:00Z', version: 3 },
  { code: 'FISCAL_INVOICING', enabled: false, mode: 'OFF', lastReason: 'Pendiente de habilitación', updatedAt: '2026-11-02T10:00:00Z', version: 1 },
  { code: 'ANALYTICS', enabled: true, mode: 'MIRROR', lastReason: 'Prueba en modo espejo', updatedAt: '2026-11-10T10:00:00Z', version: 2 },
]);

export const PROGRAM_RECORD = {
  ...contractExample('/programs/{id}'),
  id: 9,
  name: 'Tecnicatura en Enfermería',
  area: 'Salud',
  level: 'TECNICATURA',
  status: 'ACTIVE',
  totalYears: 3,
  totalCreditsRequired: 42,
  teachingMode: 'PRESENCIAL',
  visibleInCatalog: true,
  graduationProfile: 'Técnico en Enfermería con formación para el cuidado de personas en distintos niveles de atención.',
};

export const COHORTS = [
  { id: 1, label: 'Cohorte 2027', intake: 'Primer cuatrimestre', planName: 'Plan 2026', admissionStart: '2026-11-01', admissionEnd: '2026-12-15', cursadaStart: '2027-03-01', responsiblePreceptors: ['Laura Giménez'], status: 'DRAFT' },
  { id: 2, label: 'Cohorte 2026', intake: 'Primer cuatrimestre', planName: 'Plan 2024', admissionStart: '2025-11-01', admissionEnd: '2025-12-15', cursadaStart: '2026-03-02', responsiblePreceptors: ['Laura Giménez'], status: 'OPEN' },
];

export const CURRICULUM_PLANS = [
  { id: 1, programId: 9, name: 'Plan 2026', versionNumber: 2, status: 'DRAFT', locked: false, validFrom: '2026-11-01', validUntil: null, totalCreditsRequired: 42, totalYears: 3, totalHoursRequired: 1200, subjectCount: 18, enrolledStudentCount: 0, graduationDeadline: null },
  { id: 2, programId: 9, name: 'Plan 2024', versionNumber: 1, status: 'ACTIVE', locked: true, validFrom: '2024-03-01', validUntil: null, totalCreditsRequired: 40, totalYears: 3, totalHoursRequired: 1150, subjectCount: 17, enrolledStudentCount: 96, graduationDeadline: null },
];

export const SUBJECTS_PAGE = contractPage('/subjects', [
  { id: 11, code: 'ENF-101', name: 'Enfermería Básica', description: null, gradeMode: 'NUMERIC', status: 'ACTIVE', weeklyHours: 4, weeklyHoursLab: null, maxFinalExamAttempts: 3, rejectionReason: null },
  { id: 12, code: 'ANA-102', name: 'Anatomía y Fisiología I', description: null, gradeMode: 'NUMERIC', status: 'ACTIVE', weeklyHours: 3, weeklyHoursLab: 1, maxFinalExamAttempts: 3, rejectionReason: null },
]);

export const EMAIL_CHANGE_PREVIEW = {
  currentEmailMasked: 'm***@ejemplo.com',
  newEmailMasked: 'm***@ejemplo-nuevo.com',
  requestedAt: '2026-11-25T14:00:00Z',
  expiresAt: '2026-11-26T14:00:00Z',
  requestedByRole: 'ALUMNO',
};
