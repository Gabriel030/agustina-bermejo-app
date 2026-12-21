import { afterEach, describe, expect, it, vi } from 'vitest';
import { act, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { axe } from '@/test/axe';
import { ThemeProvider } from '@/context/ThemeContext';
import { TopNav } from '@/components/TopNav';
import { groupMenuItems, menuItemsFor } from '@/routes/roleMenu';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, nombre: 'Ana', apellido: 'Pérez', roles: ['ADMINISTRATIVO'] }, roles: ['ADMINISTRATIVO'], logout: vi.fn() }),
}));

afterEach(() => vi.useRealTimers());

function renderBar({ route = '/administrativo/inicio' } = {}) {
  const items = menuItemsFor('administrativo');
  return renderWithProviders(
    <ThemeProvider>
      <TopNav titulo="Administrativo" items={items} groups={groupMenuItems('administrativo', items)} />
    </ThemeProvider>,
    { route },
  );
}

const trigger = () => screen.getByRole('button', { name: 'Cursada' });
const row = (name) => screen.getByRole('button', { name: new RegExp(name) });

async function openPanel(user) {
  await user.click(trigger());
}

describe('TopNavGridPanel', () => {
  it('showsTheSectionsWithTheirCountAndAPlaceholderUntilOneIsPointed', async () => {
    const user = userEvent.setup();
    renderBar();

    await openPanel(user);

    expect(row('Asistencia')).toHaveTextContent('(2)');
    expect(row('Exámenes y cierres')).toHaveTextContent('(2)');
    expect(row('Seguimiento')).toHaveTextContent('(2)');
    expect(screen.queryByRole('button', { name: /Egresos y certificados/ })).not.toBeInTheDocument();
    expect(screen.getByText('Elegí un grupo para ver sus pantallas.')).toBeInTheDocument();
  });

  it('switchesTheListAfter140msOfHoverOverARow', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime });
    renderBar();
    await openPanel(user);

    await user.hover(row('Exámenes y cierres'));
    act(() => vi.advanceTimersByTime(100));
    expect(screen.queryByRole('link', { name: 'Mesas de examen (finales)' })).not.toBeInTheDocument();
    act(() => vi.advanceTimersByTime(100));

    expect(screen.getByRole('link', { name: 'Mesas de examen (finales)' })).toHaveAttribute('href', '/administrativo/mesas-de-examen');
    expect(screen.queryByRole('link', { name: 'Reportes' })).not.toBeInTheDocument();
  });

  it('pinsASectionOnClickAndReleasesItOnTheSecondClick', async () => {
    const user = userEvent.setup();
    renderBar();
    await openPanel(user);

    await user.click(row('Exámenes y cierres'));
    expect(row('Exámenes y cierres')).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByText('Fijado')).toBeInTheDocument();
    expect(screen.getByRole('status')).toHaveTextContent('Pantallas de Exámenes y cierres. Fijado');

    await user.click(row('Exámenes y cierres'));
    expect(row('Exámenes y cierres')).toHaveAttribute('aria-pressed', 'false');
    expect(screen.queryByText('Fijado')).not.toBeInTheDocument();
  });

  it('ignoresHoverOverOtherRowsWhileASectionIsPinned', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime });
    renderBar();
    await openPanel(user);
    await user.click(row('Exámenes y cierres'));

    await user.hover(row('Seguimiento'));
    act(() => vi.advanceTimersByTime(400));

    expect(screen.getByRole('link', { name: 'Mesas de examen (finales)' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Reportes' })).not.toBeInTheDocument();
  });

  it('movesBetweenRowsAndIntoTheListWithTheKeyboard', async () => {
    const user = userEvent.setup();
    renderBar();
    trigger().focus();

    await user.keyboard('{ArrowDown}');
    expect(row('Asistencia')).toHaveFocus();
    expect(screen.getByRole('link', { name: 'Solicitudes de asistencia' })).toBeInTheDocument();

    await user.keyboard('{ArrowDown}');
    expect(row('Exámenes y cierres')).toHaveFocus();
    await user.keyboard('{End}');
    expect(row('Seguimiento')).toHaveFocus();
    await user.keyboard('{Home}');
    expect(row('Asistencia')).toHaveFocus();

    await user.keyboard('{ArrowRight}');
    expect(screen.getByRole('link', { name: 'Solicitudes de asistencia' })).toHaveFocus();
    await user.keyboard('{ArrowDown}');
    expect(screen.getByRole('link', { name: 'Alumnos en riesgo' })).toHaveFocus();
    await user.keyboard('{ArrowLeft}');
    expect(row('Asistencia')).toHaveFocus();
  });

  it('returnsFromTheListToThePinnedRow', async () => {
    const user = userEvent.setup();
    renderBar();
    await openPanel(user);
    await user.click(row('Exámenes y cierres'));

    screen.getByRole('link', { name: 'Mesas de examen (finales)' }).focus();
    await user.keyboard('{ArrowLeft}');

    expect(row('Exámenes y cierres')).toHaveFocus();
  });

  it('closesWithEscapeAndReturnsFocusToTheTrigger', async () => {
    const user = userEvent.setup();
    renderBar();
    trigger().focus();
    await user.keyboard('{ArrowDown}');

    await user.keyboard('{Escape}');

    expect(trigger()).toHaveAttribute('aria-expanded', 'false');
    expect(trigger()).toHaveFocus();
  });

  it('forgetsThePinnedSectionWhenThePanelIsReopened', async () => {
    const user = userEvent.setup();
    renderBar();
    await openPanel(user);
    await user.click(row('Exámenes y cierres'));
    await user.keyboard('{Escape}');

    await openPanel(user);

    expect(row('Exámenes y cierres')).toHaveAttribute('aria-pressed', 'false');
  });

  it('marksTheCurrentScreenInsideItsSectionAndTheTrigger', async () => {
    const user = userEvent.setup();
    renderBar({ route: '/administrativo/mesas-de-examen' });

    expect(trigger()).toHaveClass('border-b-(--accent)');
    await openPanel(user);
    await user.click(row('Exámenes y cierres'));

    const exams = within(screen.getByRole('list', { name: 'Exámenes y cierres' })).getByRole('link', { name: 'Mesas de examen (finales)' });
    expect(exams).toHaveAttribute('aria-current', 'page');
    expect(exams).toHaveClass('bg-accent-soft');
  });

  it('hasNoAxeViolationsWithThePanelOpenAndASectionPinned', async () => {
    const user = userEvent.setup();
    const { container } = renderBar();
    await openPanel(user);
    await user.click(row('Exámenes y cierres'));

    expect(await axe(container)).toHaveNoViolations();
  });
});
