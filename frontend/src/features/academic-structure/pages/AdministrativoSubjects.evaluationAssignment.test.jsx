import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { useLocation } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { AdministrativoSubjects } from './AdministrativoSubjects';
import { subjectFixture } from '@/test/fixtures/subjects';

const API = 'http://localhost:8080';
const BANK_ROUTE = '/administrativo/gestion-academica';
const ASSIGNMENT_PERMISSION = 'academicstructure.assign_subject_evaluation_scheme';

function LocationProbe() {
  const location = useLocation();
  return <output data-testid="location">{`${location.pathname}${location.search}`}</output>;
}

function serveSubjects(subjects) {
  server.use(http.get(`${API}/subjects`, () => HttpResponse.json(subjects)));
}

function servePermissions(permissionCodes) {
  server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes })));
}

function renderBank() {
  return renderWithProviders(
    <>
      <AdministrativoSubjects />
      <LocationProbe />
    </>,
    { route: BANK_ROUTE },
  );
}

const SUBJECTS = [
  subjectFixture({ id: 1, code: 'MAT1', name: 'Matemática I', evaluationSchemeId: null }),
  subjectFixture({ id: 2, code: 'FIS1', name: 'Física I', evaluationSchemeId: null }),
  subjectFixture({ id: 3, code: 'QUI1', name: 'Química I', evaluationSchemeId: 7 }),
];

describe('AdministrativoSubjects · asignación de evaluación', () => {
  it('selects subjects one by one and with Seleccionar todas, then opens the assignment with them', async () => {
    serveSubjects(SUBJECTS);
    servePermissions([ASSIGNMENT_PERMISSION]);
    const user = userEvent.setup();
    renderBank();

    await user.click(await screen.findByRole('checkbox', { name: 'Seleccionar Física I' }));
    expect(await screen.findByText('1 seleccionada')).toBeInTheDocument();

    await user.click(screen.getByRole('checkbox', { name: 'Seleccionar todas' }));
    expect(await screen.findByText('3 seleccionadas')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Asignar evaluación…' }));

    expect(screen.getByTestId('location')).toHaveTextContent(
      '/administrativo/gestion-academica/asignar-evaluacion?seleccion=2,1,3',
    );
  });

  it('keeps the bank in place when a checkbox is clicked instead of opening the subject', async () => {
    serveSubjects(SUBJECTS);
    servePermissions([ASSIGNMENT_PERMISSION]);
    const user = userEvent.setup();
    renderBank();

    await user.click(await screen.findByRole('checkbox', { name: 'Seleccionar Física I' }));

    expect(await screen.findByTestId('location')).toHaveTextContent(/^\/administrativo\/gestion-academica\?seleccion=2$/);
  });

  it('hides the selection and explains the read-only access without the assignment permission', async () => {
    serveSubjects(SUBJECTS);
    servePermissions([]);
    renderBank();

    expect(await screen.findByText('Matemática I')).toBeInTheDocument();
    expect(screen.queryByRole('checkbox', { name: 'Seleccionar todas' })).not.toBeInTheDocument();
    expect(screen.getByText(/La evaluación de cada materia la definen Dirección y Administración/)).toBeInTheDocument();
  });
});
