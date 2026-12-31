import { beforeEach, describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { AdministrativoSubjects } from './AdministrativoSubjects';
import { subjectFixture } from '@/test/fixtures/subjects';
import { writeTabRole } from '@/lib/activeRole';

beforeEach(() => writeTabRole('ADMINISTRATIVO'));

const API = 'http://localhost:8080';
const ROUTE = '/gestion-academica';

function serveSubjects(subjectsByStatus) {
  server.use(
    http.get(`${API}/subjects`, ({ request }) => {
      const status = new URL(request.url).searchParams.get('status');
      return HttpResponse.json(subjectsByStatus[status] ?? []);
    }),
  );
}

function evaluationGroup() {
  return screen.getByRole('group', { name: 'Filtrar materias por evaluación' });
}

describe('AdministrativoSubjects · materias sin evaluación', () => {
  it('marks a subject without evaluation with a Sin evaluación pill and leaves the others unmarked', async () => {
    serveSubjects({
      ACTIVE: [
        subjectFixture({ id: 1, code: 'MAT1', name: 'Matemática I', evaluationSchemeId: 7 }),
        subjectFixture({ id: 2, code: 'FIS1', name: 'Física I', evaluationSchemeId: null }),
      ],
    });
    renderWithProviders(<AdministrativoSubjects />, { route: ROUTE });

    const physicsRow = (await screen.findByText('Física I')).closest('tr');
    const mathRow = screen.getByText('Matemática I').closest('tr');
    expect(within(physicsRow).getByText('Sin evaluación')).toBeInTheDocument();
    expect(within(mathRow).queryByText('Sin evaluación')).not.toBeInTheDocument();
  });

  it('filters the status list down to the subjects without evaluation when Sin evaluación is chosen', async () => {
    serveSubjects({
      ACTIVE: [
        subjectFixture({ id: 1, code: 'MAT1', name: 'Matemática I', evaluationSchemeId: 7 }),
        subjectFixture({ id: 2, code: 'FIS1', name: 'Física I', evaluationSchemeId: null }),
        subjectFixture({ id: 3, code: 'QUI1', name: 'Química I', evaluationSchemeId: null }),
      ],
    });
    const user = userEvent.setup();
    renderWithProviders(<AdministrativoSubjects />, { route: ROUTE });
    await screen.findByText('Matemática I');

    await user.click(within(evaluationGroup()).getByRole('button', { name: /Sin evaluación/ }));

    expect(within(evaluationGroup()).getByRole('button', { name: /Sin evaluación/ })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.queryByText('Matemática I')).not.toBeInTheDocument();
    expect(screen.getByText('Física I')).toBeInTheDocument();
    expect(screen.getByText('Química I')).toBeInTheDocument();
  });

  it('counts all subjects of the status under Todas and only the ones without evaluation under Sin evaluación', async () => {
    serveSubjects({
      ACTIVE: [
        subjectFixture({ id: 1, code: 'MAT1', name: 'Matemática I', evaluationSchemeId: 7 }),
        subjectFixture({ id: 2, code: 'FIS1', name: 'Física I', evaluationSchemeId: null }),
        subjectFixture({ id: 3, code: 'QUI1', name: 'Química I', evaluationSchemeId: null }),
      ],
      INACTIVE: [subjectFixture({ id: 4, code: 'HIS1', name: 'Historia', status: 'INACTIVE', evaluationSchemeId: null })],
    });
    const user = userEvent.setup();
    renderWithProviders(<AdministrativoSubjects />, { route: ROUTE });

    expect(await within(evaluationGroup()).findByRole('button', { name: /Todas 3/ })).toBeInTheDocument();
    expect(within(evaluationGroup()).getByRole('button', { name: /Sin evaluación 2/ })).toBeInTheDocument();

    await user.click(await screen.findByRole('button', { name: /^Inactivas/ }));

    expect(await within(evaluationGroup()).findByRole('button', { name: /Todas 1/ })).toBeInTheDocument();
    expect(within(evaluationGroup()).getByRole('button', { name: /Sin evaluación 1/ })).toBeInTheDocument();
  });

  it('links each subject name to its evaluation page', async () => {
    serveSubjects({ ACTIVE: [subjectFixture({ id: 1, code: 'MAT1', name: 'Matemática I', evaluationSchemeId: null })] });
    renderWithProviders(<AdministrativoSubjects />, { route: ROUTE });

    expect(await screen.findByRole('link', { name: 'Matemática I' })).toHaveAttribute('href', `${ROUTE}/1`);
  });

  it('explains that every subject has an evaluation when the filter has nothing left and offers to show all', async () => {
    serveSubjects({
      ACTIVE: [
        subjectFixture({ id: 1, code: 'MAT1', name: 'Matemática I', evaluationSchemeId: 7 }),
        subjectFixture({ id: 2, code: 'FIS1', name: 'Física I', evaluationSchemeId: 8 }),
      ],
    });
    const user = userEvent.setup();
    renderWithProviders(<AdministrativoSubjects />, { route: ROUTE });
    await screen.findByText('Matemática I');

    await user.click(within(evaluationGroup()).getByRole('button', { name: /Sin evaluación/ }));

    expect(await screen.findByText('Todas las materias tienen evaluación')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Ver todas las materias' }));

    expect(await screen.findByText('Matemática I')).toBeInTheDocument();
    expect(within(evaluationGroup()).getByRole('button', { name: /Todas/ })).toHaveAttribute('aria-pressed', 'true');
  });
});
