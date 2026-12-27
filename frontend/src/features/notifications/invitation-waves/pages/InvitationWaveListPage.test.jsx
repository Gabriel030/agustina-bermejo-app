import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { InvitationWaveListPage } from './InvitationWaveListPage';
import { API, SETTINGS, buildWave, springPage } from '../test/fixtures';
import { invitationWaveHandlers } from '../test/handlers';
import { renderInvitationScreen } from '../test/render';

const toastMock = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', () => ({ toast: toastMock }));

beforeEach(() => {
  toastMock.success.mockClear();
  toastMock.error.mockClear();
});

function renderList(access) {
  return renderInvitationScreen(<InvitationWaveListPage />, { path: '/director/invitaciones', route: '/director/invitaciones', access });
}

const WAVES = [
  buildWave('RUNNING', { id: 1, name: 'Primer año 2026' }),
  buildWave('PAUSED', { id: 2, name: 'Segundo año 2026', importBatchName: 'Reinscriptos 2025' }),
  buildWave('COMPLETED', { id: 3, name: 'Cursos de verano', importBatchName: 'Cursos de verano 2026' }),
  buildWave('DRAFT', { id: 4, name: 'Ingresantes 2027', importBatchName: 'Ingresantes 2027' }),
  buildWave('CANCELLED', { id: 5, name: 'Prueba piloto', importBatchName: 'Piloto octubre' }),
];

function mockList(content = WAVES, extra = {}) {
  server.use(http.get(`${API}/invitation-waves`, () => HttpResponse.json(springPage(content, extra))));
}

describe('InvitationWaveListPage', () => {
  it('showsEveryWaveWithItsStateBatchAndProgress', async () => {
    mockList();
    renderList();

    expect(await screen.findByRole('link', { name: 'Primer año 2026' })).toHaveAttribute('href', '/director/invitaciones/1');
    expect(screen.getByText('En curso')).toBeInTheDocument();
    expect(screen.getByText('Pausada')).toBeInTheDocument();
    expect(screen.getByText('Completada')).toBeInTheDocument();
    expect(screen.getByText('Borrador')).toBeInTheDocument();
    expect(screen.getByText('Cancelada')).toBeInTheDocument();
    expect(screen.getByText('Reinscriptos 2025')).toBeInTheDocument();
    const row = screen.getByRole('link', { name: 'Primer año 2026' }).closest('tr');
    expect(within(row).getAllByText('118')).toHaveLength(1);
    expect(within(row).getByText('69')).toBeInTheDocument();
    expect(within(row).getByText('29')).toBeInTheDocument();
  });

  it('offersNewWaveOnlyWithManagePermission', async () => {
    mockList();
    const { unmount } = renderList();
    expect(await screen.findByRole('link', { name: 'Nueva oleada' })).toHaveAttribute('href', '/director/invitaciones/nueva');
    unmount();

    renderList({ read: true, manage: false, send: false });
    await screen.findByRole('link', { name: 'Primer año 2026' });
    expect(screen.queryByRole('link', { name: 'Nueva oleada' })).not.toBeInTheDocument();
  });

  it('showsAnEmptyStateWithTheCreateActionForManagers', async () => {
    mockList([]);
    renderList();

    expect(await screen.findByText('Todavía no hay oleadas')).toBeInTheDocument();
    expect(screen.getAllByRole('link', { name: 'Nueva oleada' })).toHaveLength(1);
    expect(screen.getByRole('searchbox', { name: 'Buscar oleada o lote' })).toBeInTheDocument();
    expect(screen.getByText('Oleadas de invitaciones para que ingresantes y alumnos creen su cuenta.')).toBeInTheDocument();
  });

  it('explainsWhoCanCreateTheFirstWaveToReadOnlyUsers', async () => {
    mockList([]);
    renderList({ read: true, manage: false, send: false });

    expect(await screen.findByText('Todavía no hay oleadas')).toBeInTheDocument();
    expect(screen.getByText('Un ADMIN o Administrativo con permiso puede crearla.')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Nueva oleada' })).not.toBeInTheDocument();
  });

  it('showsALoadingStateWhileTheListArrives', () => {
    server.use(http.get(`${API}/invitation-waves`, () => new Promise(() => {})));
    renderList();

    expect(screen.getByLabelText('Cargando')).toBeInTheDocument();
  });

  it('showsAnErrorStateWithRetry', async () => {
    server.use(http.get(`${API}/invitation-waves`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderList();

    expect(await screen.findByText('No pudimos cargar las oleadas.')).toBeInTheDocument();
    mockList();
    await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }));
    expect(await screen.findByRole('link', { name: 'Primer año 2026' })).toBeInTheDocument();
  });

  it('hidesTheListWithoutReadPermission', async () => {
    renderList({ read: false, manage: false, send: false });

    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
    expect(screen.getByText(/notification\.read_invitation_waves/)).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Nueva oleada' })).not.toBeInTheDocument();
  });

  it('turnsAForbiddenAnswerIntoTheNoAccessScreen', async () => {
    server.use(http.get(`${API}/invitation-waves`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderList();

    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
  });

  it('searchesWavesByNameOrBatchAndShowsTheRange', async () => {
    mockList();
    renderList();

    await screen.findByRole('link', { name: 'Primer año 2026' });
    expect(screen.getByText('Mostrando 1–5 de 5')).toBeInTheDocument();
    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar oleada o lote' }), 'Piloto');
    expect(screen.queryByRole('link', { name: 'Primer año 2026' })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Prueba piloto' })).toBeInTheDocument();
    await userEvent.clear(screen.getByRole('searchbox', { name: 'Buscar oleada o lote' }));
    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar oleada o lote' }), 'zzz');
    expect(await screen.findByText('Ninguna oleada coincide')).toBeInTheDocument();
  });

  it('showsTenWavesPerPageWithTheRangeFooter', async () => {
    mockList(Array.from({ length: 12 }, (_, index) => buildWave('DRAFT', { id: index + 1, name: `Oleada ${index + 1}` })));
    renderList();

    await screen.findByRole('link', { name: 'Oleada 1' });
    expect(screen.getByText('Mostrando 1–10 de 12')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Oleada 11' })).not.toBeInTheDocument();
  });

  it('listsTheDefaultHandlersWithoutAnyOverride', async () => {
    server.use(...invitationWaveHandlers({ wave: buildWave('RUNNING') }));
    renderList();

    expect(await screen.findByRole('link', { name: 'Primer año 2026' })).toBeInTheDocument();
  });

  describe('temporary password validity', () => {
    const FIELD = 'Duración de la contraseña temporal (días)';

    it('showsTheSavedDurationWithItsHelp', async () => {
      mockList();
      renderList();

      expect(await screen.findByLabelText(FIELD)).toHaveValue(7);
      expect(screen.getByText('Es lo que dura la contraseña temporal que llega por mail. Pasado ese plazo hay que pedir un reenvío.')).toBeInTheDocument();
    });

    it('savesTheNewDurationAndConfirmsWithAToast', async () => {
      mockList();
      let sent = null;
      server.use(
        http.put(`${API}/invitation-waves/settings`, async ({ request }) => {
          sent = await request.json();
          return HttpResponse.json({ ...SETTINGS, temporaryPasswordValidityDays: 14 });
        }),
      );
      const user = userEvent.setup();
      renderList();

      const field = await screen.findByLabelText(FIELD);
      await user.clear(field);
      await user.type(field, '14');
      await user.click(screen.getByRole('button', { name: 'Guardar' }));

      await waitFor(() => expect(toastMock.success).toHaveBeenCalledWith('Duración guardada', expect.anything()));
      expect(sent).toEqual({ temporaryPasswordValidityDays: 14 });
      expect(screen.getByLabelText(FIELD)).toHaveValue(14);
    });

    it('rejectsADurationOutOfRangeWithoutCallingTheServer', async () => {
      mockList();
      let calls = 0;
      server.use(
        http.put(`${API}/invitation-waves/settings`, () => {
          calls += 1;
          return HttpResponse.json(SETTINGS);
        }),
      );
      const user = userEvent.setup();
      renderList();

      const field = await screen.findByLabelText(FIELD);
      await user.clear(field);
      await user.type(field, '31');
      await user.click(screen.getByRole('button', { name: 'Guardar' }));

      expect(await screen.findByText('La duración tiene que estar entre 1 y 30 días.')).toBeInTheDocument();
      expect(calls).toBe(0);
    });

    it('showsTheDomainErrorWhenTheServerRejectsTheValue', async () => {
      mockList();
      server.use(http.put(`${API}/invitation-waves/settings`, () => HttpResponse.json(errorBody('REQUEST_FIELD_OUT_OF_RANGE'), { status: 400 })));
      const user = userEvent.setup();
      renderList();

      await screen.findByLabelText(FIELD);
      await user.click(screen.getByRole('button', { name: 'Guardar' }));

      await waitFor(() => expect(toastMock.error).toHaveBeenCalledWith('Algún valor está fuera del rango permitido.', expect.anything()));
    });

    it('showsTheDurationReadOnlyWithoutManagePermission', async () => {
      mockList();
      renderList({ read: true, manage: false, send: false });

      expect(await screen.findByLabelText(FIELD)).toBeDisabled();
      expect(screen.queryByRole('button', { name: 'Guardar' })).not.toBeInTheDocument();
    });
  });
});
