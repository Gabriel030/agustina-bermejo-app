import {
  useApprovalsSummaryCards,
  useFreeByAbsencesSummaryCards,
  useOnTimePaymentSummaryCards,
  useOverdueDebtSummaryCards,
} from '@/features/workspace/hooks/useDirectorSummaryCards';
import {
  useApplicationsTaskCards,
  useAttendanceRequestsSummaryCards,
  useAttendanceRiskSummaryCards,
  useCertificatesTaskCards,
  useClosuresTaskCards,
  useDocumentsTaskCards,
  useGraduationsSummaryCards,
  useGraduationsTaskCards,
  usePendingApplicationsCards,
  usePendingCertificatesCards,
  usePendingClosuresCards,
  usePreceptorApplicationsCards,
  usePreceptorAttendanceCards,
  useStudentsInDebtSummaryCards,
  useSubdirectorAttendanceCards,
  useWaitlistsTaskCards,
} from '@/features/workspace/hooks/useStaffHomeCards';
import { useTodayAttendanceCards, useUnpublishedGradesCards, useUnsentConfigsCards } from '@/features/workspace/hooks/useTeacherHomeCards';

function toSource(slot, useCards) {
  function HomeCardSource({ children }) {
    return children(useCards());
  }
  return { slot, Source: HomeCardSource };
}

const CARD_SOURCES = {
  approvals: toSource('summary', useApprovalsSummaryCards),
  overdueDebt: toSource('summary', useOverdueDebtSummaryCards),
  freeByAbsences: toSource('summary', useFreeByAbsencesSummaryCards),
  onTimePayment: toSource('summary', useOnTimePaymentSummaryCards),
  attendanceRequests: toSource('summary', useAttendanceRequestsSummaryCards),
  graduationsSummary: toSource('summary', useGraduationsSummaryCards),
  studentsInDebt: toSource('summary', useStudentsInDebtSummaryCards),
  attendanceRiskSummary: toSource('summary', useAttendanceRiskSummaryCards),
  pendingApplications: toSource('pending', usePendingApplicationsCards),
  pendingCertificates: toSource('pending', usePendingCertificatesCards),
  pendingClosures: toSource('pending', usePendingClosuresCards),
  graduations: toSource('task', useGraduationsTaskCards),
  certificates: toSource('task', useCertificatesTaskCards),
  applications: toSource('task', useApplicationsTaskCards),
  closures: toSource('task', useClosuresTaskCards),
  subdirectorAttendance: toSource('task', useSubdirectorAttendanceCards),
  preceptorAttendance: toSource('task', usePreceptorAttendanceCards),
  preceptorApplications: toSource('task', usePreceptorApplicationsCards),
  documents: toSource('task', useDocumentsTaskCards),
  waitlists: toSource('task', useWaitlistsTaskCards),
  unsentConfigs: toSource('task', useUnsentConfigsCards),
  unpublishedGrades: toSource('task', useUnpublishedGradesCards),
  todayAttendance: toSource('task', useTodayAttendanceCards),
};

function collectFrom(ids, collected, render) {
  if (ids.length === 0) return render(collected);
  const [id, ...rest] = ids;
  const { slot, Source } = CARD_SOURCES[id];
  return <Source key={id}>{(cards) => collectFrom(rest, [...collected, ...cards.map((card) => ({ ...card, slot }))], render)}</Source>;
}

export function HomeCardCollector({ grantedIds, children }) {
  return collectFrom(grantedIds.filter((id) => CARD_SOURCES[id]), [], children);
}
