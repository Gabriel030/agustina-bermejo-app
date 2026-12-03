import { http, HttpResponse } from 'msw';
import { handlers } from '@/test/mocks/handlers';
import { mockProfileFor } from '@/mocks/mockRoles';
import { buildCurriculumPlanBrowserHandlers } from '@/mocks/curriculumPlanBrowserHandlers';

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

export function buildBrowserHandlers(roleKey) {
  return [
    http.get(`${API}/me`, () => HttpResponse.json(mockProfileFor(roleKey))),
    ...buildCurriculumPlanBrowserHandlers(),
    ...courseCycleHandlers(),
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
