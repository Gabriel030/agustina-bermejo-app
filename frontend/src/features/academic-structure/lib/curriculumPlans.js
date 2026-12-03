import { formatDate } from '@/lib/billing';

export const PLAN_VERSION_STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

const DAY_MS = 86400000;

function parseIso(iso) {
  const [year, month, day] = iso.split('-').map(Number);
  return Date.UTC(year, month - 1, day);
}

export function dayBefore(iso) {
  return new Date(parseIso(iso) - DAY_MS).toISOString().slice(0, 10);
}

export function daysBetween(fromIso, toIso) {
  return Math.round((parseIso(toIso) - parseIso(fromIso)) / DAY_MS);
}

export function planLabel(plan) {
  return `v${plan.versionNumber} · ${plan.name}`;
}

export function isScheduled(plan, today) {
  return plan.status === 'ACTIVE' && plan.validFrom > today;
}

export function derivePlanStatus(plan, today) {
  if (plan.status === 'DRAFT') return { key: 'DRAFT', label: 'Borrador', tone: 'neutral' };
  if (plan.status === 'EXPIRED') return { key: 'EXPIRED', label: 'Vencida', tone: 'neutral' };
  if (isScheduled(plan, today)) return { key: 'SCHEDULED', label: 'Programada', tone: 'accent' };
  return { key: 'CURRENT', label: 'Vigente', tone: 'success' };
}

export function currentPlanOf(plans, today) {
  const active = plans.filter((plan) => plan.status === 'ACTIVE');
  const started = active.filter((plan) => plan.validFrom <= today);
  const pool = started.length > 0 ? started : active;
  return pool.reduce((best, plan) => (best === null || plan.versionNumber > best.versionNumber ? plan : best), null);
}

export function canEditSubjects(plan) {
  if (!plan) return true;
  return plan.status === 'DRAFT' || (plan.status === 'ACTIVE' && !plan.locked);
}

export function describeEnrolledStudents(count) {
  return `${count} ${count === 1 ? 'alumno' : 'alumnos'}`;
}

export function lockedLine(plan) {
  return `Bloqueada: ${describeEnrolledStudents(plan.enrolledStudentCount)}`;
}

export function describeValidity(plan) {
  if (plan.validUntil) return `${formatDate(plan.validFrom)} al ${formatDate(plan.validUntil)}`;
  return `Desde el ${formatDate(plan.validFrom)}`;
}

export function describeGraduationDeadline(plan) {
  return plan.graduationDeadline ? formatDate(plan.graduationDeadline) : 'Sin límite';
}

export function planOptionLabel(plan, today) {
  return `${planLabel(plan)} (${derivePlanStatus(plan, today).label})`;
}

export function previousPlanForActivation(plans, plan) {
  return plans.find((candidate) => candidate.status === 'ACTIVE' && candidate.id !== plan.id) ?? null;
}

export function suggestedPreviousExpiry(plan) {
  return dayBefore(plan.validFrom);
}

export function validateActivationDates({ plan, previous, previousExpiresOn }) {
  if (!previous) return null;
  if (!previousExpiresOn) return 'Indicá cuándo vence la versión vigente.';
  if (previousExpiresOn >= plan.validFrom) return `Tiene que ser anterior al inicio de la nueva versión (${formatDate(plan.validFrom)}).`;
  if (previousExpiresOn < previous.validFrom) return `No puede ser anterior al inicio de la versión vigente (${formatDate(previous.validFrom)}).`;
  return null;
}

export function validateExpirationDates({ plan, expiresOn, today }) {
  if (!expiresOn) return 'Indicá la fecha de vencimiento.';
  if (expiresOn < today) return 'Tiene que ser hoy o una fecha futura.';
  if (expiresOn < plan.validFrom) return `No puede ser anterior al inicio de la versión (${formatDate(plan.validFrom)}).`;
  return null;
}

export function validateGraduationDeadline({ deadline, expiresOn }) {
  if (!deadline) return null;
  if (expiresOn && deadline < expiresOn) return 'No puede ser anterior al vencimiento.';
  return null;
}

function expiryDifference(expiresOn, today) {
  if (expiresOn <= today) return 'Pasa a vencida';
  const days = daysBetween(today, expiresOn);
  return `Vence en ${days} ${days === 1 ? 'día' : 'días'}`;
}

export function buildActivationRows({ plan, previous, previousExpiresOn, previousGraduationDeadline, today }) {
  const scheduled = plan.validFrom > today;
  const rows = [
    {
      key: 'status',
      label: `Estado de v${plan.versionNumber}`,
      today: 'Borrador',
      next: scheduled ? `Programada, desde el ${formatDate(plan.validFrom)}` : 'Vigente',
      difference: 'Pasa a activa',
    },
    {
      key: 'cohorts',
      label: 'Cohortes nuevas toman',
      today: previous ? planLabel(previous) : '—',
      next: planLabel(plan),
      difference: `Desde el ${formatDate(plan.validFrom)}`,
    },
  ];
  if (!previous) return rows;
  const hasGap = previousExpiresOn < dayBefore(plan.validFrom);
  rows.push(
    {
      key: 'previous-validity',
      label: `Vigencia de v${previous.versionNumber}`,
      today: `Desde el ${formatDate(previous.validFrom)}, sin vencimiento`,
      next: `Hasta el ${formatDate(previousExpiresOn)}`,
      difference: expiryDifference(previousExpiresOn, today),
    },
    {
      key: 'previous-deadline',
      label: `Límite de egreso de v${previous.versionNumber}`,
      today: 'Sin límite',
      next: previousGraduationDeadline ? formatDate(previousGraduationDeadline) : 'Sin límite',
      difference: previousGraduationDeadline ? 'Se agrega' : 'Sin cambios',
      unchanged: !previousGraduationDeadline,
    },
    {
      key: 'previous-students',
      label: `Alumnos de v${previous.versionNumber}`,
      today: describeEnrolledStudents(previous.enrolledStudentCount),
      next: `${describeEnrolledStudents(previous.enrolledStudentCount)} siguen hasta egresar`,
      difference: 'Sin cambios',
      unchanged: true,
    },
    {
      key: 'gap',
      label: 'Hueco de ingreso',
      today: '—',
      next: hasGap ? `Sin plan abierto del ${formatDate(previousExpiresOn)} al ${formatDate(plan.validFrom)}` : 'Ninguno',
      difference: hasGap ? 'Hay hueco' : 'Sin hueco',
      unchanged: !hasGap,
    },
  );
  return rows;
}

export function buildExpirationRows({ plan, expiresOn, graduationDeadline, hasOtherCurrent, today }) {
  const expiredNow = expiresOn <= today;
  return [
    {
      key: 'status',
      label: `Estado de v${plan.versionNumber}`,
      today: 'Vigente',
      next: expiredNow ? 'Vencida' : `Vigente hasta el ${formatDate(expiresOn)}`,
      difference: expiryDifference(expiresOn, today),
    },
    {
      key: 'admission',
      label: 'Ingreso de alumnos nuevos',
      today: 'Abierto',
      next: `Cierra el ${formatDate(expiresOn)}`,
      difference: 'Se cierra',
    },
    {
      key: 'deadline',
      label: 'Límite de egreso',
      today: describeGraduationDeadline(plan),
      next: graduationDeadline ? formatDate(graduationDeadline) : 'Sin límite',
      difference: graduationDeadline ? 'Se agrega' : 'Sin cambios',
      unchanged: !graduationDeadline,
    },
    {
      key: 'students',
      label: `Alumnos de v${plan.versionNumber}`,
      today: describeEnrolledStudents(plan.enrolledStudentCount),
      next: `${describeEnrolledStudents(plan.enrolledStudentCount)} siguen hasta egresar`,
      difference: 'Sin cambios',
      unchanged: true,
    },
    {
      key: 'cohorts',
      label: 'Cohortes nuevas toman',
      today: planLabel(plan),
      next: hasOtherCurrent ? 'Otra versión vigente' : 'Ninguna versión vigente',
      difference: hasOtherCurrent ? `Desde el ${formatDate(expiresOn)}` : 'Queda sin plan',
    },
  ];
}

const STALE_PLAN_CODES = ['INVALID_CURRICULUM_PLAN_TRANSITION', 'CURRICULUM_PLAN_LOCKED', 'CURRICULUM_PLAN_NOT_FOUND'];

export function classifyPlanFailure(error, fallbackMessage) {
  if (error?.status === 403) {
    return { kind: 'forbidden', message: 'No tenés permiso para cambiar versiones. Pedíselo a Dirección.' };
  }
  if (STALE_PLAN_CODES.includes(error?.code)) {
    return { kind: 'stale', message: 'Otra persona ya cambió esta versión. Actualizá la lista para ver el estado actual.' };
  }
  return { kind: 'other', message: fallbackMessage };
}
