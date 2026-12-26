import { beforeEach, describe, expect, it, vi } from 'vitest';
import { errorBody } from '@/test/fixtures/errors';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Routes, Route } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { AdministrativoSubjectWizard } from './AdministrativoSubjectWizard';

const toastMock = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast: toastMock }));

const auth = vi.hoisted(() => ({ roles: ['DIRECTOR'] }));
vi.mock('@/context/AuthContext', () => ({ useAuth: () => ({ usuario: { roles: auth.roles } }) }));

const API = 'http://localhost:8080';

vi.setConfig({ testTimeout: 20000 });

const DEFAULT_CREATED_SCHEME = {
  name: 'Esquema',
  examCountExpected: 2,
  tpCountExpected: 0,
  hasFinal: true,
  minRegularGrade: 4,
  minApprovalGrade: 6,
  promotionMinGrade: 7,
  recoveryQuota: 1,
  aggregationMethod: 'SIMPLE_AVERAGE',
  finalWeight: 0,
  notes: '',
  inUse: false,
};

function subject(extra = {}) {
  return {
    id: 5,
    code: 'ANAT',
    name: 'Anatomía',
    description: null,
    weeklyHours: 4,
    weeklyHoursLab: null,
    gradeMode: 'NUMERIC',
    maxFinalExamAttempts: 3,
    status: 'ACTIVE',
    rejectionReason: null,
    evaluationSchemeId: null,
    periodType: 'QUARTERLY',
    gradePublicationCircuit: 'DIRECT',
    regularityValidityYears: null,
    lateExamAllowed: true,
    excludedFromGraduation: false,
    excludedFromAverage: false,
    freeExamAllowed: false,
    enrollmentDebtBlock: { mode: 'GENERAL', cap: null },
    finalDebtBlock: { mode: 'GENERAL', cap: null },
    ...extra,
  };
}

function mount(route) {
  return renderWithProviders(
    <Routes>
      <Route path="/administrativo/gestion-academica/nueva" element={<AdministrativoSubjectWizard />} />
      <Route path="/administrativo/gestion-academica/:id" element={<AdministrativoSubjectWizard />} />
      <Route path="/director/gestion-academica/nueva" element={<AdministrativoSubjectWizard />} />
    </Routes>,
    { route },
  );
}

async function goToTeachingStep(user) {
  await user.click(await screen.findByRole('button', { name: /Siguiente/ }));
  await user.click(await screen.findByRole('button', { name: /Siguiente/ }));
}

describe('AdministrativoSubjectWizard', () => {
  beforeEach(() => {
    toastMock.success.mockClear();
    toastMock.error.mockClear();
    server.use(
      http.post(`${API}/evaluation-schemes`, () => HttpResponse.json({ ...DEFAULT_CREATED_SCHEME, id: 50 }, { status: 201 })),
    );
    auth.roles = ['DIRECTOR'];
  });

  it('a new subject starts with a single regular final attempt', async () => {
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/nueva');

    await goToTeachingStep(user);

    expect(screen.getByLabelText(/^Intentos máximos de examen final/)).toHaveValue(1);
    expect(screen.getByText('Si lo dejás vacío, el final regular tiene un solo intento.')).toBeInTheDocument();
  });

  it('a director returns to the director subject bank', async () => {
    mount('/director/gestion-academica/nueva');

    expect(await screen.findByRole('link', { name: /Volver al banco de materias/ })).toHaveAttribute('href', '/director/gestion-academica');
  });

  it('shows the debt block options only with full billing', async () => {
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/nueva');
    await goToTeachingStep(user);

    expect(await screen.findByText('Bloqueo por deuda')).toBeInTheDocument();
  });

  it('hides the debt block options when billing is off', async () => {
    server.use(http.get(`${API}/me/modules`, () => HttpResponse.json({ billing: { mode: 'OFF' }, fiscalInvoicing: { enabled: false }, analytics: { enabled: false }, paymentMethods: [], billingNotifications: { enabled: false }, externalBilling: { enabled: false }, crm: { enabled: true }, chat: { enabled: true } })));
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/nueva');
    await goToTeachingStep(user);
    await screen.findByText('Intentos máximos de examen final');

    expect(screen.queryByText('Bloqueo por deuda')).toBeNull();
  });

  it('sends the debt block chosen for the final when saving', async () => {
    const puts = [];
    server.use(
      http.get(`${API}/subjects/5`, () => HttpResponse.json(subject())),
      http.put(`${API}/subjects/5`, async ({ request }) => {
        puts.push(await request.json());
        return HttpResponse.json(subject());
      }),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');
    await goToTeachingStep(user);

    await user.click((await screen.findAllByLabelText('Nunca bloquear'))[1]);
    await user.click(screen.getByRole('button', { name: /Guardar/ }));

    await waitFor(() => expect(puts).toHaveLength(1));
    expect(puts[0].finalDebtBlock).toEqual({ mode: 'NEVER' });
    expect(puts[0].enrollmentDebtBlock).toEqual({ mode: 'GENERAL' });
  });

  it('shows the debt block read only to non Direction staff and saves without it', async () => {
    auth.roles = ['ADMINISTRATIVO'];
    const puts = [];
    server.use(
      http.get(`${API}/subjects/5`, () => HttpResponse.json(subject({ finalDebtBlock: { mode: 'NEVER', cap: null } }))),
      http.put(`${API}/subjects/5`, async ({ request }) => {
        puts.push(await request.json());
        return HttpResponse.json(subject());
      }),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');
    await goToTeachingStep(user);

    expect(await screen.findByText(/Solo Dirección puede cambiarlo/)).toBeInTheDocument();
    expect(screen.getAllByRole('radio', { name: 'Nunca bloquear' })[1]).toBeDisabled();
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(puts).toHaveLength(1));
    expect(puts[0]).not.toHaveProperty('finalDebtBlock');
    expect(puts[0]).not.toHaveProperty('enrollmentDebtBlock');
  });

  it('keeps an active subject active after saving changes instead of offering to send it for approval', async () => {
    server.use(
      http.get(`${API}/subjects/5`, () => HttpResponse.json(subject())),
      http.put(`${API}/subjects/5`, () => HttpResponse.json(subject({ maxFinalExamAttempts: 4 }))),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');

    await goToTeachingStep(user);
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(await screen.findByText('Materia activa')).toBeInTheDocument();
    expect(screen.queryByText('Borrador guardado')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Enviar a aprobación/ })).not.toBeInTheDocument();
  });

  it('updates the draft it already saved when the user goes back and saves again', async () => {
    const posts = [];
    const puts = [];
    server.use(
      http.post(`${API}/subjects`, async ({ request }) => {
        posts.push(await request.json());
        return HttpResponse.json(subject({ id: 9, code: 'QGA', name: 'Química', status: 'DRAFT' }), { status: 201 });
      }),
      http.put(`${API}/subjects/9`, async ({ request }) => {
        const body = await request.json();
        puts.push(body);
        return HttpResponse.json(subject({ id: 9, code: body.code, name: body.name, status: 'DRAFT' }));
      }),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/nueva');

    await user.type(screen.getByPlaceholderText('MAT1'), 'QGA');
    await user.type(screen.getByPlaceholderText('Matemática I'), 'Química');
    await user.type(screen.getByPlaceholderText('3'), '4');
    await goToTeachingStep(user);
    await user.click(screen.getByRole('combobox'));
    await user.click(await screen.findByRole('option', { name: 'Numérica (1–10)' }));
    await user.click(screen.getByRole('button', { name: 'Cuatrimestral' }));
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));
    await screen.findByText('Borrador guardado');

    for (let i = 0; i < 3; i += 1) {
      await user.click(screen.getByRole('button', { name: /Anterior/ }));
    }
    const codeInput = screen.getByPlaceholderText('MAT1');
    await user.clear(codeInput);
    await user.type(codeInput, 'QHA');
    await goToTeachingStep(user);
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));

    await waitFor(() => expect(puts).toHaveLength(1));
    expect(posts).toHaveLength(1);
    expect(puts[0].code).toBe('QHA');
  });

  it('offers the subject grade rounding once the subject exists and the user holds the permission', async () => {
    const user = userEvent.setup();
    server.use(http.get(`${API}/subjects/5`, () => HttpResponse.json(subject())));
    mount('/administrativo/gestion-academica/5');

    await goToTeachingStep(user);

    expect(await screen.findByRole('heading', { name: 'Redondeo de notas' })).toBeInTheDocument();
    expect(await screen.findByRole('group', { name: 'Nota final de cursada' })).toBeInTheDocument();
  });

  it('hides the subject grade rounding from users without the permission', async () => {
    const user = userEvent.setup();
    server.use(
      http.get(`${API}/subjects/5`, () => HttpResponse.json(subject())),
      http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: [] })),
    );
    mount('/administrativo/gestion-academica/5');

    await goToTeachingStep(user);

    await screen.findByText('Evaluación');
    expect(screen.queryByRole('heading', { name: 'Redondeo de notas' })).not.toBeInTheDocument();
  });

  it('does not offer the grade rounding before the subject is saved', async () => {
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/nueva');

    await goToTeachingStep(user);

    await screen.findByText('Evaluación');
    expect(screen.queryByRole('heading', { name: 'Redondeo de notas' })).not.toBeInTheDocument();
  });

  it('locks the code of an approved subject because it can no longer change', async () => {
    server.use(http.get(`${API}/subjects/5`, () => HttpResponse.json(subject())));
    mount('/administrativo/gestion-academica/5');

    expect(await screen.findByDisplayValue('ANAT')).toBeDisabled();
  });

  it('shows the reason given by the director on a rejected subject', async () => {
    server.use(
      http.get(`${API}/subjects/5`, () =>
        HttpResponse.json(subject({ status: 'REJECTED', rejectionReason: 'Falta la bibliografía obligatoria' })),
      ),
    );
    mount('/administrativo/gestion-academica/5');

    expect(await screen.findByText('Falta la bibliografía obligatoria')).toBeInTheDocument();
    expect(screen.getByText(/Dirección rechazó esta materia/)).toBeInTheDocument();
  });

  it('explains a duplicate code or name instead of a generic error', async () => {
    server.use(
      http.post(`${API}/subjects`, () => HttpResponse.json(errorBody('SUBJECT_ALREADY_EXISTS'), { status: 409 })),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/nueva');

    await user.type(screen.getByPlaceholderText('MAT1'), 'S113');
    await user.type(screen.getByPlaceholderText('Matemática I'), 'Repetida');
    await user.type(screen.getByPlaceholderText('3'), '4');
    await goToTeachingStep(user);
    await user.click(screen.getByRole('combobox'));
    await user.click(await screen.findByRole('option', { name: 'Numérica (1–10)' }));
    await user.click(screen.getByRole('button', { name: 'Cuatrimestral' }));
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));

    await waitFor(() =>
      expect(toastMock.error).toHaveBeenCalledWith('Ya existe una materia con ese código o ese nombre.'),
    );
  });

  it('shows a not-found state and never creates a subject when the subject to edit does not exist', async () => {
    const posts = [];
    server.use(
      http.get(`${API}/subjects/99`, () => HttpResponse.json(errorBody('SUBJECT_NOT_FOUND'), { status: 404 })),
      http.post(`${API}/subjects`, async ({ request }) => {
        posts.push(await request.json());
        return HttpResponse.json(subject({ id: 10 }), { status: 201 });
      }),
    );
    mount('/administrativo/gestion-academica/99');

    expect(await screen.findByText('Esta materia no existe o ya no está disponible')).toBeInTheDocument();
    expect(screen.queryByPlaceholderText('MAT1')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Guardar/ })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Volver al banco de materias' })).toHaveAttribute(
      'href',
      '/administrativo/gestion-academica',
    );
    expect(posts).toHaveLength(0);
  });

  it('offers to retry on a server error and loads the subject once it answers', async () => {
    let calls = 0;
    server.use(
      http.get(`${API}/subjects/5`, () => {
        calls += 1;
        return calls === 1
          ? HttpResponse.json(errorBody('INTERNAL_ERROR', { retryable: true }), { status: 500 })
          : HttpResponse.json(subject());
      }),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');

    expect(await screen.findByText('No pudimos cargar la materia')).toBeInTheDocument();
    expect(screen.queryByPlaceholderText('MAT1')).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByDisplayValue('ANAT')).toBeInTheDocument();
  });

  it('shows a loading skeleton and no form while the subject is loading', async () => {
    server.use(http.get(`${API}/subjects/5`, async () => new Promise(() => {})));
    mount('/administrativo/gestion-academica/5');

    expect(await screen.findByRole('heading', { name: 'Editar materia' })).toBeInTheDocument();
    expect(screen.queryByPlaceholderText('MAT1')).not.toBeInTheDocument();
  });

  it('shows a pending subject as pending approval and blocks saving', async () => {
    server.use(http.get(`${API}/subjects/5`, () => HttpResponse.json(subject({ status: 'PENDING_APPROVAL' }))));
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');

    await goToTeachingStep(user);

    expect(screen.getByRole('button', { name: 'Guardar cambios' })).toBeDisabled();
  });

  it('shows an inactive subject with its code locked', async () => {
    server.use(http.get(`${API}/subjects/5`, () => HttpResponse.json(subject({ status: 'INACTIVE' }))));
    mount('/administrativo/gestion-academica/5');

    expect(await screen.findByDisplayValue('ANAT')).toBeDisabled();
  });

  it('associates each label with its field', async () => {
    mount('/administrativo/gestion-academica/nueva');

    expect(await screen.findByLabelText(/Código/)).toBe(screen.getByPlaceholderText('MAT1'));
    expect(screen.getByLabelText(/Nombre/)).toBe(screen.getByPlaceholderText('Matemática I'));
    expect(screen.getByLabelText(/Horas semanales teóricas/)).toBe(screen.getByPlaceholderText('3'));
  });
  it('explains why a pending subject cannot be edited and locks every field', async () => {
    server.use(http.get(`${API}/subjects/5`, () => HttpResponse.json(subject({ status: 'PENDING_APPROVAL' }))));
    mount('/administrativo/gestion-academica/5');

    expect(await screen.findByText(/Está en revisión de dirección/)).toBeInTheDocument();
    expect(screen.getByLabelText(/Nombre/)).toBeDisabled();
    expect(screen.getByLabelText(/Horas semanales teóricas/)).toBeDisabled();
  });

  it('shows an inactive subject as inactive, not as active, and reactivates it', async () => {
    let reactivated = 0;
    server.use(
      http.get(`${API}/subjects/5`, () => HttpResponse.json(subject({ status: 'INACTIVE' }))),
      http.post(`${API}/subjects/5/activate`, () => {
        reactivated += 1;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');
    await screen.findByDisplayValue('ANAT');

    await user.click(screen.getByRole('button', { name: /Aprobación/ }));

    expect(await screen.findByText('Materia inactiva')).toBeInTheDocument();
    expect(screen.queryByText('Materia activa')).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Reactivar' }));

    await waitFor(() => expect(reactivated).toBe(1));
    expect(await screen.findByText('Materia activa')).toBeInTheDocument();
  });

  it('asks for confirmation before deactivating an active subject', async () => {
    let deactivated = 0;
    server.use(
      http.get(`${API}/subjects/5`, () => HttpResponse.json(subject())),
      http.post(`${API}/subjects/5/deactivate`, () => {
        deactivated += 1;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');
    await screen.findByDisplayValue('ANAT');
    await user.click(screen.getByRole('button', { name: /Aprobación/ }));

    await user.click(await screen.findByRole('button', { name: 'Dar de baja' }));
    expect(deactivated).toBe(0);
    await user.click(within(await screen.findByRole('alertdialog')).getByRole('button', { name: 'Dar de baja' }));

    await waitFor(() => expect(deactivated).toBe(1));
    expect(await screen.findByText('Materia inactiva')).toBeInTheDocument();
  });

  it('lists what is missing when the subject cannot be saved yet', async () => {
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/nueva');

    await goToTeachingStep(user);

    expect(screen.getByRole('button', { name: 'Guardar borrador' })).toBeDisabled();
    expect(
      screen.getByText('Para continuar falta completar: el código, el nombre, las horas semanales (teóricas o prácticas), la modalidad de calificación, el tipo de materia.'),
    ).toBeInTheDocument();
  });

  const PROMOTIONAL_SCHEME = {
    id: 3,
    name: '2 parciales promocional',
    examCountExpected: 2,
    tpCountExpected: 0,
    hasFinal: true,
    minRegularGrade: 4,
    minApprovalGrade: 6,
    promotionMinGrade: 7,
    recoveryQuota: 1,
    aggregationMethod: 'SIMPLE_AVERAGE',
    finalWeight: 0,
    notes: '',
    inUse: true,
  };

  async function fillNewSubject(user) {
    await user.type(screen.getByPlaceholderText('MAT1'), 'QGA');
    await user.type(screen.getByPlaceholderText('Matemática I'), 'Química');
    await user.type(screen.getByPlaceholderText('3'), '4');
    await goToTeachingStep(user);
    await user.click(screen.getByLabelText(/Modalidad de calificación/));
    await user.click(await screen.findByRole('option', { name: 'Numérica (1–10)' }));
    await user.click(screen.getByRole('button', { name: 'Bimestral' }));
  }

  it('reusesTheIdenticalSchemeAndSendsItWithThePeriodType', async () => {
    const posts = [];
    const createdSchemes = [];
    server.use(
      http.get(`${API}/evaluation-schemes`, () => HttpResponse.json([PROMOTIONAL_SCHEME])),
      http.post(`${API}/evaluation-schemes`, async ({ request }) => {
        createdSchemes.push(await request.json());
        return HttpResponse.json({ ...PROMOTIONAL_SCHEME, id: 99 }, { status: 201 });
      }),
      http.post(`${API}/subjects`, async ({ request }) => {
        posts.push(await request.json());
        return HttpResponse.json(subject({ id: 9, status: 'DRAFT', evaluationSchemeId: 3, periodType: 'BIMONTHLY' }), { status: 201 });
      }),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/nueva');

    await fillNewSubject(user);
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));

    await waitFor(() => expect(posts).toHaveLength(1));
    expect(createdSchemes).toHaveLength(0);
    expect(posts[0]).toMatchObject({ evaluationSchemeId: 3, periodType: 'BIMONTHLY' });
  });

  it('createsANewSchemeWhenNoneMatchesTheFields', async () => {
    const posts = [];
    const createdSchemes = [];
    server.use(
      http.get(`${API}/evaluation-schemes`, () => HttpResponse.json([PROMOTIONAL_SCHEME])),
      http.post(`${API}/evaluation-schemes`, async ({ request }) => {
        createdSchemes.push(await request.json());
        return HttpResponse.json({ ...PROMOTIONAL_SCHEME, id: 99 }, { status: 201 });
      }),
      http.post(`${API}/subjects`, async ({ request }) => {
        posts.push(await request.json());
        return HttpResponse.json(subject({ id: 9, status: 'DRAFT', evaluationSchemeId: 99 }), { status: 201 });
      }),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/nueva');

    await fillNewSubject(user);
    await user.click(screen.getByRole('button', { name: 'Sin final' }));
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));

    await waitFor(() => expect(posts).toHaveLength(1));
    expect(createdSchemes).toHaveLength(1);
    expect(createdSchemes[0]).toMatchObject({ hasFinal: false, promotionMinGrade: null });
    expect(posts[0].evaluationSchemeId).toBe(99);
  });

  it('autofillsTheFieldsFromAnExistingScheme', async () => {
    server.use(http.get(`${API}/evaluation-schemes`, () => HttpResponse.json([PROMOTIONAL_SCHEME])));
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/nueva');

    await user.type(screen.getByPlaceholderText('MAT1'), 'QGA');
    await goToTeachingStep(user);
    await user.click(await screen.findByLabelText('Partir de un esquema existente (opcional)'));
    await user.click(await screen.findByRole('option', { name: '2 parciales promocional' }));

    expect(screen.getByLabelText('Nota mínima de parcial para promocionar')).toHaveValue(7);
  });

  it('showsAMessageWhenTheSchemeIsLockedByLoadedGrades', async () => {
    server.use(
      http.get(`${API}/subjects/5`, () => HttpResponse.json(subject())),
      http.put(`${API}/subjects/5`, () => HttpResponse.json(errorBody('SUBJECT_EVALUATION_SCHEME_LOCKED'), { status: 409 })),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');

    await goToTeachingStep(user);
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() =>
      expect(toastMock.error).toHaveBeenCalledWith('No se puede cambiar la evaluación: ya hay comisiones con notas cargadas.'),
    );
  });

  it('shows the three subject options switched off for a subject that has none', async () => {
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/nueva');
    await goToTeachingStep(user);

    expect(await screen.findByRole('switch', { name: 'No cuenta para egresar' })).toHaveAttribute('aria-checked', 'false');
    expect(screen.getByRole('switch', { name: 'Fuera del promedio' })).toHaveAttribute('aria-checked', 'false');
    expect(screen.getByRole('switch', { name: 'Se puede rendir libre' })).toHaveAttribute('aria-checked', 'false');
  });

  it('shows the options as they are stored in the subject', async () => {
    server.use(
      http.get(`${API}/subjects/5`, () =>
        HttpResponse.json(subject({ excludedFromGraduation: true, excludedFromAverage: true, freeExamAllowed: false })),
      ),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');
    await goToTeachingStep(user);

    expect(await screen.findByRole('switch', { name: 'No cuenta para egresar' })).toHaveAttribute('aria-checked', 'true');
    expect(screen.getByRole('switch', { name: 'Fuera del promedio' })).toHaveAttribute('aria-checked', 'true');
    expect(screen.getByRole('switch', { name: 'Se puede rendir libre' })).toHaveAttribute('aria-checked', 'false');
  });

  it('sends the three subject options when saving', async () => {
    const puts = [];
    server.use(
      http.get(`${API}/subjects/5`, () => HttpResponse.json(subject())),
      http.put(`${API}/subjects/5`, async ({ request }) => {
        puts.push(await request.json());
        return HttpResponse.json(subject());
      }),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');
    await goToTeachingStep(user);

    await user.click(await screen.findByRole('switch', { name: 'No cuenta para egresar' }));
    await user.click(screen.getByRole('switch', { name: 'Fuera del promedio' }));
    await user.click(screen.getByRole('switch', { name: 'Se puede rendir libre' }));
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    await waitFor(() => expect(puts).toHaveLength(1));
    expect(puts[0]).toMatchObject({ excludedFromGraduation: true, excludedFromAverage: true, freeExamAllowed: true });
  });

  it('does not preview the graduation impact when only the average option changes', async () => {
    const impactQueries = [];
    server.use(
      http.get(`${API}/subjects/5`, () => HttpResponse.json(subject())),
      http.get(`${API}/subjects/5/graduation-impact`, ({ request }) => {
        impactQueries.push(new URL(request.url).searchParams.get('excludedFromGraduation'));
        return HttpResponse.json({ subjectId: 5, excludedFromGraduation: true, affectedCount: 0, affected: [] });
      }),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');
    await goToTeachingStep(user);

    await user.click(await screen.findByRole('switch', { name: 'Fuera del promedio' }));

    expect(await screen.findByRole('switch', { name: 'Fuera del promedio' })).toHaveAttribute('aria-checked', 'true');
    expect(impactQueries).toEqual([]);
    expect(screen.queryByText('Los créditos requeridos del plan no se ajustan solos')).toBeNull();
  });

  it('previews the students whose graduation status changes when the subject stops counting for graduation', async () => {
    const impactQueries = [];
    server.use(
      http.get(`${API}/subjects/5`, () => HttpResponse.json(subject())),
      http.get(`${API}/subjects/5/graduation-impact`, ({ request }) => {
        impactQueries.push(new URL(request.url).searchParams.get('excludedFromGraduation'));
        return HttpResponse.json({
          subjectId: 5,
          excludedFromGraduation: true,
          affectedCount: 2,
          affected: [
            { programEnrollmentId: 1, studentName: 'Valeria Domínguez', subjectApproved: true, eligibleToCompleteNow: false, eligibleToCompleteAfter: true },
            { programEnrollmentId: 2, studentName: 'Lucía Benítez', subjectApproved: false, eligibleToCompleteNow: true, eligibleToCompleteAfter: true },
          ],
        });
      }),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');
    await goToTeachingStep(user);

    await user.click(await screen.findByRole('switch', { name: 'No cuenta para egresar' }));

    expect(await screen.findByText('Valeria Domínguez')).toBeInTheDocument();
    expect(screen.getByText('Lucía Benítez')).toBeInTheDocument();
    expect(screen.getByText('2 matrículas cambian')).toBeInTheDocument();
    expect(screen.getByText('Los créditos requeridos del plan no se ajustan solos')).toBeInTheDocument();
    expect(impactQueries).toEqual(['true']);
  });

  it('says that no enrollment changes when the subject stops counting for graduation and nobody is affected', async () => {
    server.use(http.get(`${API}/subjects/5`, () => HttpResponse.json(subject())));
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/5');
    await goToTeachingStep(user);

    await user.click(await screen.findByRole('switch', { name: 'No cuenta para egresar' }));

    expect(await screen.findByText('Ninguna matrícula cambia de estado con esta opción.')).toBeInTheDocument();
  });

  it('does not preview the graduation impact before the subject is saved', async () => {
    const impactQueries = [];
    server.use(
      http.get(`${API}/subjects/9/graduation-impact`, ({ request }) => {
        impactQueries.push(new URL(request.url).searchParams.get('excludedFromGraduation'));
        return HttpResponse.json({ subjectId: 9, excludedFromGraduation: true, affectedCount: 0, affected: [] });
      }),
    );
    const user = userEvent.setup();
    mount('/administrativo/gestion-academica/nueva');
    await user.type(screen.getByPlaceholderText('MAT1'), 'QGA');
    await user.type(screen.getByPlaceholderText('Matemática I'), 'Química');
    await user.type(screen.getByPlaceholderText('3'), '4');
    await goToTeachingStep(user);
    await user.click(await screen.findByRole('switch', { name: 'No cuenta para egresar' }));

    expect(screen.queryByText('Los créditos requeridos del plan no se ajustan solos')).toBeNull();
    expect(impactQueries).toEqual([]);
  });
});
