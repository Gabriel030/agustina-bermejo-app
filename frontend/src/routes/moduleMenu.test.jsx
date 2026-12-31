import { describe, expect, it, vi } from 'vitest';
import { http, HttpResponse } from 'msw';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ThemeProvider } from '@/context/ThemeContext';
import { StaffLayout } from '@/layouts/StaffLayout';
import { AlumnoLayout } from '@/layouts/AlumnoLayout';

const DirectorLayout = () => <StaffLayout role="director" />;
const DocenteLayout = () => <StaffLayout role="docente" />;
const AdministrativoLayout = () => <StaffLayout role="administrativo" />;

const API = 'http://localhost:8080';
const roleState = { current: 'ADMINISTRATIVO' };

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: [roleState.current] }, roles: [roleState.current], logout: vi.fn() }),
}));

const modulesWith = (mode) => ({
  billing: { mode },
  fiscalInvoicing: { enabled: false },
  analytics: { enabled: false },
  paymentMethods: [{ code: 'CASH', available: false }],
  billingNotifications: { enabled: false },
  externalBilling: { enabled: false },
  crm: { enabled: true },
  chat: { enabled: true },
});

const BILLING_LABELS = {
  ADMINISTRATIVO: ['Estados de cuenta', 'Descuentos', 'Recordatorios de pago', 'Emisión mensual', 'Aprobaciones', 'Balance financiero'],
  DIRECTOR: ['Estados de cuenta', 'Descuentos', 'Recordatorios de pago', 'Emisión mensual', 'Balance financiero'],
  ALUMNO: ['Pagos'],
};

const BILLING_SECTIONS = {
  ADMINISTRATIVO: [
    ['Cobrar', ['Estados de cuenta', 'Emisión mensual', 'Recordatorios de pago', 'Medios de pago']],
    ['Precios y descuentos', ['Simulador de cuota', 'Precios', 'Descuentos']],
    ['Balance', ['Balance financiero']],
  ],
  DIRECTOR: [
    ['Cobrar', ['Estados de cuenta', 'Emisión mensual', 'Recordatorios de pago', 'Bloqueo por deuda', 'Medios de pago']],
    ['Precios y descuentos', ['Simulador de cuota', 'Precios', 'Descuentos', 'Términos del pago anual']],
    ['Balance', ['Balance financiero']],
  ],
};

const LAYOUTS = {
  ADMINISTRATIVO: [AdministrativoLayout, 'Inicio'],
  DIRECTOR: [DirectorLayout, 'Inicio'],
  ALUMNO: [AlumnoLayout, 'Mis comisiones y notas'],
};

function renderMenu(role, Layout) {
  roleState.current = role;
  return renderWithProviders(<ThemeProvider><Layout /></ThemeProvider>, { route: '/x' });
}

const hasLink = (name) => screen.queryAllByRole('link', { name, hidden: true }).length > 0;

describe('menu according to the institute modules', () => {
  describe.each(Object.keys(LAYOUTS))('%s', (role) => {
    const [Layout, alwaysVisible] = LAYOUTS[role];

    it('hides every billing entry and keeps the rest when billing is OFF', async () => {
      server.use(http.get(`${API}/me/modules`, () => HttpResponse.json(modulesWith('OFF'))));
      renderMenu(role, Layout);

      expect((await screen.findAllByRole('link', { name: alwaysVisible, hidden: true })).length).toBeGreaterThan(0);
      await waitFor(() => expect(screen.queryAllByRole('link', { name: BILLING_LABELS[role][0], hidden: true })).toHaveLength(0));
      BILLING_LABELS[role].forEach((label) => expect(hasLink(label)).toBe(false));
    });

    it.each(['MIRROR', 'FULL'])('shows every billing entry when billing is %s', async (mode) => {
      server.use(http.get(`${API}/me/modules`, () => HttpResponse.json(modulesWith(mode))));
      renderMenu(role, Layout);

      if (BILLING_SECTIONS[role]) {
        const user = userEvent.setup();
        await user.click(await screen.findByRole('button', { name: 'Cobranza' }));
        for (const [section, labels] of BILLING_SECTIONS[role]) {
          await user.click(screen.getByRole('button', { name: new RegExp(section) }));
          for (const label of labels) expect(await screen.findByRole('link', { name: label })).toBeInTheDocument();
        }
        return;
      }
      for (const label of BILLING_LABELS[role]) {
        expect((await screen.findAllByRole('link', { name: label, hidden: true })).length).toBeGreaterThan(0);
      }
    });

    it('hides the billing entries when the modules query fails (safe default: closed)', async () => {
      let answered = false;
      server.use(
        http.get(`${API}/me/modules`, () => {
          answered = true;
          return new HttpResponse(null, { status: 500 });
        }),
      );
      renderMenu(role, Layout);

      expect((await screen.findAllByRole('link', { name: alwaysVisible, hidden: true })).length).toBeGreaterThan(0);
      await waitFor(() => expect(answered).toBe(true));
      BILLING_LABELS[role].forEach((label) => expect(hasLink(label)).toBe(false));
    });
  });

  it('keeps the director approvals hub when billing is OFF', async () => {
    server.use(http.get(`${API}/me/modules`, () => HttpResponse.json(modulesWith('OFF'))));
    renderMenu('DIRECTOR', DirectorLayout);

    expect((await screen.findAllByRole('link', { name: 'Aprobaciones', hidden: true })).length).toBeGreaterThan(0);
  });

  it('shows the administrative approvals hub only while billing is on', async () => {
    server.use(http.get(`${API}/me/modules`, () => HttpResponse.json(modulesWith('FULL'))));
    renderMenu('ADMINISTRATIVO', AdministrativoLayout);

    expect((await screen.findAllByRole('link', { name: 'Aprobaciones', hidden: true })).length).toBeGreaterThan(0);
  });

  it('does not ask for the modules in a menu without billing entries', async () => {
    let requested = false;
    server.use(
      http.get(`${API}/me/modules`, () => {
        requested = true;
        return HttpResponse.json(modulesWith('OFF'));
      }),
    );
    renderMenu('DOCENTE', DocenteLayout);

    expect((await screen.findAllByRole('link', { name: 'Mis comisiones' })).length).toBeGreaterThan(0);
    expect(requested).toBe(false);
  });
});
