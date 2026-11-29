import { http, HttpResponse } from 'msw';
import { withContract } from '@/test/contract/withContract';
import { errorBody } from '@/test/fixtures/errors';
import { examBoardFixture, examBoardSubjectFixture, examBoardTermFixture } from '@/test/fixtures/examBoards';

const API = 'http://localhost:8080';

const OPTIONAL_FIELDS_GAP = { 'POST /exam-boards': { source: 'app-request', reason: 'CreateExamBoardRequest declares its optional fields as required non-nullable' } };

export function createExamBoardHandler(resolver) {
  return withContract(http.post(`${API}/exam-boards`, resolver), { apiBase: API, baseline: OPTIONAL_FIELDS_GAP });
}

export const examBoardCreationHandlers = [
  http.get(`${API}/subjects`, () =>
    HttpResponse.json([examBoardSubjectFixture(), examBoardSubjectFixture({ id: 4, code: 'PSI-1', name: 'Psicología' })]),
  ),
  http.get(`${API}/terms`, () => HttpResponse.json([examBoardTermFixture()])),
  http.get(`${API}/instructors`, () =>
    HttpResponse.json([
      { id: 11, name: 'Ana Pérez' },
      { id: 12, name: 'Luis Gómez' },
    ]),
  ),
  createExamBoardHandler(async ({ request }) => {
    const body = await request.json();
    return HttpResponse.json(examBoardFixture({ id: 77, termId: body.termId, tribunalInstructorIds: body.tribunalInstructorIds }), {
      status: 201,
    });
  }),
];

export const examBoardHolidayHandler = createExamBoardHandler(() => HttpResponse.json(errorBody('EXAM_DATE_ON_HOLIDAY'), { status: 400 }));

export const examBoardOptionsForbiddenHandler = http.get(`${API}/subjects`, () =>
  HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 }),
);
