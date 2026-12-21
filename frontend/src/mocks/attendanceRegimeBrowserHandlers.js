import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';
const REGIME_PATH = `${API}/programs/:id/attendance-regime`;

const regimes = new Map();

function errorBody(code) {
  return { code, requestId: 'req-mock', retryable: false, violations: [] };
}

function regimeOf(programId) {
  return regimes.get(programId) ?? { programId, regime: 'PER_CLASS', classHourMinutes: null };
}

const directorHandlers = [
  http.get(REGIME_PATH, ({ params }) => HttpResponse.json(regimeOf(Number(params.id)))),
  http.put(REGIME_PATH, async ({ params, request }) => {
    const body = await request.json();
    if (body.regime === 'PER_HOUR' && body.classHourMinutes == null) {
      return HttpResponse.json(errorBody('CLASS_HOUR_MINUTES_REQUIRED'), { status: 422 });
    }
    const programId = Number(params.id);
    const saved = { programId, regime: body.regime, classHourMinutes: body.classHourMinutes ?? null };
    regimes.set(programId, saved);
    return HttpResponse.json(saved);
  }),
];

const forbiddenHandlers = [http.all(REGIME_PATH, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 }))];

export function buildAttendanceRegimeBrowserHandlers(roleKey) {
  return roleKey === 'director' ? directorHandlers : forbiddenHandlers;
}
