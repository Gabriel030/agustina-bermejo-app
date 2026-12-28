import { beforeEach, describe, expect, it, vi } from 'vitest';
import { permissionsOf } from '@/test/mocks/rolePermissions';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PadronAlumnos } from './PadronAlumnos';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { roles: ['ADMINISTRATIVO'] } }),
}));

const API = 'http://localhost:8080';

function student(id) {
  return {
    id,
    personId: id + 100,
    nombre: `Alumno${id}`,
    apellido: 'Prueba',
    dni: String(30000000 + id),
    username: `u${id}`,
    email: `a${id}@demo.test`,
    onboardingStatus: 'CONFIRMADO',
    status: 'ACTIVE',
    emailVerified: true,
    attendanceRisk: 'NONE',
    missingRequiredDocuments: [],
    cohortCodes: ['2024-1C'],
  };
}

const calls = [];

beforeEach(() => {
  calls.length = 0;
  server.use(
    permissionsOf(() => ['ADMINISTRATIVO']),
    http.get(`${API}/students/cohort-codes`, () => HttpResponse.json([])),
    http.get(`${API}/prospects`, () => HttpResponse.json({ items: [], page: 0, size: 1, totalElements: 0 })),
    http.get(`${API}/students`, ({ request }) => {
      const size = Number(new URL(request.url).searchParams.get('size'));
      const items = [
        { ...student(1), accountStatus: 'NEVER_SIGNED_IN' },
        { ...student(2), accountStatus: 'ACTIVE', emailVerified: false },
      ];
      return HttpResponse.json({ items, page: 0, size, totalElements: 2 });
    }),
    http.post(`${API}/students/:id/reset-password`, ({ params }) => {
      calls.push(`invitation:${params.id}`);
      return new HttpResponse(null, { status: 202 });
    }),
    http.post(`${API}/students/:id/email-verification/resend`, ({ params }) => {
      calls.push(`verification:${params.id}`);
      return new HttpResponse(null, { status: 202 });
    }),
  );
});

describe('PadronAlumnos account access', () => {
  it('resends the invitation only after confirming', async () => {
    const user = userEvent.setup();
    renderWithProviders(<PadronAlumnos />);

    expect(await screen.findByText('Nunca ingresó')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reenviar invitación a Prueba, Alumno1' }));
    expect(calls).toEqual([]);
    await user.click(screen.getByRole('button', { name: 'Enviar invitación' }));

    expect(await screen.findByText(/Email enviado a a1@demo.test/)).toBeInTheDocument();
    expect(calls).toEqual(['invitation:1']);
  });

  it('resends the verification of an active account with an unverified email', async () => {
    const user = userEvent.setup();
    renderWithProviders(<PadronAlumnos />);

    await user.click(await screen.findByRole('button', { name: 'Reenviar verificación a Prueba, Alumno2' }));

    await vi.waitFor(() => expect(calls).toEqual(['verification:2']));
  });
});
