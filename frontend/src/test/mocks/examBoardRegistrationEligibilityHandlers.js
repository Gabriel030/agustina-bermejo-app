import { http, HttpResponse } from 'msw';
import { withContract } from '@/test/contract/withContract';

const API = 'http://localhost:8080';

export const examBoardRegistrationEligibility = (overrides = {}) => ({
  eligible: true,
  blockReason: null,
  overdueDocuments: 0,
  overdueAmount: null,
  exceptionExpiresAt: null,
  paymentUnderReview: false,
  ...overrides,
});

export const blockedByDebtEligibility = (overrides = {}) =>
  examBoardRegistrationEligibility({
    eligible: false,
    blockReason: 'DEBT',
    overdueDocuments: 2,
    overdueAmount: { amount: '35050.00', currency: 'ARS' },
    ...overrides,
  });

export function examBoardRegistrationEligibilityHandler(resolver) {
  return withContract(http.get(`${API}/me/exam-boards/registration-eligibility`, resolver), { apiBase: API });
}

export const examBoardRegistrationEligibilityHandlers = [
  examBoardRegistrationEligibilityHandler(() => HttpResponse.json(examBoardRegistrationEligibility())),
];
