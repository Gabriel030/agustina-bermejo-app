import { http, HttpResponse } from 'msw';
import { withContract } from '@/test/contract/withContract';

const API = 'http://localhost:8080';
const PATH = `${API}/billing-configuration/EXAM_RIGHT/topics/EXAM_RIGHT`;

export const examRightVersion = (overrides = {}) => ({
  id: 1,
  status: 'EFFECTIVE',
  effectiveFrom: '2026-12-01',
  changeReason: 'Acuerdo del consejo',
  directPublication: true,
  proposedById: 1,
  proposedByName: 'Marta Ríos',
  decidedById: 1,
  decidedByName: 'Marta Ríos',
  decisionReason: '',
  values: { issuanceEnabled: true, freeMonths: 12 },
  ...overrides,
});

export function examRightVersionsHandler(resolver) {
  return withContract(http.get(`${PATH}/versions`, resolver), { apiBase: API });
}

export function examRightChangeHandler(resolver) {
  return http.post(`${PATH}/changes`, resolver);
}

export function myExamFeesHandler(resolver) {
  return withContract(http.get(`${API}/me/exam-board-registrations/exam-fees`, resolver), { apiBase: API });
}

export const examRightHandlers = [examRightVersionsHandler(() => HttpResponse.json([])), myExamFeesHandler(() => HttpResponse.json([]))];
