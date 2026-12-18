import { afterEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { toast } from '@/components/ui/toast-store';
import { server } from '@/test/mocks/server';
import { takeContractDeviations } from '@/test/contract/withContract';
import { axe } from '@/test/axe';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { restoreViewport, useCompactViewport } from '@/test/compactViewport';
import { informativeSession } from '@/test/mocks/informativeSessionHandlers';
import { InformativeSessionsManagement } from '@/features/informative-sessions/pages/InformativeSessionsManagement';

vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: { success: vi.fn(), error: vi.fn() } }));

const API = 'http://localhost:8080';

const upcoming = informativeSession({ id: 1, title: 'Charla de Administración', capacity: 30, registrationCount: 18, relatedProgramId: 7 });
const fullUpcoming = informativeSession({ id: 2, title: 'Conocé las diplomaturas', scheduledAt: '2045-04-10T19:00:00', capacity: 30, registrationCount: 30 });
const past = informativeSession({ id: 3, title: 'Puertas abiertas de noviembre', scheduledAt: '2020-05-01T10:00:00', capacity: 80, registrationCount: 61 });
const cancelled = informativeSession({ id: 4, title: 'Charla de Finanzas', status: 'CANCELLED', capacity: null, registrationCount: 12 });

function stubSessions({ scheduled = [upcoming, fullUpcoming, past], cancelledList = [cancelled] } = {}) {
  const requests = [];
  server.use(
    http.get(`${API}/programs`, () => HttpResponse.json([{ id: 7, name: 'Tecnicatura en Administración' }])),
    http.get(`${API}/informative-sessions`, ({ request }) => {
      const url = new URL(request.url);
      requests.push(url.search);
      return HttpResponse.json(url.searchParams.get('status') === 'CANCELLED' ? cancelledList : scheduled);
    }),
  );
  return requests;
}

function captureBody(method, path, response = informativeSession()) {
  const captured = { body: null };
  server.use(
    http[method.toLowerCase()](`${API}${path}`, async ({ request }) => {
      captured.body = await request.json().catch(() => null);
      return HttpResponse.json(response, { status: method === 'POST' && path === '/informative-sessions' ? 201 : 200 });
    }),
  );
  return captured;
}

async function openEditorFor(user, title) {
  await user.click(await screen.findByRole('button', { name: title }));
  return screen.findByRole('dialog', { name: 'Editar reunión' });
}

afterEach(() => {
  restoreViewport();
  vi.clearAllMocks();
});

describe('InformativeSessionsManagement list', () => {
  it('requestsBothStatusesWithTheOldestStartDate', async () => {
    const requests = stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    await screen.findByRole('button', { name: 'Charla de Administración' });
    await waitFor(() => expect(requests).toHaveLength(2));
    expect(requests.sort()).toEqual(['?status=CANCELLED&from=2000-01-01', '?status=SCHEDULED&from=2000-01-01']);
  });

  it('splitsSessionsIntoUpcomingPastAndCancelledTabs', async () => {
    const user = userEvent.setup();
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    expect(await screen.findByRole('button', { name: 'Charla de Administración' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Puertas abiertas de noviembre' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Charla de Finanzas' })).not.toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: new RegExp('^Realizadas') }));
    expect(await screen.findByRole('button', { name: 'Puertas abiertas de noviembre' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Charla de Administración' })).not.toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: new RegExp('^Canceladas') }));
    expect(await screen.findByRole('button', { name: 'Charla de Finanzas' })).toBeInTheDocument();
  });

  it('namesEachTabTableForScreenReaders', async () => {
    const user = userEvent.setup();
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    expect(await screen.findByRole('table', { name: 'Reuniones próximas' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: new RegExp('^Realizadas') }));
    expect(await screen.findByRole('table', { name: 'Reuniones realizadas' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: new RegExp('^Canceladas') }));
    expect(await screen.findByRole('table', { name: 'Reuniones canceladas' })).toBeInTheDocument();
  });

  it('showsTheProgramNameSeatsAndFullPillOnlyForFullUpcomingSessions', async () => {
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    const row = (await screen.findByRole('button', { name: 'Charla de Administración' })).closest('tr');
    expect(within(row).getByText('Tecnicatura en Administración')).toBeInTheDocument();
    expect(within(row).getByText('18')).toBeInTheDocument();
    expect(within(row).getByText('de 30')).toBeInTheDocument();
    expect(within(row).queryByText('Completa')).not.toBeInTheDocument();
    const fullRow = screen.getByRole('button', { name: 'Conocé las diplomaturas' }).closest('tr');
    expect(within(fullRow).getByText('Completa')).toBeInTheDocument();
  });

  it('showsSessionsWithoutCapacityAsUnlimited', async () => {
    const user = userEvent.setup();
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    await user.click(await screen.findByRole('button', { name: new RegExp('^Canceladas') }));
    const row = (await screen.findByRole('button', { name: 'Charla de Finanzas' })).closest('tr');
    expect(within(row).getByText('sin tope')).toBeInTheDocument();
  });

  it('showsAnEmptyStateWithTheCreateActionWhenThereAreNoUpcomingSessions', async () => {
    const user = userEvent.setup();
    stubSessions({ scheduled: [], cancelledList: [] });
    renderWithProviders(<InformativeSessionsManagement />);

    expect(await screen.findByText('No hay reuniones próximas')).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Nueva reunión' })).toHaveLength(1);
    await user.click(screen.getByRole('button', { name: 'Nueva reunión' }));
    expect(await screen.findByRole('dialog', { name: 'Nueva reunión' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Volver' }));
    await user.click(screen.getByRole('button', { name: new RegExp('^Realizadas') }));
    expect(await screen.findByText('Todavía no hay reuniones realizadas')).toBeInTheDocument();
  });

  it('showsALoadingPlaceholderBeforeTheData', () => {
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    expect(screen.getByText('Cargando reuniones')).toBeInTheDocument();
  });

  it('offersARetryWhenTheListFails', async () => {
    const user = userEvent.setup();
    server.use(http.get(`${API}/informative-sessions`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderWithProviders(<InformativeSessionsManagement />);

    expect(await screen.findByText('No pudimos cargar las reuniones')).toBeInTheDocument();
    stubSessions();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));
    expect(await screen.findByRole('button', { name: 'Charla de Administración' })).toBeInTheDocument();
  });

  it('showsAnAccessMessageAndNoCreateButtonWhenTheRouteIsForbidden', async () => {
    server.use(http.get(`${API}/informative-sessions`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderWithProviders(<InformativeSessionsManagement />);

    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Nueva reunión' })).not.toBeInTheDocument();
  });

  it('opensPastSessionsInReadOnlyMode', async () => {
    const user = userEvent.setup();
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    await user.click(await screen.findByRole('button', { name: new RegExp('^Realizadas') }));
    await user.click(await screen.findByRole('button', { name: 'Puertas abiertas de noviembre' }));

    const dialog = await screen.findByRole('dialog', { name: 'Puertas abiertas de noviembre' });
    expect(within(dialog).getByText('Esta reunión ya no se puede editar.')).toBeInTheDocument();
    expect(within(dialog).queryByRole('button', { name: 'Guardar cambios' })).not.toBeInTheDocument();
  });

  it('rendersCardsWithAHighlightedDateOnNarrowScreens', async () => {
    useCompactViewport();
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    expect(await screen.findByRole('img', { name: '10 de marzo' })).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });
});

describe('InformativeSessionsManagement create and edit', () => {
  async function fillNewSession(user, { title = 'Charla nueva', date = '2045-06-15', time = '18:30' } = {}) {
    await user.click(await screen.findByRole('button', { name: 'Nueva reunión' }));
    const dialog = await screen.findByRole('dialog', { name: 'Nueva reunión' });
    await user.type(within(dialog).getByLabelText('Título'), title);
    fireEvent.change(within(dialog).getByLabelText('Fecha'), { target: { value: date } });
    await user.type(within(dialog).getByLabelText('Hora (24 h)'), time);
    return dialog;
  }

  it('createsAnOnlineSessionWithTheEnteredData', async () => {
    const user = userEvent.setup();
    stubSessions();
    const created = captureBody('POST', '/informative-sessions');
    renderWithProviders(<InformativeSessionsManagement />);

    const dialog = await fillNewSession(user);
    await user.type(within(dialog).getByLabelText('Enlace de la reunión'), 'https://meet.example/nueva');
    await user.selectOptions(within(dialog).getByLabelText(/Carrera/), 'Tecnicatura en Administración');
    await user.type(within(dialog).getByLabelText(/Lugares/), '25');
    await user.click(within(dialog).getByRole('button', { name: 'Crear reunión' }));

    await waitFor(() => expect(toast.success).toHaveBeenCalledWith('Reunión creada'));
    expect(created.body).toEqual({
      title: 'Charla nueva',
      scheduledAt: '2045-06-15T18:30:00',
      modality: 'ONLINE',
      meetingUrl: 'https://meet.example/nueva',
      location: null,
      capacity: 25,
      relatedProgramId: 7,
    });
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });

  it('switchesTheLocationFieldWhenChoosingInPerson', async () => {
    const user = userEvent.setup();
    stubSessions();
    const created = captureBody('POST', '/informative-sessions');
    renderWithProviders(<InformativeSessionsManagement />);

    const dialog = await fillNewSession(user);
    await user.click(within(dialog).getByRole('radio', { name: 'Presencial' }));
    await user.type(within(dialog).getByLabelText('Lugar'), 'Sede Centro, aula 3');
    await user.click(within(dialog).getByRole('button', { name: 'Crear reunión' }));

    await waitFor(() => expect(created.body).not.toBeNull());
    expect(created.body).toMatchObject({ modality: 'IN_PERSON', location: 'Sede Centro, aula 3', meetingUrl: null, capacity: null, relatedProgramId: null });
  });

  it('showsFieldErrorsAndSendsNothingWhenTheFormIsInvalid', async () => {
    const user = userEvent.setup();
    stubSessions();
    const created = captureBody('POST', '/informative-sessions');
    renderWithProviders(<InformativeSessionsManagement />);

    await user.click(await screen.findByRole('button', { name: 'Nueva reunión' }));
    const dialog = await screen.findByRole('dialog', { name: 'Nueva reunión' });
    await user.type(within(dialog).getByLabelText('Hora (24 h)'), '7:5');
    await user.click(within(dialog).getByRole('button', { name: 'Crear reunión' }));

    expect(await within(dialog).findByText('Escribí un título.')).toBeInTheDocument();
    expect(within(dialog).getByText('Elegí una fecha.')).toBeInTheDocument();
    expect(within(dialog).getByText('Usá el formato HH:MM.')).toBeInTheDocument();
    expect(within(dialog).getByLabelText('Título')).toHaveAttribute('aria-invalid', 'true');
    expect(created.body).toBeNull();
  });

  it('keepsTheFormAndShowsThePermissionMessageWhenSavingIsForbidden', async () => {
    const user = userEvent.setup();
    stubSessions();
    server.use(http.post(`${API}/informative-sessions`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderWithProviders(<InformativeSessionsManagement />);

    const dialog = await fillNewSession(user);
    await user.click(within(dialog).getByRole('button', { name: 'Crear reunión' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('No tenés permiso para gestionar reuniones. Tus datos siguen acá');
    expect(within(dialog).getByLabelText('Título')).toHaveValue('Charla nueva');
    expect(within(dialog).getByRole('button', { name: 'Crear reunión' })).toBeEnabled();
    expect(toast.success).not.toHaveBeenCalled();
  });

  it('showsTheDomainMessageInsideTheDialogWhenTheServerRejectsTheCapacity', async () => {
    const user = userEvent.setup();
    stubSessions();
    server.use(
      http.put(`${API}/informative-sessions/1`, () =>
        HttpResponse.json(errorBody('INFORMATIVE_SESSION_CAPACITY_BELOW_REGISTRATIONS'), { status: 422 }),
      ),
    );
    renderWithProviders(<InformativeSessionsManagement />);

    const dialog = await openEditorFor(user, 'Charla de Administración');
    await user.click(within(dialog).getByRole('button', { name: 'Guardar cambios' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('La capacidad no puede ser menor a los lugares ya reservados.');
    expect(within(dialog).getByLabelText('Título')).toHaveValue('Charla de Administración');
  });

  it('showsAGenericMessageWhenTheNetworkFailsWhileSaving', async () => {
    const user = userEvent.setup();
    stubSessions();
    server.use(http.put(`${API}/informative-sessions/1`, () => HttpResponse.error()));
    renderWithProviders(<InformativeSessionsManagement />);

    const dialog = await openEditorFor(user, 'Charla de Administración');
    await user.click(within(dialog).getByRole('button', { name: 'Guardar cambios' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('No pudimos guardar. Probá de nuevo.');
    expect(takeContractDeviations().map((deviation) => deviation.key)).toEqual(expect.arrayContaining(['PUT /informative-sessions/{id}']));
  });

  it('preloadsAnUpcomingSessionAndSavesTheChangesWithPut', async () => {
    const user = userEvent.setup();
    stubSessions();
    const saved = captureBody('PUT', '/informative-sessions/1');
    renderWithProviders(<InformativeSessionsManagement />);

    const dialog = await openEditorFor(user, 'Charla de Administración');
    expect(within(dialog).getByLabelText('Fecha')).toHaveValue('2045-03-10');
    expect(within(dialog).getByLabelText('Hora (24 h)')).toHaveValue('18:00');
    expect(within(dialog).getByLabelText(/Lugares/)).toHaveValue(30);
    expect(within(dialog).getByText('18 personas reservaron lugar')).toBeInTheDocument();
    await user.clear(within(dialog).getByLabelText('Título'));
    await user.type(within(dialog).getByLabelText('Título'), 'Charla renombrada');
    await user.click(within(dialog).getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(toast.success).toHaveBeenCalledWith('Cambios guardados'));
    expect(saved.body).toMatchObject({ title: 'Charla renombrada', scheduledAt: '2045-03-10T18:00:00', capacity: 30, relatedProgramId: 7 });
  });

  it('blocksACapacityBelowTheReservationsBeforeCallingTheServer', async () => {
    const user = userEvent.setup();
    stubSessions();
    const saved = captureBody('PUT', '/informative-sessions/1');
    renderWithProviders(<InformativeSessionsManagement />);

    const dialog = await openEditorFor(user, 'Charla de Administración');
    await user.clear(within(dialog).getByLabelText(/Lugares/));
    await user.type(within(dialog).getByLabelText(/Lugares/), '10');
    await user.click(within(dialog).getByRole('button', { name: 'Guardar cambios' }));

    expect(await within(dialog).findByText('No puede ser menor a las 18 reservas.')).toBeInTheDocument();
    expect(saved.body).toBeNull();
  });

  it('rejectsAPastDateWhenEditingAnUpcomingSessionAndSendsNothing', async () => {
    const user = userEvent.setup();
    stubSessions();
    const saved = captureBody('PUT', '/informative-sessions/1');
    renderWithProviders(<InformativeSessionsManagement />);

    const dialog = await openEditorFor(user, 'Charla de Administración');
    fireEvent.change(within(dialog).getByLabelText('Fecha'), { target: { value: '2020-01-01' } });
    await user.click(within(dialog).getByRole('button', { name: 'Guardar cambios' }));

    expect(await within(dialog).findByText('Elegí una fecha futura.')).toBeInTheDocument();
    expect(saved.body).toBeNull();
  });

  it('warnsThatReservationsAreKeptOnlyAfterChangingTheDate', async () => {
    const user = userEvent.setup();
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    const dialog = await openEditorFor(user, 'Charla de Administración');
    expect(within(dialog).queryByText(/las 18 reservas se mantienen/)).not.toBeInTheDocument();
    fireEvent.change(within(dialog).getByLabelText('Fecha'), { target: { value: '2045-03-12' } });

    expect(await within(dialog).findByText(/las 18 reservas se mantienen/)).toBeInTheDocument();
  });

  it('givesTheModalityRadiosATouchSizedRowOnNarrowScreens', async () => {
    const user = userEvent.setup();
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    await user.click(await screen.findByRole('button', { name: 'Nueva reunión' }));
    const dialog = await screen.findByRole('dialog', { name: 'Nueva reunión' });

    ['Online', 'Presencial'].forEach((name) => {
      expect(within(dialog).getByRole('radio', { name }).parentElement).toHaveClass('max-md:min-h-11');
    });
  });

  it('usesABottomSheetOnNarrowScreens', async () => {
    useCompactViewport();
    const user = userEvent.setup();
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    await user.click(await screen.findByRole('button', { name: 'Nueva reunión' }));

    const sheet = await screen.findByRole('dialog', { name: 'Nueva reunión' });
    expect(sheet).toHaveAttribute('data-slot', 'sheet-content');
  });
});

describe('InformativeSessionsManagement cancel', () => {
  async function openCancelConfirmation(user, title = 'Charla de Administración') {
    const editor = await openEditorFor(user, title);
    await user.click(within(editor).getByRole('button', { name: 'Cancelar reunión' }));
    return { editor, confirmation: await screen.findByRole('alertdialog', { name: '¿Cancelar esta reunión?' }) };
  }

  it('showsHowManyPeopleLoseTheirSeatAndLetsTheUserGoBack', async () => {
    const user = userEvent.setup();
    stubSessions();
    const cancelCalls = vi.fn();
    server.use(http.post(`${API}/informative-sessions/1/cancel`, () => cancelCalls() ?? HttpResponse.json(informativeSession({ status: 'CANCELLED' }))));
    renderWithProviders(<InformativeSessionsManagement />);

    const { editor, confirmation } = await openCancelConfirmation(user);
    expect(within(confirmation).getByText('18')).toBeInTheDocument();
    expect(within(confirmation).getByText('personas con lugar reservado')).toBeInTheDocument();
    expect(within(confirmation).getByText(/No se envía aviso automático/)).toBeInTheDocument();
    expect(within(confirmation).getByText('No se puede deshacer.')).toBeInTheDocument();
    expect(confirmation).toHaveTextContent('La reunión deja de verse para el alumnado y queda en «Canceladas».');
    await user.click(within(confirmation).getByRole('button', { name: 'Volver' }));

    await waitFor(() => expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument());
    expect(editor).toBeInTheDocument();
    expect(within(editor).getByLabelText('Título')).toHaveValue('Charla de Administración');
    expect(cancelCalls).not.toHaveBeenCalled();
  });

  it('warnsAboutDiscardedChangesOnlyWhenTheFormWasEdited', async () => {
    const user = userEvent.setup();
    stubSessions();
    renderWithProviders(<InformativeSessionsManagement />);

    const editor = await openEditorFor(user, 'Charla de Administración');
    await user.type(within(editor).getByLabelText('Título'), ' 2');
    await user.click(within(editor).getByRole('button', { name: 'Cancelar reunión' }));

    const confirmation = await screen.findByRole('alertdialog');
    expect(within(confirmation).getByText('Tenés cambios sin guardar en el formulario; se descartan.')).toBeInTheDocument();
  });

  it('saysNobodyReservedWhenTheSessionHasNoRegistrations', async () => {
    const user = userEvent.setup();
    stubSessions({ scheduled: [{ ...upcoming, registrationCount: 0 }] });
    renderWithProviders(<InformativeSessionsManagement />);

    const { confirmation } = await openCancelConfirmation(user);

    expect(within(confirmation).getByText('Nadie reservó lugar todavía.')).toBeInTheDocument();
    expect(within(confirmation).queryByText(/No se envía aviso automático/)).not.toBeInTheDocument();
  });

  it('cancelsTheSessionClosesBothDialogsAndConfirmsWithAToast', async () => {
    const user = userEvent.setup();
    stubSessions();
    const cancelled = vi.fn();
    server.use(
      http.post(`${API}/informative-sessions/1/cancel`, () => {
        cancelled();
        return HttpResponse.json(informativeSession({ status: 'CANCELLED' }));
      }),
    );
    renderWithProviders(<InformativeSessionsManagement />);

    const { confirmation } = await openCancelConfirmation(user);
    await user.click(within(confirmation).getByRole('button', { name: 'Cancelar reunión' }));

    await waitFor(() => expect(toast.success).toHaveBeenCalledWith('Reunión cancelada'));
    expect(cancelled).toHaveBeenCalledTimes(1);
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
  });

  it('showsTheServerMessageInsideTheConfirmationAndKeepsItOpen', async () => {
    const user = userEvent.setup();
    stubSessions();
    server.use(
      http.post(`${API}/informative-sessions/1/cancel`, () =>
        HttpResponse.json(errorBody('INFORMATIVE_SESSION_ALREADY_STARTED'), { status: 422 }),
      ),
    );
    renderWithProviders(<InformativeSessionsManagement />);

    const { confirmation } = await openCancelConfirmation(user);
    await user.click(within(confirmation).getByRole('button', { name: 'Cancelar reunión' }));

    expect(await within(confirmation).findByRole('alert')).toHaveTextContent('La charla ya comenzó.');
    expect(within(confirmation).getByRole('button', { name: 'Cancelar reunión' })).toBeEnabled();
    expect(toast.success).not.toHaveBeenCalled();
  });

  it('showsThePermissionMessageWhenCancellingIsForbidden', async () => {
    const user = userEvent.setup();
    stubSessions();
    server.use(http.post(`${API}/informative-sessions/1/cancel`, () => HttpResponse.json(errorBody('FORBIDDEN'), { status: 403 })));
    renderWithProviders(<InformativeSessionsManagement />);

    const { confirmation } = await openCancelConfirmation(user);
    await user.click(within(confirmation).getByRole('button', { name: 'Cancelar reunión' }));

    expect(await within(confirmation).findByRole('alert')).toHaveTextContent('No tenés permiso para gestionar reuniones.');
  });
});

describe('InformativeSessionsManagement accessibility', () => {
  it('listAndEditorHaveNoAxeViolations', async () => {
    const user = userEvent.setup();
    stubSessions();
    const { container } = renderWithProviders(<InformativeSessionsManagement />);

    await screen.findByRole('button', { name: 'Charla de Administración' });
    expect(await axe(container)).toHaveNoViolations();

    const dialog = await openEditorFor(user, 'Charla de Administración');
    expect(await axe(dialog)).toHaveNoViolations();
  });
});
