import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';

const SUBJECTS = [
  ['DM01', 'Introducción a la Gestión Cultural', 'Gestión Cultural'],
  ['DM02', 'Políticas Culturales', 'Gestión Cultural'],
  ['DM03', 'Producción de Eventos', 'Gestión Cultural'],
  ['PE11', 'Pedagogía', 'Prof. Inicial'],
  ['PE12', 'Didáctica General', 'Prof. Inicial'],
  ['AS21', 'Bases de Datos', 'Análisis de Sistemas'],
];
const SLOTS = [
  ['MONDAY', '18:00', '20:00', 'Aula 3'],
  ['TUESDAY', '19:30', '21:30', 'Aula 1'],
  ['WEDNESDAY', '18:00', '20:00', 'Lab 2'],
  ['THURSDAY', '20:00', '22:00', 'Aula 5'],
  ['FRIDAY', '18:00', '20:00', 'Aula 2'],
];
const PENDING_BY_SLOT = [
  { kind: 'LATE', date: '2026-03-16', count: null, assessmentName: null },
  { kind: 'REJECTED', date: '2026-12-02', count: null, assessmentName: null },
  { kind: 'GRADES_UNPUBLISHED', date: null, count: 22, assessmentName: '1er parcial' },
  { kind: 'ATTENDANCE_PENDING', date: '2026-12-09', count: null, assessmentName: null },
  { kind: 'AWAITING_DIRECTION', date: '2026-12-02', count: null, assessmentName: null },
  { kind: 'UP_TO_DATE', date: null, count: null, assessmentName: null },
  { kind: 'UP_TO_DATE', date: null, count: null, assessmentName: null },
  { kind: 'UP_TO_DATE', date: null, count: null, assessmentName: null },
];
const PENDING_RANK = ['LATE', 'REJECTED', 'GRADES_UNPUBLISHED', 'ATTENDANCE_PENDING', 'AWAITING_DIRECTION', 'UP_TO_DATE'];
const NEXT_CLASSES = [
  { date: '2026-12-14', startTime: '18:00', assessmentLabel: '1er parcial' },
  { date: '2026-12-16', startTime: '19:30', assessmentLabel: 'TP 2' },
  { date: '2026-12-17', startTime: '18:00', assessmentLabel: null },
  { date: '2026-12-18', startTime: '20:00', assessmentLabel: '2º parcial' },
];

const CURRENT = Array.from({ length: 23 }, (_, index) => {
  const [prefix, subjectName, careerName] = SUBJECTS[index % SUBJECTS.length];
  const sequence = Math.floor(index / SUBJECTS.length);
  const [dayOfWeek, startTime, endTime, classroomName] = SLOTS[index % SLOTS.length];
  return {
    kind: 'PROGRAM',
    sectionId: 100 + index,
    subjectName,
    sectionName: `Comisión ${'ABCD'[sequence]}`,
    code: `${prefix}-2026A-0${sequence + 1}`,
    role: index % 7 === 3 ? 'ASSISTANT' : 'LEAD',
    careerName,
    slots: [{ dayOfWeek, startTime, endTime, classroomName }],
    nextClass: NEXT_CLASSES[index % NEXT_CLASSES.length],
    studentCount: 18 + ((index * 7) % 17),
    repeatingCount: index % 3 === 0 ? 1 + (index % 4) : 0,
    pending: PENDING_BY_SLOT[index % PENDING_BY_SLOT.length],
  };
});

const HISTORY = [
  ['DM01', 'Introducción a la Gestión Cultural', 'Anual 2025', 28, { approved: 21, toFinal: 5, free: 2 }, 'CLOSED'],
  ['DM02', 'Políticas Culturales', 'Anual 2025', 24, { approved: 19, toFinal: 4, free: 1 }, 'CLOSED'],
  ['PE11', 'Pedagogía', '2º cuatr. 2025', 31, null, 'PENDING_APPROVAL'],
].map(([prefix, subjectName, termName, studentCount, result, closureStatus], index) => ({
  kind: 'PROGRAM',
  sectionId: 300 + index,
  subjectName,
  sectionName: `Comisión ${'AB'[index % 2]}`,
  code: `${prefix}-2025A-0${index + 1}`,
  termName,
  studentCount,
  result,
  closureStatus,
}));

function page(items, searchParams, summary) {
  const size = Number(searchParams.get('size')) || 10;
  const current = Number(searchParams.get('page')) || 0;
  return { items: items.slice(current * size, (current + 1) * size), page: current, size, totalElements: items.length, summary };
}

function matches(row, q) {
  return `${row.subjectName} ${row.code}`.toLowerCase().includes(q.toLowerCase());
}

export function teacherSectionsBrowserHandlers() {
  const summary = {
    currentCount: CURRENT.length,
    historyCount: HISTORY.length,
    attentionCount: CURRENT.filter((row) => PENDING_RANK.indexOf(row.pending.kind) < 4).length,
    careers: [...new Set(CURRENT.map((row) => row.careerName))],
  };
  return [
    http.get(`${API}/me/teaching-sections/current`, ({ request }) => {
      const params = new URL(request.url).searchParams;
      const sort = params.get('sort');
      const pending = params.get('pending');
      const rows = CURRENT.filter(
        (row) =>
          matches(row, params.get('q') ?? '') &&
          (!params.get('career') || row.careerName === params.get('career')) &&
          (!pending || (pending === 'ATTENTION' ? PENDING_RANK.indexOf(row.pending.kind) < 4 : row.pending.kind === pending)),
      ).sort((a, b) => {
        if (sort === 'STUDENTS_DESC') return b.studentCount - a.studentCount;
        if (sort === 'STUDENTS_ASC') return a.studentCount - b.studentCount;
        return PENDING_RANK.indexOf(a.pending.kind) - PENDING_RANK.indexOf(b.pending.kind);
      });
      return HttpResponse.json(page(rows, params, summary));
    }),
    http.get(`${API}/me/teaching-sections/history`, ({ request }) => {
      const params = new URL(request.url).searchParams;
      return HttpResponse.json(
        page(
          HISTORY.filter((row) => matches(row, params.get('q') ?? '')),
          params,
          summary,
        ),
      );
    }),
  ];
}
