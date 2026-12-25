import { http, HttpResponse } from 'msw';
import { regularNotAttending, reportCatalog, reportSignatories, statusMatrix, studentRoster } from '@/test/fixtures/reports';

const API = 'http://localhost:8080';

function pdfExport(filename) {
  return new HttpResponse(new Uint8Array([37, 80, 68, 70]), {
    headers: {
      'Content-Type': 'application/pdf',
      'Content-Disposition': `attachment; filename="${filename}"`,
    },
  });
}

export const reportHandlers = [
  http.get(`${API}/reports/catalog`, () => HttpResponse.json(reportCatalog())),
  http.get(`${API}/reports/status-matrix`, () => HttpResponse.json(statusMatrix())),
  http.get(`${API}/reports/status-matrix/export`, () => pdfExport('matriz-de-estados-2026-12-14.pdf')),
  http.get(`${API}/reports/student-roster`, () => HttpResponse.json(studentRoster())),
  http.get(`${API}/reports/student-roster/export`, () => pdfExport('nomina-de-alumnos-2026-12-25.pdf')),
  http.get(`${API}/reports/regular-not-attending`, () => HttpResponse.json(regularNotAttending())),
  http.get(`${API}/reports/regular-not-attending/export`, () => pdfExport('regulares-sin-cursar-2026-12-25.pdf')),
  http.get(`${API}/reports/STATUS_MATRIX/signatories`, () => HttpResponse.json(reportSignatories())),
  http.put(`${API}/reports/STATUS_MATRIX/signatories`, async ({ request }) => {
    const body = await request.json().catch(() => ({}));
    return HttpResponse.json(reportSignatories({ configured: body.firstSignatoryId != null }));
  }),
];
