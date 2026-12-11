import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DirectorAprobacionesConfigEvaluacion } from './DirectorAprobacionesConfigEvaluacion';

const API = 'http://localhost:8080';

function config(id, subjectName, code) {
  return {
    id,
    subjectSectionId: id,
    courseSectionId: null,
    sectionKind: 'PROGRAM',
    subjectName,
    sectionName: 'Comisión A',
    code,
    status: 'PENDING_APPROVAL',
    tpCount: 1,
    tp1DueDate: '2026-04-24',
    tp2DueDate: '2026-05-01',
    tp3DueDate: '2026-05-02',
    exam1Date: '2026-05-15',
    exam2Date: '2026-09-11',
    exam3Date: '2026-06-01',
    exam4Date: '2026-06-02',
    finalCall1Date: '2026-12-02',
    finalCall2Date: '2026-12-16',
    rejectionReason: 'x',
    submittedAt: '2026-12-01T10:00:00',
    reviewedByName: 'Marcela',
    reviewedAt: '2026-10-02T10:00:00',
    termStartDate: '2026-03-02T00:00:00',
    termEndDate: '2026-12-11T00:00:00',
    termEnrollmentStart: '2026-02-01T00:00:00',
    evaluationConfigDeadline: null,
    evaluationSchemeName: 'Esquema',
    examCountExpected: 2,
    hasFinal: true,
    minRegularGrade: 4,
    minApprovalGrade: 4,
    promotionMinGrade: 7,
    instructors: [],
    canEdit: false,
    canSubmit: false,
    submittedAfterDeadline: false,
    submissionWouldBeLate: false,
  };
}

describe('DirectorAprobacionesConfigEvaluacion', () => {
  it('showsAndSearchesBySectionCode', async () => {
    server.use(
      http.get(`${API}/section-evaluation-configs`, () =>
        HttpResponse.json([config(1, 'Pedagogía', 'PE11-2026A-01'), config(2, 'Didáctica', 'PE12-2026A-01')]),
      ),
    );

    renderWithProviders(<DirectorAprobacionesConfigEvaluacion />);

    expect(await screen.findByText('PE11-2026A-01')).toBeInTheDocument();
    await userEvent.type(screen.getByPlaceholderText('Buscar por nombre…'), 'PE12');

    expect(screen.queryByText('PE11-2026A-01')).not.toBeInTheDocument();
    expect(screen.getByText('PE12-2026A-01')).toBeInTheDocument();
  });
});
