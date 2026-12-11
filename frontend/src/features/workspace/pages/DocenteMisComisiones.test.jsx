import { afterEach, describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { Route, Routes, useLocation } from 'react-router-dom';
import { server } from '@/test/mocks/server';
import { axe } from '@/test/axe';
import { renderWithProviders } from '@/test/renderWithProviders';
import {
  currentSectionRow,
  currentSectionsPath,
  historySectionRow,
  mockTeacherSections,
  teacherSectionsPage,
  teacherSummary,
} from '@/test/fixtures/teacherSections';
import { DocenteMisComisiones } from './DocenteMisComisiones';

function LocationProbe() {
  const location = useLocation();
  return <output data-testid="location">{`${location.pathname}${location.search}`}</output>;
}

function renderPage(route = '/docente/mis-comisiones') {
  return renderWithProviders(
    <>
      <Routes>
        <Route path="/docente/mis-comisiones" element={<DocenteMisComisiones />} />
        <Route path="/docente/mis-comisiones/:sectionId" element={<output>detalle</output>} />
      </Routes>
      <LocationProbe />
    </>,
    { route },
  );
}

function sixRows() {
  return [
    currentSectionRow(),
    currentSectionRow({
      sectionId: 12,
      subjectName: 'Políticas Culturales',
      code: 'DM02-2026A-01',
      role: 'ASSISTANT',
      pending: {
        kind: 'REJECTED',
        date: '2026-12-02',
        count: null,
        assessmentName: null,
      },
    }),
    currentSectionRow({
      sectionId: 13,
      subjectName: 'Producción de Eventos',
      code: 'DM03-2026A-01',
      repeatingCount: 0,
      pending: {
        kind: 'GRADES_UNPUBLISHED',
        date: null,
        count: 22,
        assessmentName: '1er parcial',
      },
    }),
    currentSectionRow({
      sectionId: 14,
      kind: 'COURSE',
      subjectName: 'Bases de Datos',
      code: 'CM7-2026A-01',
      pending: {
        kind: 'ATTENDANCE_PENDING',
        date: '2026-12-09',
        count: null,
        assessmentName: null,
      },
    }),
    currentSectionRow({
      sectionId: 15,
      subjectName: 'Didáctica General',
      code: null,
      nextClass: null,
      slots: [],
      pending: {
        kind: 'AWAITING_DIRECTION',
        date: '2026-12-02',
        count: null,
        assessmentName: null,
      },
    }),
    currentSectionRow({
      sectionId: 16,
      subjectName: 'Pedagogía',
      pending: {
        kind: 'UP_TO_DATE',
        date: null,
        count: null,
        assessmentName: null,
      },
    }),
  ];
}

afterEach(() => {
  vi.restoreAllMocks();
});

describe('DocenteMisComisiones', () => {
  it('showsCodeRoleCareerScheduleStudentsAndPendingForEachRow', async () => {
    mockTeacherSections(server, { current: teacherSectionsPage(sixRows()) });
    renderPage();

    const row = (
      await screen.findByRole('rowheader', {
        name: /Introducción a la Gestión Cultural/,
      })
    ).closest('tr');
    expect(within(row).getByText('DM01-2026A-01')).toBeInTheDocument();
    expect(within(row).getByText(/Titular/)).toBeInTheDocument();
    expect(within(row).getByText('Gestión Cultural')).toBeInTheDocument();
    expect(within(row).getByText('Lun 18:00 a 20:00 · Aula 3')).toBeInTheDocument();
    expect(within(row).getByText('Próxima clase: 1er parcial · 14/12')).toBeInTheDocument();
    expect(within(row).getByText('28')).toBeInTheDocument();
    expect(within(row).getByText('2 recursan')).toBeInTheDocument();
    expect(within(row).getByText('Fuera de plazo')).toBeInTheDocument();
    expect(within(row).getByText('Venció el 16/03')).toBeInTheDocument();
  });

  it('showsTabCountsAndHowManyNeedAttention', async () => {
    mockTeacherSections(server, { current: teacherSectionsPage(sixRows()) });
    renderPage();

    expect(await screen.findByRole('tab', { name: /En curso\s*23/ })).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByRole('tab', { name: /Historial\s*41/ })).toBeInTheDocument();
    expect(screen.getByText('12 requieren tu atención')).toBeInTheDocument();
  });

  it('singularAttentionNoticeWhenOnlyOneNeedsIt', async () => {
    mockTeacherSections(server, {
      current: teacherSectionsPage([currentSectionRow()], {
        summary: teacherSummary({ attentionCount: 1 }),
      }),
    });
    renderPage();

    expect(await screen.findByText('1 requiere tu atención')).toBeInTheDocument();
  });

  it('hidesAttentionNoticeWhenNothingNeedsIt', async () => {
    mockTeacherSections(server, {
      current: teacherSectionsPage([currentSectionRow()], {
        summary: teacherSummary({ attentionCount: 0 }),
      }),
    });
    renderPage();

    await screen.findByRole('rowheader', { name: /Introducción/ });
    expect(screen.queryByText(/requieren? tu atención/)).not.toBeInTheDocument();
  });

  it('rendersEveryPendingKindWithItsDetailAndAction', async () => {
    mockTeacherSections(server, { current: teacherSectionsPage(sixRows()) });
    renderPage();
    await screen.findByRole('rowheader', { name: /Producción de Eventos/ });

    expect(screen.getByText('Revisada el 02/12')).toBeInTheDocument();
    expect(screen.getByText('1er parcial · 22 notas')).toBeInTheDocument();
    expect(screen.getByText('Clase del 09/12')).toBeInTheDocument();
    expect(screen.getByText('Enviada el 02/12')).toBeInTheDocument();
    expect(within(screen.getByRole('table')).getByText('Al día')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /Enviar evaluación: Introducción/ })).toHaveAttribute(
      'href',
      '/docente/mis-comisiones/11?tab=evaluacion',
    );
    expect(screen.getByRole('link', { name: /Corregir: Políticas/ })).toHaveAttribute('href', '/docente/mis-comisiones/12?tab=evaluacion');
    expect(screen.getByRole('link', { name: /Publicar: Producción/ })).toHaveAttribute('href', '/docente/mis-comisiones/13?tab=notas');
    expect(screen.getByRole('link', { name: /Tomar: Bases de Datos/ })).toHaveAttribute(
      'href',
      '/docente/tomar-asistencia?seccion=COURSE-14',
    );
    expect(screen.queryByRole('link', { name: /Esperando/ })).not.toBeInTheDocument();
  });

  it('rowWithoutCodeOrScheduleStillRenders', async () => {
    mockTeacherSections(server, { current: teacherSectionsPage(sixRows()) });
    renderPage();

    const row = (await screen.findByRole('rowheader', { name: /Didáctica General/ })).closest('tr');
    expect(within(row).queryByText(/Próxima clase/)).not.toBeInTheDocument();
  });

  it('opensTheSectionDetailFromTheRowAndKeepsTheCourseType', async () => {
    mockTeacherSections(server, { current: teacherSectionsPage(sixRows()) });
    renderPage();

    await userEvent.click(await screen.findByRole('link', { name: 'Bases de Datos · Comisión A' }));

    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/docente/mis-comisiones/14?type=COURSE'));
  });

  it('searchingByCodeWritesTheUrlAndRequestsTheBackend', async () => {
    const requests = mockTeacherSections(server, {
      current: teacherSectionsPage(sixRows()),
    });
    renderPage();
    await screen.findByRole('rowheader', { name: /Introducción/ });

    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar por materia o código' }), 'DM02');

    await waitFor(() =>
      expect(requests.current.at(-1)).toMatchObject({
        q: 'DM02',
        page: '0',
        size: '10',
      }),
    );
    expect(screen.getByTestId('location')).toHaveTextContent('?q=DM02');
  });

  it('filteringByCareerAndPendingSendsBothParams', async () => {
    const requests = mockTeacherSections(server, {
      current: teacherSectionsPage(sixRows()),
    });
    renderPage();
    await screen.findByRole('rowheader', { name: /Introducción/ });

    await userEvent.selectOptions(screen.getByRole('combobox', { name: 'Carrera' }), 'Prof. Inicial');
    await userEvent.selectOptions(screen.getByRole('combobox', { name: 'Pendiente' }), 'ATTENTION');

    await waitFor(() =>
      expect(requests.current.at(-1)).toMatchObject({
        career: 'Prof. Inicial',
        pending: 'ATTENTION',
      }),
    );
    expect(screen.getByTestId('location')).toHaveTextContent('career=Prof.+Inicial&pending=ATTENTION');
  });

  it('studentsHeaderCyclesDescendingAscendingAndDefaultOrder', async () => {
    const requests = mockTeacherSections(server, {
      current: teacherSectionsPage(sixRows()),
    });
    renderPage();
    await screen.findByRole('rowheader', { name: /Introducción/ });
    const header = screen.getByRole('button', { name: 'Alumnos' });

    await userEvent.click(header);
    await waitFor(() => expect(requests.current.at(-1)).toMatchObject({ sort: 'STUDENTS_DESC' }));
    await userEvent.click(header);
    await waitFor(() => expect(requests.current.at(-1)).toMatchObject({ sort: 'STUDENTS_ASC' }));
    await userEvent.click(header);
    await waitFor(() => expect(requests.current.at(-1)).not.toHaveProperty('sort'));
  });

  it('paginatesThroughTheBackendPages', async () => {
    const requests = mockTeacherSections(server, {
      current: teacherSectionsPage(sixRows(), { totalElements: 23 }),
    });
    renderPage();
    await screen.findByRole('rowheader', { name: /Introducción/ });
    expect(screen.getByText('Página 1 de 3')).toBeInTheDocument();

    await userEvent.click(screen.getByRole('button', { name: /Siguiente/ }));

    await waitFor(() => expect(requests.current.at(-1)).toMatchObject({ page: '1' }));
    expect(screen.getByTestId('location')).toHaveTextContent('page=2');
  });

  it('readsTheFiltersFromTheUrlOnLoad', async () => {
    const requests = mockTeacherSections(server, {
      current: teacherSectionsPage(sixRows()),
    });
    renderPage('/docente/mis-comisiones?q=pedag&career=Gesti%C3%B3n+Cultural&pending=LATE&sort=STUDENTS_ASC&page=2');

    await screen.findByRole('rowheader', { name: /Introducción/ });
    expect(requests.current[0]).toMatchObject({
      q: 'pedag',
      career: 'Gestión Cultural',
      pending: 'LATE',
      sort: 'STUDENTS_ASC',
      page: '1',
    });
    expect(screen.getByRole('searchbox', { name: 'Buscar por materia o código' })).toHaveValue('pedag');
  });

  it('clearingFiltersResetsTheUrl', async () => {
    mockTeacherSections(server, { current: teacherSectionsPage(sixRows()) });
    renderPage('/docente/mis-comisiones?pending=LATE');
    await screen.findByRole('rowheader', { name: /Introducción/ });

    await userEvent.click(screen.getByRole('button', { name: 'Limpiar filtros' }));

    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent(/^\/docente\/mis-comisiones$/));
  });

  it('historyTabShowsPeriodStudentsResultAndClosureStatus', async () => {
    const requests = mockTeacherSections(server, {
      history: teacherSectionsPage([
        historySectionRow(),
        historySectionRow({
          sectionId: 32,
          subjectName: 'Políticas Culturales',
          code: 'DM02-2025A-02',
          closureStatus: 'PENDING_APPROVAL',
          result: null,
        }),
        historySectionRow({
          sectionId: 33,
          subjectName: 'Didáctica',
          code: null,
          closureStatus: 'OPEN',
          result: { approved: 1, toFinal: 0, free: 1 },
        }),
      ]),
    });
    renderPage('/docente/mis-comisiones?tab=history');

    const row = (await screen.findByRole('rowheader', { name: /Pedagogía/ })).closest('tr');
    expect(within(row).getByText('PE11-2025C2-01')).toBeInTheDocument();
    expect(within(row).getByText('2º cuatr. 2025')).toBeInTheDocument();
    expect(within(row).getByText('31')).toBeInTheDocument();
    expect(within(row).getByText('21 aprobados · 5 a final · 2 libres')).toBeInTheDocument();
    expect(within(row).getByText('Cerrada')).toBeInTheDocument();
    expect(screen.getByText('Falta aprobación')).toBeInTheDocument();
    expect(screen.getByText('Sin resultado')).toBeInTheDocument();
    expect(screen.getByText('Sin cerrar')).toBeInTheDocument();
    expect(screen.getByText('1 aprobado · 0 a final · 1 libre')).toBeInTheDocument();
    expect(requests.current).toHaveLength(0);
    expect(screen.queryByRole('combobox', { name: 'Carrera' })).not.toBeInTheDocument();
  });

  it('switchingToHistoryKeepsTheSearchAndDropsTheCurrentOnlyFilters', async () => {
    const requests = mockTeacherSections(server, {
      current: teacherSectionsPage(sixRows()),
      history: teacherSectionsPage([historySectionRow()]),
    });
    renderPage('/docente/mis-comisiones?q=ped&pending=LATE&page=2');
    await screen.findByRole('rowheader', { name: /Introducción/ });

    await userEvent.click(screen.getByRole('tab', { name: /Historial/ }));

    await screen.findByRole('rowheader', { name: /Pedagogía/ });
    expect(requests.history.at(-1)).toMatchObject({ q: 'ped', page: '0' });
    expect(requests.history.at(-1)).not.toHaveProperty('pending');
    expect(screen.getByTestId('location')).toHaveTextContent('?tab=history&q=ped');
  });

  it('showsSkeletonRowsWhileLoading', async () => {
    server.use(http.get(currentSectionsPath, () => new Promise(() => {})));
    renderPage();

    expect(await screen.findByRole('heading', { name: 'Mis comisiones' })).toBeInTheDocument();
    expect(screen.queryByText(/No hay comisiones/)).not.toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('showsTheEmptyStateWhenThereAreNoSectionsInProgress', async () => {
    mockTeacherSections(server, {
      current: teacherSectionsPage([], {
        summary: teacherSummary({ currentCount: 0, attentionCount: 0 }),
      }),
    });
    renderPage();

    expect(await screen.findByText('Todavía no tenés comisiones en curso')).toBeInTheDocument();
  });

  it('showsTheEmptyHistoryState', async () => {
    mockTeacherSections(server, { history: teacherSectionsPage([]) });
    renderPage('/docente/mis-comisiones?tab=history');

    expect(await screen.findByText('Todavía no tenés comisiones en el historial')).toBeInTheDocument();
  });

  it('showsFilteredEmptyStateWithAWayToClearFilters', async () => {
    mockTeacherSections(server, { current: teacherSectionsPage([]) });
    renderPage('/docente/mis-comisiones?pending=LATE');

    expect(await screen.findByText('No hay comisiones para mostrar')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Limpiar filtros' }));
    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent(/^\/docente\/mis-comisiones$/));
  });

  it('showsAnErrorWithRetryAndRecovers', async () => {
    let fail = true;
    mockTeacherSections(server, {
      current: () => (fail ? new HttpResponse(null, { status: 500 }) : HttpResponse.json(teacherSectionsPage(sixRows()))),
    });
    renderPage();

    expect(await screen.findByText('No pudimos cargar tus comisiones')).toBeInTheDocument();
    fail = false;
    await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByRole('rowheader', { name: /Introducción/ })).toBeInTheDocument();
  });

  it('showsNoAccessWithoutRetryWhenForbidden', async () => {
    mockTeacherSections(server, {
      current: () => new HttpResponse(null, { status: 403 }),
    });
    renderPage();

    expect(await screen.findByText('No tenés acceso a esta pantalla')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Reintentar' })).not.toBeInTheDocument();
  });

  it('hasNoAccessibilityViolationsOnDesktop', async () => {
    mockTeacherSections(server, { current: teacherSectionsPage(sixRows()) });
    const { container } = renderPage();
    await screen.findByRole('rowheader', { name: /Introducción/ });

    expect(await axe(container)).toHaveNoViolations();
  });
});

describe('DocenteMisComisiones on a phone', () => {
  function useMobileViewport() {
    vi.spyOn(window, 'matchMedia').mockImplementation(() => ({
      matches: true,
      addEventListener() {},
      removeEventListener() {},
    }));
  }

  it('showsCardsAndAFilterButtonInsteadOfInlineSelects', async () => {
    useMobileViewport();
    mockTeacherSections(server, { current: teacherSectionsPage(sixRows()) });
    renderPage();

    expect(
      await screen.findByRole('link', {
        name: 'Introducción a la Gestión Cultural · Comisión A',
      }),
    ).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    expect(screen.queryByRole('combobox', { name: 'Carrera' })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Filtrar/ })).toBeInTheDocument();
    expect(screen.getAllByText('alumnos', { exact: false }).length).toBeGreaterThan(0);
  });

  it('filterSheetAppliesCareerPendingAndOrder', async () => {
    useMobileViewport();
    const requests = mockTeacherSections(server, {
      current: teacherSectionsPage(sixRows()),
    });
    renderPage();
    await userEvent.click(await screen.findByRole('button', { name: /Filtrar/ }));

    const dialog = await screen.findByRole('dialog', {
      name: 'Filtrar comisiones',
    });
    await userEvent.selectOptions(within(dialog).getByRole('combobox', { name: 'Carrera' }), 'Gestión Cultural');
    await userEvent.selectOptions(within(dialog).getByRole('combobox', { name: 'Pendiente' }), 'LATE');
    await userEvent.selectOptions(within(dialog).getByRole('combobox', { name: 'Ordenar por' }), 'STUDENTS_DESC');

    await waitFor(() =>
      expect(requests.current.at(-1)).toMatchObject({
        career: 'Gestión Cultural',
        pending: 'LATE',
        sort: 'STUDENTS_DESC',
      }),
    );
    expect(screen.getByRole('button', { name: 'Limpiar filtros' })).toBeInTheDocument();
    await userEvent.click(within(dialog).getByRole('button', { name: 'Ver resultados' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(screen.getByRole('button', { name: 'Filtrar (3)' })).toBeInTheDocument();
  });

  it('hasNoAccessibilityViolationsOnPhone', async () => {
    useMobileViewport();
    mockTeacherSections(server, { current: teacherSectionsPage(sixRows()) });
    const { container } = renderPage();
    await screen.findByRole('link', {
      name: 'Introducción a la Gestión Cultural · Comisión A',
    });

    expect(await axe(container)).toHaveNoViolations();
  });
});
