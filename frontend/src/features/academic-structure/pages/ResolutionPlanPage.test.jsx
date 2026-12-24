import { describe, expect, it, vi } from 'vitest';
import { Route, Routes } from 'react-router-dom';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import {
  API_BASE,
  CURRENT_RESOLUTION,
  DRAFT_RESOLUTION,
  PERMISSIONS_ALL,
  mappingFixture,
  mappingSummaryFixture,
  planFixture,
  precheckFixture,
} from '@/test/fixtures/academicResolutions';
import { ResolutionPlanPage } from './ResolutionPlanPage';

const PLAN_ROUTE = '/administrativo/gestion-academica/planes/21/resolucion';

function mountPage() {
  renderWithProviders(
    <Routes>
      <Route path="/administrativo/gestion-academica/planes/:planId/resolucion" element={<ResolutionPlanPage />} />
    </Routes>,
    { route: PLAN_ROUTE },
  );
}

function mockPermissions(codes = PERMISSIONS_ALL) {
  server.use(http.get(`${API_BASE}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes })));
}

describe('ResolutionPlanPage access', () => {
  it('given a user without resolution view permission, when the page opens, then it shows the forbidden state', async () => {
    mockPermissions([]);
    server.use(
      http.get(`${API_BASE}/curriculum-plans/21`, () => HttpResponse.json(planFixture())),
      http.get(`${API_BASE}/academic-resolutions`, () => HttpResponse.json([])),
    );

    mountPage();

    expect(await screen.findByText('No tenés acceso a las resoluciones')).toBeInTheDocument();
  });
});

describe('ResolutionPlanPage resolution step', () => {
  it('given a plan without resolution, when the resolution is saved, then the plan is linked and the plan step shows the credits block', async () => {
    const user = userEvent.setup();
    const createdBodies = [];
    const linkedBodies = [];
    mockPermissions();
    server.use(
      http.get(`${API_BASE}/curriculum-plans/21`, () => HttpResponse.json(planFixture())),
      http.get(`${API_BASE}/academic-resolutions`, () => HttpResponse.json([CURRENT_RESOLUTION])),
      http.post(`${API_BASE}/academic-resolutions`, async ({ request }) => {
        createdBodies.push(await request.json());
        return HttpResponse.json(DRAFT_RESOLUTION, { status: 201 });
      }),
      http.put(`${API_BASE}/curriculum-plans/21`, async ({ request }) => {
        linkedBodies.push(await request.json());
        return HttpResponse.json(planFixture({ resolution: { id: 7, number: '2020/25', issuer: 'Dirección de Educación Superior', dataPending: false } }));
      }),
      http.get(`${API_BASE}/curriculum-plans/21/precheck`, () =>
        HttpResponse.json(
          precheckFixture({
            blocked: true,
            usesCredits: true,
            availableCredits: 188,
            requiredCredits: 200,
            missingCredits: 12,
            warnings: [{ code: 'SUBJECT_PERIOD_MISMATCH', message: 'Matemática I figura como anual y en el catálogo es cuatrimestral.', subjectId: 1, change: null }],
          }),
        ),
      ),
    );

    mountPage();
    await user.type(await screen.findByLabelText('Número'), '2020/25');
    await user.type(screen.getByLabelText('Organismo'), 'Dirección de Educación Superior');
    await user.type(screen.getByLabelText('Fecha de emisión'), '01/03/2025');
    await user.tab();
    await user.type(screen.getByLabelText('Rige desde'), '01/03/2025');
    await user.tab();
    await user.click(screen.getByRole('button', { name: 'Guardar y continuar' }));

    expect(await screen.findByText(/Faltan 12 créditos/)).toBeInTheDocument();
    expect(screen.getByText(/figura como anual y en el catálogo es cuatrimestral/)).toBeInTheDocument();
    expect(createdBodies).toEqual([expect.objectContaining({ number: '2020/25', issuer: 'Dirección de Educación Superior', effectiveFrom: '2025-03-01' })]);
    expect(linkedBodies).toEqual([expect.objectContaining({ resolutionId: 7, name: 'Plan 2025', validFrom: '2025-03-01' })]);
  });
});

describe('ResolutionPlanPage unlinked resolution', () => {
  it('given a resolution saved but not linked to the plan, when the screen opens, then the form is prefilled and saving links it', async () => {
    const user = userEvent.setup();
    const linkedBodies = [];
    mockPermissions();
    server.use(
      http.get(`${API_BASE}/curriculum-plans/21`, () => HttpResponse.json(planFixture())),
      http.get(`${API_BASE}/academic-resolutions`, () => HttpResponse.json([CURRENT_RESOLUTION, DRAFT_RESOLUTION])),
      http.put(`${API_BASE}/academic-resolutions/7`, () => HttpResponse.json(DRAFT_RESOLUTION)),
      http.put(`${API_BASE}/curriculum-plans/21`, async ({ request }) => {
        linkedBodies.push(await request.json());
        return HttpResponse.json(planFixture({ resolution: { id: 7, number: '2020/25', issuer: 'Dirección de Educación Superior', dataPending: false } }));
      }),
    );

    mountPage();

    expect(await screen.findByDisplayValue('2020/25')).toBeInTheDocument();
    expect(screen.getByLabelText('Resolución cargada sin vincular')).toHaveDisplayValue('Resolución 2020/25 (Dirección de Educación Superior)');
    await user.click(screen.getByRole('button', { name: 'Guardar y continuar' }));

    await waitFor(() => expect(linkedBodies).toEqual([expect.objectContaining({ resolutionId: 7 })]));
  });
});

describe('ResolutionPlanPage subject shortcuts', () => {
  it('given a precheck warning that a plan subject is not active, when shown, then it links to open that subject in another tab', async () => {
    const user = userEvent.setup();
    mockPermissions();
    server.use(
      http.get(`${API_BASE}/curriculum-plans/21`, () => HttpResponse.json(planFixture({ resolution: { id: 7, number: '2020/25', issuer: 'Dirección de Educación Superior', dataPending: false } }))),
      http.get(`${API_BASE}/academic-resolutions`, () => HttpResponse.json([DRAFT_RESOLUTION])),
      http.put(`${API_BASE}/academic-resolutions/7`, () => HttpResponse.json(DRAFT_RESOLUTION)),
      http.get(`${API_BASE}/curriculum-plans/21/precheck`, () =>
        HttpResponse.json(
          precheckFixture({
            warnings: [{ code: 'SUBJECT_NOT_ACTIVE', message: 'Dibujo todavía no está activa.', subjectId: 5, change: null }],
          }),
        ),
      ),
      http.get(`${API_BASE}/curriculum-plans/21/mappings`, () => HttpResponse.json([])),
    );

    mountPage();
    await user.click(await screen.findByRole('button', { name: 'Guardar y continuar' }));

    expect(await screen.findByText('Dibujo todavía no está activa.')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Abrir la materia (otra pestaña)' })).toHaveAttribute('href', '/administrativo/gestion-academica/5');
    expect(screen.getByRole('link', { name: 'Crear materia nueva (se abre en otra pestaña)' })).toHaveAttribute('href', '/administrativo/gestion-academica/nueva');
  });
});

describe('ResolutionPlanPage incomplete plan', () => {
  it('given a plan with null required fields, when the resolution is saved, then it is kept, the link is not sent and the missing fields are named', async () => {
    const user = userEvent.setup();
    const createdBodies = [];
    const linkRequests = [];
    mockPermissions();
    server.use(
      http.get(`${API_BASE}/curriculum-plans/21`, () =>
        HttpResponse.json(planFixture({ graduationDeadline: null, totalHoursRequired: null })),
      ),
      http.get(`${API_BASE}/academic-resolutions`, () => HttpResponse.json([CURRENT_RESOLUTION])),
      http.post(`${API_BASE}/academic-resolutions`, async ({ request }) => {
        createdBodies.push(await request.json());
        return HttpResponse.json(DRAFT_RESOLUTION, { status: 201 });
      }),
      http.put(`${API_BASE}/curriculum-plans/21`, () => {
        linkRequests.push('PUT');
        return HttpResponse.json(planFixture());
      }),
    );

    mountPage();
    expect(await screen.findByText(/Completá en Carrera → Plan de estudios: .*Horas totales/)).toBeInTheDocument();
    await user.type(screen.getByLabelText('Número'), '2020/25');
    await user.type(screen.getByLabelText('Organismo'), 'Dirección de Educación Superior');
    await user.type(screen.getByLabelText('Fecha de emisión'), '01/03/2025');
    await user.tab();
    await user.type(screen.getByLabelText('Rige desde'), '01/03/2025');
    await user.tab();
    await user.click(screen.getByRole('button', { name: 'Guardar y continuar' }));

    await waitFor(() => expect(createdBodies).toHaveLength(1));
    expect(linkRequests).toEqual([]);
    expect(screen.queryByText('Chequeo previo')).not.toBeInTheDocument();
    expect(screen.getByLabelText('Número')).toHaveValue('2020/25');
  });
});

describe('ResolutionPlanPage mapping step', () => {
  function mockLinkedPlanWithMapping({ mapping, onPublish }) {
    let current = mapping;
    mockPermissions();
    server.use(
      http.get(`${API_BASE}/curriculum-plans/21`, () => HttpResponse.json(planFixture({ resolution: { id: 7, number: '2020/25', issuer: 'Dirección de Educación Superior', dataPending: false } }))),
      http.get(`${API_BASE}/academic-resolutions`, () => HttpResponse.json([CURRENT_RESOLUTION, DRAFT_RESOLUTION])),
      http.put(`${API_BASE}/academic-resolutions/7`, () => HttpResponse.json(DRAFT_RESOLUTION)),
      http.get(`${API_BASE}/curriculum-plans/21/precheck`, () => HttpResponse.json(precheckFixture())),
      http.get(`${API_BASE}/curriculum-plans/21/mappings`, () => HttpResponse.json([mappingSummaryFixture({ status: current.status })])),
      http.get(`${API_BASE}/curriculum-plan-mappings/40`, () => HttpResponse.json(current)),
      http.post(`${API_BASE}/curriculum-plan-mappings/40/publish`, () => {
        onPublish();
        current = mappingFixture({ status: 'PUBLISHED', publishedAt: '2026-12-23T10:00:00' });
        return HttpResponse.json(current);
      }),
    );
  }

  it('given a publishable draft, when the publication is confirmed, then the mapping becomes published', async () => {
    const user = userEvent.setup();
    const onPublish = vi.fn();
    mockLinkedPlanWithMapping({ mapping: mappingFixture(), onPublish });

    mountPage();
    await user.click(await screen.findByRole('button', { name: 'Guardar y continuar' }));
    await user.click(await screen.findByRole('button', { name: 'Publicar mapeo' }));
    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByRole('table', { name: 'Comparación entre la versión vigente y la nueva' })).toBeInTheDocument();
    expect(within(dialog).getByRole('columnheader', { name: 'Nuevo' })).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Publicar mapeo' }));

    expect(await screen.findByText('Publicado')).toBeInTheDocument();
    expect(onPublish).toHaveBeenCalledTimes(1);
  });

  it('given a draft with blocking errors, when shown, then the publish button stays disabled and the errors are listed', async () => {
    const user = userEvent.setup();
    mockLinkedPlanWithMapping({
      mapping: mappingFixture({
        validation: {
          errors: [{ code: 'FROM_SUBJECT_UNMAPPED', message: 'La materia Dibujo no tiene destino.', subjectId: 5 }],
          publishable: false,
          warnings: [],
        },
      }),
      onPublish: vi.fn(),
    });

    mountPage();
    await user.click(await screen.findByRole('button', { name: 'Guardar y continuar' }));

    expect(await screen.findByText('La materia Dibujo no tiene destino.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Publicar mapeo' })).toBeDisabled();
  });
});
