import screenPermissionCodes from '@/test/mocks/screenPermissionCodes.json';
import { menuPermissionCodes } from '@/test/mocks/rolePermissions';
import { preceptorCoverageHandlers } from '@/test/mocks/preceptorCoverageHandlers';
import { examBoardTribunalHandlers } from '@/test/mocks/examBoardTribunalHandlers';
import { gradeRoundingHandlers } from '@/test/mocks/gradeRoundingHandlers';
import { http, HttpResponse } from 'msw';
import { assignmentResponseFixture } from '@/test/fixtures/subjectEvaluationAssignment';
import { studentFixture } from '@/test/fixtures/students';
import { feeSimulationFixture } from '@/test/fixtures/feeSimulation';
import { annualTerms, auditedAnnualTerms } from '@/test/fixtures/annualTerms';
import { backupStatusForPlatformAdmin } from '@/test/fixtures/backupStatus';
import {
  certificateTemplate,
  certificateTemplateImage,
  certificateTemplateVersion,
  eligibleGraduate,
  graduationCertificateBatch,
  graduationCertificateDetail,
  graduationCertificateReview,
  graduationCertificateSummary,
  ownGraduationCertificate,
  springPage,
} from '@/test/fixtures/certificates';
import { sectionEnrollment } from '@/test/fixtures/studentHome';
import { signatoryDetail, signatoryList } from '@/test/fixtures/signatories';
import { contractObject } from '@/test/fixtures/fromContract';
import { constanciasHandlers } from '@/test/mocks/constanciasHandlers';
import { onboardingHandlers } from '@/test/mocks/onboardingHandlers';
import { billingRecipientHandlers } from '@/test/mocks/billingRecipientHandlers';
import { feedbackHandlers } from '@/test/mocks/feedbackHandlers';
import { prerequisiteAuditHandlers } from '@/test/mocks/prerequisiteAuditHandlers';
import { platformFeedbackHandlers } from '@/test/mocks/platformFeedbackHandlers';
import { platformInstanceReportHandlers } from '@/test/mocks/platformInstanceReportHandlers';
import { releaseNotesHandlers } from '@/test/mocks/releaseNotesHandlers';
import { reportHandlers } from '@/test/mocks/reportHandlers';
import { subjectEquivalenceHandlers } from '@/test/mocks/subjectEquivalenceHandlers';
import { termClosureHandlers } from '@/test/mocks/termClosureHandlers';
import { invitationWaveHandlers } from '@/test/mocks/invitationWaveHandlers';
import { informativeSessionHandlers } from '@/test/mocks/informativeSessionHandlers';
import { newsItemHandlers } from '@/test/mocks/newsItemHandlers';
import { examBoardRegistrationEligibilityHandlers } from '@/test/mocks/examBoardRegistrationEligibilityHandlers';
import { examRightHandlers } from '@/test/mocks/examRightHandlers';
import { forecastHandlers } from '@/test/mocks/forecastHandlers';
import { annualUpfrontConfigurationHandlers } from '@/test/mocks/annualUpfrontConfigurationHandlers';
import { campaignHandlers } from '@/test/mocks/campaignHandlers';
import { accountStatementHandlers } from '@/test/mocks/accountStatementHandlers';
import { recipientsPageResponse } from '@/test/mocks/announcementRecipientsHandler';

import { staffMember, staffRoleChangeImpact } from '@/test/fixtures/staffRoleChange';
import { customRole, permissionCatalog, permissionGrid, roleCatalog } from '@/test/fixtures/permissions';
import { gradingRuleSetHandlers } from '@/test/mocks/gradingRuleSetHandlers';
import { syllabusHandlers } from '@/test/mocks/syllabusHandlers';

const API = 'http://localhost:8080';

const graduationProjection = (programEnrollmentId) => ({
  programEnrollmentId,
  status: 'PROJECTED',
  estimatedPeriods: 8,
  range: { minPeriods: 6, maxPeriods: 8 },
  estimatedGraduationYear: 2030,
  periodUnit: 'SEMESTER',
  method: 'HISTORICAL_PACE_WITH_PREREQUISITES',
  confidence: 'MEDIUM',
  basis: {
    remainingCredits: 66,
    remainingMandatorySubjects: 16,
    remainingElectiveSubjects: 2,
    creditsPerPeriod: 9.0,
    creditsPerPeriodSource: 'STUDENT_HISTORY',
    closedPeriods: 6,
    criticalPathPeriods: 5,
  },
  assumptions: [{ code: 'PACE_CONSTANT', message: 'Se asume que mantenés el ritmo de créditos por cuatrimestre.' }],
  warnings: [],
  reasons: [],
});

const curriculumProgress = (programEnrollmentId) => ({
  programEnrollmentId,
  programName: 'Tecnicatura de prueba',
  summary: {
    usesCredits: true,
    completionPercent: 66.67,
    accumulatedCredits: 6,
    requiredCredits: 9,
    remainingCredits: 3,
    mandatoryTotal: 3,
    mandatoryApproved: 2,
    counts: { approved: 2, inProgress: 0, regularPendingFinal: 0, failed: 0, available: 0, blocked: 1 },
    electiveGroups: [],
    approvedByEquivalence: 1,
    creditsByEquivalence: 3,
    averageScore: 8,
    accumulatedCreditsByCoursework: 3,
  },
  subjects: [
    {
      programSubjectId: 1,
      subjectId: 10,
      subjectCode: 'MAT101',
      subjectName: 'Matemática I',
      credits: 3,
      curricularYear: 1,
      curricularTerm: 'FIRST',
      category: 'MANDATORY',
      electiveGroupId: null,
      state: 'APPROVED',
      finalScore: 8,
      attempts: 1,
      blockedBy: [],
      prerequisites: [],
      currentEnrollmentId: null,
      corequisites: [],
      approvalSource: 'COURSEWORK',
      equivalence: null,
      prerequisitesWaived: false,
    },
    {
      programSubjectId: 2,
      subjectId: 11,
      subjectCode: 'MAT102',
      subjectName: 'Matemática II',
      credits: 3,
      curricularYear: 1,
      curricularTerm: 'SECOND',
      category: 'MANDATORY',
      electiveGroupId: null,
      state: 'BLOCKED',
      finalScore: null,
      attempts: 0,
      blockedBy: [
        { subjectId: 12, subjectCode: 'MAT100', subjectName: 'Álgebra', requirementType: 'APPROVED', standing: 'NOT_TAKEN', minGrade: null, approvedScore: null },
      ],
      prerequisites: [
        { subjectId: 12, subjectCode: 'MAT100', subjectName: 'Álgebra', requirementType: 'APPROVED', standing: 'NOT_TAKEN', minGrade: null, approvedScore: null },
      ],
      currentEnrollmentId: null,
      corequisites: [],
      approvalSource: null,
      equivalence: null,
      prerequisitesWaived: false,
    },
    {
      programSubjectId: 3,
      subjectId: 13,
      subjectCode: 'FIS101',
      subjectName: 'Física I',
      credits: 3,
      curricularYear: 2,
      curricularTerm: 'FIRST',
      category: 'MANDATORY',
      electiveGroupId: null,
      state: 'APPROVED',
      finalScore: null,
      attempts: 0,
      blockedBy: [],
      prerequisites: [],
      currentEnrollmentId: null,
      corequisites: [],
      approvalSource: 'EQUIVALENCE',
      equivalence: {
        id: 7,
        originInstitution: 'Universidad de origen',
        originSubjectName: 'Física General',
        originScore: null,
        recognizedOn: '2026-03-01',
        resolutionNumber: 'RES-2026-14',
      },
      prerequisitesWaived: true,
    },
  ],
  warnings: [],
});

const pdfResponse = () =>
  new HttpResponse(new Uint8Array([0x25, 0x50, 0x44, 0x46]), { headers: { 'Content-Type': 'application/pdf' } });
const pngResponse = () =>
  new HttpResponse(new Uint8Array([0x89, 0x50, 0x4e, 0x47]), { headers: { 'Content-Type': 'image/png' } });
const draftVersion = () =>
  certificateTemplateVersion({ id: 2, versionNumber: 4, status: 'DRAFT', basedOnVersionNumber: 3, publishedAt: null, publishedBy: null });

export const personResponse = (overrides = {}) => ({
  id: 1,
  nombre: 'Prueba',
  apellido: 'Login',
  email: 'prueba@example.com',
  dni: '30111222',
  documentType: 'DNI',
  legajo: 'L-0001',
  sexo: 'F',
  telefono: '1155550000',
  street: 'Calle Falsa',
  number: '123',
  floor: '',
  city: 'Buenos Aires',
  state: 'Buenos Aires',
  country: 'Argentina',
  postalCode: '1000',
  hasAvatar: false,
  roles: ['PRECEPTOR'],
  ...overrides,
});

export const curriculumProgressHandlers = [
  http.get(`${API}/me/program-enrollments/:id/progress/subjects`, ({ params }) =>
    HttpResponse.json(curriculumProgress(Number(params.id))),
  ),
  http.get(`${API}/me/program-enrollments/:id/progress/projection`, ({ params }) =>
    HttpResponse.json(graduationProjection(Number(params.id))),
  ),
];

/*
 * Handlers "felices" por default — cada test sobreescribe con server.use(...)
 * el caso puntual que quiere probar (401, 429, etc.), ver
 * docs/context/testing.md. Las respuestas de error del backend real no llevan
 * body (ver docs/context/backend.md) — acá se replica ese contrato a propósito.
 */
export const handlers = [
  http.get(`${API}/institution/branding`, () => HttpResponse.json({ light: false, dark: false, icon: false, version: 0 })),
  http.get(`${API}/director-approval-requests`, () => HttpResponse.json([])),
  http.get(`${API}/authorization-requests`, () => HttpResponse.json({ items: [], totalElements: 0, page: 0, size: 1 })),
  http.post(`${API}/me/avatar`, () => new HttpResponse(null, { status: 204 })),
  http.delete(`${API}/me/avatar`, () => new HttpResponse(null, { status: 204 })),
  http.get(`${API}/me/people-search-access`, () => HttpResponse.json({ students: true, prospects: true, staff: true })),
  http.get(`${API}/me/mfa`, () => HttpResponse.json({ available: true, required: false, enabled: false, remainingRecoveryCodes: 0, totalRecoveryCodes: 0 })),
  http.get(`${API}/auth/passkey/availability`, () => HttpResponse.json({ available: false })),
  http.get(`${API}/me/passkeys`, () => HttpResponse.json({ requireMfaCode: false, mfaEnabled: false, mfaRequiredByRole: false, expiresAt: null, items: [] })),
  http.get(`${API}/staff/:id/passkeys`, () => HttpResponse.json({ items: [] })),
  http.delete(`${API}/staff/:id/passkeys`, () => new HttpResponse(null, { status: 204 })),
  http.get(`${API}/students/:id/passkeys`, () => HttpResponse.json({ items: [] })),
  http.delete(`${API}/students/:id/passkeys`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/auth/lock`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/auth/unlock`, () => HttpResponse.json({ accessToken: 'unlocked-token', expiresIn: 900, relockEnabled: true })),
  http.post(`${API}/auth/passkey/login/options`, () => new HttpResponse(null, { status: 404 })),
  http.post(`${API}/auth/passkey/login/verify`, () => new HttpResponse(null, { status: 404 })),
  http.get(`${API}/people/search`, () =>
    HttpResponse.json({
      students: { items: [], total: 0 },
      prospects: { items: [], total: 0 },
      staff: { items: [], total: 0 },
    }),
  ),
  ...curriculumProgressHandlers,
  ...preceptorCoverageHandlers,
  ...gradingRuleSetHandlers,
  ...syllabusHandlers,
  http.get(`${API}/grade-publication/inbox/summary`, () => HttpResponse.json({ enabled: false, pendingCount: 0 })),
  http.get(`${API}/approvals/pending-count`, () =>
    HttpResponse.json({ total: 0, graduations: 0, offerings: 0, evaluationConfigs: 0, exceptions: 0, gradePublications: 0, billingAuthorizations: 0 }),
  ),
  http.get(`${API}/regular-certificate-requests`, () => HttpResponse.json([])),
  http.get(`${API}/graduation-requests`, () => HttpResponse.json([])),
  http.get(`${API}/graduation-certificates/eligible`, () => HttpResponse.json(springPage([eligibleGraduate()]))),
  http.get(`${API}/graduation-certificates`, () => HttpResponse.json(springPage([graduationCertificateSummary()]))),
  http.get(`${API}/graduation-certificates/:id`, ({ params }) =>
    HttpResponse.json(graduationCertificateDetail({ id: Number(params.id) })),
  ),
  http.get(`${API}/graduation-certificates/:id/pdf`, () => pdfResponse()),
  http.post(`${API}/programs/:programId/terms/:termId/cohorts`, ({ params }) =>
    HttpResponse.json(
      {
        id: 1,
        programId: Number(params.programId),
        termId: Number(params.termId),
        planId: 21,
        code: '2027-1C',
        intake: 'FIRST',
        admissionStart: '2027-01-01',
        admissionEnd: '2027-02-01',
        cursadaStart: '2027-03-01',
        createdAt: '2027-01-05T10:00:00',
      },
      { status: 201 },
    ),
  ),
  http.post(`${API}/graduation-certificates/preview`, () => pdfResponse()),
  http.post(`${API}/graduation-certificates/batch`, () => HttpResponse.json(graduationCertificateBatch())),
  http.post(`${API}/graduation-certificates/:id/revoke`, ({ params }) =>
    HttpResponse.json(
      graduationCertificateDetail({
        id: Number(params.id),
        status: 'REVOKED',
        revokedAt: '2026-11-21T09:00:00',
        revocationReason: 'Error en los datos del alumno',
      }),
    ),
  ),
  http.get(`${API}/graduation-certificate-reviews`, () => HttpResponse.json(springPage([graduationCertificateReview()]))),
  http.post(`${API}/graduation-certificate-reviews/batch`, async ({ request }) => {
    const { graduationRequestIds = [31], decision = 'ENABLE' } = await request.json().catch(() => ({}));
    const reviewStatus = decision === 'ENABLE' ? 'ENABLED' : 'DISABLED';
    return HttpResponse.json({
      requested: graduationRequestIds.length,
      decided: graduationRequestIds.length,
      failed: 0,
      results: graduationRequestIds.map((graduationRequestId) => ({
        graduationRequestId,
        outcome: 'DECIDED',
        review: graduationCertificateReview({ graduationRequestId, reviewStatus }),
        errorCode: null,
      })),
    });
  }),
  http.post(`${API}/graduation-certificate-reviews/:graduationRequestId/enable`, ({ params }) =>
    HttpResponse.json(graduationCertificateReview({ graduationRequestId: Number(params.graduationRequestId), reviewStatus: 'ENABLED' })),
  ),
  http.post(`${API}/graduation-certificate-reviews/:graduationRequestId/disable`, ({ params }) =>
    HttpResponse.json(graduationCertificateReview({ graduationRequestId: Number(params.graduationRequestId), reviewStatus: 'DISABLED' })),
  ),
  http.post(`${API}/graduation-certificates/:id/reissue`, ({ params }) =>
    HttpResponse.json(graduationCertificateDetail({ id: Number(params.id) + 1, replacesCertificateId: Number(params.id) })),
  ),
  http.get(`${API}/me/calendar/feed`, () => HttpResponse.json({ active: true, createdAt: '2026-11-18T10:00:00', lastUsedAt: '2026-11-21T08:00:00' })),
  http.post(`${API}/me/calendar/feed/token`, () =>
    HttpResponse.json(
      { url: 'http://localhost:8080/public/calendar/feed.ics?token=abc123', token: 'abc123', createdAt: '2026-11-21T10:00:00' },
      { status: 201 },
    ),
  ),
  http.delete(`${API}/me/calendar/feed/token`, () => new HttpResponse(null, { status: 204 })),
  http.get(`${API}/me/calendar/export.ics`, () =>
    new HttpResponse('BEGIN:VCALENDAR\r\nEND:VCALENDAR\r\n', {
      headers: { 'Content-Type': 'text/calendar', 'Content-Disposition': 'attachment; filename="calendario.ics"' },
    }),
  ),
  http.get(`${API}/me/certificates`, () => HttpResponse.json([ownGraduationCertificate()])),
  http.get(`${API}/me/certificates/:id/pdf`, () => pdfResponse()),
  http.get(`${API}/certificate-signatories`, ({ request }) => {
    const params = new URL(request.url).searchParams;
    const active = params.get('active');
    const documentType = params.get('documentType');
    const query = (params.get('q') ?? '').toLowerCase();
    const content = signatoryList().filter(
      (signatory) =>
        (active === null || String(signatory.active) === active) &&
        (documentType === null || signatory.allowedDocumentTypes.includes(documentType)) &&
        (query === '' || `${signatory.name} ${signatory.role}`.toLowerCase().includes(query)),
    );
    return HttpResponse.json(springPage(content));
  }),
  http.post(`${API}/certificate-signatories`, async ({ request }) => {
    const body = await request.json().catch(() => ({}));
    return HttpResponse.json(
      signatoryDetail({ id: 5, hasSignature: false, usedInTemplates: [], ...body }),
      { status: 201 },
    );
  }),
  http.get(`${API}/certificate-signatories/:id/signature`, () => pngResponse()),
  http.put(`${API}/certificate-signatories/:id/signature`, ({ params }) =>
    HttpResponse.json(signatoryDetail({ id: Number(params.id), hasSignature: true })),
  ),
  http.delete(`${API}/certificate-signatories/:id/signature`, ({ params }) =>
    HttpResponse.json(signatoryDetail({ id: Number(params.id), hasSignature: false })),
  ),
  http.post(`${API}/certificate-signatories/:id/deactivate`, ({ params }) =>
    HttpResponse.json(signatoryDetail({ id: Number(params.id), active: false })),
  ),
  http.post(`${API}/certificate-signatories/:id/activate`, ({ params }) =>
    HttpResponse.json(signatoryDetail({ id: Number(params.id), active: true })),
  ),
  http.get(`${API}/certificate-signatories/:id`, ({ params }) =>
    HttpResponse.json(signatoryDetail({ id: Number(params.id) })),
  ),
  http.put(`${API}/certificate-signatories/:id`, async ({ params, request }) => {
    const body = await request.json().catch(() => ({}));
    return HttpResponse.json(signatoryDetail({ id: Number(params.id), ...body }));
  }),
  http.get(`${API}/certificate-templates/:kind`, () => HttpResponse.json(certificateTemplate())),
  http.get(`${API}/certificate-templates/:kind/versions`, () =>
    HttpResponse.json([{ versionNumber: 3, publishedAt: '2026-11-18T09:05:00', publishedBy: 'Director Prueba' }]),
  ),
  http.get(`${API}/certificate-templates/:kind/versions/:number`, ({ params }) =>
    HttpResponse.json(certificateTemplateVersion({ versionNumber: Number(params.number) })),
  ),
  http.put(`${API}/certificate-templates/:kind/draft`, () => HttpResponse.json(draftVersion())),
  http.delete(`${API}/certificate-templates/:kind/draft`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/certificate-templates/:kind/publish`, () =>
    HttpResponse.json(certificateTemplateVersion({ id: 2, versionNumber: 4, basedOnVersionNumber: 3 })),
  ),
  http.post(`${API}/certificate-templates/:kind/images`, () =>
    HttpResponse.json(certificateTemplateImage(), { status: 201 }),
  ),
  http.get(`${API}/certificate-templates/:kind/images/:id`, () => pngResponse()),
  http.post(`${API}/certificate-templates/:kind/preview`, () => pdfResponse()),
  http.get(`${API}/regular-certificates`, () => HttpResponse.json([])),
  http.get(`${API}/attendance/absence-types`, () =>
    HttpResponse.json([
      { id: 1, name: 'Injustificada', weight: 1, countsAsAbsence: true, active: true },
      { id: 2, name: 'Enfermedad con certificado', weight: 0.5, countsAsAbsence: true, active: true },
      { id: 3, name: 'Examen en otra institución', weight: 0, countsAsAbsence: false, active: false },
    ]),
  ),
  http.get(`${API}/program-sections/:id/class-sessions/:date/revisions`, () =>
    HttpResponse.json([
      {
        editedAt: '2026-03-03T10:15:00',
        author: 'Laura Gómez',
        previousTopic: 'Límites',
        newTopic: 'Límites y continuidad',
        previousObservations: 'Trajeron la calculadora',
        newObservations: 'Trajeron la calculadora',
        reason: 'El tema cargado estaba incompleto',
      },
    ]),
  ),
  http.get(`${API}/course-sections/:id/class-sessions/:date/revisions`, () => HttpResponse.json([])),
  http.get(`${API}/attendance/reinstatement-settings`, () => HttpResponse.json({ enabled: false })),
  http.get(`${API}/attendance/risk-threshold-settings`, () => HttpResponse.json({ nearLimitPercent: 80 })),
  ...examBoardTribunalHandlers,
  ...gradeRoundingHandlers,
  http.get(`${API}/me/attendance-change-requests`, () => HttpResponse.json([])),
  http.get(`${API}/attendance/change-requests/resolved`, () =>
    HttpResponse.json({ items: [], page: 0, size: 20, totalElements: 0 }),
  ),
  http.get(`${API}/analytics/combined-risk`, ({ request }) => {
    const programId = new URL(request.url).searchParams.get('programId')
    const items = [
      { studentId: 501, firstName: 'Ana', lastName: 'Pérez', documentNumber: '30111222', programId: 7, programName: 'Tecnicatura en Programación', signals: ['ATTENDANCE', 'FAILED_SUBJECTS'] },
      { studentId: 502, firstName: 'Luis', lastName: 'Gómez', documentNumber: '31222333', programId: 8, programName: 'Tecnicatura en Gestión', signals: ['FAILED_SUBJECTS', 'NO_ACTIVITY'] },
    ].filter((item) => !programId || String(item.programId) === programId)
    return HttpResponse.json({ items, total: items.length, page: 0, size: 20, overdueSignalEvaluated: false, includesImportedData: false, insufficientData: true })
  }),
  http.get(`${API}/analytics/cohort-retention/export`, () => new HttpResponse('\uFEFF"Cohorte","Carrera"\r\n"2026-1C","Tecnicatura en Programación"\r\n', { headers: { 'Content-Type': 'text/csv;charset=UTF-8' } })),
  http.get(`${API}/analytics/attendance-risk/export`, () => new HttpResponse('\uFEFF"Apellido","Nombre"\r\n"Pérez","Ana"\r\n', { headers: { 'Content-Type': 'text/csv;charset=UTF-8' } })),
  http.get(`${API}/analytics/cohort-retention`, ({ request }) => {
    const programId = new URL(request.url).searchParams.get('programId')
    const cohorts = [
      { cohortId: 31, cohortCode: '2026-1C', programId: 7, programName: 'Tecnicatura en Programación', enrolled: 40, active: 35, graduated: 0, droppedOut: 5, retentionPercent: 87.5, startedCoursework: 30, reachedHalfway: 10, includesImportedData: false, insufficientData: false },
      { cohortId: 18, cohortCode: '2025-2C', programId: 8, programName: 'Tecnicatura en Gestión', enrolled: 25, active: 21, graduated: 0, droppedOut: 4, retentionPercent: 84, startedCoursework: 30, reachedHalfway: 10, includesImportedData: false, insufficientData: false },
      { cohortId: 22, cohortCode: '2025-1C', programId: 7, programName: 'Tecnicatura en Programación', enrolled: 36, active: 27, graduated: 0, droppedOut: 9, retentionPercent: 75, startedCoursework: 30, reachedHalfway: 10, includesImportedData: false, insufficientData: false },
      { cohortId: 14, cohortCode: '2024-1C', programId: 7, programName: 'Tecnicatura en Programación', enrolled: 32, active: 10, graduated: 14, droppedOut: 8, retentionPercent: 75, averageMonthsToGraduation: 34.5, startedCoursework: 30, reachedHalfway: 10, includesImportedData: true, insufficientData: false },
    ]
    return HttpResponse.json({ cohorts: programId ? cohorts.filter((cohort) => String(cohort.programId) === programId) : cohorts })
  }),
  http.get(`${API}/analytics/attendance-risk/count`, ({ request }) => {
    const status = new URL(request.url).searchParams.get('status')
    if (status === 'FREE') return HttpResponse.json({ nearLimit: 0, free: 1, total: 1 })
    if (status === 'NEAR_LIMIT') return HttpResponse.json({ nearLimit: 1, free: 0, total: 1 })
    return HttpResponse.json({ nearLimit: 1, free: 1, total: 2 })
  }),
  http.get(`${API}/analytics/attendance-risk`, ({ request }) => {
    const status = new URL(request.url).searchParams.get('status')
    const all = [
        {
          enrollmentId: 501,
          studentId: 31,
          firstName: 'Lucía',
          lastName: 'Gómez',
          documentNumber: '40111222',
          programId: 7,
          programName: 'Tecnicatura en Programación',
          subjectName: 'Matemática I',
          sectionName: 'Comisión A',
          risk: 'FREE',
          absencePercent: 37.5,
          maxAbsencePercent: 25,
          classesHeld: 8,
          countableAbsences: 3,
          remainingAbsences: 0,
          lastClassDate: '2025-09-08',
        },
        {
          enrollmentId: 502,
          studentId: 32,
          firstName: 'Mateo',
          lastName: 'Ruiz',
          documentNumber: '40333444',
          programId: 7,
          programName: 'Tecnicatura en Programación',
          subjectName: 'Matemática I',
          sectionName: 'Comisión A',
          risk: 'NEAR_LIMIT',
          absencePercent: 25,
          maxAbsencePercent: 25,
          classesHeld: 8,
          countableAbsences: 2,
          remainingAbsences: 0,
          lastClassDate: '2025-09-08',
        },
    ]
    const items = status ? all.filter((item) => item.risk === status) : all
    return HttpResponse.json({ items, page: 0, size: 20, totalElements: items.length })
  }),
  http.get(`${API}/institution/academic-settings`, () =>
    HttpResponse.json({
      announcementEmailEnabled: false,
      evaluationConfigDueDays: 30,
      approvalPendingValidityYears: 5,
      justificationDeadlineBusinessDays: 5,
    }),
  ),
  http.post(`${API}/cancel-email-change`, () => new HttpResponse(null, { status: 200 })),
  http.post(`${API}/email-change-preview`, () =>
    HttpResponse.json({
      currentEmailMasked: 'm•••a@gmail.com',
      newEmailMasked: 'm•••z@alumnos.instituto.edu.ar',
      requestedByRole: 'ADMINISTRATIVO',
      requestedAt: '2026-11-19T20:41:00',
      expiresAt: '2026-11-21T20:41:00',
    }),
  ),
  http.post(`${API}/approve-email-change`, () => new HttpResponse(null, { status: 200 })),
  http.post(`${API}/auth/login`, () =>
    HttpResponse.json({ accessToken: 'access-1', expiresIn: 900, mustChangePassword: false }),
  ),
  http.post(`${API}/auth/refresh`, () =>
    HttpResponse.json({ accessToken: 'access-2', expiresIn: 900 }),
  ),
  http.put(`${API}/me/password`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/auth/logout`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/auth/forgot-password`, () => new HttpResponse(null, { status: 202 })),
  http.post(`${API}/auth/verify-reset-code`, () => HttpResponse.json({ resetToken: 'reset-token-1' })),
  http.post(`${API}/auth/reset-password`, () => new HttpResponse(null, { status: 204 })),
  http.get(`${API}/broadcasts/channels`, () =>
    HttpResponse.json([
      { channel: 'EMAIL', enabled: true },
      { channel: 'WHATSAPP_LINK', enabled: true },
      { channel: 'WHATSAPP_API', enabled: false },
    ]),
  ),
  http.get(`${API}/me/contact-consents`, () =>
    HttpResponse.json(
      ['EMAIL', 'WHATSAPP'].flatMap((channel) =>
        ['INSTITUTIONAL', 'PROMOTIONAL'].map((category) => ({
          channel,
          category,
          granted: false,
          recordedAt: '2026-11-01T10:00:00Z',
          hasRecord: true,
        })),
      ),
    ),
  ),
  http.put(`${API}/me/contact-consents`, async ({ request }) => {
    const body = await request.json().catch(() => ({}));
    if (body.source !== undefined && body.source !== null && body.source !== 'PROFILE') {
      return HttpResponse.json(
        { code: 'CONSENT_SOURCE_NOT_ACCEPTED', requestId: 'req-test-0001', retryable: false, violations: [] },
        { status: 400 },
      );
    }
    return HttpResponse.json({
      channel: 'EMAIL',
      category: 'INSTITUTIONAL',
      granted: true,
      recordedAt: '2026-11-17T10:00:00Z',
      hasRecord: true,
    });
  }),
  http.get(`${API}/public/unsubscribe/:token`, () =>
    HttpResponse.json({ channel: 'EMAIL', category: 'PROMOTIONAL' }),
  ),
  http.post(`${API}/public/unsubscribe/:token`, () => new HttpResponse(null, { status: 200 })),
  http.get(`${API}/broadcasts`, () =>
    HttpResponse.json({
      items: [
        {
          id: 1,
          name: 'Aviso de inicio de clases',
          category: 'INSTITUTIONAL',
          channel: 'EMAIL',
          status: 'CONFIRMED',
          createdAt: '2026-11-17T10:00:00Z',
          confirmedAt: '2026-11-17T10:05:00Z',
          createdByName: 'Laura Gómez',
          confirmedByName: 'Laura Gómez',
          recipientCounts: { PENDING: 0, QUEUED: 1, SENT: 0, FAILED: 0, EXCLUDED: 0, DONE: 0, SKIPPED: 0, INVALID_NUMBER: 0 },
        },
      ],
      page: 0,
      size: 20,
      totalElements: 1,
    }),
  ),
  http.get(`${API}/broadcasts/:id`, ({ params }) =>
    HttpResponse.json({
      id: Number(params.id),
      name: 'Aviso de inicio de clases',
      category: 'INSTITUTIONAL',
      channel: 'EMAIL',
      status: 'CONFIRMED',
      subject: 'Inicio de clases',
      bodyText: 'Las clases comienzan el lunes.',
      createdAt: '2026-11-17T10:00:00Z',
      confirmedAt: '2026-11-17T10:05:00Z',
      recipientCounts: { PENDING: 0, QUEUED: 1, SENT: 0, FAILED: 0, EXCLUDED: 0, DONE: 0, SKIPPED: 0, INVALID_NUMBER: 0 },
      createdByName: 'Laura Gómez',
      confirmedByName: 'Laura Gómez',
      estimatedCompletionDate: '2026-11-18',
    }),
  ),
  http.get(`${API}/broadcasts/:id/recipients`, () =>
    HttpResponse.json({
      items: [{ personId: 10, fullName: 'Ana Pérez', status: 'QUEUED', addressMasked: 'a***@example.com' }],
      page: 0,
      size: 50,
      totalElements: 1,
    }),
  ),
  http.post(`${API}/broadcasts/:id/confirm`, ({ params }) =>
    HttpResponse.json({ id: Number(params.id), status: 'CONFIRMED' }),
  ),
  http.post(`${API}/broadcasts/:id/cancel`, ({ params }) =>
    HttpResponse.json({ id: Number(params.id), status: 'CANCELLED' }),
  ),
  http.get(`${API}/me`, () => HttpResponse.json(personResponse({ dni: '' }))),
  http.put(`${API}/me`, () => HttpResponse.json(personResponse())),
  http.post(`${API}/auth/register`, () =>
    HttpResponse.json({ accessToken: 'access-1', expiresIn: 900 }, { status: 201 }),
  ),
  http.get(`${API}/legal/documents/current`, () =>
    HttpResponse.json({
      documents: [
        { type: 'TERMS', version: '2026-11-01', path: '/legal/terminos' },
        { type: 'PRIVACY', version: '2026-11-01', path: '/legal/privacidad' },
      ],
    }),
  ),
  http.get(`${API}/me/legal-acceptances/pending`, () =>
    HttpResponse.json({
      documents: [],
      suggestedDeadline: '2026-11-30',
      gracePeriodExpired: false,
      guardianConfirmationRequired: false,
    }),
  ),
  http.post(`${API}/me/legal-acceptances`, () =>
    HttpResponse.json({
      documents: [],
      suggestedDeadline: '2026-11-30',
      gracePeriodExpired: false,
      guardianConfirmationRequired: false,
    }),
  ),
  http.post(`${API}/me/legal-acceptances/guardian-confirmation/resend`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/me/email-verification/resend`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/auth/legal/guardian-confirmation`, () => new HttpResponse(null, { status: 204 })),
  http.get(`${API}/me/newsletter-preference`, () =>
    HttpResponse.json({ optedIn: false, updatedAt: '2026-11-01T12:00:00Z' }),
  ),
  http.put(`${API}/me/newsletter-preference`, async ({ request }) => {
    const body = await request.json().catch(() => ({}));
    const optedIn = body.optedIn ?? false;
    return HttpResponse.json({ optedIn, updatedAt: '2026-11-13T12:00:00Z' });
  }),
  http.get(`${API}/institutions`, () => HttpResponse.json([{ id: 1, name: 'Instituto de prueba' }])),
  http.get(`${API}/courses/price-approval`, () => HttpResponse.json({ required: false })),
  http.get(`${API}/programs/price-approval`, () => HttpResponse.json({ required: false })),
  http.get(`${API}/courses/:id/price-status`, () =>
    HttpResponse.json({ approvalRequired: false, tuition: null, enrollmentFee: null })),
  http.get(`${API}/programs/:id/price-status`, () =>
    HttpResponse.json({ approvalRequired: false, tuition: null, enrollmentFee: null })),
  http.get(`${API}/programs`, () => HttpResponse.json([])),
  http.get(`${API}/programs/:id`, ({ params }) =>
    HttpResponse.json({ id: Number(params.id), name: 'Carrera de prueba', totalYears: 3, totalCreditsRequired: 0, usesCredits: true }),
  ),
  http.get(`${API}/programs/:id/attendance-regime`, ({ params }) =>
    HttpResponse.json({ programId: Number(params.id), regime: 'PER_CLASS', classHourMinutes: null }),
  ),
  http.get(`${API}/programs/:id/pricing`, ({ params }) =>
    HttpResponse.json({ programId: Number(params.id), matriculaCohorte1: { amount: '50000.00', currency: 'ARS' }, matriculaCohorte2: { amount: '25000.00', currency: 'ARS' }, cuotaMensual: { amount: '15000.00', currency: 'ARS' } }),
  ),
  http.get(`${API}/programs/:id/cohorts`, ({ params }) =>
    HttpResponse.json([
      { id: 1, programId: Number(params.id), label: 'Marzo 2026', ordenEnAnio: 1, cursadaStart: '2026-03-01', admissionOpen: true, intake: 'FIRST', planId: 1, planName: 'Plan 2026', openedAt: '2026-01-10T09:00:00', responsiblePreceptors: [{ id: 7, name: 'Paula Preceptora' }] },
      { id: 2, programId: Number(params.id), label: 'Agosto 2026', ordenEnAnio: 2, cursadaStart: '2026-08-01', admissionOpen: true, intake: 'SECOND', planId: 1, planName: 'Plan 2026', openedAt: null, responsiblePreceptors: [] },
    ]),
  ),
  http.post(`${API}/cohorts/:id/open`, ({ params }) =>
    HttpResponse.json({
      id: Number(params.id),
      programId: 1,
      termId: 1,
      planId: 1,
      code: '2026-1C',
      intake: 'FIRST',
      admissionStart: '2026-02-01',
      admissionEnd: '2026-03-31',
      cursadaStart: '2026-03-15',
      createdAt: '2026-01-10T12:00:00Z',
      openedAt: '2026-11-28T12:00:00Z',
    }),
  ),
  http.get(`${API}/staff`, () =>
    HttpResponse.json([
      { id: 31, nombre: 'Marcela', apellido: 'Quiroga', dni: '20111222', email: 'marcela.quiroga@demo.test', roles: ['PRECEPTOR'], status: 'ACTIVE', telefono: null, username: 'mquiroga', createdAt: '2026-03-05T10:00:00', lastAccessAt: '2026-12-01T09:30:00' },
      { id: 32, nombre: 'Julián', apellido: 'Ferreyra', dni: '20111223', email: 'julian.ferreyra@demo.test', roles: ['PRECEPTOR'], status: 'ACTIVE', telefono: null, username: 'jferreyra', createdAt: '2026-03-05T10:00:00', lastAccessAt: '2026-12-01T09:30:00' },
      { id: 33, nombre: 'Sofía', apellido: 'Paredes', dni: '20111224', email: 'sofia.paredes@demo.test', roles: ['PRECEPTOR'], status: 'ACTIVE', telefono: null, username: 'sparedes', createdAt: '2026-03-05T10:00:00', lastAccessAt: '2026-12-01T09:30:00' },
      { id: 34, nombre: 'Tomás', apellido: 'Aguirre', dni: '20111225', email: 'tomas.aguirre@demo.test', roles: ['PRECEPTOR'], status: 'ACTIVE', telefono: null, username: 'taguirre', createdAt: '2026-03-05T10:00:00', lastAccessAt: '2026-12-01T09:30:00' },
      { id: 35, nombre: 'Lucía', apellido: 'Benítez', dni: '20111226', email: 'lucia.benitez@demo.test', roles: ['PRECEPTOR'], status: 'ACTIVE', telefono: null, username: 'lbenitez', createdAt: '2026-03-05T10:00:00', lastAccessAt: '2026-12-01T09:30:00' },
      { id: 36, nombre: 'Nicolás', apellido: 'Ramos', dni: '20111227', email: 'nicolas.ramos@demo.test', roles: ['PRECEPTOR'], status: 'ACTIVE', telefono: null, username: 'nramos', createdAt: '2026-03-05T10:00:00', lastAccessAt: '2026-12-01T09:30:00' },
    ]),
  ),
  http.get(`${API}/staff/:id/sections`, () => HttpResponse.json({ current: [], past: [] })),
  http.get(`${API}/staff/:id/withdraw-impact`, () =>
    HttpResponse.json({ teachingAssignmentCount: 0, teachingAssignments: [], preceptorAssignmentCount: 0 }),
  ),
  http.get(`${API}/staff/role-change-impact`, ({ request }) => {
    const url = new URL(request.url);
    const overrides = Object.fromEntries(['fromRoles', 'toRoles'].filter((name) => url.searchParams.get(name)).map((name) => [name, url.searchParams.get(name).split(',')]));
    return HttpResponse.json(staffRoleChangeImpact(overrides));
  }),
  http.put(`${API}/staff/:id/roles`, async ({ params, request }) => {
    const body = await request.json().catch(() => ({}));
    return HttpResponse.json(staffMember({ id: Number(params.id), roles: body.roles ?? ['PRECEPTOR'] }));
  }),
  http.put(`${API}/cohorts/:id/responsible-preceptors`, async ({ request }) => {
    const body = await request.json().catch(() => ({ responsiblePreceptorIds: [] }));
    return HttpResponse.json(body.responsiblePreceptorIds.map((id) => ({ id, name: `Preceptor ${id}` })));
  }),
  http.get(`${API}/cohorts/:id/readiness`, ({ params }) =>
    HttpResponse.json({ cohortId: Number(params.id), open: false, openedAt: null, ready: false, commissionsTotal: 4, commissionsWithoutPreceptor: 1, items: [] }),
  ),
  http.get(`${API}/programs`, () => HttpResponse.json([])),
  http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([])),
  http.get(`${API}/academic-offering-cycles/:id/occupancy`, ({ params }) => HttpResponse.json({ cycleId: Number(params.id), sections: [] })),
  http.get(`${API}/course-subjects/:id/sections`, () => HttpResponse.json([])),
  http.put(`${API}/students/:id`, async ({ params, request }) => {
    const body = await request.json().catch(() => ({}));
    return HttpResponse.json(
      studentFixture({
        id: Number(params.id),
        ...(body.firstName && { nombre: body.firstName }),
        ...(body.lastName && { apellido: body.lastName }),
        ...(body.documentNumber && { dni: body.documentNumber }),
        ...(body.email && { email: body.email }),
      }),
    );
  }),
  http.post(`${API}/students/:id/program-enrollments`, ({ params }) =>
    HttpResponse.json(
      { id: 1, studentId: Number(params.id), programId: 1, programName: 'Carrera de prueba', status: 'ACTIVE', enrollmentDate: '2026-11-05T12:00:00', completionDate: null },
      { status: 201 },
    ),
  ),
  http.post(`${API}/students/:id/course-enrollments`, ({ params }) =>
    HttpResponse.json(
      { id: 1, studentId: Number(params.id), courseId: 1, courseName: 'Curso de prueba', status: 'ENROLLED', enrollmentDate: '2026-11-05T12:00:00', completionDate: null },
      { status: 201 },
    ),
  ),
  http.get(`${API}/programs/:id/subjects`, () => HttpResponse.json([])),
  http.get(`${API}/programs/:id/curriculum-plans`, () => HttpResponse.json([])),
  http.get(`${API}/curriculum-plans/:id`, ({ params }) =>
    HttpResponse.json({
      id: Number(params.id), programId: 1, versionNumber: 1, name: 'Plan v1', status: 'ACTIVE',
      validFrom: '2026-03-01', validUntil: null, graduationDeadline: null,
      totalYears: 3, totalCreditsRequired: 0, usesCredits: true, totalHoursRequired: null, locked: false, enrolledStudentCount: 0, subjectCount: 0,
      resolution: { id: 1, number: 'SIN-DATOS', issuer: 'SIN DATOS', dataPending: true },
    }),
  ),
  http.get(`${API}/curriculum-plans/:id/subjects`, () => HttpResponse.json([])),
  http.get(`${API}/academic-resolutions`, () => HttpResponse.json([])),
  http.get(`${API}/curriculum-plans/:id/precheck`, ({ params }) =>
    HttpResponse.json({ planId: Number(params.id), previousPlanId: null, blocked: false, usesCredits: true, availableCredits: 0, requiredCredits: null, missingCredits: 0, totalsDefined: false, warnings: [] }),
  ),
  http.get(`${API}/curriculum-plans/:id/mappings`, () => HttpResponse.json([])),
  http.get(`${API}/courses`, () => HttpResponse.json([])),
  http.get(`${API}/informative-sessions`, () => HttpResponse.json([])),
  http.put(`${API}/courses/:id/image`, () => new HttpResponse(null, { status: 204 })),
  http.delete(`${API}/courses/:id/image`, () => new HttpResponse(null, { status: 204 })),
  http.put(`${API}/programs/:id/image`, () => new HttpResponse(null, { status: 204 })),
  http.delete(`${API}/programs/:id/image`, () => new HttpResponse(null, { status: 204 })),
  http.get(`${API}/courses/:id`, ({ params }) =>
    HttpResponse.json({ id: Number(params.id), name: 'Curso de prueba', durationMonths: 3, registrationOpen: true, full: false }),
  ),
  http.get(`${API}/courses/:courseId/web-content`, () => HttpResponse.json({
    tagline: null,
    slug: null,
    featured: false,
    showSeats: false,
    howItIsStudied: null,
    practicePlaces: null,
    planNote: null,
    faqs: [],
    sections: ['HOW_IT_IS_STUDIED', 'STUDY_PLAN', 'CERTIFICATE_AND_OUTCOMES', 'FAQ'].map((key) => ({ key, visible: true })),
  })),
  http.get(`${API}/courses/:id/pricing`, ({ params }) => HttpResponse.json({ courseId: Number(params.id), cuotaMensual: { amount: '8000.00', currency: 'ARS' } })),
  http.get(`${API}/courses/:id/subjects`, () => HttpResponse.json([])),
  http.get(`${API}/me/program-enrollment-applications`, () => HttpResponse.json([])),
  http.get(`${API}/me/waitlist-positions`, () => HttpResponse.json([])),
  http.get(`${API}/waitlists`, () => HttpResponse.json({ items: [], page: 0, size: 20, totalElements: 0 })),
  http.get(`${API}/waitlists/:kind/:id`, () => HttpResponse.json({ code: 'WAITLIST_QUEUE_NOT_FOUND', requestId: 'req-test-0001', retryable: false, violations: [] }, { status: 404 })),
  http.post(`${API}/waitlists/:kind/entries/:enrollmentId/promote`, () => HttpResponse.json({})),
  http.post(`${API}/waitlists/:kind/entries/:enrollmentId/prioritize`, () => HttpResponse.json({})),
  http.post(`${API}/waitlists/:kind/entries/:enrollmentId/remove`, () => HttpResponse.json({})),
  http.get(`${API}/waitlists/:kind/:id/history`, () => HttpResponse.json({ items: [], page: 0, size: 20, totalElements: 0 })),
  http.post(`${API}/waitlists/:kind/entries/:enrollmentId/promote`, () => new HttpResponse(null, { status: 200 })),
  http.post(`${API}/waitlists/:kind/entries/:enrollmentId/prioritize`, () => new HttpResponse(null, { status: 200 })),
  http.post(`${API}/waitlists/:kind/entries/:enrollmentId/remove`, () => new HttpResponse(null, { status: 200 })),
  http.get(`${API}/program-enrollment-applications/pending`, () => HttpResponse.json([])),
  http.get(`${API}/program-enrollment-applications/history`, () => HttpResponse.json({ items: [], totalElements: 0 })),
  http.get(`${API}/program-enrollment-applications/:id`, () => HttpResponse.json({ code: 'PROGRAM_ENROLLMENT_APPLICATION_NOT_FOUND', requestId: 'req-test-0001', retryable: false, violations: [] }, { status: 404 })),
  http.get(`${API}/program-enrollment-applications/:id/approval-check`, () => HttpResponse.json({ code: 'PROGRAM_ENROLLMENT_APPLICATION_NOT_FOUND', requestId: 'req-test-0001', retryable: false, violations: [] }, { status: 404 })),
  http.get(`${API}/me/program-enrollments`, () => HttpResponse.json([])),
  http.get(`${API}/program-enrollments/:id/progress/subjects`, ({ params }) =>
    HttpResponse.json(curriculumProgress(Number(params.id))),
  ),
  http.get(`${API}/program-enrollments/:id/progress/projection`, ({ params }) =>
    HttpResponse.json(graduationProjection(Number(params.id))),
  ),
  http.get(`${API}/me/program-enrollments/:id/annual-upfront/quote`, () =>
    HttpResponse.json({ eligible: false, reasonCode: 'ENROLLMENT_NOT_ACTIVE', reasonMessage: 'La inscripción no está activa.' }),
  ),
  http.get(`${API}/me/program-enrollments/:id/annual-upfront-requests`, () => HttpResponse.json([])),
  http.get(`${API}/program-enrollments/:id/annual-upfront/quote`, () =>
    HttpResponse.json({ eligible: false, reasonCode: 'ENROLLMENT_NOT_ACTIVE', reasonMessage: 'La inscripción no está activa.' }),
  ),
  http.get(`${API}/program-enrollments/:id/annual-upfront-requests`, () => HttpResponse.json([])),
  http.get(`${API}/me/program-enrollments/:id/enrollment-fee-status`, () => HttpResponse.json([])),
  http.get(`${API}/program-enrollments/:id/enrollment-fee-status`, () => HttpResponse.json([])),
  http.get(`${API}/annual-upfront-terms/current`, () => HttpResponse.json(annualTerms())),
  http.get(`${API}/annual-upfront-terms/versions/:versionNumber`, ({ params }) =>
    HttpResponse.json(annualTerms({ versionNumber: Number(params.versionNumber), version: `v${params.versionNumber}` })),
  ),
  http.get(`${API}/annual-upfront-terms/versions`, () => HttpResponse.json([auditedAnnualTerms()])),
  http.post(`${API}/me/program-enrollment-applications`, () =>
    HttpResponse.json({ id: 1, status: 'PENDING' }, { status: 201 }),
  ),
  http.post(`${API}/me/program-enrollment-applications/with-documents`, () =>
    HttpResponse.json(
      {
        id: 1,
        studentId: 1,
        programId: 1,
        programName: 'Carrera de prueba',
        programCohortId: 1,
        status: 'PENDING',
        requestedAt: '2026-03-02T10:00:00',
        decidedAt: null,
        rejectionReason: null,
        admissionInvoice: null,
        programEnrollmentId: 1,
        studentFullName: null,
        studentEmail: null,
        studentDni: null,
        programCohortName: null,
        decidedByName: null,
        documentation: null,
      },
      { status: 201 },
    ),
  ),
  http.post(`${API}/me/program-enrollment-applications/:id/documents`, () => new HttpResponse(null, { status: 201 })),
  http.get(`${API}/me/course-enrollment-preview`, ({ request }) =>
    HttpResponse.json({
      courseId: Number(new URL(request.url).searchParams.get('courseId')),
      requiresPayment: false,
      amount: { amount: '0', currency: 'ARS' },
      installmentPeriods: [],
      installments: [],
      remainingInstallments: [],
    }),
  ),
  http.get(`${API}/students/:id/course-enrollment-preview`, ({ request }) =>
    HttpResponse.json({
      courseId: Number(new URL(request.url).searchParams.get('courseId')),
      requiresPayment: false,
      amount: { amount: '0', currency: 'ARS' },
      installmentPeriods: [],
      installments: [],
      remainingInstallments: [],
    }),
  ),
  http.get(`${API}/me/course-enrollment-applications`, () => HttpResponse.json([])),
  http.post(`${API}/me/course-enrollments`, () =>
    HttpResponse.json({ id: 1, paymentStatus: 'PENDING_REVIEW' }, { status: 201 }),
  ),
  http.get(`${API}/me/regular-certificates/eligibility`, ({ request }) => {
    const url = new URL(request.url);
    return HttpResponse.json({
      kind: url.searchParams.get('kind') ?? 'PROGRAM',
      enrollmentId: Number(url.searchParams.get('enrollmentId') ?? 1),
      reasons: [],
      attendanceControlled: true,
      billingMode: 'OFF',
      institutionallyRegular: true,
      paymentStanding: 'VERIFIED',
    });
  }),
  http.get(`${API}/me/regular-certificates`, ({ request }) => {
    const url = new URL(request.url);
    return HttpResponse.json({
      kind: url.searchParams.get('kind') ?? 'PROGRAM',
      enrollmentId: Number(url.searchParams.get('enrollmentId') ?? 1),
      state: 'AVAILABLE',
      staffConfirmationRequired: true,
      certificate: null,
      pendingRequest: null,
      unavailableType: null,
      rejectionReason: null,
      reasons: [],
      history: [],
    });
  }),
  http.get(`${API}/me/debt-block-exception-requests`, () =>
    HttpResponse.json(contractObject('/me/debt-block-exception-requests', { status: 'NONE', requestedAt: null, expiresAt: null, decisionReason: null })),
  ),
  http.post(`${API}/me/debt-block-exception-requests`, () => HttpResponse.json({ authorizationRequestId: 1 }, { status: 202 })),
  http.get(`${API}/me/notifications`, () => HttpResponse.json({ items: [], page: 0, size: 10, totalElements: 0 })),
  http.get(`${API}/me/notifications/unread-count`, () => HttpResponse.json({ count: 0 })),
  http.get(`${API}/me/schedule`, () => HttpResponse.json({ generatedAt: '2026-11-05T12:00:00', items: [] })),
  http.get(`${API}/me/documents`, () => HttpResponse.json([])),
  http.get(`${API}/me/bank-transfer-receipts`, () => HttpResponse.json([])),
  http.get(`${API}/me/enrollment-payment-status`, () => HttpResponse.json([])),
  http.get(`${API}/me/invoices/:id/course-upfront-terms`, () =>
    HttpResponse.json({ required: false, version: 'v1', text: 'Si te das de baja, no se te devuelve ni se acredita nada de lo que ya pagaste de este curso.', acceptedAt: null }),
  ),
  http.get(`${API}/payment-config`, () =>
    HttpResponse.json({ bankAlias: null, bankCbu: null, accountHolder: null, qrImageUrl: null, mpEnabled: false }),
  ),
  http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: [...screenPermissionCodes, ...menuPermissionCodes, 'evaluation.manage_exam_boards', 'evaluation.record_exam_board_final_grades', 'evaluation.authorize_grade_publication', 'evaluation.configure_exam_board_settings', 'evaluation.configure_grade_rounding'] })),
  http.get(`${API}/me/modules`, () =>
    HttpResponse.json({
      billing: { mode: 'FULL' },
      fiscalInvoicing: { enabled: false },
      analytics: { enabled: false },
      paymentMethods: [
        { code: 'CASH', available: true },
        { code: 'BANK_TRANSFER', available: true },
        { code: 'GATEWAY', available: false },
      ],
      billingNotifications: { enabled: false },
      externalBilling: { enabled: false },
      crm: { enabled: true },
      chat: { enabled: true },
    }),
  ),
  http.get(`${API}/students/:id/debt-block-exceptions`, () => HttpResponse.json([])),
  http.get(`${API}/students/:id/mirror-external-payer`, () => HttpResponse.json({ markingAvailable: true, marks: [] })),
  http.get(`${API}/students/:id/mirror-external-payer/status`, () => HttpResponse.json({ paidExternally: false })),
  http.get(`${API}/program-enrollments/:id/payment-standing`, ({ params }) =>
    HttpResponse.json({ enrollmentId: Number(params.id), status: 'UP_TO_DATE', studentId: 9, suspendedSince: null })),
  http.get(`${API}/me/teaching-sections`, () => HttpResponse.json([])),
  http.get(`${API}/me/teaching-sections/progress`, () => HttpResponse.json([])),
  http.get(`${API}/waitlists/programs/:programId`, () => HttpResponse.json({ waiting: 0, sectionIds: [] })),
  http.get(`${API}/me/course-enrollments`, () => HttpResponse.json([])),
  http.get(`${API}/me/course-enrollments/:id/withdrawal-requests`, () => HttpResponse.json([])),
  http.post(`${API}/me/course-enrollments/:id/withdrawal-requests`, ({ params }) =>
    HttpResponse.json(
      { id: 1, courseEnrollmentId: Number(params.id), status: 'PENDING', reason: null, requestedAt: '2026-12-30T10:00:00', resolvedAt: null, rejectionReason: null },
      { status: 201 },
    ),
  ),
  http.post(`${API}/me/course-withdrawal-requests/:id/cancel`, () => new HttpResponse(null, { status: 204 })),
  http.get(`${API}/course-withdrawal-requests`, () => HttpResponse.json([])),
  http.get(`${API}/course-withdrawal-requests/history`, () => HttpResponse.json({ items: [], page: 0, size: 10, totalElements: 0 })),
  http.post(`${API}/course-withdrawal-requests/:id/confirm`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/course-withdrawal-requests/:id/reject`, () => new HttpResponse(null, { status: 204 })),
  http.get(`${API}/me/course-enrollments/:id`, ({ params }) =>
    HttpResponse.json({
      id: Number(params.id),
      courseId: 1,
      courseName: 'Curso de prueba',
      status: 'IN_PROGRESS',
      enrollmentDate: '2026-03-01T10:00:00',
      completionDate: null,
      subjects: [],
    }),
  ),
  http.get(`${API}/students`, () => HttpResponse.json({ items: [], page: 0, size: 25, totalElements: 0 })),
  http.get(`${API}/prospects`, () => HttpResponse.json({ items: [], page: 0, size: 10, totalElements: 0 })),
  http.get(`${API}/students/cohort-codes`, () => HttpResponse.json([])),
  http.get(`${API}/students/career-names`, () => HttpResponse.json([])),
  http.get(`${API}/program-enrollments/:id/cohort-suggestion`, () =>
    HttpResponse.json({ cohortCode: null, enrollmentDate: '2023-03-14' }),
  ),
  http.get(`${API}/students/:id/documents`, () => HttpResponse.json([])),
  http.get(`${API}/students/:id/program-enrollments`, () => HttpResponse.json([])),
  http.get(`${API}/students/:id/course-enrollments`, () => HttpResponse.json([])),
  http.post(`${API}/fee-simulations`, () => HttpResponse.json(feeSimulationFixture())),
  http.get(`${API}/terms`, () => HttpResponse.json([])),
  http.get(`${API}/holidays`, () => HttpResponse.json([])),
  http.get(`${API}/subjects`, () => HttpResponse.json([])),
  http.get(`${API}/subjects/:subjectId/graduation-impact`, ({ params, request }) =>
    HttpResponse.json({
      subjectId: Number(params.subjectId),
      excludedFromGraduation: new URL(request.url).searchParams.get('excludedFromGraduation') === 'true',
      affectedCount: 0,
      affected: [],
    }),
  ),
  http.get(`${API}/evaluation-schemes`, () => HttpResponse.json([])),
  http.post(`${API}/grading-rule-sets/simulations`, () =>
    HttpResponse.json({ missing: [], outcome: 'IN_PROGRESS', pending: false, condition: null, appliedRuleName: null }),
  ),
  http.get(`${API}/grading-rule-sets`, () =>
    HttpResponse.json([
      {
        id: null,
        name: 'Plantilla por defecto del sistema',
        systemDefault: true,
        status: 'ACTIVE',
        publishedVersionNumber: 1,
        draftVersionNumber: null,
        updatedAt: null,
        updatedById: null,
        family: 'GRADES',
      },
    ]),
  ),
  http.post(`${API}/subjects/grading-rule-set-assignments/preview`, () => HttpResponse.json({ gradingRuleSetId: null, acceptedCount: 0, blockedCount: 0, items: [] })),
  http.post(`${API}/subjects/grading-rule-set-assignments`, () => HttpResponse.json({ gradingRuleSetId: null, acceptedCount: 0, blockedCount: 0, items: [] })),
  http.put(`${API}/course-subjects/:id/grading-rule-set`, ({ params }) =>
    HttpResponse.json({ targetId: Number(params.id), gradingRuleSetId: null, previousGradingRuleSetId: null }),
  ),
  http.put(`${API}/program-sections/:id/grading-rule-set`, ({ params }) =>
    HttpResponse.json({ targetId: Number(params.id), gradingRuleSetId: null, previousGradingRuleSetId: null }),
  ),
  http.put(`${API}/course-sections/:id/grading-rule-set`, ({ params }) =>
    HttpResponse.json({ targetId: Number(params.id), gradingRuleSetId: null, previousGradingRuleSetId: null }),
  ),
  http.get(`${API}/program-sections/:id/grading-rule-set`, () =>
    HttpResponse.json({ gradingRuleSetId: null, gradingRuleSetName: 'Plantilla por defecto del sistema', source: 'SYSTEM_TEMPLATE', versionNumber: null, validFromCycleId: null }),
  ),
  http.get(`${API}/course-sections/:id/grading-rule-set`, () =>
    HttpResponse.json({ gradingRuleSetId: null, gradingRuleSetName: 'Plantilla por defecto del sistema', source: 'SYSTEM_TEMPLATE', versionNumber: null, validFromCycleId: null }),
  ),
  http.post(`${API}/subjects/evaluation-scheme-assignments/preview`, () => HttpResponse.json(assignmentResponseFixture())),
  http.post(`${API}/subjects/evaluation-scheme-assignments`, () => HttpResponse.json(assignmentResponseFixture())),
  http.get(`${API}/programs/:id/elective-groups`, () => HttpResponse.json([])),
  http.get(`${API}/elective-groups`, () => HttpResponse.json([])),
  http.get(`${API}/programs/:id/year-billing-templates`, () => HttpResponse.json([])),
  http.get(`${API}/me/section-evaluation-configs`, () => HttpResponse.json([])),
  http.get(`${API}/section-evaluation-configs`, () => HttpResponse.json([])),
  http.get(`${API}/me/course-section-evaluation-configs`, () => HttpResponse.json([])),
  http.get(`${API}/course-section-evaluation-configs`, () => HttpResponse.json([])),
  http.get(`${API}/me/section-enrollments`, () => HttpResponse.json([])),
  http.get(`${API}/me/section-enrollments/:id/grade-projection`, () =>
    HttpResponse.json({ state: 'NO_DATA', hasFinal: false, courseworkCount: 0, goals: [] }),
  ),
  http.post(`${API}/me/section-enrollments/:id/change-section`, async ({ params, request }) => {
    const { newSectionId } = await request.json().catch(() => ({}));
    return HttpResponse.json(sectionEnrollment({ id: Number(params.id), sectionId: newSectionId ?? 1 }));
  }),
  http.get(`${API}/billing/configuration-alerts`, () => HttpResponse.json([])),
  http.get(`${API}/announcements/:id/recipients`, ({ request }) => recipientsPageResponse(request, [])),
  http.post(`${API}/me/notifications/:id/read`, () => new HttpResponse(null, { status: 200 })),
  http.post(`${API}/students/:id/refund-requests/preview`, () =>
    HttpResponse.json({ allowed: true, blockedBy: null, parts: [] }),
  ),
  http.get(`${API}/backups/status`, () => HttpResponse.json(backupStatusForPlatformAdmin())),
  http.get(`${API}/section-modification-requests/pending`, () => HttpResponse.json([])),
  http.post(`${API}/subject-sections/:id/modification-request/preview`, () => HttpResponse.json({ conflicts: [] })),
  http.post(`${API}/subject-sections/:id/modification-request/approve`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/subject-sections/:id/modification-request/reject`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/course-sections/:id/modification-request`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/course-sections/:id/modification-request/preview`, () => HttpResponse.json({ conflicts: [] })),
  http.post(`${API}/course-sections/:id/modification-request/approve`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/course-sections/:id/modification-request/reject`, () => new HttpResponse(null, { status: 204 })),
  http.get(`${API}/staff/:id/permissions`, ({ request }) =>
    HttpResponse.json({ role: new URL(request.url).searchParams.get('role') ?? '', permissions: [] }),
  ),
  http.post(`${API}/staff/:id/permissions`, async ({ request }) => {
    const { role = '', permission = '', effect = 'ADDED', reason = '', expiresAt } = await request.json().catch(() => ({}));
    return HttpResponse.json(
      { id: 1, role, permission, effect, reason, grantedBy: 1, grantedAt: '2027-01-01T10:00:00', expiresAt: expiresAt ?? '2027-12-31T23:59:59' },
      { status: 201 },
    );
  }),
  http.delete(`${API}/staff/:id/permissions/:extensionId`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/staff/:id/permissions/restore`, () => HttpResponse.json({ restoredCount: 0 })),
  http.get(`${API}/permissions/catalog`, () => HttpResponse.json(permissionCatalog())),
  http.get(`${API}/roles`, () => HttpResponse.json(roleCatalog())),
  http.post(`${API}/roles`, () => HttpResponse.json(customRole(), { status: 201 })),
  http.patch(`${API}/roles/:code`, () => HttpResponse.json(customRole())),
  http.delete(`${API}/roles/:code`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/roles/:code/restore-base`, () => HttpResponse.json(customRole())),
  http.get(`${API}/permissions/grid`, () => HttpResponse.json(permissionGrid())),
  http.put(`${API}/permissions/grid`, () => HttpResponse.json(permissionGrid())),
  http.get(`${API}/me/certificate-exceptions`, () => new HttpResponse(null, { status: 204 })),
  http.post(`${API}/me/certificate-exceptions`, () =>
    HttpResponse.json(contractObject('/me/certificate-exceptions', { status: 'PENDING' }), { status: 201 }),
  ),
  ...constanciasHandlers,
  ...reportHandlers,
  ...subjectEquivalenceHandlers,
  ...termClosureHandlers,
  ...invitationWaveHandlers,
  ...informativeSessionHandlers,
  ...newsItemHandlers,
  ...forecastHandlers,
  ...annualUpfrontConfigurationHandlers,
  ...campaignHandlers,
  ...examBoardRegistrationEligibilityHandlers,
  ...examRightHandlers,
  ...accountStatementHandlers,
  ...onboardingHandlers,
  ...billingRecipientHandlers,
  ...feedbackHandlers,
  ...prerequisiteAuditHandlers,
  ...platformFeedbackHandlers,
  ...platformInstanceReportHandlers,
  ...releaseNotesHandlers,
];
