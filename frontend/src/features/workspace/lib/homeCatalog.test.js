import { describe, expect, it } from 'vitest';
import { grantedHomeCards } from '@/features/workspace/lib/homeCatalog';
import { permissionCodesOf } from '@/test/mocks/rolePermissions';

const CARDS_BY_ROLE = {
  director: ['approvals', 'overdueDebt', 'freeByAbsences', 'onTimePayment', 'holidaysNotice', 'instituteStatus'],
  administrativo: ['attendanceRequests', 'graduationsSummary', 'studentsInDebt', 'attendanceRiskSummary', 'pendingApplications', 'pendingCertificates', 'pendingClosures', 'monthlyBillingRun'],
  subdirector: ['graduations', 'certificates', 'applications', 'subdirectorAttendance', 'closures', 'attendanceRiskDetail'],
  preceptor: ['preceptorAttendance', 'preceptorApplications', 'documents', 'waitlists', 'examBoardsAttention', 'attendanceRiskDetail', 'news'],
  docente: ['unsentConfigs', 'unpublishedGrades', 'todayAttendance', 'news'],
};

const BILLING_CARDS = ['overdueDebt', 'onTimePayment', 'studentsInDebt', 'monthlyBillingRun'];

function cardsOf(role, billingEnabled) {
  return grantedHomeCards(new Set(permissionCodesOf(role)), { billingEnabled });
}

describe('homeCatalog', () => {
  it.each(Object.entries(CARDS_BY_ROLE))('grantsTheSameCardsToThe%sRole', (role, expected) => {
    expect(cardsOf(role, true).sort()).toEqual([...expected].sort());
  });

  it.each(Object.entries(CARDS_BY_ROLE))('hidesBillingCardsWithoutBillingForThe%sRole', (role, expected) => {
    expect(cardsOf(role, false).sort()).toEqual(expected.filter((id) => !BILLING_CARDS.includes(id)).sort());
  });

  it('grantsNothingWithoutPermissions', () => {
    expect(grantedHomeCards(new Set(), { billingEnabled: true })).toEqual([]);
  });
});
