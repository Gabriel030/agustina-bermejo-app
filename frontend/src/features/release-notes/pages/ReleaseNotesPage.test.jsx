import { beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ReleaseNotesPage } from '@/features/release-notes/pages/ReleaseNotesPage';

const state = {};
const markSeen = vi.fn();
const retry = vi.fn();

vi.mock('@/features/release-notes/hooks/useReleaseNotes', () => ({ useReleaseNotes: () => state.notes }));
vi.mock('@/features/help/hooks/useHelpTasks', () => ({ useHelpTasks: () => ({ data: state.tasks }) }));
vi.mock('@/hooks/useActiveRole', () => ({ useActiveRole: () => ({ roleBase: state.roleBase }) }));

const note = (slug, type, title, extra = {}) => ({ slug, type, title, body: `${title}: detalle.`, roles: ['director'], manual: null, ...extra });

const VISIBLE = [
  { release: 55, date: '2026-12-22', notes: [note('a', 'new', 'Proyección de ingresos', { manual: 'billing/forecast' }), note('b', 'fix', 'Cuotas con beca')] },
  { release: 54, date: '2026-12-21', notes: [note('c', 'new', 'Foto de perfil')] },
];

function loaded(overrides = {}) {
  return {
    activeRole: 'DIRECTOR',
    visible: VISIBLE,
    unseen: [VISIBLE[0]],
    hasUnseen: true,
    latestVisibleRelease: 55,
    lastSeenRelease: 54,
    isLoaded: true,
    isError: false,
    markSeen,
    retry,
    ...overrides,
  };
}

beforeEach(() => {
  markSeen.mockReset();
  retry.mockReset();
  state.roleBase = 'director';
  state.tasks = [{ id: 'billing/forecast' }];
  state.notes = loaded();
});

describe('ReleaseNotesPage', () => {
  it('givenAStudent_whenOpeningTheUrl_thenShowsThePersonnelOnlyMessageAndNoNotes', () => {
    state.roleBase = 'alumno';
    renderWithProviders(<ReleaseNotesPage />);

    expect(screen.getByText('Las novedades son para el personal del instituto')).toBeInTheDocument();
    expect(screen.queryByText('Ves solo las novedades que aplican a tu rol', { exact: false })).not.toBeInTheDocument();
    expect(markSeen).not.toHaveBeenCalled();
  });

  it('givenVisibleReleases_whenOpened_thenListsThemNewestFirstWithRoleNotice', () => {
    renderWithProviders(<ReleaseNotesPage />);

    expect(screen.getByRole('heading', { level: 1, name: 'Novedades' })).toBeInTheDocument();
    expect(screen.getByText('Ves solo las novedades que aplican a tu rol (Director).')).toBeInTheDocument();
    const sections = screen.getAllByRole('region');
    expect(sections.map((section) => section.getAttribute('aria-label'))).toEqual(['Versión 55', 'Versión 54']);
    expect(within(sections[0]).getByText('22 de diciembre de 2026')).toBeInTheDocument();
  });

  it('givenAnUnseenRelease_whenOpened_thenOnlyThatReleaseCarriesTheNuevaPill', () => {
    renderWithProviders(<ReleaseNotesPage />);

    const [first, second] = screen.getAllByRole('region');
    expect(within(first).getByText('Nueva')).toBeInTheDocument();
    expect(within(second).queryByText('Nueva')).not.toBeInTheDocument();
  });

  it('givenAnUnseenRelease_whenOpened_thenMarksTheLatestAsSeenAndKeepsThePill', () => {
    const tree = (
      <MemoryRouter>
        <ReleaseNotesPage />
      </MemoryRouter>
    );
    const { rerender } = render(tree);

    expect(markSeen).toHaveBeenCalledTimes(1);
    expect(markSeen).toHaveBeenCalledWith(55);
    state.notes = loaded({ unseen: [], hasUnseen: false, lastSeenRelease: 55 });
    rerender(tree);
    expect(screen.getByText('Nueva')).toBeInTheDocument();
  });

  it('givenEverythingSeen_whenOpened_thenDoesNotCallMarkSeen', () => {
    state.notes = loaded({ unseen: [], hasUnseen: false, lastSeenRelease: 55 });
    renderWithProviders(<ReleaseNotesPage />);

    expect(markSeen).not.toHaveBeenCalled();
    expect(screen.queryByText('Nueva')).not.toBeInTheDocument();
  });

  it('givenTheTypeFilter_whenChoosingFix_thenShowsOnlyFixesAndCountsNotes', async () => {
    renderWithProviders(<ReleaseNotesPage />);

    expect(screen.getByRole('button', { name: /Todas/ })).toHaveTextContent('3');
    expect(screen.getByRole('button', { name: /Nuevo/ })).toHaveTextContent('2');
    await userEvent.click(screen.getByRole('button', { name: /Arreglado/ }));

    expect(screen.getAllByRole('region')).toHaveLength(1);
    expect(screen.getByText('Cuotas con beca')).toBeInTheDocument();
    expect(screen.queryByText('Foto de perfil')).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Arreglado/ })).toHaveAttribute('aria-pressed', 'true');
  });

  it('givenAManualPublished_whenRendering_thenShowsTheLinkOnlyForThatNote', () => {
    renderWithProviders(<ReleaseNotesPage />);

    const links = screen.getAllByRole('link', { name: /Ver en el manual/ });
    expect(links).toHaveLength(1);
    expect(links[0]).toHaveAttribute('href', '/ayuda?seccion=billing&tarea=billing%2Fforecast');
  });

  it('givenTheManualIsNotPublished_whenRendering_thenThereIsNoLink', () => {
    state.tasks = [];
    renderWithProviders(<ReleaseNotesPage />);

    expect(screen.queryByRole('link', { name: /Ver en el manual/ })).not.toBeInTheDocument();
  });

  it('givenMoreThanOnePageOfReleases_whenGoingNext_thenShowsTheSecondPage', async () => {
    const many = Array.from({ length: 12 }, (_, index) => ({ release: 100 - index, date: '2026-12-01', notes: [note(`n${index}`, 'new', `Novedad ${index}`)] }));
    state.notes = loaded({ visible: many, unseen: [], hasUnseen: false, lastSeenRelease: 100 });
    renderWithProviders(<ReleaseNotesPage />);

    expect(screen.getAllByRole('region')).toHaveLength(10);
    expect(screen.getByRole('status')).toHaveTextContent('Mostrando versiones 1–10 de 12');
    await userEvent.click(screen.getByRole('button', { name: /Siguiente/ }));
    expect(screen.getAllByRole('region')).toHaveLength(2);
  });

  it('givenAFilterAfterPaging_whenChangingIt_thenReturnsToPageOne', async () => {
    const many = Array.from({ length: 12 }, (_, index) => ({ release: 100 - index, date: '2026-12-01', notes: [note(`n${index}`, 'new', `Novedad ${index}`)] }));
    state.notes = loaded({ visible: many, unseen: [], hasUnseen: false, lastSeenRelease: 100 });
    renderWithProviders(<ReleaseNotesPage />);

    await userEvent.click(screen.getByRole('button', { name: /Siguiente/ }));
    await userEvent.click(screen.getByRole('button', { name: /Nuevo/ }));

    expect(screen.getByText(/Página 1 de 2/)).toBeInTheDocument();
  });

  it('givenAFilterWithoutMatches_whenFiltering_thenOffersToClearIt', async () => {
    state.notes = loaded({ visible: [VISIBLE[1]], unseen: [], hasUnseen: false });
    renderWithProviders(<ReleaseNotesPage />);

    await userEvent.click(screen.getByRole('button', { name: /Arreglado/ }));
    expect(screen.getByText('No hay novedades de este tipo')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Limpiar filtro' }));
    expect(screen.getByText('Foto de perfil')).toBeInTheDocument();
  });

  it('givenNoVisibleReleases_whenOpened_thenShowsTheEmptyState', () => {
    state.notes = loaded({ visible: [], unseen: [], hasUnseen: false, latestVisibleRelease: null });
    renderWithProviders(<ReleaseNotesPage />);

    expect(screen.getByText('Todavía no hay novedades')).toBeInTheDocument();
    expect(screen.queryByRole('group', { name: 'Tipo de novedad' })).not.toBeInTheDocument();
  });

  it('givenItIsLoading_whenOpened_thenShowsABusyPlaceholder', () => {
    state.notes = loaded({ isLoaded: false });
    renderWithProviders(<ReleaseNotesPage />);

    expect(screen.getByTestId('release-notes-loading')).toHaveAttribute('aria-busy', 'true');
    expect(screen.getByRole('status')).toHaveTextContent('Cargando novedades');
    expect(markSeen).not.toHaveBeenCalled();
  });

  it('givenTheLoadFailed_whenRetrying_thenCallsRetry', async () => {
    state.notes = loaded({ isLoaded: false, isError: true });
    renderWithProviders(<ReleaseNotesPage />);

    expect(screen.getByText('No pudimos cargar las novedades')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }));
    expect(retry).toHaveBeenCalledTimes(1);
  });
});
