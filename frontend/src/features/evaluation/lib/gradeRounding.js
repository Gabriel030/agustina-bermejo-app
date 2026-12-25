export const CONFIGURE_GRADE_ROUNDING_PERMISSION = 'evaluation.configure_grade_rounding';

export const GRADE_ROUNDING_MODES = [
  { value: 'NONE', label: 'Sin redondeo' },
  { value: 'HALF_POINT', label: 'A 0,50' },
  { value: 'NEAREST_INTEGER', label: 'Al entero más cercano' },
  { value: 'UP_TO_INTEGER', label: 'Al entero superior' },
];

export const GRADE_ROUNDING_MODE_LABEL = Object.fromEntries(GRADE_ROUNDING_MODES.map((mode) => [mode.value, mode.label]));

export const GRADE_ROUNDING_SOURCE_LABEL = {
  SUBJECT: 'Propio de la materia',
  INSTITUTE: 'Del instituto',
  DEFAULT: 'Sin configurar',
};

export const FINAL_DECIMALS_OPTIONS = [0, 1, 2];

const FUTURE_YEARS_OFFERED = 2;
const COURSEWORK_EXAMPLES = [640, 675];
const FINAL_EXAMPLE = 725;

function roundHundredths(mode, hundredths, decimals) {
  if (mode === 'HALF_POINT') return Math.floor((hundredths * 2 + 50) / 100) * 50;
  if (mode === 'NEAREST_INTEGER') return Math.floor((hundredths + 50) / 100) * 100;
  if (mode === 'UP_TO_INTEGER') return Math.ceil(hundredths / 100) * 100;
  const unit = 10 ** (2 - decimals);
  return Math.floor((hundredths + unit / 2) / unit) * unit;
}

function decimalsShown(mode, decimals) {
  if (mode === 'HALF_POINT') return 1;
  if (mode === 'NONE') return decimals;
  return 0;
}

export function formatGradeHundredths(hundredths, decimals) {
  return (hundredths / 100).toFixed(decimals).replace('.', ',');
}

function exampleOutcome(mode, hundredths, decimals) {
  return formatGradeHundredths(roundHundredths(mode, hundredths, decimals), decimalsShown(mode, decimals));
}

export function courseworkExamples(mode) {
  return COURSEWORK_EXAMPLES.map((hundredths) => ({
    entered: formatGradeHundredths(hundredths, 2),
    stored: exampleOutcome(mode, hundredths, 2),
  }));
}

export function finalExample(mode, decimals) {
  return { entered: formatGradeHundredths(FINAL_EXAMPLE, 2), stored: exampleOutcome(mode, FINAL_EXAMPLE, decimals) };
}

export function gradeRoundingDraft(inForce) {
  return {
    courseworkMode: inForce.courseworkMode,
    finalMode: inForce.finalMode,
    finalDecimals: inForce.finalDecimals,
    effectiveFromYear: inForce.year,
  };
}

export function effectiveYearOptions(inForce) {
  return Array.from({ length: FUTURE_YEARS_OFFERED + 1 }, (_, offset) => inForce.year + offset);
}

export function describeFinalRounding(mode, decimals) {
  if (mode !== 'NONE') return GRADE_ROUNDING_MODE_LABEL[mode];
  return `Sin redondeo, ${decimals} ${decimals === 1 ? 'decimal' : 'decimales'}`;
}

export function describeCourseworkRounding(mode) {
  return mode === 'NONE' ? 'Sin redondeo, 2 decimales' : GRADE_ROUNDING_MODE_LABEL[mode];
}

function sameRule(inForce, draft) {
  return (
    inForce.courseworkMode === draft.courseworkMode &&
    inForce.finalMode === draft.finalMode &&
    (draft.finalMode !== 'NONE' || inForce.finalDecimals === draft.finalDecimals)
  );
}

export function hasGradeRoundingChanges(inForce, draft) {
  return !sameRule(inForce, draft);
}

export function gradeRoundingChangeRows(inForce, draft) {
  const courseworkChanged = inForce.courseworkMode !== draft.courseworkMode;
  const finalChanged = inForce.finalMode !== draft.finalMode || (draft.finalMode === 'NONE' && inForce.finalDecimals !== draft.finalDecimals);
  const rows = [];
  if (courseworkChanged) {
    const [first] = courseworkExamples(draft.courseworkMode);
    rows.push({
      key: 'courseworkMode',
      label: 'Redondeo de la cursada',
      today: describeCourseworkRounding(inForce.courseworkMode),
      next: describeCourseworkRounding(draft.courseworkMode),
      difference: `${first.entered} se guarda como ${first.stored}`,
    });
  }
  if (finalChanged) {
    const example = finalExample(draft.finalMode, draft.finalDecimals);
    rows.push({
      key: 'finalMode',
      label: 'Redondeo del examen final',
      today: describeFinalRounding(inForce.finalMode, inForce.finalDecimals),
      next: describeFinalRounding(draft.finalMode, draft.finalDecimals),
      difference: `${example.entered} se guarda como ${example.stored}`,
    });
  }
  rows.push({
    key: 'effectiveFromYear',
    label: 'Rige desde',
    today: '—',
    next: `Ciclo lectivo ${draft.effectiveFromYear}`,
    difference: 'Los cierres confirmados no cambian',
  });
  return rows;
}

export function gradeRoundingPayload(draft, inForce) {
  return {
    courseworkMode: draft.courseworkMode,
    finalMode: draft.finalMode,
    finalDecimals: draft.finalMode === 'NONE' ? draft.finalDecimals : inForce.finalDecimals,
  };
}
