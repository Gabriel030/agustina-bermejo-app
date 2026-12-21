import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';
const MAX_SIZE = 100;
const STANDING_RANK = { BLOCKED: 2, OVERDUE: 1, UP_TO_DATE: 0 };

const LOGISTICS = 'Logística y Transporte';
const SAFETY = 'Seguridad e Higiene';
const MARKETING = 'Marketing Digital';
const ADMINISTRATION = 'Administración de Empresas';

const ars = (amount) => ({ amount: Number(amount).toFixed(2), currency: 'ARS' });

const row = (studentId, lastName, firstName, file, dni, careerName, overdueInstallments, debt, lastPaymentDate, standing) => ({
  studentId,
  fullName: `${lastName}, ${firstName}`,
  file,
  dni,
  careerName,
  overdueInstallments,
  overdueDebt: debt === null ? null : ars(debt),
  lastPaymentDate,
  standing,
});

const namedStudents = [
  row(101, 'Cabral', 'Romina', 'L-0412', '30111222', LOGISTICS, 3, 186000, '2026-10-14', 'BLOCKED'),
  row(102, 'Quiroga', 'Dario', 'L-0533', '31222333', LOGISTICS, 2, 124500, '2026-09-30', 'BLOCKED'),
  row(103, 'Ferrari', 'Gonzalo', 'L-0415', '32333444', LOGISTICS, 2, 124000, '2026-10-02', 'OVERDUE'),
  row(104, 'Ortiz', 'Micaela', 'S-0208', '33444555', SAFETY, 1, 62000, '2026-11-05', 'OVERDUE'),
  row(105, 'Benítez', 'Lucía', 'S-0231', '34555666', SAFETY, 1, 62000, '2026-11-09', 'OVERDUE'),
  row(106, 'Aguirre', 'Tomás', 'M-0117', '35666777', MARKETING, 1, 58500, '2026-11-11', 'OVERDUE'),
  row(107, 'Olivera', 'Martín', 'L-0301', '36777888', LOGISTICS, 0, null, '2026-12-02', 'UP_TO_DATE'),
  row(108, 'Núñez', 'Paula', 'S-0150', '37888999', SAFETY, 0, null, '2026-12-01', 'UP_TO_DATE'),
  row(109, 'Luna', 'Federico', 'M-0098', '38999000', MARKETING, 0, null, '2026-12-03', 'UP_TO_DATE'),
  row(110, 'Ríos', 'Camila', 'A-0044', '39000111', ADMINISTRATION, 0, null, '2026-11-28', 'UP_TO_DATE'),
  row(111, 'Ibarra', 'Julieta', 'M-0102', '40111222', MARKETING, 0, null, '2026-11-27', 'UP_TO_DATE'),
  row(112, 'Cardozo', 'Ramiro', 'L-0322', '41222333', LOGISTICS, 0, null, '2026-11-25', 'UP_TO_DATE'),
];

const FIRST_NAMES = ['Ana', 'Bruno', 'Carla', 'Diego', 'Elena', 'Facundo', 'Gabriela', 'Hernán', 'Inés', 'Joaquín', 'Karina'];
const LAST_NAMES = ['Acosta', 'Barrios', 'Campos', 'Domínguez', 'Escobar', 'Fernández', 'Gómez', 'Herrera', 'Juárez', 'Lopez', 'Medina', 'Navarro', 'Peralta'];
const CAREERS = [LOGISTICS, SAFETY, MARKETING, ADMINISTRATION];
const GENERATED_UP_TO_DATE = 43;

const generatedStudents = Array.from({ length: GENERATED_UP_TO_DATE }, (_, index) =>
  row(
    200 + index,
    LAST_NAMES[index % LAST_NAMES.length],
    FIRST_NAMES[index % FIRST_NAMES.length],
    `G-${String(1000 + index).padStart(4, '0')}`,
    String(42000000 + index * 137),
    CAREERS[index % CAREERS.length],
    0,
    null,
    index % 7 === 0 ? null : `2026-11-${String(1 + (index % 28)).padStart(2, '0')}`,
    'UP_TO_DATE',
  ),
);

export const accountStatementStudents = [...namedStudents, ...generatedStudents];

export const accountStatementSummary = {
  month: '2026-12',
  collected: [{ amount: ars(1176000), payments: 38 }],
  overdueDebt: [ars(1517644)],
  studentsWithOverdue: 6,
  blockedStudents: 2,
  issuedInvoices: 24,
};

const normalize = (text) =>
  String(text)
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase();

const matchesSearch = (student, search) => {
  if (!search) return true;
  return normalize(search)
    .split(/\s+/)
    .filter(Boolean)
    .every((term) => [student.fullName, student.file, student.dni].some((field) => normalize(field).includes(term)));
};

const compareText = (left, right) => normalize(left).localeCompare(normalize(right), 'es');

const compareNullsLast = (left, right, compare, direction) => {
  if (left === null && right === null) return 0;
  if (left === null) return 1;
  if (right === null) return -1;
  return direction * compare(left, right);
};

const debtOf = (student) => (student.overdueDebt ? Number(student.overdueDebt.amount) : 0);

const comparators = {
  STUDENT: (a, b, direction) => direction * compareText(a.fullName, b.fullName),
  CAREER: (a, b, direction) => compareNullsLast(a.careerName, b.careerName, compareText, direction),
  OVERDUE_INSTALLMENTS: (a, b, direction) => direction * (a.overdueInstallments - b.overdueInstallments),
  DEBT: (a, b, direction) => direction * (debtOf(a) - debtOf(b)),
  LAST_PAYMENT: (a, b, direction) => compareNullsLast(a.lastPaymentDate, b.lastPaymentDate, (x, y) => x.localeCompare(y), direction),
  STANDING: (a, b, direction) =>
    direction * (STANDING_RANK[a.standing] - STANDING_RANK[b.standing]) || debtOf(b) - debtOf(a) || compareText(a.fullName, b.fullName),
};

const matchesStatus = (student, status) => {
  if (!status) return true;
  if (status === 'BLOCKED') return student.standing === 'BLOCKED';
  if (status === 'OVERDUE') return student.overdueInstallments > 0;
  return student.overdueInstallments === 0;
};

const invalidRequest = () =>
  HttpResponse.json({ code: 'INVALID_PARAMETER_TYPE', requestId: 'req-mock-0001', retryable: false, violations: [] }, { status: 400 });

export function buildAccountStatementPage(searchParams, students = accountStatementStudents) {
  const status = searchParams.get('status');
  const search = searchParams.get('search')?.trim() ?? '';
  const career = searchParams.get('career');
  const sortBy = searchParams.get('sortBy') ?? 'STANDING';
  const sortDir = searchParams.get('sortDir') ?? 'DESC';
  const page = Math.max(Number(searchParams.get('page') ?? 0), 0);
  const size = Math.min(Math.max(Number(searchParams.get('size') ?? 10), 1), MAX_SIZE);
  if (
    (status && !['BLOCKED', 'OVERDUE', 'UP_TO_DATE'].includes(status)) ||
    !comparators[sortBy] ||
    !['ASC', 'DESC'].includes(sortDir)
  ) {
    return null;
  }
  const direction = sortDir === 'ASC' ? 1 : -1;
  const scoped = students.filter((student) => matchesSearch(student, search) && (!career || student.careerName === career));
  const filtered = scoped.filter((student) => matchesStatus(student, status));
  const sorted = [...filtered].sort((a, b) => comparators[sortBy](a, b, direction) || a.studentId - b.studentId);
  const careers = [...new Set(students.filter((student) => matchesSearch(student, search)).map((student) => student.careerName).filter(Boolean))].sort(compareText);
  return {
    items: sorted.slice(page * size, page * size + size),
    page,
    size,
    totalElements: filtered.length,
    counts: {
      all: scoped.length,
      blocked: scoped.filter((student) => student.standing === 'BLOCKED').length,
      overdue: scoped.filter((student) => student.overdueInstallments > 0).length,
      upToDate: scoped.filter((student) => student.overdueInstallments === 0).length,
    },
    careers,
  };
}

export const accountStatementHandlers = [
  http.get(`${API}/billing/account-statements/summary`, () => HttpResponse.json(accountStatementSummary)),
  http.get(`${API}/billing/account-statements`, ({ request }) => {
    const body = buildAccountStatementPage(new URL(request.url).searchParams);
    return body ? HttpResponse.json(body) : invalidRequest();
  }),
];
