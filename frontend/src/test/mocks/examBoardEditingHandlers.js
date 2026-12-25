import { http, HttpResponse } from 'msw';
import { withContract } from '@/test/contract/withContract';
import { errorBody } from '@/test/fixtures/errors';
import { examBoardFixture } from '@/test/fixtures/examBoards';

const API = 'http://localhost:8080';

export function removeTribunalMemberHandler(resolver) {
  return withContract(http.delete(`${API}/exam-boards/:id/tribunal/:instructorId`, resolver), { apiBase: API });
}

export function replaceTribunalMemberHandler(resolver) {
  return withContract(http.put(`${API}/exam-boards/:id/tribunal/:instructorId`, resolver), { apiBase: API });
}

export function changeExamBoardCapacityHandler(resolver) {
  return withContract(http.put(`${API}/exam-boards/:id/capacity`, resolver), { apiBase: API });
}

export function reopenExamBoardHandler(resolver) {
  return withContract(http.post(`${API}/exam-boards/:id/reopen`, resolver), { apiBase: API });
}

export const examBoardEditingHandlers = [
  removeTribunalMemberHandler(({ params }) => HttpResponse.json(examBoardFixture({ id: Number(params.id) }))),
  replaceTribunalMemberHandler(({ params }) => HttpResponse.json(examBoardFixture({ id: Number(params.id) }))),
  changeExamBoardCapacityHandler(async ({ params, request }) => {
    const body = await request.json();
    return HttpResponse.json(examBoardFixture({ id: Number(params.id), capacity: body.capacity }));
  }),
  reopenExamBoardHandler(({ params }) => HttpResponse.json(examBoardFixture({ id: Number(params.id), status: 'SCHEDULED' }))),
];

export const examBoardHasGradesHandler = reopenExamBoardHandler(() =>
  HttpResponse.json(errorBody('EXAM_BOARD_HAS_GRADES'), { status: 409 }),
);
