import { afterEach, describe, expect, it, vi } from 'vitest';
import { errorBody } from '@/test/fixtures/errors';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { toast } from '@/components/ui/toast-store';
import { Toaster } from '@/components/ui/toaster';
import { server } from '@/test/mocks/server';
import { AuthProvider } from '@/context/AuthContext';
import { MiPerfil } from '@/features/identity/pages/MiPerfil';

vi.mock('@react-oauth/google', () => ({
  GoogleLogin: ({ onSuccess, onError }) => (
    <>
      <button type="button" onClick={() => onSuccess({ credential: 'google-id-token' })}>Confirmar con Google</button>
      <button type="button" onClick={() => onError()}>Google falló</button>
    </>
  ),
}));

const API = 'http://localhost:8080';

afterEach(() => {
  toast.dismiss();
});

function renderProfile() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={['/perfil']}>
        <AuthProvider>
          <MiPerfil />
          <Toaster />
        </AuthProvider>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

function mockProfileEndpoints() {
  server.use(
    http.get(`${API}/me/sessions`, () => HttpResponse.json([])),
    http.get(`${API}/me/notification-preferences`, () => HttpResponse.json({ preferences: {} })),
    http.get(`${API}/me/avatar`, () => new HttpResponse(null, { status: 404 })),
  );
}

function galleryInput() {
  return document.querySelector('input[type="file"][aria-label="Elegir de la galería"]');
}

async function openPhotoMenu(user) {
  await screen.findByText('Foto de perfil');
  await user.click(await screen.findByRole('button', { name: 'Cambiar foto' }));
}

describe('MiPerfil — foto de perfil', () => {
  it('offers the camera and the gallery but not removing when there is no photo', async () => {
    mockProfile();
    const user = userEvent.setup();
    renderProfile();

    await openPhotoMenu(user);

    expect(await screen.findByRole('button', { name: 'Sacar foto' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Elegir de la galería' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Quitar foto' })).not.toBeInTheDocument();
  });

  it('rejects a file that is not an image without uploading it', async () => {
    mockProfile();
    let uploads = 0;
    server.use(
      http.post(`${API}/me/avatar`, () => {
        uploads += 1;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderProfile();

    await openPhotoMenu(user);
    fireEvent.change(galleryInput(), { target: { files: [new File(['gif'], 'foto.gif', { type: 'image/gif' })] } });

    expect(await screen.findByText('No podemos usar ese archivo')).toBeInTheDocument();
    expect(uploads).toBe(0);
  });

  it('rejects an original larger than 25 MB without uploading it', async () => {
    mockProfile();
    const user = userEvent.setup();
    renderProfile();

    await openPhotoMenu(user);
    const bigPhoto = new File(['png'], 'foto.png', { type: 'image/png' });
    Object.defineProperty(bigPhoto, 'size', { value: 26 * 1024 * 1024 });
    fireEvent.change(galleryInput(), { target: { files: [bigPhoto] } });

    expect(await screen.findByText('Esa foto es demasiado grande')).toBeInTheDocument();
  });

  it('explains how to continue when the camera permission is denied', async () => {
    mockProfile();
    const denied = Object.assign(new Error('denied'), { name: 'NotAllowedError' });
    Object.defineProperty(navigator, 'mediaDevices', { configurable: true, value: { getUserMedia: vi.fn().mockRejectedValue(denied) } });
    const user = userEvent.setup();
    renderProfile();

    await openPhotoMenu(user);
    await user.click(await screen.findByRole('button', { name: 'Sacar foto' }));

    expect(await screen.findByText('No pudimos usar la cámara')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Elegir de la galería' })).toBeInTheDocument();
    Object.defineProperty(navigator, 'mediaDevices', { configurable: true, value: undefined });
  });

  it('removes the photo after confirming', async () => {
    mockProfile({ ...PROFILE, hasAvatar: true });
    let removals = 0;
    server.use(
      http.delete(`${API}/me/avatar`, () => {
        removals += 1;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderProfile();

    await openPhotoMenu(user);
    await user.click(await screen.findByRole('button', { name: 'Quitar foto' }));
    await user.click(await screen.findByRole('button', { name: 'Quitar foto' }));

    await waitFor(() => expect(removals).toBe(1));
  });
});

describe('MiPerfil — cambiar contraseña', () => {
  async function submitPasswordChange(user, { current = 'Actual123', next = 'Nueva1234' } = {}) {
    await user.click(await screen.findByRole('tab', { name: 'Seguridad' }));
    const [currentInput, nextInput, confirmInput] = document.querySelectorAll('input[type="password"]');
    await user.type(currentInput, current);
    await user.type(nextInput, next);
    await user.type(confirmInput, next);
    await user.click(screen.getByRole('button', { name: 'Cambiar contraseña' }));
  }

  it('says the current password is wrong instead of a generic error', async () => {
    mockProfileEndpoints();
    server.use(
      http.put(`${API}/me/password`, () => HttpResponse.json(errorBody('INVALID_CURRENT_PASSWORD'), { status: 400 })),
    );
    const user = userEvent.setup();
    renderProfile();

    await submitPasswordChange(user);

    expect(await screen.findByText('La contraseña actual no es correcta.')).toBeInTheDocument();
  });

  it('explains the password policy when the new password does not meet it', async () => {
    mockProfileEndpoints();
    server.use(
      http.put(`${API}/me/password`, () => HttpResponse.json(errorBody('INVALID_PASSWORD_POLICY'), { status: 400 })),
    );
    const user = userEvent.setup();
    renderProfile();

    await submitPasswordChange(user, { next: 'nueva1234' });

    expect(
      await screen.findByText('La nueva contraseña tiene que tener al menos 8 caracteres, una mayúscula y un número.'),
    ).toBeInTheDocument();
  });

  it('shows the password policy before submitting', async () => {
    mockProfileEndpoints();
    const user = userEvent.setup();
    renderProfile();

    await user.click(await screen.findByRole('tab', { name: 'Seguridad' }));

    expect(screen.getByText('Mínimo 8 caracteres, con una mayúscula y un número.')).toBeInTheDocument();
  });

  it('warns that every session was closed and signs the user out after a successful change', async () => {
    mockProfileEndpoints();
    localStorage.setItem('refreshToken', 'refresh-actual');
    let loggedOut = false;
    server.use(
      http.put(`${API}/me/password`, () => new HttpResponse(null, { status: 204 })),
      http.post(`${API}/auth/logout`, () => {
        loggedOut = true;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderProfile();

    await submitPasswordChange(user);

    expect(
      await screen.findByText('Contraseña actualizada. Por seguridad cerramos todas tus sesiones: ingresá de nuevo con tu nueva contraseña.'),
    ).toBeInTheDocument();
    await waitFor(() => expect(loggedOut).toBe(true));
  });
});

const PROFILE = {
  id: 7,
  nombre: 'Valentina',
  apellido: 'Suárez',
  legajo: '1007',
  dni: '30123456',
  documentType: 'DNI',
  email: 'valentina@demo.test',
  telefono: '1155551234',
  sexo: 'FEMALE',
  street: 'Av. Rivadavia',
  number: '4520',
  floor: '',
  city: 'CABA',
  state: 'CABA',
  postalCode: '1406',
  country: 'Argentina',
  hasAvatar: false,
  roles: ['ALUMNO'],
  reauthenticatesWithGoogle: false,
};

function mockProfile(profile = PROFILE, onPut = () => HttpResponse.json(profile)) {
  mockProfileEndpoints();
  const bodies = [];
  server.use(
    http.get(`${API}/me`, () => HttpResponse.json(profile)),
    http.put(`${API}/me`, async ({ request }) => {
      bodies.push(await request.json());
      return onPut(bodies.at(-1));
    }),
  );
  return bodies;
}

async function replaceField(user, value, next) {
  const input = await screen.findByDisplayValue(value);
  await user.clear(input);
  await user.type(input, next);
}

describe('MiPerfil — cambio seguro de email y documento', () => {
  it('saves without asking for the password when no sensitive field changed', async () => {
    const bodies = mockProfile();
    const user = userEvent.setup();
    renderProfile();

    await replaceField(user, '1155551234', '1166667777');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await screen.findByText('Datos guardados.');
    expect(bodies[0].currentPassword).toBeUndefined();
    expect(screen.queryByText('Confirmá los cambios sensibles')).not.toBeInTheDocument();
  });

  it('shows Hoy and Nuevo and sends the current password when the email changes', async () => {
    const bodies = mockProfile();
    const user = userEvent.setup();
    renderProfile();

    await replaceField(user, 'valentina@demo.test', 'nuevo@demo.test');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(bodies).toHaveLength(0);
    expect(screen.getByRole('group', { name: 'Email' })).toHaveTextContent('Hoyvalentina@demo.testNuevonuevo@demo.test');
    await user.type(document.getElementById('current-password'), 'Test1234');
    await user.click(screen.getByRole('button', { name: 'Confirmar cambios' }));

    expect(await screen.findByText(/Te enviamos un enlace a nuevo@demo.test;/)).toBeInTheDocument();
    expect(bodies[0]).toMatchObject({ email: 'nuevo@demo.test', currentPassword: 'Test1234' });
    expect(screen.getByText('Pendiente: nuevo@demo.test')).toBeInTheDocument();
  });

  it('shows an inline error and keeps the step open when the current password is wrong', async () => {
    mockProfile(PROFILE, () => HttpResponse.json(errorBody('INVALID_CURRENT_PASSWORD'), { status: 400 }));
    const user = userEvent.setup();
    renderProfile();

    await replaceField(user, '30123456', '30999888');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    await user.type(document.getElementById('current-password'), 'mal');
    await user.click(screen.getByRole('button', { name: 'Confirmar cambios' }));

    expect(await screen.findByText('La contraseña actual no es correcta.')).toBeInTheDocument();
    expect(document.getElementById('current-password')).toHaveAttribute('aria-invalid', 'true');
    expect(screen.queryByText(/Te enviamos un enlace/)).not.toBeInTheDocument();
  });

  it('does not ask for the password the first time the document is loaded', async () => {
    const bodies = mockProfile({ ...PROFILE, dni: '' });
    const user = userEvent.setup();
    renderProfile();

    await screen.findByDisplayValue('valentina@demo.test');
    const documentInput = screen.getAllByRole('textbox').find((input) => input.value === '');
    await user.type(documentInput, '30111222');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await screen.findByText('Datos guardados.');
    expect(bodies[0].currentPassword).toBeUndefined();
  });

  it('resends the link by saving again with the current password', async () => {
    const bodies = mockProfile();
    const user = userEvent.setup();
    renderProfile();

    await replaceField(user, 'valentina@demo.test', 'nuevo@demo.test');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    await user.type(document.getElementById('current-password'), 'Test1234');
    await user.click(screen.getByRole('button', { name: 'Confirmar cambios' }));
    await user.click(await screen.findByRole('button', { name: 'Reenviar enlace' }));
    await user.type(document.getElementById('resend-password'), 'Test1234');
    await user.click(screen.getByRole('button', { name: 'Reenviar' }));

    await waitFor(() => expect(bodies).toHaveLength(2));
    expect(bodies[1]).toMatchObject({ email: 'nuevo@demo.test', currentPassword: 'Test1234' });
  });
});

describe('MiPerfil — cambio con reautenticación de Google', () => {
  const GOOGLE_PROFILE = { ...PROFILE, reauthenticatesWithGoogle: true };

  it('asks to confirm with Google instead of a password and sends the Google token when the email changes', async () => {
    const bodies = mockProfile(GOOGLE_PROFILE);
    const user = userEvent.setup();
    renderProfile();

    await replaceField(user, 'valentina@demo.test', 'nuevo@demo.test');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(bodies).toHaveLength(0);
    expect(document.getElementById('current-password')).toBeNull();
    expect(screen.queryByRole('button', { name: 'Confirmar cambios' })).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Confirmar con Google' }));

    expect(await screen.findByText(/Te enviamos un enlace a nuevo@demo.test;/)).toBeInTheDocument();
    expect(bodies[0]).toMatchObject({ email: 'nuevo@demo.test', googleIdToken: 'google-id-token' });
    expect(bodies[0].currentPassword).toBeUndefined();
  });

  it('sends the Google token when the document changes', async () => {
    const bodies = mockProfile(GOOGLE_PROFILE);
    const user = userEvent.setup();
    renderProfile();

    await replaceField(user, '30123456', '30999888');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    await user.click(screen.getByRole('button', { name: 'Confirmar con Google' }));

    await screen.findByText('Datos guardados.');
    expect(bodies[0]).toMatchObject({ dni: '30999888', googleIdToken: 'google-id-token' });
  });

  it('shows an inline error and keeps the step open when Google does not confirm the identity', async () => {
    mockProfile(GOOGLE_PROFILE, () => HttpResponse.json(errorBody('GOOGLE_REAUTHENTICATION_FAILED'), { status: 400 }));
    const user = userEvent.setup();
    renderProfile();

    await replaceField(user, '30123456', '30999888');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    await user.click(screen.getByRole('button', { name: 'Confirmar con Google' }));

    expect(await screen.findByText(/No pudimos confirmar tu identidad con Google/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Confirmar con Google' })).toBeInTheDocument();
  });

  it('asks to confirm with Google again when the confirmation expired', async () => {
    mockProfile(GOOGLE_PROFILE, () => HttpResponse.json(errorBody('GOOGLE_REAUTHENTICATION_EXPIRED'), { status: 400 }));
    const user = userEvent.setup();
    renderProfile();

    await replaceField(user, '30123456', '30999888');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    await user.click(screen.getByRole('button', { name: 'Confirmar con Google' }));

    expect(await screen.findByText(/La confirmación con Google venció/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Confirmar con Google' })).toBeInTheDocument();
  });

  it('shows an error without sending anything when the Google popup fails', async () => {
    const bodies = mockProfile(GOOGLE_PROFILE);
    const user = userEvent.setup();
    renderProfile();

    await replaceField(user, '30123456', '30999888');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    await user.click(screen.getByRole('button', { name: 'Google falló' }));

    expect(await screen.findByText(/No pudimos confirmar tu identidad con Google/)).toBeInTheDocument();
    expect(bodies).toHaveLength(0);
  });

  it('resends the link confirming with Google again', async () => {
    const bodies = mockProfile(GOOGLE_PROFILE);
    const user = userEvent.setup();
    renderProfile();

    await replaceField(user, 'valentina@demo.test', 'nuevo@demo.test');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    await user.click(screen.getByRole('button', { name: 'Confirmar con Google' }));
    await user.click(await screen.findByRole('button', { name: 'Reenviar enlace' }));
    await user.click(screen.getByRole('button', { name: 'Confirmar con Google' }));

    await waitFor(() => expect(bodies).toHaveLength(2));
    expect(bodies[1]).toMatchObject({ email: 'nuevo@demo.test', googleIdToken: 'google-id-token' });
  });
});

describe('MiPerfil — load failure', () => {
  it('does not mount the personal data form nor allow saving when the profile fails to load', async () => {
    let puts = 0;
    mockProfileEndpoints();
    server.use(
      http.get(`${API}/me`, () => new HttpResponse(null, { status: 500 })),
      http.put(`${API}/me`, () => {
        puts += 1;
        return HttpResponse.json(PROFILE);
      }),
    );
    renderProfile();

    await screen.findByText('No pudimos cargar tus datos');
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Guardar cambios' })).not.toBeInTheDocument();
    expect(screen.queryByDisplayValue('')).not.toBeInTheDocument();
    expect(puts).toBe(0);
  });
});
