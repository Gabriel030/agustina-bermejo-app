const DIRECTOR_ONLY = {
  approvals: 'enrollment.read_director_approval_requests',
  debtors: 'billing.read_debtors',
  freeByAbsences: 'attendance.configure_regime',
  holidaysNotice: 'identity.manage_permission_grid',
};

const VERIFIES_GRADUATIONS = 'menu.show_graduation_verification';
const CERTIFIES_DEBT_EXCEPTIONS = 'menu.show_debt_exception_certificates';
const REVIEWS_APPLICATIONS = 'menu.show_enrollment_applications';
const TEACHES = 'menu.show_my_sections';

const ADMINISTRATIVE_DESK = [VERIFIES_GRADUATIONS, CERTIFIES_DEBT_EXCEPTIONS];

export const HOME_CARD_RULES = {
  approvals: { all: [DIRECTOR_ONLY.approvals] },
  overdueDebt: { all: [DIRECTOR_ONLY.debtors], billing: true },
  freeByAbsences: { all: [DIRECTOR_ONLY.freeByAbsences] },
  onTimePayment: { all: [DIRECTOR_ONLY.debtors], billing: true },
  attendanceRequests: { all: ADMINISTRATIVE_DESK },
  graduationsSummary: { all: ADMINISTRATIVE_DESK },
  studentsInDebt: { all: ADMINISTRATIVE_DESK, billing: true },
  attendanceRiskSummary: { all: ADMINISTRATIVE_DESK },
  pendingApplications: { all: ADMINISTRATIVE_DESK },
  pendingCertificates: { all: ADMINISTRATIVE_DESK },
  pendingClosures: { all: ADMINISTRATIVE_DESK },
  graduations: { all: [VERIFIES_GRADUATIONS], without: [CERTIFIES_DEBT_EXCEPTIONS] },
  certificates: { all: [VERIFIES_GRADUATIONS], without: [CERTIFIES_DEBT_EXCEPTIONS] },
  applications: { all: [VERIFIES_GRADUATIONS, REVIEWS_APPLICATIONS], without: [CERTIFIES_DEBT_EXCEPTIONS] },
  subdirectorAttendance: { all: [VERIFIES_GRADUATIONS], without: [CERTIFIES_DEBT_EXCEPTIONS] },
  closures: { all: [VERIFIES_GRADUATIONS], without: [CERTIFIES_DEBT_EXCEPTIONS] },
  preceptorAttendance: { all: [REVIEWS_APPLICATIONS], without: [CERTIFIES_DEBT_EXCEPTIONS, VERIFIES_GRADUATIONS] },
  preceptorApplications: { all: [REVIEWS_APPLICATIONS], without: [CERTIFIES_DEBT_EXCEPTIONS, VERIFIES_GRADUATIONS] },
  documents: { all: [REVIEWS_APPLICATIONS], without: [CERTIFIES_DEBT_EXCEPTIONS, VERIFIES_GRADUATIONS] },
  waitlists: { all: [REVIEWS_APPLICATIONS], without: [CERTIFIES_DEBT_EXCEPTIONS, VERIFIES_GRADUATIONS] },
  unsentConfigs: { all: [TEACHES] },
  unpublishedGrades: { all: [TEACHES] },
  todayAttendance: { all: [TEACHES] },
  holidaysNotice: { all: [DIRECTOR_ONLY.holidaysNotice] },
  instituteStatus: { all: ['platform.read_backup_status'] },
  examBoardsAttention: { all: [REVIEWS_APPLICATIONS], without: [CERTIFIES_DEBT_EXCEPTIONS, VERIFIES_GRADUATIONS] },
  monthlyBillingRun: { all: ADMINISTRATIVE_DESK, billing: true },
  attendanceRiskDetail: { all: ['analytics.read_attendance_risk'], without: [CERTIFIES_DEBT_EXCEPTIONS, 'billing.read_debtors'] },
  news: { all: ['attendance.read_section'], without: ['news.manage'] },
};

export const HOME_CARD_ORDER = Object.keys(HOME_CARD_RULES);

export function isHomeCardGranted(rule, permissionCodes, { billingEnabled = false } = {}) {
  if (rule.billing && !billingEnabled) return false;
  return (rule.all ?? []).every((code) => permissionCodes.has(code)) && !(rule.without ?? []).some((code) => permissionCodes.has(code));
}

export function grantedHomeCards(permissionCodes, modules) {
  return HOME_CARD_ORDER.filter((id) => isHomeCardGranted(HOME_CARD_RULES[id], permissionCodes, modules));
}
