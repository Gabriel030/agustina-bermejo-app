import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes } from 'react-router-dom';
import { resetCircuits, setRetrySleep } from '@/api/client';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { instituteHealthStatus } from '@/test/fixtures/platformInstanceReport';
import { InstitutoDetalle } from './InstitutoDetalle';

const API = 'http://localhost:8080';
const INSTITUTES_URL = `${API}/platform/institutes`;
const BRANDING_URL = `${INSTITUTES_URL}/2/branding`;

const institute = {
  id: 2,
  name: 'Instituto Belgrano',
  webAddress: 'https://belgrano.example.org',
  environment: 'PROD',
  hostLabel: null,
  appVersion: '1.42.0',
  lastSeenAt: '2026-12-18T10:00:00',
  connectionState: 'CONNECTED',
  health: instituteHealthStatus(),
  lastReportAt: '2026-12-18T10:00:00',
  modules: [],
  pendingChanges: [],
};

const NONE = { state: 'NONE', action: null, requestedAt: null, resolvedAt: null, rejectionCode: null };

function brandingOf(overrides = {}) {
  return {
    kinds: ['LIGHT', 'DARK', 'ICON'].map((kind) => ({ kind, ...NONE, ...overrides[kind] })),
  };
}

function pngFile(name = 'logo.png') {
  return new File(['x'], name, { type: 'image/png' });
}

async function applyStagedChanges(user) {
  await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
  await user.click(await screen.findByRole('button', { name: 'Aplicar' }));
}

async function openLogosTab() {
  renderWithProviders(
    <Routes>
      <Route path="/platform_admin/institutos/:instituteId" element={<InstitutoDetalle />} />
    </Routes>,
    { route: '/platform_admin/institutos/2' },
  );
  await userEvent.setup().click(await screen.findByRole('tab', { name: 'Logos' }));
}

describe('InstitutoDetalle logos tab', () => {
  beforeEach(() => {
    resetCircuits();
    setRetrySleep(async () => {});
    server.use(
      http.get(INSTITUTES_URL, () => HttpResponse.json([institute])),
      http.get(BRANDING_URL, () => HttpResponse.json(brandingOf())),
    );
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('listsTheThreeLogosWithoutRequests', async () => {
    await openLogosTab();

    expect(await screen.findByText('Logo principal')).toBeInTheDocument();
    expect(screen.getByText('Logo oscuro (opcional)')).toBeInTheDocument();
    expect(screen.getByText('Ícono de la app')).toBeInTheDocument();
    expect(screen.getAllByText('Sin pedidos')).toHaveLength(3);
    expect(screen.getByText('Sin logo oscuro, el instituto usa el principal')).toBeInTheDocument();
    expect(screen.getByRole('list', { name: 'Logos del instituto' })).toBeInTheDocument();
  });

  it('uploadsTheChosenFileForThatKindAndShowsItPending', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch');
    let current = brandingOf();
    server.use(
      http.get(BRANDING_URL, () => HttpResponse.json(current)),
      http.put(`${BRANDING_URL}/LIGHT`, () => {
        current = brandingOf({ LIGHT: { state: 'PENDING', action: 'SET', requestedAt: '2026-12-21T09:00:00' } });
        return HttpResponse.json({ commandId: 5 }, { status: 202 });
      }),
    );
    await openLogosTab();
    await screen.findByText('Logo principal');

    const user = userEvent.setup();
    await user.upload(screen.getByLabelText('Logo principal'), pngFile());
    expect(await screen.findByText(/Archivo elegido: logo\.png · 1 KB/)).toBeInTheDocument();
    await applyStagedChanges(user);

    expect(await screen.findByText('Cambio pendiente', { selector: '[data-slot="status-pill"]' })).toBeInTheDocument();
    const upload = fetchSpy.mock.calls.find(([, options]) => options?.method === 'PUT')[1];
    expect(upload.body.get('file').name).toBe('logo.png');
    expect(screen.getByRole('status')).toHaveTextContent('reemplaza al pedido pendiente');
    expect(screen.getByText('Se pidió un archivo nuevo')).toBeInTheDocument();
  });

  it('discardsAChosenFileBeforeApplyingAndSendsNothing', async () => {
    let called = false;
    server.use(http.put(`${BRANDING_URL}/LIGHT`, () => {
      called = true;
      return HttpResponse.json({ commandId: 1 }, { status: 202 });
    }));
    await openLogosTab();
    await screen.findByText('Logo principal');

    const user = userEvent.setup();
    await user.upload(screen.getByLabelText('Logo principal'), pngFile());
    await user.click(await screen.findByRole('button', { name: 'Descartar logo principal elegido' }));

    expect(screen.queryByText(/Archivo elegido/)).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toBeDisabled();
    expect(called).toBe(false);
  });

  it('letsSendAnotherFileWhileAChangeIsPending', async () => {
    server.use(
      http.get(BRANDING_URL, () => HttpResponse.json(brandingOf({ DARK: { state: 'PENDING', action: 'SET', requestedAt: '2026-12-21T09:00:00' } }))),
      http.put(`${BRANDING_URL}/DARK`, () => HttpResponse.json({ commandId: 9 }, { status: 202 })),
    );
    await openLogosTab();
    await screen.findByText('Logo oscuro (opcional)');

    expect(screen.getAllByRole('button', { name: 'Elegir archivo' })[1]).toBeEnabled();
    expect(screen.getByRole('button', { name: 'Quitar' })).toBeEnabled();
    const user = userEvent.setup();
    await user.upload(screen.getByLabelText('Logo oscuro (opcional)'), pngFile('otro.png'));
    await applyStagedChanges(user);

    await waitFor(() => expect(screen.queryByText(/Archivo elegido/)).not.toBeInTheDocument());
  });

  it('rejectsAFileOfTheWrongTypeWithoutCallingTheServer', async () => {
    let called = false;
    server.use(http.put(`${BRANDING_URL}/ICON`, () => {
      called = true;
      return HttpResponse.json({ commandId: 1 }, { status: 202 });
    }));
    await openLogosTab();
    await screen.findByText('Ícono de la app');

    await userEvent.setup({ applyAccept: false }).upload(screen.getByLabelText('Ícono de la app'), new File(['x'], 'i.gif', { type: 'image/gif' }));

    expect(await screen.findByText('El ícono tiene que ser un PNG.')).toBeInTheDocument();
    expect(called).toBe(false);
  });

  it('showsTheServerMessageWhenTheImageIsInvalid', async () => {
    server.use(http.put(`${BRANDING_URL}/LIGHT`, () => HttpResponse.json({ code: 'INVALID_BRANDING_IMAGE', retryable: false }, { status: 400 })));
    await openLogosTab();
    await screen.findByText('Logo principal');

    const user = userEvent.setup();
    await user.upload(screen.getByLabelText('Logo principal'), pngFile());
    await applyStagedChanges(user);

    expect(await screen.findByText('La imagen no cumple los requisitos: revisá el formato, el tamaño y las medidas indicadas.')).toBeInTheDocument();
  });

  it('asksToRemoveTheDarkLogoAfterConfirming', async () => {
    let removed = false;
    server.use(http.delete(`${BRANDING_URL}/DARK`, () => {
      removed = true;
      return HttpResponse.json({ commandId: 6 }, { status: 202 });
    }));
    await openLogosTab();
    await screen.findByText('Logo oscuro (opcional)');

    const user = userEvent.setup();
    await user.click(screen.getByRole('button', { name: 'Quitar' }));
    expect(await screen.findByText('¿Quitar el logo oscuro?')).toBeInTheDocument();
    await user.click(within(screen.getByRole('alertdialog')).getByRole('button', { name: 'Quitar' }));

    await waitFor(() => expect(removed).toBe(true));
  });

  it('showsAppliedAndRejectedResultsWithTheReasonInSpanish', async () => {
    server.use(http.get(BRANDING_URL, () => HttpResponse.json(brandingOf({
      LIGHT: { state: 'APPLIED', action: 'SET', requestedAt: '2026-12-20T09:00:00', resolvedAt: '2026-12-20T09:03:00' },
      ICON: { state: 'REJECTED', action: 'SET', requestedAt: '2026-12-20T09:00:00', resolvedAt: '2026-12-20T09:03:00', rejectionCode: 'INVALID_IMAGE' },
    }))));
    await openLogosTab();

    expect(await screen.findByText('Aplicado')).toBeInTheDocument();
    expect(screen.getByText('Rechazado')).toBeInTheDocument();
    expect(screen.getByText('El instituto no pudo leer la imagen. Probá con otro archivo.')).toBeInTheDocument();
  });

  it('offersRetryWhenTheLogosFailToLoad', async () => {
    server.use(http.get(BRANDING_URL, () => HttpResponse.json({ code: 'INTERNAL_ERROR', retryable: false }, { status: 500 })));
    await openLogosTab();

    expect(await screen.findByRole('button', { name: /Reintentar/ })).toBeInTheDocument();
    expect(screen.getByText('No pudimos cargar los logos')).toBeInTheDocument();
    expect(screen.getByText('Revisá tu conexión e intentá de nuevo.')).toBeInTheDocument();
  });

  it('showsFormatWeightAndSizeAsVisibleTextUnderEachSlot', async () => {
    await openLogosTab();

    expect(await screen.findAllByText('SVG, PNG o WebP · máx. 1 MB · Apaisado · alto mín. 120 px')).toHaveLength(2);
    expect(screen.getByText(/PNG cuadrado de 512 a 1024 px, hasta 1 MB\./)).toBeInTheDocument();
    expect(screen.getByText('Dejá el dibujo dentro del 80 % central: Android lo recorta.')).toBeInTheDocument();
  });

  it('marksTheDarkLogoTitleAsOptional', async () => {
    await openLogosTab();

    expect(await screen.findByText('Logo oscuro (opcional)')).toBeInTheDocument();
  });

  it('labelsTheFileButtonChangeOnlyWhenTheSlotAlreadyHasAPanelUpload', async () => {
    server.use(http.get(BRANDING_URL, () => HttpResponse.json(brandingOf({
      LIGHT: { state: 'APPLIED', action: 'SET', resolvedAt: '2026-12-20T09:03:00' },
      DARK: { state: 'PENDING', action: 'SET', requestedAt: '2026-12-21T09:00:00' },
      ICON: { state: 'PENDING', action: 'REMOVE', requestedAt: '2026-12-21T09:00:00' },
    }))));
    await openLogosTab();
    await screen.findByText('Logo oscuro (opcional)');

    expect(screen.getAllByRole('button', { name: 'Cambiar' })).toHaveLength(2);
    expect(screen.getAllByRole('button', { name: 'Elegir archivo' })).toHaveLength(1);
  });

  it('showsAGenericMessageWhenTheUploadFailsForANonValidationReason', async () => {
    server.use(http.put(`${BRANDING_URL}/LIGHT`, () => HttpResponse.json({ code: 'INTERNAL_ERROR', retryable: false }, { status: 500 })));
    await openLogosTab();
    await screen.findByText('Logo principal');

    const user = userEvent.setup();
    await user.upload(screen.getByLabelText('Logo principal'), pngFile());
    await applyStagedChanges(user);

    expect(await screen.findByText('No pudimos subir el archivo. Probá de nuevo.')).toBeInTheDocument();
  });
});
