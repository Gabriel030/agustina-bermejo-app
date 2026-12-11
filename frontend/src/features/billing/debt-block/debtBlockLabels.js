export const DEBT_BLOCK_CONTEXTS = [
  { key: 'SUBJECT_ENROLLMENT', label: 'Anotarse a materias', subtitle: 'Aplica cuando el alumno o el personal inscribe a una comisión.' },
  { key: 'FINAL_EXAM', label: 'Rendir finales', subtitle: 'Aplica al inscribirse a una mesa de examen final.' },
];

export const DEBT_BLOCK_CONTEXT_LABELS = Object.fromEntries(DEBT_BLOCK_CONTEXTS.map((context) => [context.key, context.label]));

export const COUNTABLE_INVOICE_TYPES = [
  { key: 'MONTHLY_INSTALLMENT', label: 'Cuotas mensuales' },
  { key: 'ANNUAL_UPFRONT', label: 'Pago anual anticipado' },
  { key: 'ENROLLMENT_FEE', label: 'Matrícula' },
  { key: 'EXAM_FEE', label: 'Derecho de examen' },
  { key: 'RETAKEN_SUBJECT_FEE', label: 'Materia recursada' },
  { key: 'DEGREE_ISSUANCE_FEE', label: 'Emisión de título' },
  { key: 'ADMINISTRATIVE_FEE', label: 'Otros cargos administrativos' },
  { key: 'LATE_FEE', label: 'Recargos por mora' },
];

export function describeRule(rule) {
  if (!rule.blocks) return 'No bloquea';
  if (rule.maxOverdueDocuments === 0) return 'Exige estar al día';
  const noun = rule.maxOverdueDocuments === 1 ? 'vencido' : 'vencidos';
  return `Permite hasta ${rule.maxOverdueDocuments} ${noun}`;
}

export function describeCountedTypes(types) {
  if (!types || types.length === 0) return 'Todo documento vencido';
  return types.map((type) => COUNTABLE_INVOICE_TYPES.find((option) => option.key === type)?.label ?? type).join(', ');
}
