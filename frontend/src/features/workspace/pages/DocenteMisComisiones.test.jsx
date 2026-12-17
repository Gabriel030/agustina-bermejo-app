import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import { useLocation } from 'react-router-dom';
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

function progress(sectionId, overrides = {}) {
  return {
    kind: 'PROGRAM', sectionId, unpublishedGradeCount: 0, unpublishedAssessmentName: null,
    lastUntakenClassDate: null, result: null, ...overrides,
  };
}

function serve(sections, configs = [], progressList = []) {
  server.use(
    http.get(`${API}/me/teaching-sections/progress`, () => HttpResponse.json(progressList)),
    http.get(`${API}/me/teaching-sections`, () => HttpResponse.json(sections)),
    http.get(`${API}/me/section-evaluation-configs`, () => HttpResponse.json(configs)),
  );
}

function LocationProbe() {
  return <output data-testid="location">{useLocation().pathname}</output>;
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

  it('showsTheCurrentAndHistoryTabsAsACompactLineStrip', async () => {
    serve([section(1, 'Pedagogía')], [config(1, 'APPROVED')]);

    renderWithProviders(<DocenteMisComisiones />);

    expect(await screen.findByRole('tablist')).toHaveAttribute('data-variant', 'line');
    expect(screen.getByRole('tab', { name: /En curso/ })).not.toHaveClass('flex-1');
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

  it('showsTheRangeFooterAndAChevronOnEveryClickableRow', async () => {
    serve(Array.from({ length: 11 }, (_, index) => section(index + 1, `Materia ${String(index + 1).padStart(2, '0')}`)));

    const { container } = renderWithProviders(<DocenteMisComisiones />);

    await screen.findByRole('link', { name: 'Materia 01 · Comisión A' });
    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 1–10 de 11');
    expect(container.querySelectorAll('tbody tr svg.lucide-chevron-right')).toHaveLength(10);
  });

  it('opensTheSectionWhenTheRowIsClicked', async () => {
    serve([section(1, 'Pedagogía')]);
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime });

    renderWithProviders(
      <>
        <DocenteMisComisiones />
        <LocationProbe />
      </>,
    );

    const row = (await screen.findByRole('link', { name: 'Pedagogía · Comisión A' })).closest('tr');
    await user.click(within(row).getByText('Lun 18:00 · Aula 3'));

    expect(screen.getByTestId('location')).toHaveTextContent('/docente/mis-comisiones/1');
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

    expect(await screen.findByRole('button', { name: 'Requieren atención 2' })).toBeInTheDocument();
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

  it('filtersTheCurrentSectionsWithTheAttentionSegments', async () => {
    const user = userEvent.setup();
    serve([section(1, 'Al día'), section(2, 'Rechazada')], [config(2, 'REJECTED', { rejectionReason: 'Falta una fecha' })]);

    renderWithProviders(<DocenteMisComisiones />);

    expect(await screen.findByRole('button', { name: 'Todas 2' })).toHaveAttribute('aria-pressed', 'true');
    await user.click(screen.getByRole('button', { name: 'Requieren atención 1' }));
    expect(screen.getAllByRole('link', { name: / · Comisión A$/ }).map((link) => link.textContent)).toEqual(['Rechazada · Comisión A']);
    await user.click(screen.getByRole('button', { name: 'Al día 1' }));
    expect(screen.getAllByRole('link', { name: / · Comisión A$/ }).map((link) => link.textContent)).toEqual(['Al día · Comisión A']);
  });

  it('showsTheSubtitleWithTheCurrentYear', async () => {
    serve([section(1, 'Materia')]);
    renderWithProviders(<DocenteMisComisiones />);
    expect(await screen.findByText('Tus comisiones del ciclo 2026. Entrá a una para pasar lista o cargar notas.')).toBeInTheDocument();
  });

  it('showsUnpublishedGradesWithTheirActionAndCountsThemAsAttention', async () => {
    serve(
      [section(1, 'Con notas'), section(2, 'Al día')],
      [],
      [progress(1, { unpublishedGradeCount: 22, unpublishedAssessmentName: '1er parcial' })],
    );

    renderWithProviders(<DocenteMisComisiones />);

    expect(await screen.findByRole('button', { name: 'Requieren atención 1' })).toBeInTheDocument();
    const row = screen.getByRole('link', { name: 'Con notas · Comisión A' }).closest('tr');
    expect(row).toHaveTextContent('Notas sin publicar');
    expect(row).toHaveTextContent('1er parcial · 22 notas');
    expect(within(row).getByRole('link', { name: 'Publicar' })).toHaveAttribute('href', '/docente/mis-comisiones/1?tab=notas');
  });

  it('linksCourseGradesToTheCourseDetailNotesTab', async () => {
    serve(
      [section(5, 'Curso', { type: 'COURSE' })],
      [],
      [progress(5, { kind: 'COURSE', unpublishedGradeCount: 1, unpublishedAssessmentName: 'TP 2' })],
    );

    renderWithProviders(<DocenteMisComisiones />);

    const row = (await screen.findByRole('link', { name: 'Curso · Comisión A' })).closest('tr');
    expect(row).toHaveTextContent('TP 2 · 1 nota');
    expect(within(row).getByRole('link', { name: 'Publicar' })).toHaveAttribute('href', '/docente/mis-comisiones/5?type=COURSE&tab=notas');
  });

  it('showsUntakenAttendanceWithLinkToTakeIt', async () => {
    serve(
      [section(3, 'Sin asistencia', { type: 'COURSE' })],
      [],
      [progress(3, { kind: 'COURSE', lastUntakenClassDate: '2026-10-01' })],
    );

    renderWithProviders(<DocenteMisComisiones />);

    const row = (await screen.findByRole('link', { name: 'Sin asistencia · Comisión A' })).closest('tr');
    expect(row).toHaveTextContent('Asistencia sin tomar');
    expect(row).toHaveTextContent('Clase del 01/10');
    expect(within(row).getByRole('link', { name: 'Tomar' })).toHaveAttribute('href', '/docente/tomar-asistencia?seccion=COURSE-3');
  });

  it('ordersPendingsByPriorityAndKeepsLateAndRejectedAboveProgress', async () => {
    serve(
      [section(1, 'Asistencia'), section(2, 'Notas'), section(3, 'Rechazada'), section(4, 'Sin enviar'), section(5, 'Al día')],
      [config(3, 'REJECTED', { rejectionReason: 'Falta una fecha' }), config(4, 'DRAFT')],
      [
        progress(1, { lastUntakenClassDate: '2026-10-01' }),
        progress(2, { unpublishedGradeCount: 3, unpublishedAssessmentName: 'TP 1', lastUntakenClassDate: '2026-10-01' }),
        progress(3, { unpublishedGradeCount: 9, unpublishedAssessmentName: 'TP 1' }),
      ],
    );

    renderWithProviders(<DocenteMisComisiones />);

    expect(await screen.findByRole('button', { name: 'Requieren atención 4' })).toBeInTheDocument();
    const links = screen.getAllByRole('link', { name: / · Comisión A$/ });
    expect(links.map((link) => link.textContent)).toEqual([
      'Rechazada · Comisión A',
      'Notas · Comisión A',
      'Asistencia · Comisión A',
      'Sin enviar · Comisión A',
      'Al día · Comisión A',
    ]);
    expect(links[0].closest('tr')).toHaveTextContent('Rechazada');
    expect(links[1].closest('tr')).toHaveTextContent('Notas sin publicar');
  });

  it('showsTheResultOfClosedSectionsInTheHistory', async () => {
    const user = userEvent.setup();
    serve(
      [section(1, 'Con acta', OLD_TERM), section(2, 'Sin acta', OLD_TERM), section(3, 'Uno solo', OLD_TERM)],
      [],
      [
        progress(1, { result: { approved: 21, toFinal: 5, free: 2 } }),
        progress(3, { result: { approved: 1, toFinal: 0, free: 1 } }),
      ],
    );

    renderWithProviders(<DocenteMisComisiones />);

    await user.click(await screen.findByRole('tab', { name: /Historial/ }));

    expect(screen.getByRole('columnheader', { name: /Resultado/ })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Con acta · Comisión A' }).closest('tr')).toHaveTextContent('21 aprobados · 5 a final · 2 libres');
    expect(screen.getByRole('link', { name: 'Sin acta · Comisión A' }).closest('tr')).toHaveTextContent('Sin resultado');
    expect(screen.getByRole('link', { name: 'Uno solo · Comisión A' }).closest('tr')).toHaveTextContent('1 aprobado · 0 a final · 1 libre');
  });

  it('degradesWithoutProgressWhenTheProgressEndpointFails', async () => {
    const user = userEvent.setup();
    serve([section(1, 'Vigente'), section(2, 'Terminada', OLD_TERM)], [config(1, 'APPROVED')]);
    server.use(http.get(`${API}/me/teaching-sections/progress`, () => new HttpResponse(null, { status: 500 })));

    renderWithProviders(<DocenteMisComisiones />);

    const row = (await screen.findByRole('link', { name: 'Vigente · Comisión A' }, { timeout: 5000 })).closest('tr');
    expect(row).toHaveTextContent('Al día');
    expect(screen.queryByText('No pudimos cargar tus comisiones')).not.toBeInTheDocument();
    await user.click(screen.getByRole('tab', { name: /Historial/ }));
    expect(screen.getByRole('link', { name: 'Terminada · Comisión A' }).closest('tr')).not.toHaveTextContent('Sin resultado');
  });
});
