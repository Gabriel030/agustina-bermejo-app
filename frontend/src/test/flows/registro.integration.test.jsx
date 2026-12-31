import { describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { server } from '@/test/mocks/server';
import { AuthProvider } from '@/context/AuthContext';
import { ThemeProvider } from '@/context/ThemeContext';
import { AppRouter } from '@/routes/AppRouter';
import { profileFixture } from '@/test/fixtures/profile';

const API = 'http://localhost:8080';

const NEW_USER = {
  id: 9,
  nombre: 'Sofía',
  apellido: 'Ramírez',
  email: 'sofia@example.com',
  dni: '',
  legajo: '',
  sexo: '',
  telefono: '',
  street: null,
  number: null,
  floor: null,
  city: null,
  state: null,
  postalCode: null,
  country: null,
};

/*
 * Integration test del flujo crítico de Épica 7 (Fase 2 + Fase 3) — registro →
 * catálogo → detalle de carrera → wizard de solicitud sin pago → ver la
 * solicitud PENDING en la tab Mis solicitudes, con datos reales del backend
 * (mockeados vía MSW), mismo criterio que login.integration.test.jsx.
 */
function renderApp(initialPath = '/registrarse') {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <ThemeProvider>
      <QueryClientProvider client={queryClient}>
        <MemoryRouter initialEntries={[initialPath]}>
          <AuthProvider>
            <AppRouter />
          </AuthProvider>
        </MemoryRouter>
      </QueryClientProvider>
    </ThemeProvider>,
  );
}

async function registrarse(user) {
  await user.type(screen.getByPlaceholderText('Nombre'), 'Sofía');
  await user.type(screen.getByPlaceholderText('Apellido'), 'Ramírez');
  await user.type(screen.getByPlaceholderText('tu@email.com'), 'sofia@example.com');
  await user.type(screen.getByPlaceholderText('Contraseña'), 'Test1234');
  await user.type(screen.getByPlaceholderText('Repetir contraseña'), 'Test1234');
  const birthDate = screen.getByLabelText('Fecha de nacimiento');
  fireEvent.change(birthDate, { target: { value: '14/05/1990' } });
  fireEvent.blur(birthDate);
  await user.click(screen.getByRole('checkbox', { name: /avisos institucionales/i }));
  await user.click(screen.getByRole('button', { name: /crear cuenta/i }));
}

const E2E_FLOW_TIMEOUT_MS = 20000;

describe('flujo de registro end-to-end', { timeout: E2E_FLOW_TIMEOUT_MS }, () => {
  it('registrarse sin rol asignado redirige a /catalogo, no a una pantalla de rol', async () => {
    server.use(
      http.get(`${API}/me`, () =>
        HttpResponse.json(profileFixture({ ...NEW_USER, roles: [] })),
      ),
      http.get(`${API}/programs`, () => HttpResponse.json([{ id: 1, name: 'Diseño Gráfico', totalYears: 3 }])),
    );
    const user = userEvent.setup();
    renderApp();

    await registrarse(user);

    expect(await screen.findByText('Diseño Gráfico')).toBeInTheDocument();
    expect(screen.getAllByText('Catálogo').length).toBeGreaterThan(0);
  });

  it.each([
    { billingMode: 'FULL', mentionsCollection: true },
    { billingMode: 'OFF', mentionsCollection: false },
  ])('registrarse → detalle de carrera → wizard sin pago → ver la solicitud PENDING en Mis solicitudes (billing $billingMode)', async ({ billingMode, mentionsCollection }) => {
    // Auditoría 2026-09-04 (calidad de tests): ningún handler de este test miraba el body/FormData
    // real de la request — devolvían una respuesta fija sin importar qué se mandó, así que un bug
    // real (mandar el cohortId equivocado, o un comprobante vacío en el FormData) hubiera pasado
    // inadvertido.
    //
    // Se verifica acá espiando fetch directamente (fetchSpy.mock.calls), no leyendo
    // request.formData()/request.json() dentro de un handler de MSW: en este entorno (jsdom +
    // MSW node interceptors) leer el body de una request cuyo FormData incluye un File real
    // (creado vía user.upload) cuelga la promesa para siempre — jsdom no implementa el stream
    // real que undici necesita para parsear ese multipart body, así que la mutación queda
    // "Enviando…" sin resolver ni rechazar nunca. Espiar fetch evita ese problema por completo:
    // se inspecciona el FormData/JSON tal como el propio cliente lo arma, antes de serializarlo
    // a bytes, sin que MSW tenga que reparsearlo.
    const fetchSpy = vi.spyOn(globalThis, 'fetch');

    let applicationSubmitted = false;
    server.use(
      http.get(`${API}/me/modules`, () =>
        HttpResponse.json({
          billing: { mode: billingMode },
          fiscalInvoicing: { enabled: false },
          analytics: { enabled: false },
          paymentMethods: [],
          billingNotifications: { enabled: false },
          externalBilling: { enabled: false },
          crm: { enabled: true },
          chat: { enabled: true },
        }),
      ),
    );
    server.use(
      http.get(`${API}/me`, () =>
        HttpResponse.json(profileFixture({ ...NEW_USER, roles: [] })),
      ),
      http.get(`${API}/programs`, () => HttpResponse.json([{ id: 1, name: 'Diseño Gráfico', totalYears: 3 }])),
      http.get(`${API}/programs/1`, () => HttpResponse.json({ id: 1, name: 'Diseño Gráfico', totalYears: 3 })),
      http.get(`${API}/programs/1/pricing`, () =>
        HttpResponse.json({ programId: 1, matriculaCohorte1: { amount: '50000.00', currency: 'ARS' }, matriculaCohorte2: { amount: '25000.00', currency: 'ARS' }, cuotaMensual: { amount: '15000.00', currency: 'ARS' } }),
      ),
      http.get(`${API}/programs/1/cohorts`, () =>
        HttpResponse.json([{ id: 1, programId: 1, label: 'Marzo 2026', ordenEnAnio: 1, cursadaStart: '2026-03-01', admissionOpen: true }]),
      ),
      http.get(`${API}/programs/1/subjects`, () => HttpResponse.json([])),
      http.put(`${API}/me`, () =>
        HttpResponse.json({ id: 9, nombre: 'Sofía', apellido: 'Ramírez', email: 'sofia@example.com', dni: '30111222', roles: [] }),
      ),
      http.post(`${API}/me/program-enrollment-applications/with-documents`, () => {
        applicationSubmitted = true;
        return HttpResponse.json(
          {
            id: 42,
            studentId: 9,
            programId: 1,
            programName: 'Diseño Gráfico',
            programCohortId: 1,
            status: 'PENDING',
            requestedAt: '2026-03-02T10:00:00',
            decidedAt: null,
            rejectionReason: null,
            admissionInvoice: null,
            programEnrollmentId: 1,
            studentFullName: null,
            studentEmail: null,
            studentDni: null,
            programCohortName: null,
            decidedByName: null,
            documentation: null,
          },
          { status: 201 },
        );
      }),
      http.get(`${API}/me/program-enrollment-applications`, () =>
        HttpResponse.json(!applicationSubmitted ? [] : [{ id: 42, programId: 1, programName: 'Diseño Gráfico', status: 'PENDING', requestedAt: '2026-03-02T10:00:00' }]),
      ),
      http.get(`${API}/me/course-enrollment-applications`, () => HttpResponse.json([])),
    );
    const user = userEvent.setup();
    renderApp();

    await registrarse(user);

    // Catálogo → click en la card → Detalle de carrera
    await user.click(await screen.findByRole('link', { name: 'Ver detalle de Diseño Gráfico' }));
    await user.click(await screen.findByRole('button', { name: 'Inscribirme' }));

    // Página de inscripción (no modal): cohorte → documentación → confirmar (D-227: la matrícula se factura al aprobar)
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    await user.click(await screen.findByText('Marzo 2026'));

    // Email ya viene precargado de /me (Sofía se registró con email) — solo falta DNI/dirección.
    await user.type(screen.getByLabelText('Número de documento'), '30111222');
    const [, , , , calleInput, numeroInput, , ciudadInput] = screen.getAllByRole('textbox');
    await user.type(calleInput, 'Calle Falsa');
    await user.type(numeroInput, '123');
    await user.type(ciudadInput, 'Ciudad');
    const dniFrente = new File(['contenido'], 'dni-frente.jpg', { type: 'image/jpeg' });
    const dniDorso = new File(['contenido'], 'dni-dorso.jpg', { type: 'image/jpeg' });
    const analitico = new File(['contenido'], 'analitico.pdf', { type: 'application/pdf' });
    const inputsDocs = document.querySelectorAll('input[type="file"]');
    await user.upload(inputsDocs[0], dniFrente);
    await user.upload(inputsDocs[1], dniDorso);
    await user.upload(inputsDocs[2], analitico);
    expect(screen.queryByText('Subir comprobante de pago')).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Confirmar solicitud' }));
    const modalConfirmar = await screen.findByRole('dialog');
    await user.click(within(modalConfirmar).getByRole('button', { name: 'Sí, confirmar' }));
    expect(await screen.findByText('Solicitud enviada')).toBeInTheDocument();
    if (mentionsCollection) {
      expect(await screen.findByText(/quedó en revisión y no se te cobró nada\. Si la aprueban, te vamos a emitir la factura de la matrícula de ingreso/)).toBeInTheDocument();
    } else {
      expect(screen.getByText(/quedó en revisión\. Te avisamos cuando haya novedades\./)).toBeInTheDocument();
      expect(screen.queryByText(/factura|cobr/i)).not.toBeInTheDocument();
    }
    await user.click(screen.getByRole('button', { name: 'Ir a mis solicitudes' }));

    // Revisar Mis solicitudes
    expect(await screen.findByRole('heading', { name: 'Mis solicitudes' })).toBeInTheDocument();

    expect(await screen.findByText('Diseño Gráfico')).toBeInTheDocument();
    expect(screen.getByText('En revisión')).toBeInTheDocument();

    // Verificación real de lo que se mandó al backend (no solo del status code mockeado de
    // vuelta) — un bug que mande el cohortId equivocado, el DNI sin actualizar, o un comprobante
    // que ya no corresponde en el FormData ahora sí hace fallar este test.
    const llamadaA = (urlSufijo, method) =>
      fetchSpy.mock.calls.find(([url, opts]) => String(url).endsWith(urlSufijo) && opts?.method === method);

    const [, actualizarPerfilOpts] = llamadaA('/me', 'PUT');
    expect(JSON.parse(actualizarPerfilOpts.body)).toMatchObject({ dni: '30111222', street: 'Calle Falsa', number: '123', city: 'Ciudad' });

    const [, solicitarCarreraOpts] = llamadaA('/me/program-enrollment-applications/with-documents', 'POST');
    const solicitudFormData = solicitarCarreraOpts.body;
    expect(solicitudFormData.get('programId')).toBe('1');
    expect(solicitudFormData.get('cohortId')).toBe('1');
    expect(solicitudFormData.has('comprobante')).toBe(false);
    expect(solicitudFormData.get('dniFront').name).toBe('dni-frente.jpg');
    expect(solicitudFormData.get('dniBack').name).toBe('dni-dorso.jpg');
    expect(solicitudFormData.get('academicTranscript').name).toBe('analitico.pdf');
    expect(fetchSpy.mock.calls.filter(([url]) => String(url).includes('/documents') && !String(url).includes('/legal/'))).toHaveLength(0);
  });
});
