export const REGIMES = {
  PROMOTIONAL: 'PROMOTIONAL',
  MANDATORY_FINAL: 'MANDATORY_FINAL',
  NO_FINAL: 'NO_FINAL',
};

export const REGIME_OPTIONS = [
  { value: REGIMES.PROMOTIONAL, label: 'Promocional' },
  { value: REGIMES.MANDATORY_FINAL, label: 'Final obligatorio' },
  { value: REGIMES.NO_FINAL, label: 'Sin final' },
];

export const PERIOD_TYPE_OPTIONS = [
  { value: 'QUARTERLY', label: 'Cuatrimestral' },
  { value: 'BIMONTHLY', label: 'Bimestral' },
  { value: 'ANNUAL', label: 'Anual' },
];

export const EXAM_COUNT_OPTIONS = [1, 2, 3, 4];
export const COURSEWORK_COUNT_OPTIONS = [0, 1, 2, 3];
export const MAX_RECOVERY_QUOTA = 10;

export function defaultEvaluation() {
  return {
    regime: REGIMES.PROMOTIONAL,
    examCountExpected: 2,
    tpCountExpected: 0,
    minRegularGrade: '4',
    promotionMinGrade: '7',
    minApprovalGrade: '6',
    recoveryQuota: '1',
  };
}

export function periodTypeLabel(periodType) {
  return PERIOD_TYPE_OPTIONS.find((option) => option.value === periodType)?.label ?? null;
}

export function evaluationFromScheme(scheme) {
  const regime = scheme.hasFinal
    ? (scheme.promotionMinGrade != null ? REGIMES.PROMOTIONAL : REGIMES.MANDATORY_FINAL)
    : REGIMES.NO_FINAL;
  return {
    regime,
    examCountExpected: scheme.examCountExpected,
    tpCountExpected: scheme.tpCountExpected ?? 0,
    minRegularGrade: String(scheme.minRegularGrade),
    promotionMinGrade: scheme.promotionMinGrade != null ? String(scheme.promotionMinGrade) : '7',
    minApprovalGrade: String(scheme.minApprovalGrade),
    recoveryQuota: String(scheme.recoveryQuota ?? 1),
  };
}

function inScale(value) {
  const number = Number(value);
  return value !== '' && !Number.isNaN(number) && number >= 1 && number <= 10;
}

export function evaluationProblems(form) {
  const problems = {};
  const hasFinal = form.regime !== REGIMES.NO_FINAL;
  if (hasFinal && !inScale(form.minRegularGrade)) {
    problems.minRegularGrade = 'Ingresá una nota del 1 al 10.';
  }
  if (!inScale(form.minApprovalGrade)) {
    problems.minApprovalGrade = 'Ingresá una nota del 1 al 10.';
  } else if (hasFinal && inScale(form.minRegularGrade) && Number(form.minApprovalGrade) < Number(form.minRegularGrade)) {
    problems.minApprovalGrade = 'La nota para aprobar el final no puede ser menor que el mínimo para ir a final.';
  }
  if (form.regime === REGIMES.PROMOTIONAL) {
    if (!inScale(form.promotionMinGrade)) {
      problems.promotionMinGrade = 'Ingresá una nota del 1 al 10.';
    } else if (
      (inScale(form.minRegularGrade) && Number(form.promotionMinGrade) < Number(form.minRegularGrade))
      || (inScale(form.minApprovalGrade) && Number(form.promotionMinGrade) < Number(form.minApprovalGrade))
    ) {
      problems.promotionMinGrade = 'El mínimo para promocionar no puede ser menor que el de ir a final ni que el de aprobar el final.';
    }
  }
  const quota = Number(form.recoveryQuota);
  if (form.recoveryQuota === '' || !Number.isInteger(quota) || quota < 0 || quota > MAX_RECOVERY_QUOTA) {
    problems.recoveryQuota = `El máximo de recuperatorios va de 0 a ${MAX_RECOVERY_QUOTA}.`;
  }
  return problems;
}

export function isEvaluationValid(form) {
  return Object.keys(evaluationProblems(form)).length === 0;
}

function plural(count, singular, pluralForm) {
  return `${count} ${count === 1 ? singular : pluralForm}`;
}

export function evaluationSchemeName(form) {
  const parts = [plural(form.examCountExpected, 'parcial', 'parciales')];
  if (form.tpCountExpected > 0) parts.push(plural(form.tpCountExpected, 'TP', 'TPs'));
  if (form.regime === REGIMES.PROMOTIONAL) {
    parts.push(`promocional ${form.promotionMinGrade}`, `final ${form.minRegularGrade}/${form.minApprovalGrade}`);
  } else if (form.regime === REGIMES.MANDATORY_FINAL) {
    parts.push(`final obligatorio ${form.minRegularGrade}/${form.minApprovalGrade}`);
  } else {
    parts.push(`sin final ${form.minApprovalGrade}`);
  }
  parts.push(plural(Number(form.recoveryQuota), 'recuperatorio', 'recuperatorios'));
  return parts.join(' · ');
}

export function evaluationSchemePayload(form) {
  const hasFinal = form.regime !== REGIMES.NO_FINAL;
  return {
    name: evaluationSchemeName(form),
    examCountExpected: Number(form.examCountExpected),
    tpCountExpected: Number(form.tpCountExpected),
    hasFinal,
    finalWeight: null,
    aggregationMethod: 'SIMPLE_AVERAGE',
    minRegularGrade: Number(hasFinal ? form.minRegularGrade : form.minApprovalGrade),
    minApprovalGrade: Number(form.minApprovalGrade),
    promotionMinGrade: form.regime === REGIMES.PROMOTIONAL ? Number(form.promotionMinGrade) : null,
    notes: null,
    recoveryQuota: Number(form.recoveryQuota),
  };
}

export function findMatchingScheme(schemes, form) {
  const wanted = evaluationSchemePayload(form);
  return (schemes ?? []).find((scheme) => (
    scheme.examCountExpected === wanted.examCountExpected
    && (scheme.tpCountExpected ?? 0) === wanted.tpCountExpected
    && Boolean(scheme.hasFinal) === wanted.hasFinal
    && Number(scheme.minRegularGrade) === wanted.minRegularGrade
    && Number(scheme.minApprovalGrade) === wanted.minApprovalGrade
    && (scheme.promotionMinGrade == null ? null : Number(scheme.promotionMinGrade)) === wanted.promotionMinGrade
    && (scheme.recoveryQuota ?? 1) === wanted.recoveryQuota
  )) ?? null;
}

export function evaluationSummaryLines(form, periodType) {
  const header = [
    periodTypeLabel(periodType),
    plural(form.examCountExpected, 'parcial', 'parciales'),
    form.tpCountExpected > 0 ? plural(form.tpCountExpected, 'TP', 'TPs') : null,
  ].filter(Boolean).join(' · ');
  const lines = [header];
  if (form.regime === REGIMES.PROMOTIONAL) {
    lines.push(`Promocional desde ${form.promotionMinGrade}. Cada parcial debe llegar al mínimo, sin promediar.`);
    lines.push(`Con ${form.minRegularGrade} o más en cada parcial va a final y lo aprueba con ${form.minApprovalGrade}.`);
  } else if (form.regime === REGIMES.MANDATORY_FINAL) {
    lines.push(`Final obligatorio. Con ${form.minRegularGrade} o más en cada parcial va a final y lo aprueba con ${form.minApprovalGrade}.`);
  } else {
    lines.push(`Sin final. Aprueba si cada parcial llega a ${form.minApprovalGrade}; la nota final es el promedio. Si alguno no llega, desaprueba.`);
  }
  const quota = Number(form.recoveryQuota);
  lines.push(quota === 0 ? 'Sin recuperatorios.' : `Hasta ${plural(quota, 'recuperatorio', 'recuperatorios')} por alumno.`);
  return lines;
}
