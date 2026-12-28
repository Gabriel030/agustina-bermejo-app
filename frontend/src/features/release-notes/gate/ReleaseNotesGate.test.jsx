import { beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { ReleaseNotesGate } from '@/features/release-notes/gate/ReleaseNotesGate';

const state = {};
const markSeen = vi.fn();

vi.mock('@/features/release-notes/hooks/useReleaseNotes', () => ({ useReleaseNotes: () => state.notes }));
vi.mock('@/hooks/useActiveRole', () => ({ useActiveRole: () => ({ roleBase: state.roleBase, activeRole: state.roleBase.toUpperCase() }) }));
vi.mock('@/features/onboarding', () => ({ usePrimerosPasos: () => state.primerosPasos }));
vi.mock('@/hooks/useMediaQuery', () => ({ useMediaQuery: () => state.compact }));

const note = (slug, title, type = 'new') => ({ slug, type, title, body: `${title}: detalle.`, roles: ['director'], manual: null });
const R55 = { release: 55, date: '2026-12-22', notes: [note('a', 'Proyección de ingresos'), note('b', 'Cuotas con beca', 'fix')] };
const R54 = { release: 54, date: '2026-12-21', notes: [note('c', 'Foto de perfil')] };

function notesWith(unseen, overrides = {}) {
  return { visible: unseen, unseen, hasUnseen: unseen.length > 0, isLoaded: true, isError: false, markSeen, ...overrides };
}

function Where() {
  return <div data-testid="where">{useLocation().pathname}</div>;
}

function Navigator() {
  const navigate = useNavigate();
  return (
    <button type="button" onClick={() => navigate('/director/alumnos')}>
      Ir a alumnos
    </button>
  );
}

function renderGate(route = '/director/inicio') {
  return render(
    <MemoryRouter initialEntries={[route]}>
      <Routes>
        <Route path="*" element={<><main id="main-content" tabIndex={-1}><Navigator /></main><ReleaseNotesGate /><Where /></>} />
      </Routes>
    </MemoryRouter>,
  );
}

beforeEach(() => {
  sessionStorage.clear();
  markSeen.mockReset();
  state.roleBase = 'director';
  state.compact = false;
  state.primerosPasos = { isOpen: false };
  state.notes = notesWith([R55]);
});

describe('ReleaseNotesGate', () => {
  it('givenAnUnseenRelease_whenEnteringTheFirstScreen_thenShowsTheSingleVersionNotice', () => {
    renderGate();

    const dialog = screen.getByRole('dialog', { name: 'Hay una versión nueva' });
    expect(within(dialog).getByText('Versión 55 · 22 de diciembre de 2026')).toBeInTheDocument();
    expect(within(dialog).getByText('Proyección de ingresos')).toBeInTheDocument();
    expect(within(dialog).getByText('Cuotas con beca')).toBeInTheDocument();
  });

  it('givenManyUnseenReleases_whenEntering_thenGroupsThemByVersionWithTheAggregateTitle', () => {
    state.notes = notesWith([R55, R54]);
    renderGate();

    const dialog = screen.getByRole('dialog', { name: 'Hay novedades desde tu última visita' });
    expect(within(dialog).getByText('Hay 2 versiones nuevas desde tu última visita.')).toBeInTheDocument();
    expect(within(dialog).getByText('Versión 55 · 22 de diciembre de 2026')).toBeInTheDocument();
    expect(within(dialog).getByText('Versión 54 · 21 de diciembre de 2026')).toBeInTheDocument();
  });

  it('givenMoreThanFourItems_whenEntering_thenShowsTheRemainderCountPointingToNovedades', () => {
    const many = { release: 56, date: '2026-12-23', notes: ['a', 'b', 'c', 'd', 'e', 'f'].map((slug) => note(slug, `Novedad ${slug}`)) };
    state.notes = notesWith([many]);
    renderGate();

    expect(screen.getByText('Y 2 novedades más en «Novedades».')).toBeInTheDocument();
    expect(screen.queryByText('Novedad e')).not.toBeInTheDocument();
  });

  it('givenOneHiddenItem_whenEntering_thenUsesTheSingularForm', () => {
    const five = { release: 56, date: '2026-12-23', notes: ['a', 'b', 'c', 'd', 'e'].map((slug) => note(slug, `Novedad ${slug}`)) };
    state.notes = notesWith([five]);
    renderGate();

    expect(screen.getByText('Y 1 novedad más en «Novedades».')).toBeInTheDocument();
  });

  it('givenTheNoticeIsOpen_whenItAppears_thenFocusIsOnEntendido', async () => {
    renderGate();

    expect(await screen.findByRole('button', { name: 'Entendido' })).toHaveFocus();
  });

  it('givenEntendido_whenClicked_thenMarksTheLatestReleaseSeenAndCloses', async () => {
    state.notes = notesWith([R55, R54]);
    renderGate();

    await userEvent.click(screen.getByRole('button', { name: 'Entendido' }));

    expect(markSeen).toHaveBeenCalledWith(55);
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('givenEscape_whenPressed_thenMarksSeenAndCloses', async () => {
    renderGate();

    await userEvent.keyboard('{Escape}');

    expect(markSeen).toHaveBeenCalledWith(55);
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('givenTheCloseX_whenClicked_thenMarksSeenAndCloses', async () => {
    renderGate();

    await userEvent.click(screen.getByRole('button', { name: 'Cerrar' }));

    expect(markSeen).toHaveBeenCalledWith(55);
  });

  it('givenVerTodas_whenClicked_thenMarksSeenAndGoesToNovedades', async () => {
    renderGate();

    await userEvent.click(screen.getByRole('button', { name: 'Ver todas las novedades' }));

    expect(markSeen).toHaveBeenCalledWith(55);
    expect(screen.getByTestId('where')).toHaveTextContent('/novedades');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('givenItWasDismissed_whenTheGateRemounts_thenItDoesNotShowAgainInTheSession', async () => {
    const first = renderGate();
    await userEvent.click(screen.getByRole('button', { name: 'Entendido' }));
    first.unmount();

    renderGate();

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

it('givenTheNoticeCloses_whenDismissed_thenFocusGoesToTheMainContent', async () => {
  renderGate();

  await userEvent.click(screen.getByRole('button', { name: 'Entendido' }));

  expect(document.getElementById('main-content')).toHaveFocus();
});

it('givenThePersonIsTypingInAField_whenTheNotesFinishLoading_thenDoesNotStealTheFocus', () => {
  const field = document.createElement('input');
  document.body.appendChild(field);
  field.focus();

  renderGate();

  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  field.remove();
});

it('givenThePersonAlreadyLeftTheLandingScreen_whenTheNotesLoadLate_thenDoesNotInterrupt', async () => {
  state.notes = notesWith([R55], { isLoaded: false });
  const view = renderGate();
  await userEvent.click(screen.getByRole('button', { name: 'Ir a alumnos' }));

  state.notes = notesWith([R55]);
  view.rerender(
    <MemoryRouter initialEntries={['/director/inicio']}>
      <Routes>
        <Route path="*" element={<><main id="main-content" tabIndex={-1}><Navigator /></main><ReleaseNotesGate /><Where /></>} />
      </Routes>
    </MemoryRouter>,
  );

  expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
});

  it('givenTheSavedMarkFailsToSettle_whenDismissed_thenStillClosesWithoutError', async () => {
    markSeen.mockRejectedValue(new Error('offline'));
    renderGate();

    await userEvent.click(screen.getByRole('button', { name: 'Entendido' }));

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('givenAFirstScreenThatIsNovedades_whenEntering_thenDoesNotInterrupt', () => {
    renderGate('/novedades');

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('givenTheGuidedStartIsOpen_whenEntering_thenDoesNotStackAnotherDialog', () => {
    state.primerosPasos = { isOpen: true };
    renderGate();

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it.each([
    ['nothingUnseen', () => notesWith([])],
    ['stillLoading', () => notesWith([R55], { isLoaded: false })],
    ['loadFailed', () => notesWith([R55], { isLoaded: false, isError: true })],
  ])('given %s, when entering, then shows no notice and no error', (_name, build) => {
    state.notes = build();
    renderGate();

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('givenARoleThatCannotSeeNotes_whenEntering_thenShowsNothing', () => {
    state.roleBase = 'alumno';
    renderGate('/alumno/inicio');

    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('givenAPhone_whenEntering_thenTheNoticeIsABottomSheet', () => {
    state.compact = true;
    renderGate();

    expect(document.querySelector('[data-slot="sheet-content"][data-side="bottom"]')).not.toBeNull();
    expect(document.querySelector('[data-slot="dialog-content"]')).toBeNull();
  });

  it('givenADesktop_whenEntering_thenTheNoticeIsADialog', () => {
    renderGate();

    expect(document.querySelector('[data-slot="dialog-content"]')).not.toBeNull();
    expect(document.querySelector('[data-slot="sheet-content"]')).toBeNull();
  });
});
