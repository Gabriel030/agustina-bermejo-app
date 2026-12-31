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

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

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
    expect(screen.getByRole('link', { name: 'Abrir la materia (otra pestaña)' })).toHaveAttribute('href', '/gestion-academica/5');
    expect(screen.getByRole('link', { name: 'Crear materia nueva (se abre en otra pestaña)' })).toHaveAttribute('href', '/gestion-academica/nueva');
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
  function mockLinkedPlanWithMapping({ mapping, permissions = PERMISSIONS_ALL, onSubmit = vi.fn(), onReturn = vi.fn(), onPublish = vi.fn() }) {
    let current = mapping;
    mockPermissions(permissions);
    server.use(
      http.get(`${API_BASE}/curriculum-plans/21`, () => HttpResponse.json(planFixture({ resolution: { id: 7, number: '2020/25', issuer: 'Dirección de Educación Superior', dataPending: false } }))),
      http.get(`${API_BASE}/academic-resolutions`, () => HttpResponse.json([CURRENT_RESOLUTION, DRAFT_RESOLUTION])),
      http.put(`${API_BASE}/academic-resolutions/7`, () => HttpResponse.json(DRAFT_RESOLUTION)),
      http.get(`${API_BASE}/curriculum-plans/21/precheck`, () => HttpResponse.json(precheckFixture())),
      http.get(`${API_BASE}/curriculum-plans/21/mappings`, () => HttpResponse.json([mappingSummaryFixture({ status: current.status })])),
      http.get(`${API_BASE}/curriculum-plan-mappings/40`, () => HttpResponse.json(current)),
      http.post(`${API_BASE}/curriculum-plan-mappings/40/submit`, () => {
        onSubmit();
        current = mappingFixture({ status: 'SUBMITTED', validation: null });
        return HttpResponse.json(current);
      }),
      http.post(`${API_BASE}/curriculum-plan-mappings/40/return`, async ({ request }) => {
        const body = await request.json();
        onReturn(body);
        current = mappingFixture({ status: 'DRAFT', returnedNotes: body.notes, returnedAt: '2026-12-23T11:00:00' });
        return HttpResponse.json(current);
      }),
      http.post(`${API_BASE}/curriculum-plan-mappings/40/publish`, () => {
        onPublish();
        current = mappingFixture({ status: 'PUBLISHED', publishedAt: '2026-12-23T10:00:00', validation: null });
        return HttpResponse.json(current);
      }),
    );
  }

  it('given a publishable draft, when it is sent to the Director and the Director publishes it, then the mapping becomes published', async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn();
    const onPublish = vi.fn();
    mockLinkedPlanWithMapping({ mapping: mappingFixture(), onSubmit, onPublish });

    mountPage();
    await user.click(await screen.findByRole('button', { name: 'Guardar y continuar' }));
    await user.click(await screen.findByRole('button', { name: 'Enviar al Director' }));
    expect(await screen.findByText('Enviado al Director')).toBeInTheDocument();
    await user.click(await screen.findByRole('button', { name: 'Publicar mapeo' }));
    const dialog = await screen.findByRole('alertdialog');
    expect(within(dialog).getByRole('table', { name: 'Comparación entre la versión vigente y la nueva' })).toBeInTheDocument();
    expect(within(dialog).getByRole('columnheader', { name: 'Nuevo' })).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Publicar mapeo' }));

    expect(await screen.findByText('Publicado')).toBeInTheDocument();
    expect(onSubmit).toHaveBeenCalledTimes(1);
    expect(onPublish).toHaveBeenCalledTimes(1);
  });

  it('given a draft with blocking errors, when shown, then the send to the Director stays disabled and the errors are listed', async () => {
    const user = userEvent.setup();
    mockLinkedPlanWithMapping({
      mapping: mappingFixture({
        validation: {
          errors: [{ code: 'FROM_SUBJECT_UNMAPPED', message: 'La materia Dibujo no tiene destino.', subjectId: 5 }],
          publishable: false,
          warnings: [],
        },
      }),
    });

    mountPage();
    await user.click(await screen.findByRole('button', { name: 'Guardar y continuar' }));

    expect(await screen.findByText('La materia Dibujo no tiene destino.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Enviar al Director' })).toBeDisabled();
  });

  it('given a submitted mapping and a user who can map but cannot apply, when shown, then it is read-only without publish or return actions', async () => {
    const user = userEvent.setup();
    mockLinkedPlanWithMapping({
      mapping: mappingFixture({ status: 'SUBMITTED', validation: null }),
      permissions: ['academicstructure.resolution_view', 'academicstructure.resolution_manage', 'academicstructure.resolution_map'],
    });

    mountPage();
    await user.click(await screen.findByRole('button', { name: 'Guardar y continuar' }));

    expect(await screen.findByText('Enviado al Director')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Publicar mapeo' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Devolver con observaciones' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Enviar al Director' })).not.toBeInTheDocument();
  });

  it('given a submitted mapping and a Director, when the mapping is returned without observations, then the return is blocked until they are written', async () => {
    const user = userEvent.setup();
    const onReturn = vi.fn();
    mockLinkedPlanWithMapping({ mapping: mappingFixture({ status: 'SUBMITTED', validation: null }), onReturn });

    mountPage();
    await user.click(await screen.findByRole('button', { name: 'Guardar y continuar' }));
    await user.click(await screen.findByRole('button', { name: 'Devolver con observaciones' }));
    const dialog = await screen.findByRole('alertdialog');
    await user.click(within(dialog).getByRole('button', { name: 'Devolver con observaciones' }));

    expect(await within(dialog).findByText('Escribí qué hay que corregir.')).toBeInTheDocument();
    expect(onReturn).not.toHaveBeenCalled();
  });

  it('given a submitted mapping and a Director, when the mapping is returned with observations, then the draft shows them to Administración', async () => {
    const user = userEvent.setup();
    const onReturn = vi.fn();
    mockLinkedPlanWithMapping({ mapping: mappingFixture({ status: 'SUBMITTED', validation: null }), onReturn });

    mountPage();
    await user.click(await screen.findByRole('button', { name: 'Guardar y continuar' }));
    await user.click(await screen.findByRole('button', { name: 'Devolver con observaciones' }));
    const dialog = await screen.findByRole('alertdialog');
    await user.type(within(dialog).getByLabelText('Observaciones'), 'Falta asignar la materia Dibujo.');
    await user.click(within(dialog).getByRole('button', { name: 'Devolver con observaciones' }));

    expect(await screen.findByText('El Director devolvió el mapeo')).toBeInTheDocument();
    expect(screen.getByText('Falta asignar la materia Dibujo.')).toBeInTheDocument();
    expect(onReturn).toHaveBeenCalledWith({ notes: 'Falta asignar la materia Dibujo.' });
  });

  it('given a published mapping without live validation, when shown, then the page renders without errors', async () => {
    const user = userEvent.setup();
    mockLinkedPlanWithMapping({ mapping: mappingFixture({ status: 'PUBLISHED', validation: null }) });

    mountPage();
    await user.click(await screen.findByRole('button', { name: 'Guardar y continuar' }));

    expect(await screen.findByText('Publicado')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Enviar al Director' })).not.toBeInTheDocument();
  });
});
