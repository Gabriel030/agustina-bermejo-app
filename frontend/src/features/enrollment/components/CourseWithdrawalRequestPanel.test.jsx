import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { CourseWithdrawalRequestPanel } from '@/features/enrollment/components/CourseWithdrawalRequestPanel';

const API = 'http://localhost:8080';
const ENROLLMENT = { id: 7, courseName: 'Fotografía digital', status: 'ENROLLED' };

function request(overrides) {
  return {
    id: 3,
    courseEnrollmentId: 7,
    status: 'PENDING',
    reason: null,
    requestedAt: '2026-12-30T10:00:00',
    resolvedAt: null,
    rejectionReason: null,
    ...overrides,
  };
}

function givenRequests(requests) {
  server.use(http.get(`${API}/me/course-enrollments/7/withdrawal-requests`, () => HttpResponse.json(requests)));
}

async function sendRequest(user) {
  await user.click(await screen.findByRole('button', { name: 'Pedir la baja' }));
  const dialog = screen.getByRole('dialog');
  await user.type(within(dialog).getByLabelText('Motivo (opcional)'), 'Me mudo');
  await user.click(within(dialog).getByRole('button', { name: 'Enviar pedido' }));
}

describe('CourseWithdrawalRequestPanel', () => {
  it('sendsTheRequestWithTheOptionalReason', async () => {
    const user = userEvent.setup();
    let body = null;
    givenRequests([]);
    server.use(
      http.post(`${API}/me/course-enrollments/7/withdrawal-requests`, async ({ request: sent }) => {
        body = await sent.json();
        return HttpResponse.json(request({ id: 1 }), { status: 201 });
      }),
    );
    renderWithProviders(<CourseWithdrawalRequestPanel enrollment={ENROLLMENT} />);

    await sendRequest(user);

    await waitFor(() => expect(body).toEqual({ reason: 'Me mudo' }));
  });

  it('reportsThatNothingChangedWhenSendingFails', async () => {
    const user = userEvent.setup();
    givenRequests([]);
    server.use(
      http.post(`${API}/me/course-enrollments/7/withdrawal-requests`, () =>
        HttpResponse.json(errorBody('COURSE_WITHDRAWAL_ALREADY_REQUESTED'), { status: 409 }),
      ),
    );
    renderWithProviders(<CourseWithdrawalRequestPanel enrollment={ENROLLMENT} />);

    await sendRequest(user);

    expect(await screen.findByRole('alert')).toHaveTextContent('No cambió nada en tu inscripción');
  });

  it('offersToCancelWhileTheRequestIsPending', async () => {
    givenRequests([request()]);
    renderWithProviders(<CourseWithdrawalRequestPanel enrollment={ENROLLMENT} />);

    expect(await screen.findByRole('button', { name: 'Cancelar el pedido' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Pedir la baja' })).not.toBeInTheDocument();
  });

  it('showsTheRejectionReasonAndAllowsAskingAgain', async () => {
    givenRequests([request({ status: 'REJECTED', resolvedAt: '2026-12-22T10:00:00', rejectionReason: 'Pasá por administración' })]);
    renderWithProviders(<CourseWithdrawalRequestPanel enrollment={ENROLLMENT} />);

    expect(await screen.findByText(/Pasá por administración/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Pedir la baja' })).toBeInTheDocument();
  });
});
