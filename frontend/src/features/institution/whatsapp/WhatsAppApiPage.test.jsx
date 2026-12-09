import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { QueryClientProvider } from '@tanstack/react-query';
import { render } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { createQueryClient } from '@/api/queryClient';
import { resetCircuits, setRetrySleep } from '@/api/client';
import { axe } from '@/test/axe';
import { restoreViewport, useCompactViewport } from '@/test/compactViewport';
import { createDeferred } from '@/test/deferred';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { WhatsAppApiPage } from './WhatsAppApiPage';

const API = 'http://localhost:8080';
const SETTING_URL = `${API}/institute-settings/notifications/whatsapp`;
const TEMPLATES_URL = `${SETTING_URL}/templates`;
const MESSAGE_TEMPLATES_URL = `${API}/message-templates`;
const AUDIT_URL = `${API}/institute-settings/audit`;

const auth = vi.hoisted(() => ({ usuario: { roles: ['DIRECTOR'] } }));
vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: auth.usuario }) }));

const toast = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast }));

const PENDING = ['Proveedor de WhatsApp configurado', 'Número de WhatsApp Business verificado con Meta', 'Plantillas aprobadas por Meta'];

function setting(overrides = {}) {
  return { enabled: false, providerConfigured: true, dailyLimit: 250, pendingRequirements: [], version: 3, ...overrides };
}

function mapping(id, providerTemplateName, status, messageTemplateId = id) {
  return { id, providerTemplateName, status, messageTemplateId, languageCode: 'es_AR', variableOrder: [], updatedAt: '2026-12-01T10:00:00', updatedBy: 1 };
}

const MAPPINGS = [
  mapping(1, 'aviso_mora_v2', 'APPROVED'),
  mapping(2, 'recordatorio_cuota', 'APPROVED'),
  mapping(3, 'convocatoria_reunion', 'PENDING'),
  mapping(41, 'promo_inscripcion', 'REJECTED'),
];

const MESSAGE_TEMPLATES = [
  { id: 1, name: 'Aviso de mora', active: true, bodyText: 'x', category: 'INSTITUTIONAL', channel: 'WHATSAPP_API', subject: '', updatedAt: '2026-12-01T10:00:00' },
  { id: 2, name: 'Recordatorio de cuota', active: true, bodyText: 'x', category: 'INSTITUTIONAL', channel: 'WHATSAPP_API', subject: '', updatedAt: '2026-12-01T10:00:00' },
  { id: 3, name: 'Convocatoria a reunión', active: true, bodyText: 'x', category: 'INSTITUTIONAL', channel: 'WHATSAPP_API', subject: '', updatedAt: '2026-12-01T10:00:00' },
];

const actor = { id: 1, fullName: 'Marta Gómez' };

function auditPage(content, totalElements = content.length) {
  return { content, empty: content.length === 0, first: true, last: true, number: 0, numberOfElements: content.length, size: 100, totalElements, totalPages: 1 };
}

const AUDIT = [
  { id: 9, code: 'PAYMENT_METHOD_CASH', before: false, after: true, reason: 'Reapertura de caja', changedAt: '2026-12-03T10:00:00', actor },
  { id: 8, code: 'WHATSAPP_API', before: true, after: false, reason: 'Faltaban plantillas aprobadas', changedAt: '2026-12-03T16:40:00', actor },
  { id: 7, code: 'WHATSAPP_API', before: false, after: true, reason: 'Prueba con el plan de Brevo', changedAt: '2026-12-02T10:15:00', actor },
];

function serve({ current = setting(), mappings = MAPPINGS, audit = AUDIT } = {}) {
  server.use(
    http.get(SETTING_URL, () => HttpResponse.json(current)),
    http.get(TEMPLATES_URL, () => HttpResponse.json(mappings)),
    http.get(MESSAGE_TEMPLATES_URL, () => HttpResponse.json(MESSAGE_TEMPLATES)),
    http.get(AUDIT_URL, () => HttpResponse.json(auditPage(audit))),
  );
}

function rejectWith(status, body) {
  return () => HttpResponse.json({ retryable: false, ...body }, { status });
}

async function openDialog(user) {
  await user.click(await screen.findByRole('switch', { name: 'Envío por WhatsApp' }));
  return screen.findByRole('alertdialog');
}

describe('WhatsAppApiPage', () => {
  beforeEach(() => {
    resetCircuits();
    setRetrySleep(async () => {});
    auth.usuario = { roles: ['DIRECTOR'] };
    toast.success.mockClear();
  });

  afterEach(restoreViewport);

  it('showsTheSwitchOffWithTheDailyLimitAndTheApprovedTemplatesCount', async () => {
    serve();
    renderWithProviders(<WhatsAppApiPage />);

    const toggle = await screen.findByRole('switch', { name: 'Envío por WhatsApp' });
    expect(toggle).not.toBeChecked();
    expect(toggle).toBeEnabled();
    expect(screen.getByText('Los envíos masivos por WhatsApp están detenidos. El correo sigue igual.')).toBeInTheDocument();
    expect(screen.getByText('Tope diario')).toBeInTheDocument();
    expect(screen.getByText('250')).toBeInTheDocument();
    expect(await screen.findByText('2 de 4')).toBeInTheDocument();
    expect(screen.getByText('listas para enviar')).toBeInTheDocument();
  });

  it('disablesTheSwitchAndListsTheMissingRequirementsWhileTheyArePending', async () => {
    serve({ current: setting({ providerConfigured: false, pendingRequirements: PENDING }) });
    renderWithProviders(<WhatsAppApiPage />);

    const toggle = await screen.findByRole('switch', { name: 'Envío por WhatsApp' });
    expect(toggle).toBeDisabled();
    expect(screen.getByText('No se puede encender todavía.')).toBeInTheDocument();
    PENDING.forEach((requirement) => expect(screen.getByText(requirement)).toBeInTheDocument());
  });

  it('showsTemplateNamesWithTheHumanNameAndTheFallbackForUnknownMessages', async () => {
    serve();
    renderWithProviders(<WhatsAppApiPage />);

    const table = await screen.findByRole('table');
    expect(within(table).getByText('aviso_mora_v2')).toBeInTheDocument();
    expect(within(table).getByText('Aviso de mora')).toBeInTheDocument();
    expect(within(table).getByText('Mensaje #41')).toBeInTheDocument();
    expect(within(table).getAllByText('Español (Argentina)')).toHaveLength(4);
    expect(within(table).getByText('En revisión')).toBeInTheDocument();
    expect(within(table).getByText('Rechazada')).toBeInTheDocument();
  });

  it('listsTemplatesAsCardsOnACompactViewport', async () => {
    useCompactViewport();
    serve();
    renderWithProviders(<WhatsAppApiPage />);

    expect(await screen.findByText('aviso_mora_v2')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(screen.getByText(/Mensaje #41/)).toBeInTheDocument();
  });

  it('showsOnlyTheWhatsAppChangesInTheHistoryTab', async () => {
    serve();
    const user = userEvent.setup();
    renderWithProviders(<WhatsAppApiPage />);

    await user.click(await screen.findByRole('tab', { name: /Historial/ }));

    expect(await screen.findByText(/Faltaban plantillas aprobadas/)).toBeInTheDocument();
    expect(screen.getByText(/Prueba con el plan de Brevo/)).toBeInTheDocument();
    expect(screen.queryByText(/Reapertura de caja/)).not.toBeInTheDocument();
    expect(screen.queryByText(/cambios más recientes/)).not.toBeInTheDocument();
  });

  it('notesWhenTheHistoryWasTruncated', async () => {
    serve();
    server.use(http.get(AUDIT_URL, () => HttpResponse.json(auditPage(AUDIT, 340))));
    const user = userEvent.setup();
    renderWithProviders(<WhatsAppApiPage />);

    await user.click(await screen.findByRole('tab', { name: /Historial/ }));

    expect(await screen.findByText('Se muestran los 100 cambios más recientes.')).toBeInTheDocument();
  });

  it('showsEmptyStatesForNoTemplatesAndNoHistory', async () => {
    serve({ mappings: [], audit: [] });
    const user = userEvent.setup();
    renderWithProviders(<WhatsAppApiPage />);

    expect(await screen.findByText('Sin plantillas vinculadas')).toBeInTheDocument();
    await user.click(screen.getByRole('tab', { name: /Historial/ }));
    expect(await screen.findByText('Sin cambios todavía')).toBeInTheDocument();
  });

  it('warnsWhenItIsOnWithoutApprovedTemplates', async () => {
    serve({ current: setting({ enabled: true }), mappings: [mapping(3, 'convocatoria_reunion', 'PENDING')] });
    renderWithProviders(<WhatsAppApiPage />);

    expect(await screen.findByText('Ninguna plantilla aprobada.')).toBeInTheDocument();
    expect(screen.getByText('ninguna lista para enviar')).toBeInTheDocument();
  });

  it('keepsTheSwitchOperableWhenOnlyTheTemplatesPanelFails', async () => {
    serve();
    server.use(http.get(TEMPLATES_URL, rejectWith(500, { code: 'INTERNAL_ERROR' })));
    renderWithProviders(<WhatsAppApiPage />);

    expect(await screen.findByRole('switch', { name: 'Envío por WhatsApp' })).toBeEnabled();
    expect(await screen.findByText('No pudimos cargar las plantillas')).toBeInTheDocument();
    expect(screen.getByText('no se pudo cargar')).toBeInTheDocument();
    expect(screen.queryByText('Ninguna plantilla aprobada.')).not.toBeInTheDocument();
  });

  it('retriesOnlyTheFailedPanel', async () => {
    serve();
    let fail = true;
    server.use(http.get(TEMPLATES_URL, () => (fail ? HttpResponse.json({ retryable: false, code: 'INTERNAL_ERROR' }, { status: 500 }) : HttpResponse.json(MAPPINGS))));
    const user = userEvent.setup();
    renderWithProviders(<WhatsAppApiPage />);

    await screen.findByText('No pudimos cargar las plantillas');
    fail = false;
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('aviso_mora_v2')).toBeInTheDocument();
  });

  it('showsTheForbiddenMessageOnA403', async () => {
    server.use(http.get(SETTING_URL, rejectWith(403, { code: 'FORBIDDEN' })));
    renderWithProviders(<WhatsAppApiPage />);

    expect(await screen.findByText('No tenés permiso para ver esto.')).toBeInTheDocument();
    expect(screen.getByText('Si lo necesitás, pedí que te habiliten el permiso.')).toBeInTheDocument();
    expect(screen.queryByRole('switch')).not.toBeInTheDocument();
  });

  it('offersRetryWhenTheSettingFailsToLoad', async () => {
    server.use(http.get(SETTING_URL, rejectWith(500, { code: 'INTERNAL_ERROR' })));
    renderWithProviders(<WhatsAppApiPage />);

    expect(await screen.findByText('No pudimos cargar WhatsApp')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('showsReadOnlyWithoutSwitchWhenTheUserCannotChange', async () => {
    auth.usuario = { roles: ['SUBDIRECTOR'] };
    serve({ current: setting({ enabled: true }) });
    renderWithProviders(<WhatsAppApiPage />);

    expect(await screen.findByText('Solo lectura. Los cambios los hace el director.')).toBeInTheDocument();
    expect(screen.queryByRole('switch')).not.toBeInTheDocument();
    expect(screen.getByText('Encendido')).toBeInTheDocument();
  });

  it('keepsTheSwitchOperableToTurnItOffWhenTheProviderIsDownWhileOn', async () => {
    serve({ current: setting({ enabled: true, providerConfigured: false, pendingRequirements: PENDING }) });
    renderWithProviders(<WhatsAppApiPage />);

    const toggle = await screen.findByRole('switch', { name: 'Envío por WhatsApp' });
    expect(toggle).toBeChecked();
    expect(toggle).toBeEnabled();
    expect(screen.getByText(/podés apagarlo/)).toBeInTheDocument();
    expect(screen.queryByText('Para encenderlo falta')).not.toBeInTheDocument();
  });

  it('doesNotClaimThereAreNoChangesWhenTheHistoryWasTruncated', async () => {
    serve({ audit: [AUDIT[0]] });
    server.use(http.get(AUDIT_URL, () => HttpResponse.json(auditPage([AUDIT[0]], 340))));
    const user = userEvent.setup();
    renderWithProviders(<WhatsAppApiPage />);

    await user.click(await screen.findByRole('tab', { name: /Historial/ }));

    expect(await screen.findByText('No hay cambios de WhatsApp entre los últimos 100 de auditoría')).toBeInTheDocument();
    expect(screen.queryByText('Sin cambios todavía')).not.toBeInTheDocument();
  });

  describe('change dialog', () => {
    it('opensWithTheComparisonTheConsequencesAndFocusOnCancel', async () => {
      serve();
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);

      expect(within(dialog).getByText('Encender WhatsApp')).toBeInTheDocument();
      expect(within(dialog).getByText('Se activa')).toBeInTheDocument();
      expect(within(dialog).getByText('Sin cambio')).toBeInTheDocument();
      expect(within(dialog).getByText(/Les llega a quienes aceptaron recibir WhatsApp/)).toBeInTheDocument();
      expect(within(dialog).getByText(/Cada mensaje enviado tiene costo con el proveedor/)).toBeInTheDocument();
      expect(within(dialog).getByRole('button', { name: 'Cancelar' })).toHaveFocus();
      expect(within(dialog).getByRole('button', { name: 'Encender' })).toBeDisabled();
      expect(screen.getByRole('switch', { name: 'Envío por WhatsApp', hidden: true })).not.toBeChecked();
    });

    it('requiresAReasonOfFiveToFiveHundredCharacters', async () => {
      serve();
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);
      const confirm = within(dialog).getByRole('button', { name: 'Encender' });
      await user.type(within(dialog).getByLabelText('Motivo'), 'abcd');
      expect(confirm).toBeDisabled();
      expect(within(dialog).getByText('Mínimo 5 caracteres')).toBeInTheDocument();

      await user.type(within(dialog).getByLabelText('Motivo'), 'e');
      expect(confirm).toBeEnabled();
      expect(within(dialog).getByLabelText('Motivo')).toHaveAttribute('maxlength', '500');
    });

    it('warnsButDoesNotBlockWhenTurningOnWithoutApprovedTemplates', async () => {
      serve({ mappings: [] });
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);
      await screen.findByText('Sin plantillas vinculadas');

      const dialog = await openDialog(user);

      expect(within(dialog).getByText(/No hay plantillas aprobadas:/)).toBeInTheDocument();
      await user.type(within(dialog).getByLabelText('Motivo'), 'Prueba controlada');
      expect(within(dialog).getByRole('button', { name: 'Encender' })).toBeEnabled();
    });

    it('turnsItOnSendingTheTrimmedReasonThenShowsTheNewStateAndTheHistory', async () => {
      let current = setting();
      let history = AUDIT;
      const seen = [];
      server.use(
        http.get(SETTING_URL, () => HttpResponse.json(current)),
        http.get(TEMPLATES_URL, () => HttpResponse.json(MAPPINGS)),
        http.get(MESSAGE_TEMPLATES_URL, () => HttpResponse.json(MESSAGE_TEMPLATES)),
        http.get(AUDIT_URL, () => HttpResponse.json(auditPage(history))),
        http.put(SETTING_URL, async ({ request }) => {
          seen.push(await request.json());
          current = setting({ enabled: true, version: 4 });
          history = [{ id: 10, code: 'WHATSAPP_API', before: false, after: true, reason: 'Arranque con plantillas aprobadas', changedAt: '2026-12-04T09:05:00', actor }, ...AUDIT];
          return HttpResponse.json(current);
        }),
      );
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);
      await user.type(within(dialog).getByLabelText('Motivo'), '  Arranque con plantillas aprobadas  ');
      await user.click(within(dialog).getByRole('button', { name: 'Encender' }));

      await waitFor(() => expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument());
      expect(seen).toEqual([{ enabled: true, reason: 'Arranque con plantillas aprobadas' }]);
      expect(toast.success).toHaveBeenCalledWith('WhatsApp encendido');
      await waitFor(() => expect(screen.getByRole('switch', { name: 'Envío por WhatsApp' })).toBeChecked());
      await user.click(screen.getByRole('tab', { name: /Historial/ }));
      expect(await screen.findByText(/Arranque con plantillas aprobadas/)).toBeInTheDocument();
    });

    it('turnsItOffWithItsOwnTitleAndConsequence', async () => {
      serve({ current: setting({ enabled: true }) });
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);

      expect(within(dialog).getByText('Apagar WhatsApp')).toBeInTheDocument();
      expect(within(dialog).getByText('Se detienen')).toBeInTheDocument();
      expect(within(dialog).getByText(/quedan retenidos y salen si lo volvés a encender/)).toBeInTheDocument();
      expect(within(dialog).getByRole('button', { name: 'Apagar' })).toBeInTheDocument();
    });

    it('locksTheDialogWhileTheChangeIsPending', async () => {
      serve();
      const gate = createDeferred();
      server.use(
        http.put(SETTING_URL, async () => {
          await gate.promise;
          return HttpResponse.json(setting({ enabled: true }));
        }),
      );
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);
      await user.type(within(dialog).getByLabelText('Motivo'), 'Prueba controlada');
      await user.click(within(dialog).getByRole('button', { name: 'Encender' }));

      await waitFor(() => expect(within(dialog).getByRole('button', { name: 'Cancelar' })).toBeDisabled());
      expect(within(dialog).getByLabelText('Motivo')).toBeDisabled();
      gate.resolve();
      await waitFor(() => expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument());
    });

    it('offersReloadKeepingTheReasonWhenItWasAlreadyInThatState', async () => {
      let current = setting();
      server.use(
        http.get(SETTING_URL, () => HttpResponse.json(current)),
        http.get(TEMPLATES_URL, () => HttpResponse.json(MAPPINGS)),
        http.get(MESSAGE_TEMPLATES_URL, () => HttpResponse.json(MESSAGE_TEMPLATES)),
        http.get(AUDIT_URL, () => HttpResponse.json(auditPage(AUDIT))),
        http.put(SETTING_URL, () => {
          current = setting({ enabled: true, version: 4 });
          return HttpResponse.json({ retryable: false, code: 'INSTITUTE_SETTING_ALREADY_IN_REQUESTED_STATE' }, { status: 409 });
        }),
      );
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);
      await user.type(within(dialog).getByLabelText('Motivo'), 'Prueba controlada');
      await user.click(within(dialog).getByRole('button', { name: 'Encender' }));

      expect(await within(dialog).findByText(/Ya estaba en ese estado/)).toBeInTheDocument();
      await user.click(within(dialog).getByRole('button', { name: 'Recargar y reintentar' }));

      expect(await within(dialog).findByText('Apagar WhatsApp')).toBeInTheDocument();
      expect(within(dialog).queryByText(/Ya estaba en ese estado/)).not.toBeInTheDocument();
      expect(within(dialog).getByLabelText('Motivo')).toHaveValue('Prueba controlada');
    });

    it('blocksTheConfirmationWhenTheProviderIsNotConfigured', async () => {
      serve();
      server.use(http.put(SETTING_URL, rejectWith(409, { code: 'WHATSAPP_PROVIDER_NOT_CONFIGURED' })));
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);
      await user.type(within(dialog).getByLabelText('Motivo'), 'Prueba controlada');
      await user.click(within(dialog).getByRole('button', { name: 'Encender' }));

      expect(await within(dialog).findByText(/El proveedor de WhatsApp todavía no está configurado/)).toBeInTheDocument();
      expect(within(dialog).getByRole('button', { name: 'Encender' })).toBeDisabled();
      await user.type(within(dialog).getByLabelText('Motivo'), ' más');
      expect(within(dialog).getByRole('button', { name: 'Encender' })).toBeDisabled();
    });

    it('blocksTheConfirmationOnA403', async () => {
      serve();
      server.use(http.put(SETTING_URL, rejectWith(403, { code: 'FORBIDDEN' })));
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);
      await user.type(within(dialog).getByLabelText('Motivo'), 'Prueba controlada');
      await user.click(within(dialog).getByRole('button', { name: 'Encender' }));

      expect(await within(dialog).findByText(/No tenés permiso para cambiar esta configuración/)).toBeInTheDocument();
      expect(within(dialog).getByRole('button', { name: 'Encender' })).toBeDisabled();
    });

    it('explainsTheReasonRangeWhenTheBackendRejectsTheReason', async () => {
      serve();
      server.use(http.put(SETTING_URL, rejectWith(422, { code: 'FEATURE_CHANGE_REASON_INVALID' })));
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);
      await user.type(within(dialog).getByLabelText('Motivo'), 'Prueba controlada');
      await user.click(within(dialog).getByRole('button', { name: 'Encender' }));

      expect(await within(dialog).findByText('El motivo debe tener entre 5 y 500 caracteres.')).toBeInTheDocument();
    });

    it('showsTheFailureOnlyInTheDialogWithoutAGlobalToast', async () => {
      serve();
      server.use(http.put(SETTING_URL, rejectWith(409, { code: 'WHATSAPP_PROVIDER_NOT_CONFIGURED' })));
      toast.error.mockClear();
      const user = userEvent.setup();
      render(
        <QueryClientProvider client={createQueryClient()}>
          <MemoryRouter>
            <WhatsAppApiPage />
          </MemoryRouter>
        </QueryClientProvider>,
      );

      const dialog = await openDialog(user);
      await user.type(within(dialog).getByLabelText('Motivo'), 'Prueba controlada');
      await user.click(within(dialog).getByRole('button', { name: 'Encender' }));

      expect(await within(dialog).findByText(/El proveedor de WhatsApp todavía no está configurado/)).toBeInTheDocument();
      expect(toast.error).not.toHaveBeenCalled();
    });

    it('closesWithoutSavingOnCancel', async () => {
      serve();
      const saved = vi.fn();
      server.use(http.put(SETTING_URL, () => {
        saved();
        return HttpResponse.json(setting({ enabled: true }));
      }));
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);
      await user.click(within(dialog).getByRole('button', { name: 'Cancelar' }));

      await waitFor(() => expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument());
      expect(saved).not.toHaveBeenCalled();
    });
  });

  it('hasNoAccessibilityViolationsOnTheMainScreenAndTheDialog', async () => {
    serve({ current: setting({ providerConfigured: false, pendingRequirements: PENDING }) });
    const { container } = renderWithProviders(<WhatsAppApiPage />);

    await screen.findByText('aviso_mora_v2');
    expect(await axe(container)).toHaveNoViolations();
  });

  it('hasNoAccessibilityViolationsInTheOpenDialog', async () => {
    serve();
    const user = userEvent.setup();
    renderWithProviders(<WhatsAppApiPage />);

    const dialog = await openDialog(user);
    expect(await axe(dialog)).toHaveNoViolations();
  });
});
