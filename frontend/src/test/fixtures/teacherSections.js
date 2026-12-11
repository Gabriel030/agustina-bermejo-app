import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';

export const currentSectionsPath = `${API}/me/teaching-sections/current`;
export const historySectionsPath = `${API}/me/teaching-sections/history`;

export function teacherSummary(overrides = {}) {
  return { currentCount: 23, historyCount: 41, attentionCount: 12, careers: ['Gestión Cultural', 'Prof. Inicial'], ...overrides };
}

export function currentSectionRow(overrides = {}) {
  return {
    kind: 'PROGRAM',
    sectionId: 11,
    subjectName: 'Introducción a la Gestión Cultural',
    sectionName: 'Comisión A',
    code: 'DM01-2026A-01',
    role: 'LEAD',
    careerName: 'Gestión Cultural',
    slots: [{ dayOfWeek: 'MONDAY', startTime: '18:00', endTime: '20:00', classroomName: 'Aula 3' }],
    nextClass: { date: '2026-12-14', startTime: '18:00', assessmentLabel: '1er parcial' },
    studentCount: 28,
    repeatingCount: 2,
    pending: { kind: 'LATE', date: '2026-03-16', count: null, assessmentName: null },
    ...overrides,
  };
}

export function historySectionRow(overrides = {}) {
  return {
    kind: 'PROGRAM',
    sectionId: 31,
    subjectName: 'Pedagogía',
    sectionName: 'Comisión A',
    code: 'PE11-2025C2-01',
    termName: '2º cuatr. 2025',
    studentCount: 31,
    result: { approved: 21, toFinal: 5, free: 2 },
    closureStatus: 'CLOSED',
    ...overrides,
  };
}

export function teacherSectionsPage(items, overrides = {}) {
  return { items, page: 0, size: 10, totalElements: items.length, summary: teacherSummary(), ...overrides };
}

export function mockTeacherSections(server, { current, history } = {}) {
  const requests = { current: [], history: [] };
  server.use(
    http.get(currentSectionsPath, ({ request }) => {
      requests.current.push(Object.fromEntries(new URL(request.url).searchParams));
      return typeof current === 'function' ? current(request) : HttpResponse.json(current ?? teacherSectionsPage([]));
    }),
    http.get(historySectionsPath, ({ request }) => {
      requests.history.push(Object.fromEntries(new URL(request.url).searchParams));
      return typeof history === 'function' ? history(request) : HttpResponse.json(history ?? teacherSectionsPage([]));
    }),
  );
  return requests;
}
