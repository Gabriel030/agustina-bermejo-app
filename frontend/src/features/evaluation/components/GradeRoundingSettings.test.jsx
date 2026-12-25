import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { gradeRoundingOverviewFixture, gradeRoundingSettingFixture } from '@/test/mocks/gradeRoundingHandlers';
import { GradeRoundingSettings } from './GradeRoundingSettings';

const API = 'http://localhost:8080';

const toast = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn() }));
vi.mock('@/components/ui/toast-store', async (importOriginal) => ({ ...(await importOriginal()), toast }));

function mockOverview(inForce = {}, settings = [], path = '/grade-rounding/institute') {
  const base = gradeRoundingOverviewFixture();
  server.use(http.get(`${API}${path}`, () => HttpResponse.json({ inForce: { ...base.inForce, ...inForce }, settings })));
}

function mockPermissions(codes) {
  server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes })));
}

function chip(group, name, options = {}) {
  return within(screen.getByRole('group', { name: group })).getByRole('button', { name, ...options });
}

async function openSettings(props = {}) {
  const user = userEvent.setup();
  renderWithProviders(<GradeRoundingSettings {...props} />);
  await screen.findByRole('group', { name: 'Nota final de cursada' });
  return user;
}

describe('GradeRoundingSettings', () => {
  beforeEach(() => {
    toast.success.mockClear();
  });

  it('given the request is in flight, then it shows a loading status', async () => {
    server.use(http.get(`${API}/grade-rounding/institute`, () => new Promise(() => {})));
    renderWithProviders(<GradeRoundingSettings />);

    expect(await screen.findByRole('status', { name: 'Cargando redondeo de notas' })).toBeInTheDocument();
  });

  it('given the request fails, then it offers a retry that loads the settings', async () => {
    let calls = 0;
    server.use(
      http.get(`${API}/grade-rounding/institute`, () => {
        calls += 1;
        return calls === 1 ? HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 }) : HttpResponse.json(gradeRoundingOverviewFixture());
      }),
    );
    const user = userEvent.setup();
    renderWithProviders(<GradeRoundingSettings />);

    await user.click(await screen.findByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByRole('group', { name: 'Nota final de cursada' })).toBeInTheDocument();
  });

  it('given a user without the permission, then it explains the read only state and never asks the server', async () => {
    mockPermissions(['evaluation.manage_exam_boards']);
    let requested = false;
    server.use(http.get(`${API}/grade-rounding/institute`, () => { requested = true; return HttpResponse.json(gradeRoundingOverviewFixture()); }));
    renderWithProviders(<GradeRoundingSettings />);

    expect(await screen.findByText(/hace falta el permiso de configuración de redondeo/)).toBeInTheDocument();
    expect(requested).toBe(false);
  });

  it('given a user without the permission and hidden mode, then it renders nothing', async () => {
    mockPermissions([]);
    const { container } = renderWithProviders(<GradeRoundingSettings hideWithoutPermission />);

    await waitFor(() => expect(container).toBeEmptyDOMElement());
  });

  it.each([
    ['DEFAULT', 'Sin configurar'],
    ['INSTITUTE', 'Del instituto'],
    ['SUBJECT', 'Propio de la materia'],
  ])('given the source %s, then it shows %s with the cycle in force', async (source, label) => {
    mockOverview({ source, year: 2026, courseworkMode: 'HALF_POINT' });
    await openSettings();

    expect(screen.getByText(label)).toBeInTheDocument();
    expect(screen.getByText('Rige en el ciclo lectivo 2026')).toBeInTheDocument();
    expect(chip('Nota final de cursada', 'A 0,50', { pressed: true })).toBeInTheDocument();
  });

  it('given a new coursework mode, then the example updates and the changes bar enables', async () => {
    mockOverview();
    const user = await openSettings();
    expect(screen.getByText('Sin cambios en el redondeo')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Revisar y aplicar' })).toBeDisabled();

    await user.click(chip('Nota final de cursada', 'Al entero más cercano'));

    expect(screen.getByText('1 cambio en el redondeo')).toBeInTheDocument();
    expect(screen.getByText(/Con este redondeo, 6,40 se guarda como/)).toHaveTextContent('6,40 se guarda como 6 y 6,75 como 7');
    expect(screen.getByRole('button', { name: 'Revisar y aplicar' })).toBeEnabled();
  });

  it('given a rounding final mode, then the decimals selector is hidden', async () => {
    mockOverview({ finalMode: 'NONE', finalDecimals: 1 });
    const user = await openSettings();
    expect(screen.getByLabelText('Decimales del examen final')).toHaveValue('1');

    await user.click(chip('Nota del examen final', 'Al entero más cercano'));

    expect(screen.queryByLabelText('Decimales del examen final')).not.toBeInTheDocument();
  });

  it('given a change, then it reviews Hoy and Nuevo and sends the chosen year and modes when applying', async () => {
    mockOverview();
    const sent = [];
    server.use(
      http.put(`${API}/grade-rounding/institute/:year`, async ({ request, params }) => {
        sent.push({ year: params.year, body: await request.json() });
        return HttpResponse.json(gradeRoundingSettingFixture());
      }),
    );
    const user = await openSettings();

    await user.click(chip('Nota final de cursada', 'Al entero más cercano'));
    await user.selectOptions(screen.getByLabelText('Rige desde'), '2027');
    await user.click(screen.getByRole('button', { name: 'Revisar y aplicar' }));

    const row = screen.getByRole('group', { name: 'Redondeo de la cursada' });
    expect(row).toHaveTextContent('Sin redondeo, 2 decimales');
    expect(row).toHaveTextContent('Al entero más cercano');
    expect(row).toHaveTextContent('6,40 se guarda como 6');
    expect(within(screen.getByRole('group', { name: 'Rige desde' })).getByText('Ciclo lectivo 2027')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Aplicar cambio' }));

    await waitFor(() => expect(toast.success).toHaveBeenCalledWith('Redondeo de notas guardado.'));
    expect(sent).toEqual([{ year: '2027', body: { courseworkMode: 'NEAREST_INTEGER', finalMode: 'NONE', finalDecimals: 2 } }]);
    expect(await screen.findByText('Sin cambios en el redondeo')).toBeInTheDocument();
  });

  it('given the review, when going back, then the edits are kept and nothing is sent', async () => {
    mockOverview();
    const user = await openSettings();

    await user.click(chip('Nota final de cursada', 'Al entero superior'));
    await user.click(screen.getByRole('button', { name: 'Revisar y aplicar' }));
    await user.click(screen.getByRole('button', { name: 'Volver' }));

    expect(chip('Nota final de cursada', 'Al entero superior', { pressed: true })).toBeInTheDocument();
  });

  it('given a past year rejected by the server, then it shows the message and keeps the changes', async () => {
    mockOverview();
    server.use(http.put(`${API}/grade-rounding/institute/:year`, () => HttpResponse.json(errorBody('GRADE_ROUNDING_YEAR_IN_THE_PAST'), { status: 400 })));
    const user = await openSettings();

    await user.click(chip('Nota final de cursada', 'Al entero superior'));
    await user.click(screen.getByRole('button', { name: 'Revisar y aplicar' }));
    await user.click(screen.getByRole('button', { name: 'Aplicar cambio' }));

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Ese ciclo lectivo ya pasó');
    expect(alert).toHaveTextContent('Tus cambios siguen acá.');
    expect(toast.success).not.toHaveBeenCalled();
    expect(screen.getByRole('button', { name: 'Aplicar cambio' })).toBeEnabled();
  });

  it('given a subject scope, then it reads and writes the subject endpoints', async () => {
    mockOverview({ source: 'INSTITUTE' }, [], '/subjects/5/grade-rounding');
    const sent = [];
    server.use(
      http.put(`${API}/subjects/5/grade-rounding/:year`, async ({ request, params }) => {
        sent.push({ year: params.year, body: await request.json() });
        return HttpResponse.json(gradeRoundingSettingFixture());
      }),
    );
    const user = await openSettings({ subjectId: 5 });

    await user.click(chip('Nota final de cursada', 'A 0,50'));
    await user.click(screen.getByRole('button', { name: 'Revisar y aplicar' }));
    await user.click(screen.getByRole('button', { name: 'Aplicar cambio' }));

    await waitFor(() => expect(sent).toHaveLength(1));
    expect(sent[0]).toEqual({ year: '2026', body: { courseworkMode: 'HALF_POINT', finalMode: 'NONE', finalDecimals: 2 } });
  });

  it('given a setting scheduled for a later cycle, then it lists it', async () => {
    mockOverview({}, [gradeRoundingSettingFixture({ effectiveFromYear: 2027, courseworkMode: 'NEAREST_INTEGER', finalMode: 'HALF_POINT' })]);
    await openSettings();

    const list = screen.getByRole('list', { name: 'Cambios programados' });
    expect(list).toHaveTextContent('Desde 2027');
    expect(list).toHaveTextContent('Cursada: al entero más cercano · Final: a 0,50');
  });
});
