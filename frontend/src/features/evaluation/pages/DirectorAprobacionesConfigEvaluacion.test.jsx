import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DirectorAprobacionesConfigEvaluacion } from './DirectorAprobacionesConfigEvaluacion';

const API = 'http://localhost:8080';

function pendingConfig({ id, subjectSectionId, subjectName, sectionName, sectionCode, leadName }) {
  return {
    id,
    status: 'PENDING_APPROVAL',
    sectionKind: 'PROGRAM',
    subjectSectionId,
    courseSectionId: null,
    subjectName,
    sectionName,
    sectionCode,
    canEdit: false,
    canSubmit: false,
    evaluationConfigDeadline: null,
    evaluationSchemeName: 'Esquema institucional',
    exam1Date: '2026-05-10',
    exam2Date: '2026-06-10',
    exam3Date: '2026-07-10',
    exam4Date: '2026-08-10',
    examCountExpected: 2,
    finalCall1Date: '2026-07-20',
    finalCall2Date: '2026-08-20',
    hasFinal: true,
    instructors: [{ name: leadName, role: 'LEAD' }],
    minApprovalGrade: 4,
    minRegularGrade: 4,
    promotionMinGrade: 7,
    rejectionReason: null,
    reviewedAt: '2026-11-02T09:00:00Z',
    reviewedByName: '',
    submissionWouldBeLate: false,
    submittedAfterDeadline: false,
    submittedAt: '2026-11-03T10:00:00',
    termEndDate: '2026-11-30T00:00:00Z',
    termEnrollmentStart: '2026-03-01T00:00:00Z',
    termStartDate: '2026-03-02T00:00:00Z',
    tp1DueDate: '2026-04-01',
    tp2DueDate: '2026-05-01',
    tp3DueDate: '2026-06-01',
    tpCount: 3,
  };
}

const CONTABILIDAD = pendingConfig({
  id: 42,
  subjectSectionId: 42,
  subjectName: 'Contabilidad I',
  sectionName: 'Comisión A',
  sectionCode: 'CON-1A',
  leadName: 'Marina Fernández',
});

const MATEMATICA = pendingConfig({
  id: 43,
  subjectSectionId: 43,
  subjectName: 'Matemática',
  sectionName: 'Comisión B',
  sectionCode: 'MAT-1B',
  leadName: 'Lucas Giménez',
});

const CONTABILIDAD_TITLE = 'Contabilidad I · Comisión A · CON-1A';
const MATEMATICA_TITLE = 'Matemática · Comisión B · MAT-1B';

function serveConfigs(initial) {
  let pending = initial;
  server.use(
    http.get(`${API}/section-evaluation-configs`, ({ request }) => {
      const status = new URL(request.url).searchParams.get('status');
      return HttpResponse.json(status === 'PENDING_APPROVAL' ? pending : []);
    }),
  );
  return (decidedSectionId) => {
    pending = pending.filter((config) => config.subjectSectionId !== decidedSectionId);
  };
}

describe('DirectorAprobacionesConfigEvaluacion', () => {
  it('approves a configuration from its row after confirming, and the row leaves the list', async () => {
    const decide = serveConfigs([CONTABILIDAD, MATEMATICA]);
    let approvedSectionId = null;
    server.use(
      http.post(`${API}/section-evaluation-configs/:sectionId/approve`, ({ params }) => {
        approvedSectionId = Number(params.sectionId);
        decide(approvedSectionId);
        return HttpResponse.json({ ...CONTABILIDAD, status: 'APPROVED' });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorAprobacionesConfigEvaluacion />);

    await user.click(await screen.findByRole('button', { name: `Aprobar ${CONTABILIDAD_TITLE}` }));
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByRole('button', { name: 'Aprobar' }));

    await waitFor(() => expect(screen.queryByText(CONTABILIDAD_TITLE)).not.toBeInTheDocument());
    expect(screen.getByText(MATEMATICA_TITLE)).toBeInTheDocument();
    expect(approvedSectionId).toBe(42);
  });

  it('rejects a configuration from its row sending the reason to that section', async () => {
    const decide = serveConfigs([CONTABILIDAD, MATEMATICA]);
    const decisions = [];
    server.use(
      http.post(`${API}/section-evaluation-configs/:sectionId/reject`, async ({ params, request }) => {
        decisions.push({ sectionId: Number(params.sectionId), body: await request.json() });
        decide(Number(params.sectionId));
        return HttpResponse.json({ ...MATEMATICA, status: 'REJECTED' });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorAprobacionesConfigEvaluacion />);

    await user.click(await screen.findByRole('button', { name: `Rechazar ${MATEMATICA_TITLE}` }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByRole('textbox'), 'Faltan fechas del TP2');
    await user.click(within(dialog).getByRole('button', { name: 'Rechazar' }));

    await waitFor(() => expect(screen.queryByText(MATEMATICA_TITLE)).not.toBeInTheDocument());
    expect(screen.getByText(CONTABILIDAD_TITLE)).toBeInTheDocument();
    expect(decisions).toEqual([{ sectionId: 43, body: { reason: 'Faltan fechas del TP2' } }]);
  });

  it('does not send a rejection whose reason is shorter than the minimum', async () => {
    const decisions = [];
    serveConfigs([CONTABILIDAD]);
    server.use(
      http.post(`${API}/section-evaluation-configs/:sectionId/reject`, () => {
        decisions.push('sent');
        return HttpResponse.json({ ...CONTABILIDAD, status: 'REJECTED' });
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<DirectorAprobacionesConfigEvaluacion />);

    await user.click(await screen.findByRole('button', { name: `Rechazar ${CONTABILIDAD_TITLE}` }));
    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByRole('textbox'), 'No');
    await user.click(within(dialog).getByRole('button', { name: 'Rechazar' }));

    expect(await within(dialog).findByText('El motivo debe tener al menos 10 caracteres.')).toBeInTheDocument();
    expect(decisions).toEqual([]);
  });
});
