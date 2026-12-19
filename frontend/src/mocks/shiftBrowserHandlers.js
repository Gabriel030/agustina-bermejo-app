import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';

const ranges = [
  { shift: 'MORNING', startTime: '08:00:00', endTime: '12:00:00', active: true },
  { shift: 'AFTERNOON', startTime: '14:00:00', endTime: '18:00:00', active: true },
  { shift: 'EVENING', startTime: '18:30:00', endTime: '22:00:00', active: true },
];

const SECTIONS_IN_EVENING = ['Marketing Digital – Comisión Noche', 'Diseño Gráfico – Comisión Noche'];

export const shiftBrowserHandlers = [
  http.get(`${API}/shift-ranges`, () => HttpResponse.json(ranges)),
  http.put(`${API}/shift-ranges`, async ({ request }) => {
    const body = await request.json();
    const evening = body.ranges.find((range) => range.shift === 'EVENING');
    if (evening && evening.active === false) {
      return HttpResponse.json(
        { code: 'SHIFT_CHANGE_LEAVES_SECTIONS_WITHOUT_SHIFT', requestId: 'req-mock', retryable: false, violations: [], details: { sectionNames: SECTIONS_IN_EVENING } },
        { status: 409 },
      );
    }
    body.ranges.forEach((incoming) => {
      const index = ranges.findIndex((range) => range.shift === incoming.shift);
      ranges[index] = { shift: incoming.shift, startTime: `${incoming.startTime.slice(0, 5)}:00`, endTime: `${incoming.endTime.slice(0, 5)}:00`, active: incoming.active ?? true };
    });
    return HttpResponse.json(ranges);
  }),
];
