import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { permissionsOf } from '@/test/mocks/rolePermissions';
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
import { errorBody } from '@/test/fixtures/errors';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { WhatsAppApiPage } from './WhatsAppApiPage';

const API = 'http://localhost:8080';
const SETTING_URL = `${API}/institute-settings/notifications/whatsapp`;
const LIMIT_URL = `${SETTING_URL}/daily-limit`;
const TEMPLATES_URL = `${SETTING_URL}/templates`;
const AUDIT_URL = `${API}/institute-settings/audit`;
const LIMIT_AUDIT_URL = `${API}/audit-log`;

const auth = vi.hoisted(() => ({ usuario: { roles: ['DIRECTOR'] } }));
vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: auth.usuario }) }));

const toast = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast }));

const PENDING = ['Proveedor de WhatsApp configurado', 'Número de WhatsApp Business verificado con Meta', 'Plantillas aprobadas por Meta'];

function setting(overrides = {}) {
  return { enabled: false, providerConfigured: true, dailyLimit: 250, pendingRequirements: [], version: 3, ...overrides };
}

function mapping(id, providerTemplateName, status, usage) {
  return { id, providerTemplateName, status, usage, messageTemplateId: id, languageCode: 'es_AR', variableOrder: [], updatedAt: '2026-12-01T10:00:00', updatedBy: 1 };
}

const MAPPINGS = [
  mapping(1, 'aviso_mora_v2', 'APPROVED', 'COLLECTIONS'),
  mapping(2, 'recordatorio_cuota', 'APPROVED', 'COLLECTIONS'),
  mapping(3, 'convocatoria_reunion', 'PENDING', 'ADMISSION'),
  mapping(41, 'promo_inscripcion', 'REJECTED', 'INSTITUTIONAL'),
  mapping(42, 'plan_de_estudios', 'APPROVED', 'ACADEMIC'),
];

const actor = { id: 1, fullName: 'Marta Gómez' };

function auditPage(content, totalElements = content.length) {
  return { content, empty: content.length === 0, first: true, last: true, number: 0, numberOfElements: content.length, size: 100, totalElements, totalPages: 1 };
}

const AUDIT = [
  { id: 9, code: 'PAYMENT_METHOD_CASH', before: false, after: true, reason: 'Reapertura de caja', changedAt: '2026-12-03T10:00:00', actor },
  { id: 8, code: 'WHATSAPP_API', before: true, after: false, reason: 'Faltaban plantillas aprobadas', changedAt: '2026-12-03T16:40:00', actor },
  { id: 7, code: 'WHATSAPP_API', before: false, after: true, reason: 'Prueba con el plan del proveedor', changedAt: '2026-12-02T10:15:00', actor },
];

const LIMIT_AUDIT = [
  { id: 31, action: 'WHATSAPP_DAILY_LIMIT_CHANGED', actorName: 'Marta Gómez', actorPersonId: 1, actorRole: 'DIRECTOR', entityType: 'INSTITUTE_SETTING', entityId: 1, beforeValue: '250', afterValue: '400', reason: 'Más avisos por la inscripción', occurredAt: '2026-12-03T12:30:00' },
];

function serve({ current = setting(), mappings = MAPPINGS, audit = AUDIT, limitAudit = [] } = {}) {
  server.use(
    http.get(SETTING_URL, () => HttpResponse.json(current)),
    http.get(TEMPLATES_URL, () => HttpResponse.json(mappings)),
    http.get(AUDIT_URL, () => HttpResponse.json(auditPage(audit))),
    http.get(LIMIT_AUDIT_URL, () => HttpResponse.json({ items: limitAudit, page: 0, size: 100, totalElements: limitAudit.length })),
  );
}

function rejectWith(status, body) {
  return () => HttpResponse.json({ retryable: false, ...body }, { status });
}

async function openDialog(user) {
  await user.click(await screen.findByRole('switch', { name: 'Envío por WhatsApp' }));
  await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
  return screen.findByRole('alertdialog');
}

beforeEach(() => {
  server.use(permissionsOf(() => auth.usuario.roles));
});

describe('WhatsAppApiPage', () => {
  beforeEach(() => {
    resetCircuits();
    setRetrySleep(async () => {});
    auth.usuario = { roles: ['DIRECTOR'] };
    toast.success.mockClear();
    server.use(http.get(LIMIT_AUDIT_URL, () => HttpResponse.json({ items: [], page: 0, size: 100, totalElements: 0 })));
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
    expect(screen.getByText('250', { selector: 'div' })).toBeInTheDocument();
    expect(screen.getByLabelText('Cambiar tope')).toBeEnabled();
    expect(screen.getByLabelText('Cambiar tope')).toHaveValue('250');
    expect(await screen.findByText('3 de 5')).toBeInTheDocument();
    expect(screen.getByText('Listas para enviar')).toBeInTheDocument();
  });

  it('disablesTheSwitchAndListsTheMissingRequirementsWhileTheyArePending', async () => {
    serve({ current: setting({ providerConfigured: false, pendingRequirements: PENDING }) });
    renderWithProviders(<WhatsAppApiPage />);

    const toggle = await screen.findByRole('switch', { name: 'Envío por WhatsApp' });
    expect(toggle).toBeDisabled();
    expect(screen.getByText('Todavía no se puede activar.')).toBeInTheDocument();
    PENDING.forEach((requirement) => expect(screen.getByText(requirement)).toBeInTheDocument());
    expect(screen.getByText('Para activarlo falta')).toBeInTheDocument();
    expect(screen.getByText('Pedile a soporte técnico que complete estos requisitos.')).toBeInTheDocument();
  });

  it('showsTemplatesInADataTableWithUsageLanguageStatusAndDate', async () => {
    serve();
    renderWithProviders(<WhatsAppApiPage />);

    const table = await screen.findByRole('table');
    expect(within(table).getByText('aviso_mora_v2')).toBeInTheDocument();
    expect(within(table).getAllByText('Cobranza')).toHaveLength(2);
    expect(within(table).getByText('Admisión')).toBeInTheDocument();
    expect(within(table).getByText('Académico')).toBeInTheDocument();
    expect(within(table).getByText('Institucional')).toBeInTheDocument();
    expect(within(table).getAllByText('es_AR')).toHaveLength(5);
    expect(within(table).getByText('Estado en Meta')).toBeInTheDocument();
    expect(within(table).getByText('Modificada')).toBeInTheDocument();
    expect(screen.getByText(/Mostrando 1–5 de 5/)).toBeInTheDocument();
    expect(within(table).getByText('En revisión')).toBeInTheDocument();
    expect(within(table).getByText('Rechazada')).toBeInTheDocument();
  });

  it('listsTemplatesAsCardsOnACompactViewport', async () => {
    useCompactViewport();
    serve();
    renderWithProviders(<WhatsAppApiPage />);

    expect(await screen.findByText('aviso_mora_v2')).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(screen.getByText('promo_inscripcion')).toBeInTheDocument();
  });

  it('showsOnlyTheWhatsAppChangesInTheHistoryTab', async () => {
    serve();
    const user = userEvent.setup();
    renderWithProviders(<WhatsAppApiPage />);

    await user.click(await screen.findByRole('tab', { name: /Historial/ }));

    expect(await screen.findByText(/Faltaban plantillas aprobadas/)).toBeInTheDocument();
    expect(screen.getByText(/Prueba con el plan del proveedor/)).toBeInTheDocument();
    expect(screen.queryByText(/Reapertura de caja/)).not.toBeInTheDocument();
    expect(screen.queryByText(/cambios más recientes/)).not.toBeInTheDocument();
  });

  it('showsTheDailyLimitChangesInTheHistoryBetweenTheSwitchChanges', async () => {
    serve({ limitAudit: LIMIT_AUDIT });
    const user = userEvent.setup();
    renderWithProviders(<WhatsAppApiPage />);

    await user.click(await screen.findByRole('tab', { name: /Historial/ }));

    expect(await screen.findByText('Tope diario: 250 → 400 mensajes')).toBeInTheDocument();
    expect(screen.getByText(/Más avisos por la inscripción/)).toBeInTheDocument();
    const entries = screen.getAllByRole('listitem').map((item) => item.textContent);
    const limitIndex = entries.findIndex((text) => text.includes('Tope diario: 250 → 400'));
    const switchedOffIndex = entries.findIndex((text) => text.includes('Faltaban plantillas aprobadas'));
    const switchedOnIndex = entries.findIndex((text) => text.includes('Prueba con el plan del proveedor'));
    expect(switchedOffIndex).toBeLessThan(limitIndex);
    expect(limitIndex).toBeLessThan(switchedOnIndex);
  });

  it('keepsTheSwitchHistoryWhenTheDailyLimitHistoryIsForbidden', async () => {
    serve();
    server.use(http.get(LIMIT_AUDIT_URL, rejectWith(403, errorBody('ACCESS_DENIED'))));
    const user = userEvent.setup();
    renderWithProviders(<WhatsAppApiPage />);

    await user.click(await screen.findByRole('tab', { name: /Historial/ }));

    expect(await screen.findByText(/Faltaban plantillas aprobadas/)).toBeInTheDocument();
    expect(screen.queryByText(/Tope diario:/)).not.toBeInTheDocument();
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
    serve({ current: setting({ enabled: true }), mappings: [mapping(3, 'convocatoria_reunion', 'PENDING', 'ADMISSION')] });
    renderWithProviders(<WhatsAppApiPage />);

    expect(await screen.findByText('Ninguna plantilla aprobada.')).toBeInTheDocument();
    expect(screen.getByText('Ninguna lista para enviar')).toBeInTheDocument();
  });

  it('keepsTheSwitchOperableWhenOnlyTheTemplatesPanelFails', async () => {
    serve();
    server.use(http.get(TEMPLATES_URL, rejectWith(500, { code: 'INTERNAL_ERROR' })));
    renderWithProviders(<WhatsAppApiPage />);

    expect(await screen.findByRole('switch', { name: 'Envío por WhatsApp' })).toBeEnabled();
    expect(await screen.findByText('No pudimos cargar las plantillas')).toBeInTheDocument();
    expect(screen.getByText('No se pudo cargar')).toBeInTheDocument();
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

  it('keepsTheChangesBarDisabledUntilTheSwitchIsToggledAndDiscardsTheDraft', async () => {
    serve();
    const user = userEvent.setup();
    renderWithProviders(<WhatsAppApiPage />);

    expect(await screen.findByText('Sin cambios por aplicar')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');
    const toggle = screen.getByRole('switch', { name: 'Envío por WhatsApp' });
    await user.click(toggle);
    expect(toggle).toBeChecked();
    expect(screen.getByText('1 cambio por aplicar')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Descartar' }));
    expect(toggle).not.toBeChecked();
    expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
  });

  it('filtersTemplatesBySearch', async () => {
    serve();
    const user = userEvent.setup();
    renderWithProviders(<WhatsAppApiPage />);

    await user.type(await screen.findByRole('searchbox', { name: 'Buscar plantillas' }), 'mora');

    await waitFor(() => expect(screen.queryByText('promo_inscripcion')).not.toBeInTheDocument());
    expect(screen.getByText('aviso_mora_v2')).toBeInTheDocument();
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

    expect(await screen.findByText('Los cambios los hace el ADMIN.')).toBeInTheDocument();
    expect(screen.queryByRole('switch')).not.toBeInTheDocument();
    expect(screen.getByText('Activado')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Revisar cambios' })).not.toBeInTheDocument();
  });

  it('keepsTheSwitchOperableToTurnItOffWhenTheProviderIsDownWhileOn', async () => {
    serve({ current: setting({ enabled: true, providerConfigured: false, pendingRequirements: PENDING }) });
    renderWithProviders(<WhatsAppApiPage />);

    const toggle = await screen.findByRole('switch', { name: 'Envío por WhatsApp' });
    expect(toggle).toBeChecked();
    expect(toggle).toBeEnabled();
    expect(screen.getByText(/podés desactivarlo/)).toBeInTheDocument();
    expect(screen.queryByText('Para activarlo falta')).not.toBeInTheDocument();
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

  describe('daily limit', () => {
    function serveLimit(seen, { failWith } = {}) {
      let current = setting();
      server.use(
        http.get(SETTING_URL, () => HttpResponse.json(current)),
        http.get(TEMPLATES_URL, () => HttpResponse.json(MAPPINGS)),
        http.get(AUDIT_URL, () => HttpResponse.json(auditPage(AUDIT))),
        http.put(LIMIT_URL, async ({ request }) => {
          if (failWith) return failWith();
          const body = await request.json();
          seen.push(body);
          current = setting({ dailyLimit: body.dailyLimit });
          return HttpResponse.json(current);
        }),
        http.put(SETTING_URL, async ({ request }) => {
          seen.push(await request.json());
          current = setting({ ...current, enabled: true });
          return HttpResponse.json(current);
        }),
      );
    }

    async function typeLimit(user, value) {
      const field = await screen.findByLabelText('Cambiar tope');
      await user.clear(field);
      await user.type(field, value);
      return field;
    }

    it('changesTheLimitWithTheTrimmedReasonAndShowsTheNewValue', async () => {
      const seen = [];
      serveLimit(seen);
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      await typeLimit(user, '400');
      expect(screen.getByText('1 cambio por aplicar')).toBeInTheDocument();
      await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
      const dialog = await screen.findByRole('alertdialog');

      expect(within(dialog).getByText('Cambiar el tope diario')).toBeInTheDocument();
      expect(within(dialog).getByText('Sube')).toBeInTheDocument();
      await user.type(within(dialog).getByLabelText('Motivo'), '  Más avisos por la inscripción  ');
      await user.click(within(dialog).getByRole('button', { name: 'Cambiar tope' }));

      await waitFor(() => expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument());
      expect(seen).toEqual([{ dailyLimit: 400, reason: 'Más avisos por la inscripción' }]);
      expect(toast.success).toHaveBeenCalledWith('Tope diario actualizado');
      await waitFor(() => expect(screen.getByLabelText('Cambiar tope')).toHaveValue('400'));
      expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
    });

    it.each(['0', '1001', '12,5', 'abc', ''])('rejectsTheValue%sAndKeepsTheBarWithoutChanges', async (value) => {
      serveLimit([]);
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const field = await screen.findByLabelText('Cambiar tope');
      await user.clear(field);
      if (value) await user.type(field, value);

      expect(screen.getByText('Ingresá un número entero entre 1 y 1000.')).toBeInTheDocument();
      expect(field).toHaveAttribute('aria-invalid', 'true');
      expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
      await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
      expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
    });

    it('acceptsTheBoundariesOneAndOneThousand', async () => {
      serveLimit([]);
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      await typeLimit(user, '1');
      expect(screen.getByText('1 cambio por aplicar')).toBeInTheDocument();
      await typeLimit(user, '1000');
      expect(screen.getByText('1 cambio por aplicar')).toBeInTheDocument();
      expect(screen.queryByText('Ingresá un número entero entre 1 y 1000.')).not.toBeInTheDocument();
    });

    it('discardsTheLimitDraft', async () => {
      serveLimit([]);
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const field = await typeLimit(user, '300');
      await user.click(screen.getByRole('button', { name: 'Descartar' }));

      expect(field).toHaveValue('250');
      expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
    });

    it('appliesTheSwitchAndTheLimitWithOneReason', async () => {
      const seen = [];
      serveLimit(seen);
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      await typeLimit(user, '500');
      await user.click(screen.getByRole('switch', { name: 'Envío por WhatsApp' }));
      expect(screen.getByText('2 cambios por aplicar')).toBeInTheDocument();
      await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
      const dialog = await screen.findByRole('alertdialog');

      expect(within(dialog).getByText('Aplicar cambios de WhatsApp')).toBeInTheDocument();
      await user.type(within(dialog).getByLabelText('Motivo'), 'Arranque del envío');
      await user.click(within(dialog).getByRole('button', { name: 'Aplicar' }));

      await waitFor(() => expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument());
      expect(seen).toEqual([{ enabled: true, reason: 'Arranque del envío' }, { dailyLimit: 500, reason: 'Arranque del envío' }]);
      expect(toast.success).toHaveBeenCalledWith('Cambios de WhatsApp aplicados');
    });

    it('keepsTheDialogOpenWithTheBackendFailureAndNoGlobalToast', async () => {
      serveLimit([], { failWith: rejectWith(403, { code: 'FORBIDDEN' }) });
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      await typeLimit(user, '300');
      await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
      const dialog = await screen.findByRole('alertdialog');
      await user.type(within(dialog).getByLabelText('Motivo'), 'Motivo válido');
      await user.click(within(dialog).getByRole('button', { name: 'Cambiar tope' }));

      expect(await within(dialog).findByText('No tenés permiso para cambiar esta configuración. Consultá con Administración.')).toBeInTheDocument();
      expect(toast.error).not.toHaveBeenCalled();
      expect(toast.success).not.toHaveBeenCalled();
    });

    it('showsTheLimitLockedForUsersWhoCannotChangeIt', async () => {
      auth.usuario = { roles: ['SUBDIRECTOR'] };
      serve();
      renderWithProviders(<WhatsAppApiPage />);

      expect(await screen.findByLabelText('Cambiar tope')).toBeDisabled();
      expect(screen.queryByRole('button', { name: 'Revisar cambios' })).not.toBeInTheDocument();
    });
  });

  describe('change dialog', () => {
    it('opensWithTheComparisonTheConsequencesAndFocusOnCancel', async () => {
      serve();
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);

      expect(within(dialog).getByText('Activar WhatsApp')).toBeInTheDocument();
      expect(within(dialog).getByText('Se activa')).toBeInTheDocument();
      expect(within(dialog).getByText('Sin cambio')).toBeInTheDocument();
      expect(within(dialog).getByText(/Les llega a quienes aceptaron recibir WhatsApp/)).toBeInTheDocument();
      expect(within(dialog).getByText(/Cada mensaje enviado tiene costo con el proveedor/)).toBeInTheDocument();
      expect(within(dialog).getByRole('button', { name: 'Cancelar' })).toHaveFocus();
      expect(within(dialog).getByRole('button', { name: 'Activar' })).toBeDisabled();
      expect(screen.getByRole('switch', { name: 'Envío por WhatsApp', hidden: true })).toBeChecked();
    });

    it('requiresAReasonOfFiveToFiveHundredCharacters', async () => {
      serve();
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);
      const confirm = within(dialog).getByRole('button', { name: 'Activar' });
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
      expect(within(dialog).getByRole('button', { name: 'Activar' })).toBeEnabled();
    });

    it('turnsItOnSendingTheTrimmedReasonThenShowsTheNewStateAndTheHistory', async () => {
      let current = setting();
      let history = AUDIT;
      const seen = [];
      server.use(
        http.get(SETTING_URL, () => HttpResponse.json(current)),
        http.get(TEMPLATES_URL, () => HttpResponse.json(MAPPINGS)),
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
      await user.click(within(dialog).getByRole('button', { name: 'Activar' }));

      await waitFor(() => expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument());
      expect(seen).toEqual([{ enabled: true, reason: 'Arranque con plantillas aprobadas' }]);
      expect(toast.success).toHaveBeenCalledWith('WhatsApp activado');
      await waitFor(() => expect(screen.getByRole('switch', { name: 'Envío por WhatsApp' })).toBeChecked());
      await user.click(screen.getByRole('tab', { name: /Historial/ }));
      expect(await screen.findByText(/Arranque con plantillas aprobadas/)).toBeInTheDocument();
    });

    it('turnsItOffWithItsOwnTitleAndConsequence', async () => {
      serve({ current: setting({ enabled: true }) });
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);

      expect(within(dialog).getByText('Desactivar WhatsApp')).toBeInTheDocument();
      expect(within(dialog).getByText('Se detienen')).toBeInTheDocument();
      expect(within(dialog).getByText(/quedan retenidos y salen si lo volvés a activar/)).toBeInTheDocument();
      expect(within(dialog).getByRole('button', { name: 'Desactivar' })).toBeInTheDocument();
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
      await user.click(within(dialog).getByRole('button', { name: 'Activar' }));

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
      await user.click(within(dialog).getByRole('button', { name: 'Activar' }));

      expect(await within(dialog).findByText(/Ya estaba en ese estado/)).toBeInTheDocument();
      await user.click(within(dialog).getByRole('button', { name: 'Recargar y reintentar' }));

      expect(await within(dialog).findByText('Desactivar WhatsApp')).toBeInTheDocument();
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
      await user.click(within(dialog).getByRole('button', { name: 'Activar' }));

      expect(await within(dialog).findByText(/El proveedor de WhatsApp todavía no está configurado/)).toBeInTheDocument();
      expect(within(dialog).getByRole('button', { name: 'Activar' })).toBeDisabled();
      await user.type(within(dialog).getByLabelText('Motivo'), ' más');
      expect(within(dialog).getByRole('button', { name: 'Activar' })).toBeDisabled();
    });

    it('blocksTheConfirmationOnA403', async () => {
      serve();
      server.use(http.put(SETTING_URL, rejectWith(403, { code: 'FORBIDDEN' })));
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);
      await user.type(within(dialog).getByLabelText('Motivo'), 'Prueba controlada');
      await user.click(within(dialog).getByRole('button', { name: 'Activar' }));

      expect(await within(dialog).findByText(/No tenés permiso para cambiar esta configuración/)).toBeInTheDocument();
      expect(within(dialog).getByRole('button', { name: 'Activar' })).toBeDisabled();
    });

    it('explainsTheReasonRangeWhenTheBackendRejectsTheReason', async () => {
      serve();
      server.use(http.put(SETTING_URL, rejectWith(422, { code: 'FEATURE_CHANGE_REASON_INVALID' })));
      const user = userEvent.setup();
      renderWithProviders(<WhatsAppApiPage />);

      const dialog = await openDialog(user);
      await user.type(within(dialog).getByLabelText('Motivo'), 'Prueba controlada');
      await user.click(within(dialog).getByRole('button', { name: 'Activar' }));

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
      await user.click(within(dialog).getByRole('button', { name: 'Activar' }));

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
