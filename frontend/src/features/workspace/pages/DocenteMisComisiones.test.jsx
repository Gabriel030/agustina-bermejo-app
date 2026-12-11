import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { DocenteMisComisiones } from './DocenteMisComisiones';

const API = 'http://localhost:8080';

const CURRENT_TERM = { termStartDate: '2026-03-02T00:00:00', termEndDate: '2026-12-11T00:00:00' };
const OLD_TERM = { termStartDate: '2024-03-04T00:00:00', termEndDate: '2024-12-13T00:00:00' };

function section(id, subjectName, overrides = {}) {
  return {
    id, type: 'PROGRAM', subjectName, sectionName: 'Comisión A', code: `DM0${id}-2026A-01`,
    instructorRole: 'LEAD', offeringName: 'Gestión Cultural', studentCount: 20, repeatingStudentCount: 0,
    slots: [{ dayOfWeek: 'MONDAY', startTime: '18:00:00', endTime: '20:00:00', classroomName: 'Aula 3' }],
    closed: false, ...CURRENT_TERM, ...overrides,
  };
}

function config(id, status, extra = {}) {
  return { id, subjectSectionId: id, subjectName: `Materia ${id}`, sectionName: 'Comisión A', status, instructors: [], courseSectionId: null, sectionKind: 'PROGRAM', ...CURRENT_TERM, ...extra };
}

function serve(sections, configs = []) {
  server.use(
    http.get(`${API}/me/teaching-sections`, () => HttpResponse.json(sections)),
    http.get(`${API}/me/section-evaluation-configs`, () => HttpResponse.json(configs)),
  );
}

describe('DocenteMisComisiones', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 9, 3, 10, 0));
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('showsCodeRoleScheduleAndStudentsForEachCurrentSection', async () => {
    serve([section(1, 'Pedagogía', { repeatingStudentCount: 2 })], [config(1, 'APPROVED', { exam1Date: '2026-10-14' })]);

    renderWithProviders(<DocenteMisComisiones />);

    const row = (await screen.findByRole('link', { name: 'Pedagogía · Comisión A' })).closest('tr');
    expect(row).toHaveTextContent('DM01-2026A-01 · Titular');
    expect(row).toHaveTextContent('Lun 18:00 · Aula 3');
    expect(row).toHaveTextContent('Próximo: 1er parcial · 14/10');
    expect(row).toHaveTextContent('2 recursan');
    expect(row).toHaveTextContent('Al día');
  });

  it('separatesPastAndClosedSectionsIntoHistory', async () => {
    const user = userEvent.setup();
    serve([
      section(1, 'Vigente'),
      section(2, 'Terminada', OLD_TERM),
      section(3, 'Cerrada antes', { closed: true }),
    ]);

    renderWithProviders(<DocenteMisComisiones />);

    expect(await screen.findByRole('link', { name: 'Vigente · Comisión A' })).toBeInTheDocument();
    expect(screen.queryByText(/Terminada/)).not.toBeInTheDocument();
    await user.click(screen.getByRole('tab', { name: /Historial/ }));

    const ended = screen.getByRole('link', { name: 'Terminada · Comisión A' }).closest('tr');
    expect(ended).toHaveTextContent('Sin cerrar');
    expect(ended).toHaveTextContent('Anual 2024');
    expect(screen.getByRole('link', { name: 'Cerrada antes · Comisión A' }).closest('tr')).toHaveTextContent('Cerrada');
    expect(screen.queryByRole('link', { name: 'Vigente · Comisión A' })).not.toBeInTheDocument();
  });

  it('searchesBySubjectOrSectionCode', async () => {
    const user = userEvent.setup();
    serve([section(1, 'Pedagogía'), section(2, 'Didáctica')]);

    renderWithProviders(<DocenteMisComisiones />);

    await user.type(await screen.findByRole('searchbox'), 'dm02');

    expect(screen.getByRole('link', { name: 'Didáctica · Comisión A' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Pedagogía · Comisión A' })).not.toBeInTheDocument();
  });

  it('paginatesTheInboxInPagesOfTen', async () => {
    serve(Array.from({ length: 11 }, (_, index) => section(index + 1, `Materia ${String(index + 1).padStart(2, '0')}`)));

    renderWithProviders(<DocenteMisComisiones />);

    expect(await screen.findByRole('link', { name: 'Materia 01 · Comisión A' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Materia 11 · Comisión A' })).not.toBeInTheDocument();
  });

  it('listsSectionsNeedingAttentionFirstWithTheirAction', async () => {
    serve(
      [section(1, 'Al día'), section(2, 'Rechazada'), section(3, 'Vencida')],
      [
        config(2, 'REJECTED', { rejectionReason: 'Falta una fecha' }),
        config(3, 'DRAFT', { evaluationConfigDeadline: '2026-09-01' }),
      ],
    );

    renderWithProviders(<DocenteMisComisiones />);

    expect(await screen.findByText('2 requieren tu atención')).toBeInTheDocument();
    const links = screen.getAllByRole('link', { name: / · Comisión A$/ });
    expect(links.map((link) => link.textContent)).toEqual([
      'Vencida · Comisión A',
      'Rechazada · Comisión A',
      'Al día · Comisión A',
    ]);
    const overdue = links[0].closest('tr');
    expect(overdue).toHaveTextContent('Venció el 01/09');
    expect(within(overdue).getByRole('link', { name: 'Enviar evaluación' })).toHaveAttribute('href', '/docente/mis-comisiones/3');
  });

  it('showsAnErrorInsteadOfTheEmptyStateWhenTheApiFails', async () => {
    server.use(
      http.get(`${API}/me/section-evaluation-configs`, () => new HttpResponse(null, { status: 500 })),
      http.get(`${API}/me/teaching-sections`, () => HttpResponse.json([])),
    );

    renderWithProviders(<DocenteMisComisiones />);

    expect(await screen.findByText('No pudimos cargar tus comisiones', {}, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });

  it('explainsMissingPermissionWithoutOfferingRetry', async () => {
    server.use(
      http.get(`${API}/me/section-evaluation-configs`, () => HttpResponse.json([])),
      http.get(`${API}/me/teaching-sections`, () => new HttpResponse(null, { status: 403 })),
    );

    renderWithProviders(<DocenteMisComisiones />);

    expect(await screen.findByText('No tenés permiso para ver esta pantalla', {}, { timeout: 5000 })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Reintentar' })).not.toBeInTheDocument();
  });

  it('explainsWhenSectionsAppearIfThereAreNone', async () => {
    serve([]);

    renderWithProviders(<DocenteMisComisiones />);

    expect(await screen.findByText('Todavía no tenés comisiones para mostrar')).toBeInTheDocument();
  });
});
