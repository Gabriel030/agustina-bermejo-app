import { afterEach, describe, expect, it, vi } from 'vitest';
import { act, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { axe } from '@/test/axe';
import { ThemeProvider } from '@/context/ThemeContext';
import { TopNav } from '@/components/TopNav';
import { TOP_NAV_BREAKPOINTS } from '@/components/topNavBreakpoint';
import { groupMenuItems, menuItemsFor } from '@/routes/roleMenu';

vi.mock('@/components/UserAvatar', () => ({ UserAvatar: () => null }));
vi.mock('@/features/people-search/hooks/usePeopleSearchAccess', () => ({ usePeopleSearchAccess: () => ({ canSearch: true }) }));

const logout = vi.fn();
const authState = { roles: ['DIRECTOR'] };
const badge = { canSee: true, hasUnseen: false };

vi.mock('@/features/release-notes/hooks/useReleaseNotesBadge', () => ({ useReleaseNotesBadge: () => badge }));

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({
    usuario: { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: authState.roles },
    roles: authState.roles,
    logout,
  }),
}));

afterEach(() => {
  logout.mockClear();
  authState.roles = ['DIRECTOR'];
  badge.canSee = true;
  badge.hasUnseen = false;
});

function renderTopNav({ role = 'director', route = '/director/inicio', filter = () => true, approvalsTo, breakpoint } = {}) {
  const items = menuItemsFor(role).filter(filter);
  return renderWithProviders(
    <ThemeProvider>
      <TopNav titulo="ADMIN" items={items} groups={groupMenuItems(role, items)} approvalsTo={approvalsTo} breakpoint={breakpoint} />
    </ThemeProvider>,
    { route },
  );
}

function renderPreceptorTopNav() {
  return renderTopNav({ role: 'preceptor', route: '/preceptor/inicio' });
}

const trigger = (name) => screen.getByRole('button', { name });

describe('TopNav', () => {
  it('exposesGroupTriggersAsCollapsedPopupButtonsLinkedToTheirPanel', () => {
    renderTopNav();

    const coursework = trigger('Cursada');
    expect(coursework).toHaveAttribute('aria-expanded', 'false');
    expect(coursework).toHaveAttribute('aria-haspopup', 'true');
    expect(document.getElementById(coursework.getAttribute('aria-controls'))).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Alumnos en riesgo' })).not.toBeInTheDocument();
  });

  it('keepsSingleItemsAsPlainLinksOutsideAnyMenu', () => {
    renderTopNav();

    expect(screen.getByRole('link', { name: 'Inicio' })).toHaveAttribute('href', '/director/inicio');
    expect(screen.getByRole('link', { name: 'Aprobaciones' })).toHaveAttribute('href', '/director/aprobaciones');
    expect(screen.queryByRole('button', { name: 'Inicio' })).not.toBeInTheDocument();
  });

  it('showsApprovalsAsAnInboxShortcutOutsideTheMenuWhenRequested', async () => {
    renderTopNav({ approvalsTo: '/director/aprobaciones' });

    const bar = screen.getByRole('navigation', { name: 'Principal' });
    expect(within(bar).queryByRole('link', { name: /Aprobaciones/ })).not.toBeInTheDocument();
    expect(await screen.findByRole('link', { name: /^Aprobaciones/ })).toHaveAttribute('href', '/director/aprobaciones');
  });

  it('givesTheDirectorBarAnIconOnlySearchWithATooltipWhenCompact', () => {
    renderTopNav({ breakpoint: TOP_NAV_BREAKPOINTS.wideDirector });

    expect(screen.getByRole('button', { name: 'Buscar persona' })).toHaveAttribute('title', 'Buscar persona');
    expect(screen.queryByText('Buscar persona')).not.toBeInTheDocument();
  });

  it('keepsTheLabeledSearchInTheStandardBar', () => {
    renderTopNav({ breakpoint: TOP_NAV_BREAKPOINTS.wide });

    expect(screen.getByText('Buscar persona')).toBeInTheDocument();
  });

  it('usesTheTighterPaddingOnBarButtonsWhenCompact', () => {
    renderTopNav({ breakpoint: TOP_NAV_BREAKPOINTS.wideDirector });

    expect(screen.getByRole('link', { name: 'Inicio' })).toHaveClass('px-2');
    expect(trigger('Cursada')).toHaveClass('px-2');
    expect(trigger('Cursada')).not.toHaveClass('px-2.5');
  });

  it('dropsTheCtrlKHintAndTheAvatarChevron', async () => {
    renderTopNav();

    const searchButtons = await screen.findAllByRole('button', { name: 'Buscar persona', hidden: true });
    expect(screen.queryByText('Ctrl K')).not.toBeInTheDocument();
    searchButtons.forEach((button) => expect(button).not.toHaveAttribute('aria-keyshortcuts'));
    expect(trigger('Mi cuenta').querySelector('svg')).toBeNull();
    expect(trigger('Mi cuenta')).not.toHaveTextContent('Ana');
  });

  it('keepsTheBarControlsInTheCanvasOrder', async () => {
    renderTopNav({ approvalsTo: '/director/aprobaciones' });

    const approvals = await screen.findByRole('link', { name: /^Aprobaciones/ });
    const [search] = await screen.findAllByRole('button', { name: 'Buscar persona', hidden: true });
    const theme = screen.getByRole('button', { name: 'Modo oscuro' });
    const bell = screen.getByRole('button', { name: /^Notificaciones/ });
    const account = trigger('Mi cuenta');
    const inOrder = [approvals, search, theme, bell, account];
    inOrder.slice(1).forEach((node, index) => {
      expect(inOrder[index].compareDocumentPosition(node) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    });
  });

  it('opensAndClosesAGroupOnClick', async () => {
    const user = userEvent.setup();
    renderPreceptorTopNav();

    await user.click(trigger('Cursada'));
    await waitFor(() => expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'true'));
    expect(screen.getByRole('link', { name: 'Solicitudes de asistencia' })).toHaveAttribute('href', '/preceptor/solicitudes-de-asistencia');

    await user.click(trigger('Cursada'));
    await waitFor(() => expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'false'));
  });

  it('opensOnHoverAndClosesAfterTheGracePeriod', async () => {
    const user = userEvent.setup();
    renderPreceptorTopNav();

    await user.hover(trigger('Cursada'));
    await waitFor(() => expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'true'));

    await user.unhover(trigger('Cursada'));
    expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'true');
    await waitFor(() => expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'false'), { timeout: 1500 });
  });

  it('staysOpenWhenTheMouseComesBackWithinTheGracePeriod', async () => {
    const user = userEvent.setup();
    renderPreceptorTopNav();

    await user.hover(trigger('Cursada'));
    await waitFor(() => expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'true'));
    await user.unhover(trigger('Cursada'));
    await user.hover(trigger('Cursada'));
    await new Promise((resolve) => setTimeout(resolve, 350));

    expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'true');
  });

  it('keepsTheMenuOpenWhenClickingAfterOpeningItWithHover', async () => {
    const user = userEvent.setup();
    renderPreceptorTopNav();

    await user.hover(trigger('Cursada'));
    await waitFor(() => expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'true'));
    await user.click(trigger('Cursada'));

    expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'true');
  });

  it.each([
    ['Enter', '{Enter}'],
    ['Space', ' '],
    ['ArrowDown', '{ArrowDown}'],
  ])('opensWithTheKeyboardUsing%sAndFocusesTheFirstItem', async (_name, keys) => {
    const user = userEvent.setup();
    renderPreceptorTopNav();

    trigger('Cursada').focus();
    await user.keyboard(keys);

    expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'true');
    await waitFor(() => expect(screen.getByRole('link', { name: 'Solicitudes de asistencia' })).toHaveFocus());
  });

  it('movesFocusBetweenMenuItemsWithArrowKeys', async () => {
    const user = userEvent.setup();
    renderPreceptorTopNav();

    trigger('Cursada').focus();
    await user.keyboard('{ArrowDown}');
    await waitFor(() => expect(screen.getByRole('link', { name: 'Solicitudes de asistencia' })).toHaveFocus());
    await user.keyboard('{ArrowDown}');
    expect(screen.getByRole('link', { name: 'Alumnos en riesgo' })).toHaveFocus();
    await user.keyboard('{ArrowUp}{ArrowUp}');
    expect(screen.getByRole('link', { name: 'Mesas de examen (finales)' })).toHaveFocus();
  });

  it('closesWithEscapeAndReturnsFocusToTheTrigger', async () => {
    const user = userEvent.setup();
    renderPreceptorTopNav();

    trigger('Cursada').focus();
    await user.keyboard('{ArrowDown}');
    await waitFor(() => expect(screen.getByRole('link', { name: 'Solicitudes de asistencia' })).toHaveFocus());
    await user.keyboard('{Escape}');

    expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'false');
    expect(trigger('Cursada')).toHaveFocus();
  });

  it('opensOnlyOneMenuAtATime', async () => {
    const user = userEvent.setup();
    renderPreceptorTopNav();

    await user.click(trigger('Cursada'));
    await user.click(trigger('Oferta y calendario'));

    expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'false');
    expect(trigger('Oferta y calendario')).toHaveAttribute('aria-expanded', 'true');
  });

  it('marksTheGroupHoldingTheCurrentRouteAndItsItemInsideTheMenu', async () => {
    const user = userEvent.setup();
    renderTopNav({ route: '/director/gestion-academica' });

    expect(trigger('Oferta y calendario')).toHaveClass('border-b-(--accent)');
    expect(trigger('Personas')).not.toHaveClass('border-b-(--accent)');

    await user.click(trigger('Oferta y calendario'));
    await user.click(screen.getByRole('button', { name: /Qué se dicta/ }));
    expect(screen.getByRole('link', { name: 'Carreras y materias' })).toHaveAttribute('aria-current', 'page');
    expect(screen.getByRole('link', { name: 'Carreras y materias' })).toHaveClass('bg-accent-soft');
    expect(screen.getByRole('link', { name: 'Ciclos y comisiones' })).not.toHaveAttribute('aria-current');
  });

  it('marksASingleLinkAsCurrentWithoutOpeningAnything', () => {
    renderTopNav({ route: '/director/aprobaciones' });

    expect(screen.getByRole('link', { name: 'Aprobaciones' })).toHaveAttribute('aria-current', 'page');
    expect(trigger('Oferta y calendario')).not.toHaveClass('border-b-(--accent)');
  });

  it('showsTheDirectorBarEntriesInOrder', () => {
    renderTopNav();

    const nav = screen.getByRole('navigation', { name: 'Principal' });
    const order = [...nav.children].map((node) => (node.matches('a') ? node : node.querySelector('button')).textContent);
    expect(order).toEqual(['Inicio', 'Personas', 'Ingreso', 'Cursada', 'Cobranza', 'Oferta y calendario', 'Títulos', 'Instituto', 'Aprobaciones']);
  });

  it('opensTheDirectorCourseworkGridWithThreeSections', async () => {
    const user = userEvent.setup();
    renderTopNav();

    await user.click(trigger('Cursada'));
    const panel = document.getElementById(trigger('Cursada').getAttribute('aria-controls'));
    const rows = within(panel).getAllByRole('button', { pressed: false });
    expect(rows.map((row) => row.textContent)).toEqual(['Asistencia(2)', 'Exámenes y cierres(2)', 'Seguimiento(3)']);
    await user.click(within(panel).getByRole('button', { name: /Seguimiento/ }));
    expect(within(panel).getAllByRole('link').map((link) => link.textContent)).toEqual(['Retención por cohorte', 'Riesgo combinado', 'Reportes']);
  });

  it('opensTheDirectorIntakeGridWithRequestsAndCrm', async () => {
    const user = userEvent.setup();
    renderTopNav();

    await user.click(trigger('Ingreso'));
    const panel = document.getElementById(trigger('Ingreso').getAttribute('aria-controls'));
    const rows = within(panel).getAllByRole('button', { pressed: false });
    expect(rows.map((row) => row.textContent)).toEqual(['Solicitudes y espera(2)', 'Interesados (CRM)(9)']);
  });

  it('opensTheDirectorBillingGridWithCollectionPricingAndBalance', async () => {
    const user = userEvent.setup();
    renderTopNav();

    await user.click(trigger('Cobranza'));
    const panel = document.getElementById(trigger('Cobranza').getAttribute('aria-controls'));
    const rows = within(panel).getAllByRole('button', { pressed: false });
    expect(rows.map((row) => row.textContent)).toEqual(['Cobrar(5)', 'Precios y descuentos(4)', 'Balance(1)']);
  });

  it('opensTheDirectorTitlesAndInstituteGridsWithTheirSections', async () => {
    const user = userEvent.setup();
    renderTopNav();

    await user.click(trigger('Títulos'));
    const titles = document.getElementById(trigger('Títulos').getAttribute('aria-controls'));
    expect(within(titles).getAllByRole('button', { pressed: false }).map((row) => row.textContent)).toEqual(['Constancias(2)', 'Egresos(3)']);
    await user.click(trigger('Instituto'));
    const institute = document.getElementById(trigger('Instituto').getAttribute('aria-controls'));
    expect(within(institute).getAllByRole('button', { pressed: false }).map((row) => row.textContent)).toEqual(['Ajustes(4)', 'Seguridad y datos(2)']);
  });

  it('closesTheMenuWhenAnItemIsChosen', async () => {
    const user = userEvent.setup();
    renderPreceptorTopNav();

    await user.click(trigger('Cursada'));
    await user.click(screen.getByRole('link', { name: 'Alumnos en riesgo' }));

    expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'false');
  });

  it('doesNotRenderItemsTheMenuAccessFilterHid', async () => {
    const user = userEvent.setup();
    renderTopNav({ filter: (item) => !item.to.endsWith('/facturacion') && !item.to.endsWith('/descuentos') });

    await user.click(trigger('Cobranza'));
    expect(screen.queryByRole('button', { name: /Cobrar/ })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Precios/ }));
    expect(screen.queryByRole('link', { name: 'Descuentos' })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Precios' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /Cobranza/ }));
    expect(screen.queryByRole('link', { name: 'Estados de cuenta' })).not.toBeInTheDocument();
  });

  it('dropsAGroupWhoseItemsWereAllHidden', () => {
    renderTopNav({ filter: (item) => !item.to.endsWith('/inscripciones/listas-de-espera') });

    expect(screen.queryByRole('link', { name: 'Listas de espera' })).not.toBeInTheDocument();
  });

  it('showsTheStudentStudiesGroupAndTheOfferingPanelBetweenPaymentsAndInformativeSessions', async () => {
    const user = userEvent.setup();
    authState.roles = ['ALUMNO'];
    renderTopNav({ role: 'alumno', route: '/alumno/inicio' });

    const bar = screen.getByRole('navigation', { name: 'Principal' });
    expect(within(bar).getAllByRole('link').map((link) => link.textContent)).toEqual(['Inicio', 'Pagos', 'Reuniones informativas']);
    expect(within(bar).getAllByRole('button').map((button) => button.textContent)).toEqual(['Mis estudios', 'Carreras y cursos disponibles']);
    expect(within(bar).queryByRole('link', { name: 'Catálogo' })).not.toBeInTheDocument();
    expect(trigger('Carreras y cursos disponibles')).toHaveAttribute('aria-haspopup', 'true');
    await user.click(trigger('Mis estudios'));
    expect(within(screen.getByRole('list', { name: 'Mis estudios' })).getAllByRole('link').map((link) => link.textContent)).toEqual([
      'Calendario',
      'Mis comisiones y notas',
      'Mis carreras y notas',
      'Mesas de examen (finales)',
      'Mis certificados',
    ]);
  });

  it('hasNoOptionsEntryInTheBarNorInTheUserMenuForTheStudent', async () => {
    const user = userEvent.setup();
    authState.roles = ['ALUMNO'];
    renderTopNav({ role: 'alumno', route: '/alumno/inicio' });

    const bar = screen.getByRole('navigation', { name: 'Principal' });
    expect(within(bar).queryByRole('link', { name: 'Opciones' })).not.toBeInTheDocument();
    await user.click(trigger(/Mi cuenta/));
    expect(screen.queryByRole('link', { name: 'Opciones' })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Mi perfil' })).toHaveAttribute('href', '/perfil');
    expect(screen.getByRole('button', { name: 'Cerrar sesión' })).toBeInTheDocument();
  });

it('offersTheNovedadesEntryInTheUserMenuToThoseWhoCanSeeReleaseNotes', async () => {
  const user = userEvent.setup();
  renderTopNav();

  await user.click(trigger(/Mi cuenta/));
  expect(screen.getByRole('link', { name: 'Novedades' })).toHaveAttribute('href', '/novedades');
  expect(trigger(/Mi cuenta/).querySelector('[data-testid="release-notes-dot"]')).toBeNull();
});

it('hidesTheNovedadesEntryWhenTheRoleCannotSeeReleaseNotes', async () => {
  const user = userEvent.setup();
  badge.canSee = false;
  renderTopNav();

  await user.click(trigger(/Mi cuenta/));
  expect(screen.queryByRole('link', { name: 'Novedades' })).not.toBeInTheDocument();
});

it('marksTheAvatarWithAHiddenDotAndAnAnnouncedLabelWhenThereAreUnseenNotes', () => {
  badge.hasUnseen = true;
  renderTopNav();

  const account = trigger('Mi cuenta, hay novedades sin ver');
  expect(account.querySelector('[data-testid="release-notes-dot"]')).toHaveAttribute('aria-hidden', 'true');
});

  it('offersTheHelpEntryInTheUserMenuToStaffButNotToStudents', async () => {
    const user = userEvent.setup();
    const staff = renderTopNav();

    await user.click(trigger(/Mi cuenta/));
    expect(screen.getByRole('link', { name: 'Ayuda' })).toHaveAttribute('href', '/ayuda');
    staff.unmount();

    authState.roles = ['ALUMNO'];
    renderTopNav({ role: 'alumno', route: '/alumno/inicio' });
    await user.click(trigger(/Mi cuenta/));
    expect(screen.queryByRole('link', { name: 'Ayuda' })).not.toBeInTheDocument();
  });

  it('showsTheUserNameRoleAndLogoutInTheUserMenu', async () => {
    const user = userEvent.setup();
    renderTopNav();

    await user.click(trigger(/Mi cuenta/));
    expect(screen.getAllByText('Ana Pérez').length).toBeGreaterThan(0);
    expect(screen.getByText('ADMIN')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Opciones' })).not.toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Cerrar sesión' }));
    expect(logout).toHaveBeenCalledTimes(1);
  });

  it('offersTheRoleSwitcherOnlyWhenTheUserHasSeveralRoles', async () => {
    const user = userEvent.setup();
    authState.roles = ['DIRECTOR', 'ALUMNO'];
    renderTopNav();

    await user.click(trigger(/Mi cuenta/));
    const roles = screen.getByRole('list', { name: 'Cambiar de rol' });
    expect(within(roles).getByRole('link', { name: /Alumno/ })).toHaveAttribute('href', '/alumno/inicio');
    expect(within(roles).getByRole('link', { name: /ADMIN/ })).toHaveAttribute('aria-current', 'true');
    expect(screen.queryByRole('link', { name: 'Opciones' })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Mi perfil' })).toHaveAttribute('href', '/perfil');
    expect(screen.getByRole('button', { name: 'Cerrar sesión' })).toBeInTheDocument();
  });

  it('hasNoRoleSwitcherForASingleRole', async () => {
    const user = userEvent.setup();
    renderTopNav();

    await user.click(trigger(/Mi cuenta/));

    expect(screen.queryByRole('list', { name: 'Cambiar de rol' })).not.toBeInTheDocument();
  });

  it('hasNoAxeViolationsWithAMenuOpen', async () => {
    const user = userEvent.setup();
    const { container } = renderTopNav({ route: '/director/gestion-academica' });

    await user.click(trigger('Oferta y calendario'));

    expect(await axe(container)).toHaveNoViolations();
  });

  describe('help menu', () => {
    const staffRoles = [
      ['DIRECTOR', 'director'],
      ['SUBDIRECTOR', 'subdirector'],
      ['ADMINISTRATIVO', 'administrativo'],
      ['PRECEPTOR', 'preceptor'],
      ['DOCENTE', 'docente'],
      ['PLATFORM_ADMIN', 'platform_admin'],
    ];

    it.each(staffRoles)('rendersTheHelpMenuWithTheManualLinkForRole %s', async (role, slug) => {
      const user = userEvent.setup();
      authState.roles = [role];
      renderTopNav({ role: slug, route: `/${slug}/inicio` });

      const help = trigger('Ayuda');
      expect(help).toHaveAttribute('aria-expanded', 'false');
      expect(help).toHaveAttribute('aria-haspopup', 'true');
      await user.click(help);
      expect(help).toHaveAttribute('aria-expanded', 'true');
      expect(screen.getByRole('link', { name: 'Manual de ayuda' })).toHaveAttribute('href', '/ayuda');
    });

    it('hidesTheHelpMenuForStudents', () => {
      authState.roles = ['ALUMNO'];
      renderTopNav({ role: 'alumno', route: '/alumno/inicio' });

      expect(screen.queryByRole('button', { name: 'Ayuda' })).not.toBeInTheDocument();
    });

    it('givesTheHelpTriggerA44PixelTouchTarget', () => {
      renderTopNav();

      expect(trigger('Ayuda')).toHaveClass('min-h-11', 'min-w-11');
    });

    it('opensWithTheKeyboardFocusesTheManualAndClosesWithEscapeReturningFocus', async () => {
      const user = userEvent.setup();
      renderTopNav();

      trigger('Ayuda').focus();
      await user.keyboard('{ArrowDown}');
      await waitFor(() => expect(screen.getByRole('link', { name: 'Manual de ayuda' })).toHaveFocus());
      await user.keyboard('{Escape}');

      expect(trigger('Ayuda')).toHaveAttribute('aria-expanded', 'false');
      expect(trigger('Ayuda')).toHaveFocus();
    });

    it('closesAfterChoosingTheManual', async () => {
      const user = userEvent.setup();
      renderTopNav();

      await user.click(trigger('Ayuda'));
      await user.click(screen.getByRole('link', { name: 'Manual de ayuda' }));

      expect(trigger('Ayuda')).toHaveAttribute('aria-expanded', 'false');
    });
  });

  describe('hover timing', () => {
    afterEach(() => vi.useRealTimers());

    it('opensAfter90msOfHoverAndClosesAfter220msOfGrace', async () => {
      vi.useFakeTimers({ shouldAdvanceTime: true });
      const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime });
      renderPreceptorTopNav();

      await user.hover(trigger('Cursada'));
      act(() => vi.advanceTimersByTime(60));
      expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'false');
      act(() => vi.advanceTimersByTime(60));
      expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'true');

      await user.unhover(trigger('Cursada'));
      act(() => vi.advanceTimersByTime(180));
      expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'true');
      act(() => vi.advanceTimersByTime(80));
      expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'false');
    });

    it('doesNotOpenWhenThePointerLeavesBeforeTheOpenDelay', async () => {
      vi.useFakeTimers({ shouldAdvanceTime: true });
      const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime });
      renderPreceptorTopNav();

      await user.hover(trigger('Cursada'));
      act(() => vi.advanceTimersByTime(20));
      await user.unhover(trigger('Cursada'));
      act(() => vi.advanceTimersByTime(500));

      expect(trigger('Cursada')).toHaveAttribute('aria-expanded', 'false');
    });
  });
});
