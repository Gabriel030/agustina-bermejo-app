import { describe, expect, it, vi } from 'vitest';
import { rolePrefix } from '@/lib/appPaths';
import { screen } from '@testing-library/react';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ThemeProvider } from '@/context/ThemeContext';
import { ROLE_CONFIG } from '@/routes/roleConfig';
import { menuItemsFor, pagesFor } from '@/routes/roleMenu';
import { firstRealPage, hasRealScreen, pageLabel, visibleMenuItems } from '@/routes/menuAccess';

let currentRole = 'DOCENTE';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { nombre: 'Ana', apellido: 'Pérez', roles: [currentRole] }, roles: [currentRole], logout: vi.fn() }),
}));

describe('menuAccess', () => {
  it('detects which pages of a role have a real screen', () => {
    expect(hasRealScreen('alumno', 'inicio')).toBe(true);
    expect(hasRealScreen('docente', 'inicio')).toBe(true);
    expect(hasRealScreen('alumno', 'opciones')).toBe(true);
    expect(pagesFor('alumno')).not.toContain('opciones');
    expect(hasRealScreen('administrativo', 'constancias')).toBe(true);
    expect(hasRealScreen('director', 'constancias')).toBe(true);
    expect(ROLE_CONFIG.director.pages).toContain('constancias');
    expect(ROLE_CONFIG.preceptor.pages).not.toContain('constancias');
  });

  it('picks the first page with a real screen as the landing page', () => {
    expect(firstRealPage('alumno', ROLE_CONFIG.alumno.pages)).toBe('inicio');
    expect(firstRealPage('docente', ROLE_CONFIG.docente.pages)).toBe('inicio');
    expect(firstRealPage('preceptor', ROLE_CONFIG.preceptor.pages)).toBe('inicio');
    expect(firstRealPage('administrativo', ROLE_CONFIG.administrativo.pages)).toBe('inicio');
    expect(firstRealPage('director', ROLE_CONFIG.director.pages)).toBe('inicio');
    expect(firstRealPage('docente', ['pendiente'])).toBeNull();
  });

  it('hides role items without a screen and keeps shared links', () => {
    const items = [
      { to: '/alumno/inicio', label: 'Inicio' },
      { to: '/alumno/pendiente', label: 'Pendiente' },
      { to: '/catalogo', label: 'Catálogo' },
    ];
    expect(visibleMenuItems('alumno', items).map((item) => item.label)).toEqual(['Inicio', 'Catálogo']);
  });

  it('keeps a menu item with a query string when its screen exists', () => {
    const items = [{ to: '/alumno/mis-carreras?tab=mesas-de-examen', label: 'Mesas de examen (finales)' }];
    expect(visibleMenuItems('alumno', items).map((item) => item.label)).toEqual(['Mesas de examen (finales)']);
  });

  it('labels pages readably instead of using the slug', () => {
    expect(pageLabel('gestion-academica')).toBe('Carreras y materias');
    expect(pageLabel('algo-nuevo')).toBe('Algo nuevo');
  });

  it.each(Object.keys(ROLE_CONFIG))('shows no visible menu item of %s that lands on a placeholder', async (role) => {
    currentRole = role.toUpperCase();
    const { Layout } = ROLE_CONFIG[role];
    renderWithProviders(<ThemeProvider><Layout /></ThemeProvider>, { route: `/${role}/alumnos` });

    const hrefs = (await screen
      .findAllByRole('link', {}, { timeout: 10000 }))
      .map((link) => link.getAttribute('href'))
      .filter((href) => menuItemsFor(role).some((item) => item.to.split('?')[0] === href?.split('?')[0]));

    expect(hrefs.length).toBeGreaterThan(0);
    hrefs.forEach((href) => {
      expect(hasRealScreen(role, href.slice(rolePrefix(role).length + 1).split('?')[0])).toBe(true);
    });
  });
});

describe('visibleMenuItems with permissions', () => {
  const items = [
    { to: '/inicio', label: 'Inicio' },
    { to: '/permisos', label: 'Roles y permisos' },
  ];

  it('drops the items whose permission is missing and keeps unmapped ones', () => {
    const labels = (permissionCodes) => visibleMenuItems('director', items, { permissionCodes }).map((item) => item.label);
    expect(labels(new Set())).toEqual(['Inicio']);
    expect(labels(new Set(['identity.read_permission_grid']))).toEqual(['Inicio', 'Roles y permisos']);
    expect(labels(null)).toEqual(['Inicio', 'Roles y permisos']);
  });
});
