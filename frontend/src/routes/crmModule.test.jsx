import { describe, expect, it, vi } from 'vitest';
import { http, HttpResponse } from 'msw';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ThemeProvider } from '@/context/ThemeContext';
import { ModuleGate } from '@/routes/ModuleGate';
import { StaffLayout } from '@/layouts/StaffLayout';
import { menuItemsFor } from '@/routes/roleMenu';
import { menuNeedsModules, visibleMenuItems } from '@/routes/menuAccess';
import { isCrmPath, moduleOfPath } from '@/routes/moduleGating';
import { myModulesFixture } from '@/test/fixtures/myModules';

const PreceptorLayout = () => <StaffLayout role="preceptor" />;
const AdministrativoLayout = () => <StaffLayout role="administrativo" />;

const API = 'http://localhost:8080';
const roleState = { current: 'PRECEPTOR' };

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: [roleState.current] }, roles: [roleState.current], logout: vi.fn() }),
}));

const modulesWithCrm = (enabled) => ({ ...myModulesFixture('FULL'), crm: { enabled } });

const CRM_LABELS = ['Interesados', 'Mis tareas', 'Contactos', 'Presupuesto de descuentos'];
const hasLink = (name) => screen.queryAllByRole('link', { name, hidden: true }).length > 0;

describe('CRM module switch in the frontend', () => {
  it('recognises every CRM screen of the roles that use it, and nothing else', () => {
    expect(isCrmPath('administrativo', 'crm/interesados')).toBe(true);
    expect(isCrmPath('preceptor', 'crm/presupuesto/:budgetId')).toBe(true);
    expect(isCrmPath('director', 'crm/ofertas')).toBe(true);
    expect(isCrmPath('administrativo', 'alumnos')).toBe(false);
    expect(moduleOfPath('director', 'crm/cobranza')).toBe('crm');
    expect(moduleOfPath('administrativo', 'solicitudes-de-ingreso')).toBeNull();
  });

  it('removes the CRM entries from the menu and keeps the enrollment ones when the module is off', () => {
    const items = menuItemsFor('preceptor');
    const labels = (options) => visibleMenuItems('preceptor', items, options).map((item) => item.label);

    CRM_LABELS.forEach((label) => expect(labels({ crmEnabled: true })).toContain(label));
    CRM_LABELS.forEach((label) => expect(labels({ crmEnabled: false })).not.toContain(label));
    expect(labels({ crmEnabled: false })).toContain('Solicitudes de ingreso');
  });

  it('asks for the modules only in menus that have CRM or billing entries', () => {
    expect(menuNeedsModules('preceptor', menuItemsFor('preceptor'))).toBe(true);
    expect(menuNeedsModules('docente', menuItemsFor('docente'))).toBe(false);
  });

  it('shows the disabled-module screen on a CRM route when the module is off', async () => {
    server.use(http.get(`${API}/me/modules`, () => HttpResponse.json(modulesWithCrm(false))));
    renderWithProviders(<ModuleGate role="administrativo" path="crm/interesados"><p>pantalla de interesados</p></ModuleGate>, { route: '/administrativo/crm/interesados' });

    expect(await screen.findByText('Este módulo no está habilitado en tu instituto')).toBeInTheDocument();
    expect(screen.queryByText('pantalla de interesados')).not.toBeInTheDocument();
  });

  it('renders the CRM route when the module is on', async () => {
    server.use(http.get(`${API}/me/modules`, () => HttpResponse.json(modulesWithCrm(true))));
    renderWithProviders(<ModuleGate role="administrativo" path="crm/interesados"><p>pantalla de interesados</p></ModuleGate>, { route: '/administrativo/crm/interesados' });

    expect(await screen.findByText('pantalla de interesados')).toBeInTheDocument();
  });

  it('keeps enrollment routes open when the CRM module is off', async () => {
    server.use(http.get(`${API}/me/modules`, () => HttpResponse.json(modulesWithCrm(false))));
    renderWithProviders(<ModuleGate role="administrativo" path="solicitudes-de-ingreso"><p>solicitudes de ingreso</p></ModuleGate>, { route: '/administrativo/solicitudes-de-ingreso' });

    expect(await screen.findByText('solicitudes de ingreso')).toBeInTheDocument();
  });

  it('keeps the screen closed when the modules query fails', async () => {
    server.use(http.get(`${API}/me/modules`, () => new HttpResponse(null, { status: 500 })));
    renderWithProviders(<ModuleGate role="administrativo" path="crm/interesados"><p>pantalla de interesados</p></ModuleGate>, { route: '/administrativo/crm/interesados' });

    expect(await screen.findByText('No pudimos cargar los módulos de tu instituto')).toBeInTheDocument();
    expect(screen.queryByText('pantalla de interesados')).not.toBeInTheDocument();
  });

  it.each([
    ['PRECEPTOR', PreceptorLayout],
    ['ADMINISTRATIVO', AdministrativoLayout],
  ])('hides the CRM menu of the %s when the module is off', async (role, Layout) => {
    roleState.current = role;
    server.use(http.get(`${API}/me/modules`, () => HttpResponse.json(modulesWithCrm(false))));
    renderWithProviders(<ThemeProvider><Layout /></ThemeProvider>, { route: '/x' });

    expect((await screen.findAllByRole('link', { name: 'Inicio', hidden: true })).length).toBeGreaterThan(0);
    await waitFor(() => expect(screen.queryByRole('button', { name: 'Interesados (CRM)' })).not.toBeInTheDocument());
    expect(hasLink('Interesados')).toBe(false);
    expect(hasLink('Contactos')).toBe(false);
  });

  it('shows the CRM menu of the preceptor when the module is on', async () => {
    roleState.current = 'PRECEPTOR';
    server.use(http.get(`${API}/me/modules`, () => HttpResponse.json(modulesWithCrm(true))));
    renderWithProviders(<ThemeProvider><StaffLayout role="preceptor" /></ThemeProvider>, { route: '/x' });

    const user = userEvent.setup();
    await user.click(await screen.findByRole('button', { name: 'Ingreso' }));
    await user.click(screen.getByRole('button', { name: /Interesados \(CRM\)/ }));

    expect(await screen.findByRole('link', { name: 'Interesados' })).toBeInTheDocument();
  });
});
