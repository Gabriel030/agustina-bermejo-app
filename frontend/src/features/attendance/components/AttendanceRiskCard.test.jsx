import { describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { attendanceRiskCount } from '@/test/fixtures/attendanceRisk';
import { errorBody } from '@/test/fixtures/errors';
import { AttendanceRiskCard } from './AttendanceRiskCard';

const COUNT_URL = 'http://localhost:8080/analytics/attendance-risk/count';

function mockCount(body, status = 200) {
  server.use(http.get(COUNT_URL, () => HttpResponse.json(body, { status })));
}

function renderCard() {
  return renderWithProviders(<AttendanceRiskCard role="director" />);
}

describe('AttendanceRiskCard', () => {
  it('showsTheTotalAndOneLinkPerRiskStatusToTheFilteredListing', async () => {
    mockCount(attendanceRiskCount({ total: 27, free: 4, nearLimit: 23 }));
    renderCard();

    const card = await screen.findByRole('region', { name: 'Alumnos en riesgo' });
    expect(await within(card).findByText('27')).toBeInTheDocument();
    expect(within(card).getByRole('link', { name: '4 superaron el máximo' })).toHaveAttribute('href', '/director/asistencia/en-riesgo?status=FREE');
    expect(within(card).getByRole('link', { name: '23 cerca del límite' })).toHaveAttribute(
      'href',
      '/director/asistencia/en-riesgo?status=NEAR_LIMIT',
    );
    expect(within(card).getByRole('link', { name: 'Ver listado' })).toHaveAttribute('href', '/director/asistencia/en-riesgo');
  });

  it('saysNobodyIsAtRiskWithoutChipsWhenTheCountIsZero', async () => {
    mockCount(attendanceRiskCount({ total: 0, free: 0, nearLimit: 0 }));
    renderCard();

    const card = await screen.findByRole('region', { name: 'Alumnos en riesgo' });
    expect(await within(card).findByText('Sin alumnos en riesgo')).toBeInTheDocument();
    expect(within(card).queryByRole('link', { name: /máximo/ })).not.toBeInTheDocument();
    expect(within(card).getByRole('link', { name: 'Ver listado' })).toBeInTheDocument();
  });

  it('retriesTheCountWhenItFailsWithoutHidingTheCard', async () => {
    let failing = true;
    server.use(
      http.get(COUNT_URL, () =>
        failing ? HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }) : HttpResponse.json(attendanceRiskCount({ total: 5, free: 2, nearLimit: 3 })),
      ),
    );
    renderCard();

    expect(await screen.findByRole('alert')).toHaveTextContent('No pudimos cargar esta tarjeta');
    failing = false;
    await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    const card = screen.getByRole('region', { name: 'Alumnos en riesgo' });
    expect(await within(card).findByRole('link', { name: '2 superaron el máximo' })).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('explainsAForbiddenCountWithoutLinksToTheListing', async () => {
    mockCount(errorBody('FORBIDDEN'), 403);
    renderCard();

    const card = await screen.findByRole('region', { name: 'Alumnos en riesgo' });
    expect(await within(card).findByText('No tenés acceso a esto')).toBeInTheDocument();
    expect(within(card).queryByRole('link', { name: 'Ver listado' })).not.toBeInTheDocument();
  });
});
