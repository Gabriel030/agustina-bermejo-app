import { http, HttpResponse } from 'msw';
import { handlers } from '@/test/mocks/handlers';
import { mockProfileFor } from '@/mocks/mockRoles';
import { informativeSession } from '@/test/mocks/informativeSessionHandlers';
import { buildCurriculumPlanBrowserHandlers } from '@/mocks/curriculumPlanBrowserHandlers';
import { buildPlanTransitionBatchBrowserHandlers } from '@/mocks/planTransitionBatchBrowserHandlers';
import { billingRunsBrowserHandlers } from '@/mocks/billingRunsBrowserHandlers';
import { buildClassroomBrowserHandlers } from '@/mocks/classroomBrowserHandlers';
import { shiftBrowserHandlers } from '@/mocks/shiftBrowserHandlers';
import { buildAttendanceRegimeBrowserHandlers } from '@/mocks/attendanceRegimeBrowserHandlers';
import { platformBrowserHandlers } from '@/mocks/platformBrowserHandlers';
import { newsItemBrowserHandlers } from '@/mocks/newsItemBrowserHandlers';

const API = 'http://localhost:8080';

const COURSE_CYCLE_PENDING_APPROVAL = {
  id: 7,
  status: 'PENDING_APPROVAL',
  termName: '1.er cuatrimestre 2027',
  programId: null,
  programName: null,
  courseId: 5,
  courseName: 'Marketing Digital',
  submittedByName: 'Marina Fernández',
  submittedAt: '2026-11-03T10:00:00',
  decidedByName: null,
  decidedAt: null,
  rejectionReason: null,
  sectionCount: 3,
  teachingMode: 'IN_PERSON',
  capacity: 30,
};

function courseCycleSection(id, name, shift, preceptors) {
  return {
    id,
    name,
    code: name,
    subjectName: 'Marketing Digital',
    capacity: 30,
    shift,
    status: 'ACTIVE',
    pendingApproval: true,
    pendingModification: false,
    instructors: [{ name: 'Pablo Ledesma', role: 'LEAD' }],
    preceptors,
    slots: [{ dayOfWeek: 'MONDAY', startTime: '18:00:00', endTime: '20:00:00', classroomId: 3, classroomName: 'Aula 3' }],
  };
}

function courseCycleHandlers() {
  let approveAttempts = 0;
  return [
    http.get(`${API}/academic-offering-cycles/7`, () => HttpResponse.json(COURSE_CYCLE_PENDING_APPROVAL)),
    http.get(`${API}/academic-offering-cycles/7/sections`, () =>
      HttpResponse.json([
        courseCycleSection(11, 'A', 'EVENING', []),
        courseCycleSection(12, 'B', 'MORNING', []),
        courseCycleSection(13, 'C', 'MORNING', [{ assignmentId: 1, personId: 9, personName: 'Sofía Navarro', pendingRequestCount: 0 }]),
      ]),
    ),
    http.get(`${API}/academic-offering-cycles/7/conflicts`, () => HttpResponse.json({ hasConflicts: false, conflicts: [] })),
    http.post(`${API}/academic-offering-cycles/7/approve`, () => {
      approveAttempts += 1;
      const missing = approveAttempts === 1 ? [{ id: 11, name: 'A' }, { id: 12, name: 'B' }] : [{ id: 12, name: 'B' }];
      return HttpResponse.json(
        {
          code: 'COURSE_CYCLE_NOT_READY',
          requestId: 'req-mock-0002',
          retryable: false,
          violations: [],
          details: { sections: missing, reasons: missing.map((section) => `Comisión ${section.name}: sin preceptor`), missingItems: [] },
        },
        { status: 409 },
      );
    }),
  ];
}

const DAY_MS = 24 * 60 * 60 * 1000;

function daysFromNow(days, hour) {
  const date = new Date(Date.now() + days * DAY_MS);
  return `${date.toISOString().slice(0, 10)}T${String(hour).padStart(2, '0')}:00:00`;
}

function informativeSessionBrowserHandlers() {
  const scheduled = [
    informativeSession({ id: 1, title: 'Charla Tecnicatura en Administración', scheduledAt: daysFromNow(8, 10), modality: 'IN_PERSON', meetingUrl: null, location: 'Sede Centro · Aula 3', capacity: 30, registrationCount: 18 }),
    informativeSession({ id: 2, title: 'Conocé las diplomaturas', scheduledAt: daysFromNow(12, 19), capacity: 30, registrationCount: 30 }),
    informativeSession({ id: 3, title: 'Licenciatura en Diseño: cómo es cursar', scheduledAt: daysFromNow(14, 18), capacity: null, registrationCount: 7 }),
    informativeSession({ id: 4, title: 'Puertas abiertas de noviembre', scheduledAt: daysFromNow(-20, 10), modality: 'IN_PERSON', meetingUrl: null, location: 'Sede Centro · Patio', capacity: 80, registrationCount: 61 }),
  ];
  const cancelled = [informativeSession({ id: 5, title: 'Charla Diplomatura en Finanzas', scheduledAt: daysFromNow(5, 19), status: 'CANCELLED', capacity: 25, registrationCount: 12 })];
  return [
    http.get(`${API}/informative-sessions`, ({ request }) =>
      HttpResponse.json(new URL(request.url).searchParams.get('status') === 'CANCELLED' ? cancelled : scheduled),
    ),
  ];
}

export function buildBrowserHandlers(roleKey) {
  return [
    http.get(`${API}/me`, () => HttpResponse.json(mockProfileFor(roleKey))),
    ...buildCurriculumPlanBrowserHandlers(),
    ...buildPlanTransitionBatchBrowserHandlers(),
    ...courseCycleHandlers(),
    http.get(`${API}/debt-block-rules`, () =>
      HttpResponse.json([
        { context: 'SUBJECT_ENROLLMENT', blocks: true, maxOverdueDocuments: 1, countedInvoiceTypes: [], version: 3, billingMode: 'FULL', effective: true },
        { context: 'FINAL_EXAM', blocks: false, maxOverdueDocuments: 0, countedInvoiceTypes: [], version: 1, billingMode: 'FULL', effective: true },
      ]),
    ),
    ...informativeSessionBrowserHandlers(),
    ...billingRunsBrowserHandlers(),
    ...buildClassroomBrowserHandlers(),
    ...shiftBrowserHandlers,
    ...buildAttendanceRegimeBrowserHandlers(roleKey),
    ...platformBrowserHandlers(),
    ...newsItemBrowserHandlers(),
    ...handlers,
    http.get(`${API}/*`, ({ request }) => {
      console.warn(`[msw] GET sin handler, responde []: ${new URL(request.url).pathname}`);
      return HttpResponse.json([]);
    }),
    http.all(`${API}/*`, ({ request }) => {
      console.warn(`[msw] ${request.method} sin handler, responde 404: ${new URL(request.url).pathname}`);
      return HttpResponse.json(
        { code: 'MOCK_NOT_IMPLEMENTED', requestId: 'req-mock-0001', retryable: false, violations: [] },
        { status: 404 },
      );
    }),
  ];
}
