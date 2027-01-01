import { http, HttpResponse } from 'msw';
import { contractList } from '@/test/fixtures/fromContract';

const API = 'http://localhost:8080';

const HOME_SOURCES = [
  '/program-enrollment-applications/pending',
  '/attendance/justifications',
  '/attendance/change-requests',
  '/exam-boards',
  '/me/section-evaluation-configs',
  '/me/teaching-sections',
  '/me/teaching-sections/progress',
];

export function homeScreenHandlers() {
  return [
    ...HOME_SOURCES.map((path) => http.get(`${API}${path}`, () => HttpResponse.json(contractList(path, [])))),
    ...['/commission-closures', '/debt-block-rules', '/monthly-invoice-runs', '/financial-dashboard', '/institute-settings/notifications/whatsapp']
      .map((path) => http.get(`${API}${path}`, () => new HttpResponse(null, { status: 403 }))),
    http.get(`${API}/students`, () => HttpResponse.json({ items: [], page: 0, size: 1, totalElements: 0 })),
    http.get(`${API}/waitlists`, () => HttpResponse.json({ items: [], page: 0, size: 20, totalElements: 0 })),
  ];
}
