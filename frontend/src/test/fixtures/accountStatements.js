export function accountStatementFixture(overrides = {}) {
  return {
    studentId: 2,
    fullName: 'Acosta, Martina',
    file: 'L-0412',
    dni: '28016166',
    careerName: 'Profesorado de Educación Inicial',
    overdueInstallments: 0,
    overdueDebt: null,
    lastPaymentDate: '2026-12-10',
    standing: 'UP_TO_DATE',
    ...overrides,
  };
}

export function accountStatementsPageFixture(items = [accountStatementFixture()], overrides = {}) {
  return {
    items,
    page: 0,
    size: 10,
    totalElements: items.length,
    counts: { all: items.length, blocked: 0, overdue: 0, upToDate: items.length },
    careers: [...new Set(items.map((item) => item.careerName).filter(Boolean))].sort(),
    ...overrides,
  };
}

export function accountStatementsSummaryFixture(overrides = {}) {
  return {
    month: '2026-12',
    collected: [{ amount: { amount: '1176000.00', currency: 'ARS' }, payments: 38 }],
    overdueDebt: [{ amount: '1517644.00', currency: 'ARS' }],
    studentsWithOverdue: 6,
    blockedStudents: 2,
    issuedInvoices: 24,
    ...overrides,
  };
}
