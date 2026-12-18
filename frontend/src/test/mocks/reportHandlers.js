import { http, HttpResponse } from 'msw';
import { reportCatalog, reportSignatories, statusMatrix } from '@/test/fixtures/reports';

const API = 'http://localhost:8080';

export const reportHandlers = [
  http.get(`${API}/reports/catalog`, () => HttpResponse.json(reportCatalog())),
  http.get(`${API}/reports/status-matrix`, () => HttpResponse.json(statusMatrix())),
  http.get(`${API}/reports/status-matrix/export`, () =>
    new HttpResponse(new Uint8Array([37, 80, 68, 70]), {
      headers: {
        'Content-Type': 'application/pdf',
        'Content-Disposition': 'attachment; filename="matriz-de-estados-2026-12-14.pdf"',
      },
    }),
  ),
  http.get(`${API}/reports/STATUS_MATRIX/signatories`, () => HttpResponse.json(reportSignatories())),
  http.put(`${API}/reports/STATUS_MATRIX/signatories`, async ({ request }) => {
    const body = await request.json().catch(() => ({}));
    return HttpResponse.json(reportSignatories({ configured: body.firstSignatoryId != null }));
  }),
];
