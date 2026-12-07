export function attendanceRiskItem(overrides = {}) {
  return {
    enrollmentId: 501,
    studentId: 31,
    firstName: 'Lucía',
    lastName: 'Gómez',
    documentNumber: '40111222',
    programId: 7,
    programName: 'Tecnicatura en Programación',
    subjectName: 'Matemática I',
    sectionName: 'Comisión A',
    risk: 'FREE',
    absencePercent: 37.5,
    maxAbsencePercent: 25,
    classesHeld: 8,
    countableAbsences: 3,
    remainingAbsences: 0,
    lastClassDate: '2025-09-08',
    ...overrides,
  };
}

export function attendanceRiskPage(items, overrides = {}) {
  return { items, page: 0, size: 20, totalElements: items.length, ...overrides };
}

export function attendanceRiskCount(overrides = {}) {
  return { total: 2, free: 1, nearLimit: 1, ...overrides };
}
