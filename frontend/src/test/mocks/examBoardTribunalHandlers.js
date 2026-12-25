import { http, HttpResponse } from 'msw';
import { withContract } from '@/test/contract/withContract';
import { examBoardFixture } from '@/test/fixtures/examBoards';

const API = 'http://localhost:8080';

const PRESIDENT = { instructorId: 11, name: 'Ana Pérez', role: 'PRESIDENT' };
const MEMBER = { instructorId: 12, name: 'Luis Gómez', role: 'MEMBER' };

export const examBoardSettingsFixture = (overrides = {}) => ({
  registrationClosesDaysBefore: 2,
  defaultPresidentMode: 'NONE',
  ...overrides,
});

export const examBoardTribunalChangeFixture = (overrides = {}) => ({
  id: 1,
  type: 'PRESIDENT_ASSIGNED',
  instructorId: 11,
  instructorName: 'Ana Pérez',
  previousInstructorId: null,
  previousInstructorName: null,
  actorPersonId: 5,
  actorName: 'Marcela Quiroga',
  occurredAt: '2026-11-02T10:00:00',
  ...overrides,
});

export const examBoardGradeChangeFixture = (overrides = {}) => ({
  id: 1,
  registrationId: 501,
  studentName: 'Julián Ortega',
  field: 'FINAL',
  previousScore: 3,
  newScore: 4,
  status: 'APPLIED',
  reason: 'Error de carga: la nota oral era 4',
  actorPersonId: 5,
  actorName: 'Marcela Suárez',
  changedAt: '2027-02-16T10:00:00',
  resolvedByPersonId: null,
  resolvedByName: null,
  resolvedAt: null,
  resolutionReason: null,
  ...overrides,
});

export const manualRegistrationFixture = (overrides = {}) => ({
  reason: 'Presentó la documentación fuera de término',
  skippedChecks: ['REGISTRATION_WINDOW'],
  actorPersonId: 5,
  actorName: 'Marcela Quiroga',
  registeredAt: '2026-11-25T10:00:00',
  ...overrides,
});

export const examBoardTribunalHandlers = [
  withContract(http.get(`${API}/exam-boards/:id/grade-changes`, () => HttpResponse.json([examBoardGradeChangeFixture()])), { apiBase: API }),
  withContract(
    http.post(`${API}/exam-boards/:id/registrations/:registrationId/final-correction`, async ({ params, request }) => {
      const body = await request.json().catch(() => ({}));
      return HttpResponse.json(
        examBoardGradeChangeFixture({ registrationId: Number(params.registrationId), newScore: body.newScore ?? 4, reason: body.reason ?? null }),
      );
    }),
    { apiBase: API },
  ),
  withContract(
    http.post(`${API}/exam-boards/:id/grade-changes/:changeId/authorize`, ({ params }) =>
      HttpResponse.json(examBoardGradeChangeFixture({ id: Number(params.changeId), resolvedByPersonId: 9, resolvedByName: "Pablo Ledesma", resolvedAt: "2027-02-17T09:00:00" })),
    ),
    { apiBase: API },
  ),
  withContract(
    http.post(`${API}/exam-boards/:id/grade-changes/:changeId/reject`, async ({ params, request }) => {
      const body = await request.json().catch(() => ({}));
      return HttpResponse.json(
        examBoardGradeChangeFixture({
          id: Number(params.changeId),
          status: "REJECTED",
          resolvedByPersonId: 9,
          resolvedByName: "Pablo Ledesma",
          resolvedAt: "2027-02-17T09:00:00",
          resolutionReason: body.reason ?? null,
        }),
      );
    }),
    { apiBase: API },
  ),
  withContract(http.get(`${API}/exam-board-settings`, () => HttpResponse.json(examBoardSettingsFixture())), { apiBase: API }),
  withContract(
    http.put(`${API}/exam-board-settings`, async ({ request }) => HttpResponse.json(examBoardSettingsFixture(await request.json().catch(() => ({}))))),
    { apiBase: API },
  ),
  withContract(
    http.put(`${API}/exam-boards/:id/tribunal`, async ({ params, request }) => {
      const body = await request.json().catch(() => ({}));
      const presidentInstructorId = body.presidentInstructorId ?? PRESIDENT.instructorId;
      const memberIds = body.memberInstructorIds ?? [];
      return HttpResponse.json(
        examBoardFixture({
          id: Number(params.id),
          presidentInstructorId,
          tribunalMembers: [{ ...PRESIDENT, instructorId: presidentInstructorId }, ...memberIds.map((id) => ({ ...MEMBER, instructorId: id }))],
          tribunalInstructorIds: [presidentInstructorId, ...memberIds],
        }),
      );
    }),
    { apiBase: API },
  ),
  withContract(http.get(`${API}/exam-boards/:id/tribunal-changes`, () => HttpResponse.json([examBoardTribunalChangeFixture()])), {
    apiBase: API,
  }),
  withContract(
    http.put(`${API}/exam-boards/:id/book-and-folio`, async ({ params, request }) =>
      HttpResponse.json(examBoardFixture({ id: Number(params.id), ...(await request.json().catch(() => ({}))) })),
    ),
    { apiBase: API },
  ),
  withContract(
    http.post(`${API}/exam-boards/:id/manual-registrations`, ({ params }) =>
      HttpResponse.json({ id: 501, examBoardId: Number(params.id), enrollmentId: 900, status: 'REGISTERED' }, { status: 201 }),
    ),
    { apiBase: API },
  ),
  withContract(
    http.get(`${API}/exam-boards/:id/manual-registration-candidates`, ({ request }) => {
      const query = new URL(request.url).searchParams.get('query') ?? '';
      const items =
        query.trim().length < 2
          ? []
          : [
              {
                personId: 31,
                name: 'Zulema',
                lastname: 'Quintanilla',
                dni: '30111222',
                enrollmentKind: 'PROGRAM',
                programSectionEnrollmentId: 900,
                courseSectionEnrollmentId: null,
                programOrCourseName: 'Tecnicatura en Análisis de Sistemas',
                alreadyRegistered: false,
              },
            ];
      return HttpResponse.json({ items, page: 0, size: 25, totalElements: items.length });
    }),
    { apiBase: API },
  ),
];
