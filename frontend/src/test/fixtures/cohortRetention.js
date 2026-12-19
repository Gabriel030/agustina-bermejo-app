export function cohortRetentionItem(overrides = {}) {
  return {
    cohortId: 31,
    cohortCode: '2026-1C',
    programId: 7,
    programName: 'Tecnicatura en Programación',
    enrolled: 40,
    active: 33,
    graduated: 0,
    droppedOut: 5,
    otherWithdrawn: 2,
    retentionPercent: 87.5,
    includesImportedData: false,
    startedCoursework: 0,
    reachedHalfway: 0,
    insufficientData: false,
    ...overrides,
  };
}
