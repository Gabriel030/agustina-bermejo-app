import { FEE_TYPE_LABELS } from '@/lib/billing';
import { buildRows, goalThreshold, keysWithPrefix, seriesOf, sumCounts, sumMoney, unitOf, valueAt } from './dashboardMetrics';

const DISCOUNT_LABELS = {
  SCHOLARSHIP: 'Becas',
  COHORT_PROMOTION: 'Promociones',
  ANNUAL_UPFRONT: 'Pago anual',
  COHORT_ENTRY: 'Ingreso por cohorte',
  INDIVIDUAL: 'Descuento individual',
  MARKETING: 'Marketing',
};

const CHANNEL_LABELS = { EMAIL: 'Mail', IN_APP: 'En la app' };

const NOTICE_LABELS = {
  ISSUANCE_NOTICE: 'Aviso de emisión',
  AFTER_ISSUE_REMINDER: 'A los 5 días de emitida',
  BEFORE_DUE_REMINDER: 'Día antes del vencimiento',
  AFTER_DUE_REMINDER: 'A los 10 días de vencida',
  BEFORE_SUSPENSION_REMINDER: 'Día antes de la suspensión',
  DEBT_SUMMARY: 'Resumen de deuda',
  POST_WITHDRAWAL_SUMMARY: 'Resumen posterior a la baja',
  OTHER: 'Otros avisos',
};

const SUPPRESSION_LABELS = {
  OPTED_OUT: 'Prefirió no recibirlo',
  NO_VERIFIED_EMAIL: 'Sin mail verificado',
  UNSPECIFIED: 'Sin motivo registrado',
};

const DEFERRAL_LABELS = { DAILY_CAP_REACHED: 'Tope diario de mails', UNSPECIFIED: 'Sin motivo registrado' };

const AGE_BUCKET_LABELS = {
  FROM_1_TO_30: '1 a 30 días',
  FROM_31_TO_60: '31 a 60 días',
  FROM_61_TO_90: '61 a 90 días',
  OVER_90: 'Más de 90 días',
};

const AGE_BUCKET_COLORS = {
  FROM_1_TO_30: 'var(--accent)',
  FROM_31_TO_60: 'var(--warning)',
  FROM_61_TO_90: 'var(--danger)',
  OVER_90: 'var(--danger-ink)',
};

const COLORS = ['var(--accent)', 'var(--accent)', 'var(--success)', 'var(--warning)', 'var(--danger)', 'var(--ink-soft)'];

function describe(metric, key, label, extra = {}) {
  return { key, label, unit: unitOf(seriesOf(metric, key)?.unit), ...extra };
}

function typed(metric, prefix, labels, extra) {
  return keysWithPrefix(metric, prefix).map((key, index) =>
    describe(metric, key, labels[key.slice(prefix.length)] ?? key.slice(prefix.length), { color: COLORS[index % COLORS.length], ...extra }),
  );
}

function indicatorOf(metric, month, key, label, extra = {}) {
  return { ...describe(metric, key, label, extra), value: valueAt(metric, key, month) };
}

function snapshotSlices(metric, month, series) {
  return series
    .map((item) => ({ key: item.key, label: item.label, color: item.color, value: valueAt(metric, item.key, month) }))
    .filter((slice) => slice.value != null);
}

function withGoal(metric, axis) {
  const threshold = goalThreshold(metric);
  if (!threshold) return undefined;
  const text = threshold.unit === 'percent' ? `${threshold.value} %` : `${threshold.value} d`;
  return { value: threshold.value, label: `Meta ${text}`, axis };
}

export const DASHBOARD_TABS = [
  { value: 'COLLECTIONS', label: 'Cobranza' },
  { value: 'ISSUING', label: 'Emisión' },
  { value: 'PROJECTION', label: 'Proyección' },
];

export const FINANCIAL_PANELS = [
  {
    id: 'on-time-payment',
    tab: 'COLLECTIONS',
    title: 'Pago a término',
    subtitle: '% de las facturas del mes pagadas hasta su vencimiento',
    info: 'Se cuenta por factura. Una factura vencida e impaga cuenta como fuera de término.',
    unavailableText: 'Disponible cuando esté el pago a término',
    build(metric) {
      const series = [describe(metric, 'onTimePercent', 'Pagadas a término', { color: COLORS[0], type: 'line' })];
      return {
        rows: buildRows(metric),
        series,
        tableSeries: [
          ...series,
          describe(metric, 'consideredInvoices', 'Facturas del mes'),
          describe(metric, 'averageDelayDays', 'Atraso promedio'),
          describe(metric, 'collected', 'Cobrado en el mes'),
        ],
        goal: withGoal(metric, 'left'),
      };
    },
  },
  {
    id: 'collection-reminders',
    basePath: '/notification-metrics',
    currencyScoped: false,
    tab: 'COLLECTIONS',
    title: 'Avisos de cobranza',
    subtitle: 'Avisos por estado y % de alumnos que pagó dentro de las 72 h',
    info: 'Se cuenta por aviso, en el mes de su fecha de envío. El porcentaje cuenta cada alumno una vez por mes: pagó o no dentro de las 72 horas del primer mail que se le envió ese mes.',
    unavailableText: 'Disponible cuando estén los avisos',
    build(metric, month) {
      const series = [
        describe(metric, 'sent', 'Enviados', { color: COLORS[2], stack: 'reminders' }),
        describe(metric, 'suppressed', 'Suprimidos', { color: COLORS[5], stack: 'reminders' }),
        describe(metric, 'deferred', 'Diferidos', { color: COLORS[3], stack: 'reminders' }),
        describe(metric, 'failed', 'Fallidos', { color: COLORS[4], stack: 'reminders' }),
        describe(metric, 'paidWithin72HoursPercent', 'Pagó dentro de 72 h', { color: COLORS[0], type: 'line', axis: 'right' }),
      ];
      return {
        rows: buildRows(metric),
        series,
        tableSeries: [
          ...series,
          ...typed(metric, 'sentByChannel.', CHANNEL_LABELS),
          ...typed(metric, 'sentByNotice.', NOTICE_LABELS),
          ...typed(metric, 'suppressedByReason.', SUPPRESSION_LABELS),
          ...typed(metric, 'deferredByReason.', DEFERRAL_LABELS),
          describe(metric, 'studentsNotified', 'Alumnos avisados por mail'),
          describe(metric, 'studentsPaidWithin72Hours', 'Alumnos con pago dentro de 72 h'),
        ],
        goal: withGoal(metric, 'right'),
        summary: [
          indicatorOf(metric, month, 'sent', 'Enviados'),
          indicatorOf(metric, month, 'suppressed', 'Suprimidos'),
          indicatorOf(metric, month, 'deferred', 'Diferidos'),
          indicatorOf(metric, month, 'failed', 'Fallidos', { tone: 'danger' }),
          indicatorOf(metric, month, 'paidWithin72HoursPercent', 'Pagó dentro de 72 h', { tone: 'success' }),
        ],
      };
    },
  },
  {
    id: 'collections-stock',
    tab: 'COLLECTIONS',
    chart: 'donut',
    title: 'Deuda vencida por antigüedad',
    subtitle: 'Saldo vencido al cierre del mes, por tramo de atraso',
    info: 'Foto del último día de cada mes. La antigüedad cuenta desde el vencimiento de cada factura. Si falta la foto del último día se usa la última del mes y se avisa. La tabla muestra la evolución mes a mes.',
    unavailableText: 'Disponible cuando esté el stock de deuda',
    centerLabel: 'Deuda vencida',
    unit: 'money',
    emptyTitle: 'Sin foto de deuda para este mes',
    emptyDescription: 'Elegí otro mes o mirá la tabla con la evolución.',
    drilldown: { path: 'facturacion?tab=para-contactar', label: 'Ver en Cobranza' },
    build(metric, month) {
      const buckets = Object.entries(AGE_BUCKET_LABELS).map(([bucket, label]) =>
        describe(metric, `amount.${bucket}`, label, { color: AGE_BUCKET_COLORS[bucket] }),
      );
      const total = valueAt(metric, 'amount.TOTAL', month);
      return {
        rows: buildRows(metric),
        tableSeries: [...buckets, describe(metric, 'amount.TOTAL', 'Deuda vencida total'), describe(metric, 'students', 'Alumnos con deuda')],
        slices: snapshotSlices(metric, month, buckets),
        centerValue: total,
        currency: total?.currency,
        summary: [indicatorOf(metric, month, 'students', 'Alumnos con deuda')],
      };
    },
  },
  {
    id: 'receipts',
    tab: 'COLLECTIONS',
    chart: 'donut',
    title: 'Comprobantes de transferencia',
    subtitle: 'Subidos por resultado y días hábiles de revisión',
    info: 'Se cuenta por comprobante subido en el mes. El centro suma los subidos; los sectores muestran su resultado.',
    unavailableText: 'Disponible cuando estén los comprobantes',
    centerLabel: 'Subidos',
    unit: 'count',
    emptyTitle: 'Sin comprobantes para este mes',
    emptyDescription: 'Elegí otro mes o mirá la tabla con la evolución.',
    build(metric, month) {
      const results = [
        describe(metric, 'approved', 'Aprobados', { color: COLORS[2] }),
        describe(metric, 'appliedToDebt', 'Aplicados a deuda anterior', { color: COLORS[0] }),
        describe(metric, 'rejected', 'Rechazados', { color: COLORS[4] }),
      ];
      return {
        rows: buildRows(metric),
        tableSeries: [
          describe(metric, 'uploaded', 'Subidos'),
          ...results,
          describe(metric, 'averageReviewBusinessDays', 'Días hábiles de revisión'),
          describe(metric, 'reviewedAfterTarget', 'Revisados fuera de plazo'),
        ],
        slices: snapshotSlices(metric, month, results),
        centerValue: valueAt(metric, 'uploaded', month),
        summary: [indicatorOf(metric, month, 'averageReviewBusinessDays', 'Días hábiles de revisión')],
      };
    },
  },
  {
    id: 'issued-invoices',
    tab: 'ISSUING',
    title: 'Emisión mensual',
    subtitle: 'Facturas emitidas por el proceso mensual y su monto',
    info: 'Solo facturas emitidas por el proceso mensual, por tipo de factura.',
    unavailableText: 'Disponible cuando esté la emisión',
    build(metric) {
      const amountKeys = keysWithPrefix(metric, 'amount.');
      const rows = buildRows(metric, {
        amountTotal: (row) => sumMoney(amountKeys.map((key) => row[key])),
      });
      const counts = typed(metric, 'count.', FEE_TYPE_LABELS, { stack: 'issued' });
      const total = { key: 'amountTotal', label: 'Monto emitido', unit: 'money', color: 'var(--success)', type: 'line', axis: 'right' };
      return {
        rows,
        series: [...counts, total],
        tableSeries: [...counts, describe(metric, 'zeroTotalScholarship', 'En $ 0 por beca 100 %'), total],
      };
    },
  },
  {
    id: 'discounts',
    tab: 'ISSUING',
    title: 'Becas y descuentos',
    subtitle: 'Monto resignado por tipo y % sobre el bruto',
    info: 'El porcentaje es lo resignado sobre lo que se habría facturado sin descuentos.',
    unavailableText: 'Disponible cuando estén los descuentos',
    build(metric) {
      const amounts = typed(metric, 'amount.', DISCOUNT_LABELS, { stack: 'discounts' });
      const percent = describe(metric, 'percentOfGross', '% sobre el bruto', { color: 'var(--warning)', type: 'line', axis: 'right' });
      return {
        rows: buildRows(metric),
        series: [...amounts, percent],
        tableSeries: [...amounts, describe(metric, 'totalForegone', 'Total resignado'), percent],
      };
    },
  },
  {
    id: 'overdue-detected',
    tab: 'ISSUING',
    title: 'Vencidas detectadas',
    subtitle: 'Facturas que pasaron a vencidas en el mes y su saldo',
    info: 'Cuenta en el mes de la fecha de negocio del vencimiento, no de la hora en que corrió el proceso.',
    unavailableText: 'Disponible cuando esté la detección de vencidas',
    build(metric) {
      const series = [
        describe(metric, 'count', 'Facturas vencidas', { color: COLORS[3] }),
        describe(metric, 'amount', 'Saldo pendiente', { color: COLORS[0], type: 'line', axis: 'right' }),
      ];
      return { rows: buildRows(metric), series };
    },
  },
  {
    id: 'late-fees',
    tab: 'ISSUING',
    title: 'Recargos por mora',
    subtitle: 'Notas de débito de recargo emitidas y anuladas',
    info: 'Una nota de débito por cuota y por mes.',
    unavailableText: 'Disponible cuando esté la mora',
    build(metric) {
      const series = [
        describe(metric, 'issuedCount', 'Emitidas', { color: COLORS[1] }),
        describe(metric, 'annulledCount', 'Anuladas', { color: COLORS[5] }),
        describe(metric, 'issuedAmount', 'Monto emitido', { color: COLORS[0], type: 'line', axis: 'right' }),
      ];
      return {
        rows: buildRows(metric),
        series,
        tableSeries: [...series, describe(metric, 'issuedLateCount', 'Emitidas tarde'), describe(metric, 'annulledAmount', 'Monto anulado')],
      };
    },
  },
  {
    id: 'annual-upfront-discards',
    tab: 'ISSUING',
    title: 'Pedidos de pago anual descartados',
    subtitle: 'Cantidad por mes, según el motivo',
    info: 'Se cuenta en el mes en que el pedido se descartó.',
    unavailableText: 'No aplica a cursos',
    build(metric) {
      const series = [
        describe(metric, 'cancelledByStudent', 'Cancelados por el alumno', { color: COLORS[1] }),
        describe(metric, 'deadlineExpired', 'Vencidos', { color: COLORS[5] }),
        describe(metric, 'paymentRejected', 'Pago rechazado', { color: COLORS[0] }),
        describe(metric, 'withdrawal', 'Por baja', { color: COLORS[2] }),
      ];
      return { rows: buildRows(metric), series };
    },
  },
];

const ON_TIME_GOOD_FROM = 80;
const ON_TIME_WARNING_FROM = 70;
const ON_TIME_PROGRAM_PREFIX = 'onTimePercent.program.';
const AGE_BAR_COLORS = {
  FROM_1_TO_30: 'var(--accent)',
  FROM_31_TO_60: 'var(--warning)',
  FROM_61_TO_90: 'var(--danger)',
  OVER_90: 'var(--danger)',
};

function onTimeColor(percent) {
  if (percent >= ON_TIME_GOOD_FROM) return 'var(--accent)';
  return percent >= ON_TIME_WARNING_FROM ? 'var(--warning)' : 'var(--danger)';
}

export const COLLECTIONS_BAR_PANELS = [
  {
    id: 'on-time-by-program',
    title: 'Pago a término por carrera',
    subtitle: '% de facturas del mes pagadas hasta el vencimiento',
    info: 'Se cuenta por factura, en el mes de su emisión. Una factura con líneas de dos carreras cuenta en cada una. Color: 80 % o más, acento; de 70 a 79 %, ámbar; menos de 70 %, rojo.',
    unavailableText: 'Disponible cuando esté el pago a término',
    categoryLabel: 'Carrera',
    emptyTitle: 'Sin datos este mes',
    emptyDescription: 'Aparece cuando haya facturas con vencimiento en el mes.',
    unit: 'percent',
    domainMax: 100,
    seriesLabel: 'Pago a término',
    build(metric, month, programNames) {
      return keysWithPrefix(metric, ON_TIME_PROGRAM_PREFIX)
        .map((key) => {
          const id = key.slice(ON_TIME_PROGRAM_PREFIX.length);
          const percent = valueAt(metric, key, month);
          return percent == null ? null : { label: programNames.get(id) ?? `Carrera ${id}`, value: Number(percent), color: onTimeColor(Number(percent)) };
        })
        .filter(Boolean)
        .sort((first, second) => second.value - first.value);
    },
  },
  {
    id: 'overdue-students-by-age',
    title: 'Deuda por antigüedad en alumnos',
    subtitle: 'Cantidad de alumnos por tramo de atraso',
    info: 'Cada alumno cuenta una vez, en el tramo de su deuda vencida más vieja. Es la foto de hoy: solo hay dato en el mes en curso. Color: hasta 30 días, acento; de 31 a 60, ámbar; más de 60, rojo.',
    unavailableText: 'Disponible cuando esté el stock de deuda',
    categoryLabel: 'Tramo',
    emptyTitle: 'Sin datos este mes',
    emptyDescription: 'La foto de alumnos por tramo solo existe para el mes en curso.',
    unit: 'count',
    seriesLabel: 'Alumnos',
    valueLabel: (value) => `${value} ${value === 1 ? 'alumno' : 'alumnos'}`,
    build(metric, month) {
      const rows = Object.entries(AGE_BUCKET_LABELS).map(([bucket, label]) => {
        const students = valueAt(metric, `students.${bucket}`, month);
        return students == null ? null : { label, value: Number(students), color: AGE_BAR_COLORS[bucket] };
      });
      return rows.every((row) => row === null) ? [] : rows.filter(Boolean);
    },
  },
];

export const KPI_PANEL_IDS = ['on-time-payment', 'issued-invoices', 'late-fees'];

export function issuedInvoiceCount(metric, month) {
  const index = metric?.months?.indexOf(month) ?? -1;
  if (index < 0) return null;
  return sumCounts(keysWithPrefix(metric, 'count.').map((key) => seriesOf(metric, key).values[index]));
}
