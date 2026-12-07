import { contractExample, contractPage } from '../visual/contractStub.js';

export const ARS = (amount) => ({ amount, currency: 'ARS', negative: false, zero: false });

const contractItems = (template, patches) => {
  const base = contractExample(template);
  const item = Array.isArray(base) ? base[0] : base;
  return patches.map((patch) => ({ ...item, ...patch }));
};

const STUDENT_PEOPLE = [
  { id: 1, nombre: 'Mateo', apellido: 'Fernández', dni: '39876543', email: 'mateo.fernandez@ejemplo.com' },
  { id: 2, nombre: 'Valentina', apellido: 'Suárez', dni: '40112233', email: 'valentina.suarez@ejemplo.com' },
  { id: 3, nombre: 'Camila', apellido: 'Rojas', dni: '42111222', email: 'camila.rojas@ejemplo.com' },
  { id: 4, nombre: 'Bruno', apellido: 'Díaz', dni: '30111333', email: 'bruno.diaz@ejemplo.com' },
  { id: 5, nombre: 'Carla', apellido: 'Ruiz', dni: '30111444', email: 'carla.ruiz@ejemplo.com' },
  { id: 6, nombre: 'Diego', apellido: 'Paz', dni: '30111555', email: 'diego.paz@ejemplo.com' },
];

const STAFF_PEOPLE = [
  { id: 71, nombre: 'Laura', apellido: 'Giménez', dni: '27888999', email: 'laura.gimenez@ejemplo.com', role: 'PRECEPTOR', status: 'ACTIVE' },
  { id: 72, nombre: 'Esteban', apellido: 'Staib', dni: '24555666', email: 'esteban.staib@ejemplo.com', role: 'DOCENTE', status: 'ACTIVE' },
  { id: 73, nombre: 'Marta', apellido: 'Vega', dni: '26777888', email: 'marta.vega@ejemplo.com', role: 'ADMINISTRATIVO', status: 'ACTIVE' },
];

const studentRows = STUDENT_PEOPLE.map((person, index) => ({
  ...person,
  status: 'ACTIVE',
  onboardingStatus: index === 1 ? 'PROSPECTO' : 'CONFIRMADO',
  emailVerified: true,
  attendanceRisk: index === 2 ? 'NEAR_LIMIT' : 'FREE',
  missingRequiredDocuments: [],
  personId: person.id + 100,
  username: person.email,
  registeredAt: '2026-03-02T10:00:00Z',
  withdrawnAt: null,
  withdrawalReason: null,
  hasAvatar: false,
}));

export const STUDENT_REGISTRY_PAGE = contractPage('/students', studentRows);

export const PROSPECTS_PAGE = contractPage('/prospects', [
  { id: 2, nombre: 'Valentina', apellido: 'Suárez', email: 'valentina.suarez@ejemplo.com', emailVerified: true, missingDocuments: ['ANALITICO_SECUNDARIO'], registeredAt: '2026-11-20T10:00:00Z', telefono: '3511234567' },
  { id: 7, nombre: 'Lucas', apellido: 'Ibarra', email: 'lucas.ibarra@ejemplo.com', emailVerified: false, missingDocuments: ['DNI_FRENTE', 'DNI_DORSO'], registeredAt: '2026-11-22T10:00:00Z', telefono: '3517654321' },
]);

export const CHANGE_REQUESTS = contractItems('/attendance/change-requests', [
  { id: 1, studentName: 'Mateo Fernández', subjectName: 'Enfermería Básica', sectionName: 'Comisión A', classDate: '2026-11-19', previousStatus: 'ABSENT', requestedStatus: 'PRESENT', status: 'PENDING', reason: 'Llegó a tiempo, el registro quedó sin marcar.', requestedByName: 'Laura Giménez', createdAt: '2026-11-24T10:00:00Z', revertible: false, revertedAt: null, revertedByName: null, revertReason: null, decidedAt: null, decidedByName: null, rejectionReason: null, revertibleUntil: null },
  { id: 2, studentName: 'Camila Rojas', subjectName: 'Enfermería Básica', sectionName: 'Comisión A', classDate: '2026-11-20', previousStatus: 'PRESENT', requestedStatus: 'LATE', status: 'PENDING', reason: 'Ingresó después de la lista.', requestedByName: 'Laura Giménez', createdAt: '2026-11-24T11:00:00Z', revertible: false, revertedAt: null, revertedByName: null, revertReason: null, decidedAt: null, decidedByName: null, rejectionReason: null, revertibleUntil: null },
]);

export const JUSTIFICATIONS_PAGE = {
  items: [
    { attendanceId: 91, studentName: 'Bruno Díaz', subjectName: 'Enfermería Básica', sectionName: 'Comisión A', classDate: '2026-11-18', reason: 'Turno médico', status: 'PENDING', attachmentUrl: null, decidedAt: null, rejectionReason: null },
    { attendanceId: 92, studentName: 'Carla Ruiz', subjectName: 'Enfermería Básica', sectionName: 'Comisión A', classDate: '2026-11-18', reason: 'Certificado de guardia', status: 'PENDING', attachmentUrl: null, decidedAt: null, rejectionReason: null },
  ],
  page: 0,
  size: 50,
  totalElements: 2,
  totalPages: 1,
};

export const WAITLISTS_PAGE = contractPage('/waitlists', [
  { id: 1, kind: 'PROGRAM_SECTION', name: 'Enfermería Básica · Comisión A', termName: '1.er cuatrimestre 2026', capacity: 30, occupied: 30, free: 0, waiting: 4, nextExpiry: '2026-12-10T00:00:00Z' },
  { id: 2, kind: 'COURSE', name: 'Primeros auxilios', termName: 'Verano 2027', capacity: 20, occupied: 18, free: 2, waiting: 0, nextExpiry: null },
]);

export const EVALUATION_SCHEMES = contractItems('/evaluation-schemes', [
  { id: 1, name: 'Promoción por parciales', aggregationMethod: 'AVERAGE', examCountExpected: 2, finalWeight: 0, hasFinal: false, inUse: true, minApprovalGrade: 4, minRegularGrade: 4, promotionMinGrade: 7, recoveryQuota: 1, notes: null },
  { id: 2, name: 'Régimen con examen final', aggregationMethod: 'AVERAGE', examCountExpected: 1, finalWeight: 60, hasFinal: true, inUse: false, minApprovalGrade: 4, minRegularGrade: 4, promotionMinGrade: 7, recoveryQuota: 1, notes: null },
]);

export const CATALOG_PROGRAMS = contractPage('/programs', [
  { id: 3, name: 'Tecnicatura en Enfermería', area: 'Salud', level: 'TECNICATURA', status: 'ACTIVE', visibleInCatalog: true, price: ARS('0'), enrollmentFeeAmount: ARS('0'), totalCreditsRequired: 42, totalYears: 3, teachingMode: 'PRESENCIAL', catalogPublishedAt: '2026-10-01T00:00:00Z' },
  { id: 4, name: 'Tecnicatura en Administración', area: 'Gestión', level: 'TECNICATURA', status: 'ACTIVE', visibleInCatalog: true, price: ARS('0'), enrollmentFeeAmount: ARS('0'), totalCreditsRequired: 40, totalYears: 3, teachingMode: 'PRESENCIAL', catalogPublishedAt: '2026-10-01T00:00:00Z' },
]);

export const CATALOG_COURSES = contractPage('/courses', [
  { id: 12, name: 'Primeros auxilios', area: 'Salud', status: 'ACTIVE', visibleInCatalog: true, price: ARS('85000'), durationHours: 20, registrationOpen: true, full: false, teachingMode: 'PRESENCIAL', schedule: 'Sábados 14:00 a 18:00', catalogPublishedAt: '2026-10-01T00:00:00Z' },
]);

export const INFORMATIVE_SESSIONS = contractPage('/informative-sessions', [
  { id: 1, title: 'Charla informativa: Tecnicatura en Enfermería', modality: 'PRESENCIAL', location: 'Sede central, aula 2', meetingUrl: null, scheduledAt: '2026-12-12T18:00:00', capacity: 40, registrationCount: 22, registeredByMe: false, status: 'SCHEDULED', relatedProgramId: 3 },
  { id: 2, title: 'Reunión informativa: Primeros auxilios', modality: 'VIRTUAL', location: null, meetingUrl: 'https://ejemplo.com/reunion', scheduledAt: '2026-12-15T19:00:00', capacity: 60, registrationCount: 31, registeredByMe: true, status: 'SCHEDULED', relatedProgramId: null },
]);

export const STAFF_DIRECTORY = contractPage('/staff', STAFF_PEOPLE.map((person) => ({ ...person, telefono: '3514445566', username: person.email })));

export const AUTHORIZATION_REQUESTS_PAGE = contractPage('/authorization-requests', [
  { id: 301, familyLabel: 'Facturación', operationLabel: 'Descuento', operationType: 'DISCOUNT', summary: 'Descuento por hermanos, 15 %', studentName: 'Mateo Fernández', requestedBy: 'Laura Giménez', requestedAt: '2026-11-24T10:00:00Z', status: 'PENDING', requiredRole: 'DIRECTOR', amount: ARS('12000'), expiresOn: '2026-12-10', decidedAt: null, resumeOutcome: null },
  { id: 302, familyLabel: 'Facturación', operationLabel: 'Beca', operationType: 'SCHOLARSHIP', summary: 'Beca de estudio, 50 %', studentName: 'Camila Rojas', requestedBy: 'Laura Giménez', requestedAt: '2026-11-25T10:00:00Z', status: 'PENDING', requiredRole: 'DIRECTOR', amount: ARS('0'), expiresOn: '2026-12-12', decidedAt: null, resumeOutcome: null },
]);

export const EXAM_BOARDS = contractItems('/exam-boards', [
  { id: 1, subjectName: 'Anatomía y Fisiología I', courseSubjectName: 'Tecnicatura en Enfermería', examDate: '2026-12-14T09:00:00', status: 'OPEN', classroom: 'Aula 3', tribunalInstructorIds: [71, 72], registrationStart: '2026-11-25T00:00:00', registrationEnd: '2026-12-10T00:00:00', tribunal: 'Laura Giménez y Esteban Staib', canceledAt: null, cancelReason: null, rescheduledFrom: null },
  { id: 2, subjectName: 'Enfermería Básica', courseSubjectName: 'Tecnicatura en Enfermería', examDate: '2026-12-16T09:00:00', status: 'OPEN', classroom: 'Aula 5', tribunalInstructorIds: [71], registrationStart: '2026-11-25T00:00:00', registrationEnd: '2026-12-12T00:00:00', tribunal: 'Laura Giménez y Esteban Staib', canceledAt: null, cancelReason: null, rescheduledFrom: null },
  { id: 3, subjectName: 'Psicología General', courseSubjectName: 'Tecnicatura en Enfermería', examDate: '2026-12-18T14:00:00', status: 'OPEN', classroom: 'Aula 3', tribunalInstructorIds: [72], registrationStart: '2026-11-25T00:00:00', registrationEnd: '2026-12-14T00:00:00', tribunal: 'Laura Giménez y Esteban Staib', canceledAt: null, cancelReason: null, rescheduledFrom: null },
]);

export const INSTRUCTORS = [
  { id: 71, name: 'Laura Giménez' },
  { id: 72, name: 'Esteban Staib' },
];

export const GRADUATION_REQUESTS = contractItems('/graduation-requests', [
  { id: 1, studentId: 1, studentName: 'Mateo Fernández', programName: 'Tecnicatura en Enfermería', status: 'PENDING', requestedAt: '2026-11-18T10:00:00', decidedAt: null, rejectionReason: null },
  { id: 2, studentId: 3, studentName: 'Camila Rojas', programName: 'Tecnicatura en Enfermería', status: 'PENDING', requestedAt: '2026-11-21T10:00:00', decidedAt: null, rejectionReason: null },
]);

export const REGULAR_CERTIFICATE_REQUESTS = contractItems('/regular-certificate-requests', [
  { id: 1, studentName: 'Valentina Suárez', programName: 'Tecnicatura en Enfermería', kind: 'PROGRAM', outcome: 'PENDING_STAFF', hasDebt: false, overdueInstallments: 0, totalDue: ARS('0'), requestedAt: '2026-11-22T10:00:00', channel: 'PORTAL', reasons: [], rejectionReason: null },
  { id: 2, studentName: 'Mateo Fernández', programName: 'Tecnicatura en Enfermería', kind: 'PROGRAM', outcome: 'PENDING_STAFF', hasDebt: false, overdueInstallments: 0, totalDue: ARS('0'), requestedAt: '2026-11-23T10:00:00', channel: 'PORTAL', reasons: [], rejectionReason: null },
]);

export const OWN_CERTIFICATES = contractItems('/me/certificates', [
  { id: 1, titleName: 'Tecnicatura en Enfermería', kind: 'PROGRAM', status: 'VALID', registryNumber: '2026-0148', graduationDate: '2026-07-18', issuedAt: '2026-08-02T10:00:00', revokedAt: null, downloadable: true, previewable: true },
]);

export const DATA_IMPORTS_PAGE = contractPage('/data-imports', [
  { id: 1, name: 'Carga inicial 2026 · Enfermería', status: 'COMMITTING', createdAt: '2026-11-10T09:00:00', validatedAt: '2026-11-10T10:00:00', committedAt: '2026-11-10T11:00:00', sealedAt: null, files: [], counters: {}, graduationsPendingReview: 0 },
  { id: 2, name: 'Carga inicial 2026 · Administración', status: 'VALIDATED', createdAt: '2026-11-12T09:00:00', validatedAt: '2026-11-12T10:00:00', committedAt: null, sealedAt: null, files: [], counters: {}, graduationsPendingReview: 0 },
]);

export const DATA_IMPORT_DETAIL = {
  ...contractExample('/data-imports/{id}'),
  id: 1,
  name: 'Carga inicial 2026 · Enfermería',
  status: 'VALIDATED',
  createdAt: '2026-11-10T09:00:00',
  validatedAt: '2026-11-10T10:00:00',
  committedAt: '2026-11-10T11:00:00',
  sealedAt: null,
  files: [],
  counters: {},
  graduationsPendingReview: 0,
};

export const ROLLBACK_PREVIEW = {
  canRollback: true,
  blockers: [],
  created: { students: 48, sections: 6, enrollments: 112 },
  retained: { payments: 0, certificates: 0 },
};

export const DIRECTOR_APPROVAL_REQUESTS = contractItems('/director-approval-requests', [
  { id: 1, studentName: 'Valentina Suárez', programName: 'Tecnicatura en Enfermería', subjectName: 'Anatomía y Fisiología I', type: 'ENROLLMENT_EXCEPTION', status: 'PENDING', requestedAt: '2026-11-24T10:00:00', justification: 'Cursó la materia en otra institución.', decidedAt: null, decisionNotes: null },
  { id: 2, studentName: 'Bruno Díaz', programName: 'Tecnicatura en Enfermería', subjectName: 'Enfermería Básica', type: 'ENROLLMENT_EXCEPTION', status: 'PENDING', requestedAt: '2026-11-25T10:00:00', justification: 'Cupo de recursada agotado.', decidedAt: null, decisionNotes: null },
]);

export const ELIGIBLE_GRADUATES = {
  ...contractExample('/graduation-certificates/eligible'),
  content: contractItems('/graduation-certificates/eligible', [
    { id: 1, enrollmentId: 41, studentId: 1, studentFullName: 'Mateo Fernández', documentNumber: '39876543', holderDocumentType: 'DNI', titleName: 'Técnico en Enfermería', kind: 'PROGRAM', status: 'ELIGIBLE', graduationDate: '2026-11-28' },
    { id: 2, enrollmentId: 43, studentId: 3, studentFullName: 'Camila Rojas', documentNumber: '42111222', holderDocumentType: 'DNI', titleName: 'Técnico en Enfermería', kind: 'PROGRAM', status: 'ELIGIBLE', graduationDate: '2026-11-28' },
  ]),
  totalElements: 2,
  numberOfElements: 2,
  empty: false,
};

export const CERTIFICATE_SIGNATORIES = {
  ...contractExample('/certificate-signatories'),
  content: contractItems('/certificate-signatories', [
    { id: 1, name: 'Laura Giménez', role: 'Secretaria académica', active: true },
    { id: 2, name: 'Esteban Staib', role: 'Director', active: true },
  ]),
  totalElements: 2,
  numberOfElements: 2,
  empty: false,
};

export const MESA_REGISTRATIONS = contractItems('/exam-boards/{id}/registrations', [
  { id: 1, enrollmentId: 11, studentName: 'Mateo Fernández', dni: '39876543', carrera: 'Tecnicatura en Enfermería', enrollmentKind: 'PROGRAM', attemptNumber: 1, priorCondition: 'REGULAR', finalExamEligibility: { eligible: true, reason: null }, finalScore: 8, minApprovalGrade: 4, result: 'PASSED', status: 'REGISTERED', gradeItemId: null },
  { id: 2, enrollmentId: 12, studentName: 'Camila Rojas', dni: '42111222', carrera: 'Tecnicatura en Enfermería', enrollmentKind: 'PROGRAM', attemptNumber: 1, priorCondition: 'REGULAR', finalExamEligibility: { eligible: true, reason: null }, finalScore: null, minApprovalGrade: 4, result: null, status: 'REGISTERED', gradeItemId: null },
]);
