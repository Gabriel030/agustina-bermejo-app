import { useMyModules } from '@/hooks/useMyModules';
import { formatChartValue } from '@/components/charts';
import { useAttendanceRiskCount } from '@/features/attendance';
import { currentMonth, useFinancialDashboard, useMonthlyMetric, valueAt } from '@/features/billing';
import { toCard } from '@/features/workspace/lib/homeCards';
import { usePendingApprovals } from '@/features/workspace/hooks/usePendingApprovalsCount';

const FINANCIAL_PATH = '/director/financiero';

function plural(count, one, other) {
  return count === 1 ? one : other;
}

function toneFor(count, tone) {
  return count > 0 ? tone : 'neutral';
}

function approvalsCard(approvals) {
  const definition = {
    id: 'approvals',
    title: 'Aprobaciones',
    icon: 'inbox',
    to: '/director/aprobaciones',
    unit: 'pendientes',
    support: 'Trámites que esperan tu decisión.',
    linkLabel: 'Ver aprobaciones',
    showWhenClear: true,
    tip: 'Egresos, excepciones, configuraciones de evaluación, ofertas, notas por publicar y facturación que esperan tu decisión.',
  };
  return toCard(definition, [approvals], () => {
    const count = approvals.data?.total ?? 0;
    return { count, unit: plural(count, 'pendiente', 'pendientes'), ageDays: null, tone: toneFor(count, 'warning') };
  });
}

function overdueDebtCard(dashboard) {
  const definition = {
    id: 'overdueDebt',
    title: 'Alumnos con deuda vencida',
    icon: 'wallet',
    to: FINANCIAL_PATH,
    unit: 'alumnos',
    support: 'Tienen cuotas vencidas sin pagar.',
    linkLabel: 'Ver financiero',
    showWhenClear: true,
    tip: 'Alumnos con al menos una cuota vencida sin pagar, en cualquier moneda.',
  };
  return toCard(definition, [dashboard], () => {
    const count = dashboard.data?.studentsInDebt ?? 0;
    return { count, unit: plural(count, 'alumno', 'alumnos'), ageDays: null, tone: toneFor(count, 'warning') };
  });
}

function freeByAbsencesCard(risk) {
  const definition = {
    id: 'freeByAbsences',
    title: 'Libres por inasistencias',
    icon: 'alert',
    to: '/director/asistencia/en-riesgo?status=FREE',
    unit: 'alumnos',
    support: 'Superaron el máximo de inasistencias de su materia.',
    linkLabel: 'Ver listado',
    showWhenClear: true,
    tip: 'Alumnos que superaron el máximo de inasistencias permitido en alguna materia. Se calcula al consultar, no se guarda.',
  };
  return toCard(definition, [risk], () => {
    const count = risk.data?.free ?? 0;
    return { count, unit: plural(count, 'alumno', 'alumnos'), ageDays: null, tone: toneFor(count, 'danger') };
  });
}

function onTimePaymentCard(dashboard, onTime, month) {
  const definition = {
    id: 'onTimePayment',
    title: 'Pago a término',
    icon: 'receipt',
    to: FINANCIAL_PATH,
    unit: 'del mes',
    support: 'Cuotas de este mes pagadas antes del vencimiento.',
    linkLabel: 'Ver financiero',
    tip: 'Porcentaje de las cuotas que vencen este mes y se pagaron en término.',
  };
  return toCard(definition, [dashboard, onTime], () => {
    const percent = valueAt(onTime.data, 'onTimePercent', month);
    return { count: percent ?? 0, display: percent === null ? '—' : formatChartValue(percent, { unit: 'percent' }), ageDays: null, tone: 'neutral' };
  });
}

export function useDirectorSummaryCards() {
  const modules = useMyModules();
  const approvals = usePendingApprovals();
  const risk = useAttendanceRiskCount();
  const dashboard = useFinancialDashboard({ enabled: modules.billingEnabled });
  const month = currentMonth();
  const currency = dashboard.data?.totalsByCurrency?.[0]?.totalDebt?.currency;
  const onTime = useMonthlyMetric('on-time-payment', { from: month, to: month, currency, currencyPending: dashboard.isPending, enabled: modules.billingEnabled });

  const cards = [approvalsCard(approvals)];
  if (modules.billingEnabled) cards.push(overdueDebtCard(dashboard));
  cards.push(freeByAbsencesCard(risk));
  if (modules.billingEnabled) cards.push(onTimePaymentCard(dashboard, onTime, month));
  return cards;
}
