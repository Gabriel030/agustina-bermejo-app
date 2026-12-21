export function combinedRiskItem(overrides = {}) {
  return {
    studentId: 501,
    firstName: 'Ana',
    lastName: 'Pérez',
    documentNumber: '30111222',
    programId: 7,
    programName: 'Tecnicatura en Programación',
    signals: ['ATTENDANCE', 'FAILED_SUBJECTS'],
    ...overrides,
  };
}

export function combinedRiskResponse(overrides = {}) {
  const items = overrides.items ?? [combinedRiskItem()];
  return {
    items,
    total: items.length,
    page: 0,
    size: 20,
    overdueSignalEvaluated: false,
    includesImportedData: false,
    insufficientData: false,
    ...overrides,
  };
}
