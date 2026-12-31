import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { installFixedClock } from '@/test/fixedClock';
import { renderWithProviders } from '@/test/renderWithProviders';
import { calendarHandler, calendarResponse, classEvent, defaultCalendarEvents, holidayEvent } from '@/test/fixtures/studentCalendar';
import { AlumnoCalendario } from '@/features/workspace/pages/AlumnoCalendario';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const originalMatchMedia = window.matchMedia;

installFixedClock({ now: '2026-11-21T12:00:00-03:00' });

beforeEach(() => {
  server.use(calendarHandler());
});

afterEach(() => {
  window.matchMedia = originalMatchMedia;
});

function setViewport(desktop) {
  window.matchMedia = () => ({ matches: desktop, addEventListener() {}, removeEventListener() {} });
}

function respondWith(events, extra = {}) {
  const requests = [];
  server.use(
    calendarHandler(({ request }) => {
      requests.push(new URL(request.url).searchParams.get('from'));
      return HttpResponse.json(calendarResponse({ events, ...extra }));
    }),
  );
  return requests;
}

async function renderDesktop() {
  setViewport(true);
  renderWithProviders(<AlumnoCalendario />);
  await screen.findByRole('button', { name: 'sábado 21 de noviembre, hoy, sin eventos' });
}

describe('AlumnoCalendario', () => {
  it('shows the heading, the update time and the enabled export button', async () => {
    await renderDesktop();

    expect(screen.getByRole('heading', { level: 1, name: 'Calendario' })).toBeInTheDocument();
    expect(screen.getByText('Actualizado hoy 09:30')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Agregar a mi calendario' })).toBeEnabled();
    expect(screen.getByRole('heading', { name: 'noviembre de 2026' })).toBeInTheDocument();
  });

  it('startsTheWeekOnSundayWhenChosenAndRemembersIt', async () => {
    const user = userEvent.setup();
    await renderDesktop();

    await user.click(within(screen.getByRole('group', { name: 'La semana empieza el' })).getByRole('button', { name: 'Domingo' }));
    await user.click(screen.getByRole('button', { name: 'Semana' }));

    expect(screen.getByRole('heading', { name: '15 al 21 de noviembre de 2026' })).toBeInTheDocument();
    expect(localStorage.getItem('calendar.weekStart')).toBe('0');
    localStorage.removeItem('calendar.weekStart');
  });

  it('jumpsToTheChosenMonthAndYear', async () => {
    const user = userEvent.setup();
    await renderDesktop();

    await user.selectOptions(screen.getByLabelText('Mes'), 'marzo');
    await user.selectOptions(screen.getByLabelText('Año'), '2027');

    expect(await screen.findByRole('heading', { name: 'marzo de 2027' })).toBeInTheDocument();
  });

  it('hidesTheExportButtonForStaffRoles', async () => {
    setViewport(true);
    renderWithProviders(<AlumnoCalendario />, { route: '/docente/calendario' });

    await screen.findByRole('button', { name: 'sábado 21 de noviembre, hoy, sin eventos' });
    expect(screen.queryByRole('button', { name: 'Agregar a mi calendario' })).not.toBeInTheDocument();
  });

  describe('month view on desktop', () => {
    it('names each day with its event count and each event with its type', async () => {
      await renderDesktop();

      expect(screen.getByRole('button', { name: 'viernes 20 de noviembre, 1 evento' })).toBeInTheDocument();
      expect(screen.getAllByRole('button', { name: 'Clase: Programación II, 18:00, Programada' })).toHaveLength(2);
      expect(screen.getByRole('button', { name: 'Feriado: Día de la Soberanía Nacional, Todo el día' })).toBeInTheDocument();
      expect(screen.getByRole('button', { name: 'Mesa de examen: Mesa de Matemática, 09:00, Inscripto a la mesa' })).toBeInTheDocument();
    });

    it('strikes through canceled classes and names them as canceled', async () => {
      await renderDesktop();

      const canceled = screen.getByRole('button', { name: 'Clase: Matemática, 10:00, Clase cancelada' });
      expect(within(canceled).getByText('Matemática')).toHaveClass('line-through');
      const regular = screen.getAllByRole('button', { name: 'Clase: Programación II, 18:00, Programada' })[0];
      expect(within(regular).getByText('Programación II')).not.toHaveClass('line-through');
    });

    it('limits a day to three events and links the rest as "+N más"', async () => {
      const crowded = [1, 2, 3, 4, 5].map((n) => classEvent({ id: `c-${n}`, title: `Materia ${n}`, subjectName: `Materia ${n}` }));
      respondWith(crowded);
      setViewport(true);
      renderWithProviders(<AlumnoCalendario />);

      expect(await screen.findByRole('button', { name: '+2 más' })).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: 'Clase: Materia 4, 18:00, Programada' })).not.toBeInTheDocument();
    });

    it('selects the day when an event is clicked and lists it in the selected day block', async () => {
      const user = userEvent.setup();
      await renderDesktop();

      await user.click(screen.getAllByRole('button', { name: 'Clase: Programación II, 18:00, Programada' })[0]);
      await user.click(await screen.findByRole('button', { name: 'Cerrar detalle' }));

      const block = screen.getByRole('region', { name: /viernes 20 de noviembre/i });
      expect(within(block).getByText('Programada')).toBeInTheDocument();
      expect(within(block).getByText('Aula 12', { exact: false })).toBeInTheDocument();
    });

    it('wrapsALongEventTitleInTheSelectedDayBlockInsteadOfTruncatingIt', async () => {
      const title = 'Inmaculada Concepción de la Virgen María';
      respondWith([classEvent({ id: 'class-long', date: '2026-11-21', title, subjectName: 'Programación II' })]);
      setViewport(true);
      renderWithProviders(<AlumnoCalendario />);

      const block = await screen.findByRole('region', { name: /sábado 21 de noviembre/i });
      const titleNode = within(block).getByText(title);
      expect(titleNode).not.toHaveClass('truncate');
      expect(titleNode).toHaveClass('whitespace-normal');
    });

    it('marks each event type with its own shape in the compact grid', async () => {
      const user = userEvent.setup();
      setViewport(false);
      renderWithProviders(<AlumnoCalendario />);
      await screen.findByRole('heading', { name: '16 al 22 de noviembre de 2026' });

      await user.click(screen.getByRole('button', { name: 'Mes' }));

      expect(within(screen.getByRole('button', { name: 'viernes 20 de noviembre, 1 evento' })).getByText('●')).toBeInTheDocument();
      expect(within(screen.getByRole('button', { name: 'lunes 23 de noviembre, 1 evento' })).getByText('◆')).toBeInTheDocument();
    });

    it('shows an empty message for a day without events', async () => {
      await renderDesktop();

      const block = screen.getByRole('region', { name: /sábado 21 de noviembre/i });
      expect(within(block).getByText('Sin eventos este día')).toBeInTheDocument();
      expect(within(block).getByText('Elegí otro día o revisá los filtros.')).toBeInTheDocument();
    });
  });

  describe('navigation', () => {
    it('requests the visible grid of the next month and comes back with "Hoy"', async () => {
      const user = userEvent.setup();
      const requestedFrom = respondWith([classEvent()]);
      setViewport(true);
      renderWithProviders(<AlumnoCalendario />);
      await screen.findByRole('heading', { name: 'noviembre de 2026' });

      await user.click(screen.getByRole('button', { name: 'Mes siguiente' }));
      expect(await screen.findByRole('heading', { name: 'diciembre de 2026' })).toBeInTheDocument();
      expect(await screen.findByRole('button', { name: /^martes 1 de diciembre/ })).toBeInTheDocument();

      await user.click(screen.getByRole('button', { name: 'Hoy' }));
      expect(await screen.findByRole('heading', { name: 'noviembre de 2026' })).toBeInTheDocument();
      expect(requestedFrom).toContain('2026-10-26');
      expect(requestedFrom).toContain('2026-11-30');
    });
  });

  describe('week and agenda views', () => {
    it('offersMonthWeekAndAgendaAsAFilledSegmentedControl', async () => {
      await renderDesktop();

      const group = screen.getByRole('group', { name: 'Vista del calendario' });
      expect(within(group).getByRole('button', { name: 'Mes' })).toHaveAttribute('aria-pressed', 'true');
      expect(within(group).getByRole('button', { name: 'Semana' })).toHaveAttribute('aria-pressed', 'false');
      expect(within(group).getByRole('button', { name: 'Agenda' })).toHaveAttribute('aria-pressed', 'false');
    });

    it('shows seven columns with "Sin eventos" on empty days in the week view', async () => {
      const user = userEvent.setup();
      await renderDesktop();

      await user.click(screen.getByRole('button', { name: 'Semana' }));

      expect(screen.getByRole('heading', { name: '16 al 22 de noviembre de 2026' })).toBeInTheDocument();
      expect(screen.getAllByText('Sin eventos')).toHaveLength(6);
      expect(screen.getByRole('button', { name: 'Clase: Programación II, 18:00, Programada' })).toBeInTheDocument();
    });

    it('moves a week at a time and crosses into the next month', async () => {
      const user = userEvent.setup();
      await renderDesktop();
      await user.click(screen.getByRole('button', { name: 'Semana' }));

      await user.click(screen.getByRole('button', { name: 'Semana siguiente' }));
      await user.click(screen.getByRole('button', { name: 'Semana siguiente' }));

      expect(await screen.findByRole('heading', { name: '30 de noviembre al 6 de diciembre de 2026' })).toBeInTheDocument();
      expect(await screen.findByRole('button', { name: 'Mesa de examen: Mesa de Didáctica, 09:00, Inscripción abierta' })).toBeInTheDocument();
    });

    it('groups the month by day in the agenda view with pills and no selected day block', async () => {
      const user = userEvent.setup();
      await renderDesktop();

      await user.click(screen.getByRole('button', { name: 'Agenda' }));

      expect(screen.getByRole('heading', { name: 'viernes 20 de noviembre' })).toBeInTheDocument();
      expect(screen.getByRole('heading', { name: 'lunes 23 de noviembre' })).toBeInTheDocument();
      expect(screen.getByText('Clase cancelada')).toBeInTheDocument();
      expect(screen.getByText('Inscripto a la mesa')).toBeInTheDocument();
      expect(screen.getByText('Inscripción abierta')).toBeInTheDocument();
      expect(screen.getAllByText('Todo el día').length).toBeGreaterThan(0);
      expect(screen.queryByRole('region', { name: /sábado 21 de noviembre/i })).not.toBeInTheDocument();
    });

    it('explains an empty month in the agenda view', async () => {
      const user = userEvent.setup();
      respondWith([classEvent({ id: 'dec', date: '2026-12-15' })]);
      setViewport(true);
      renderWithProviders(<AlumnoCalendario />);
      await screen.findByRole('heading', { name: 'noviembre de 2026' });

      await user.click(screen.getByRole('button', { name: 'Agenda' }));

      expect(await screen.findByText('Sin eventos este mes')).toBeInTheDocument();
      expect(screen.getByText('Probá con otro mes o revisá los filtros.')).toBeInTheDocument();
    });
  });

  describe('mobile', () => {
    it('opens on the week strip with the agenda of the selected day below', async () => {
      const user = userEvent.setup();
      setViewport(false);
      renderWithProviders(<AlumnoCalendario />);

      expect(await screen.findByRole('heading', { name: '16 al 22 de noviembre de 2026' })).toBeInTheDocument();
      expect(await screen.findByText('Sin eventos este día')).toBeInTheDocument();

      await user.click(screen.getByRole('button', { name: 'viernes 20 de noviembre, 1 evento' }));

      expect(screen.getByRole('button', { name: 'Clase: Programación II, 18:00, Programada' })).toBeInTheDocument();
      expect(screen.getByText('Programada')).toBeInTheDocument();
    });

    it('reveals the filters behind a "Filtros" button and flags an active filter', async () => {
      const user = userEvent.setup();
      setViewport(false);
      renderWithProviders(<AlumnoCalendario />);
      await screen.findByRole('heading', { name: '16 al 22 de noviembre de 2026' });
      expect(screen.queryByRole('button', { name: /^Clases/ })).not.toBeInTheDocument();

      await user.click(screen.getByRole('button', { name: 'Filtros' }));
      await user.click(screen.getByRole('button', { name: /^Feriados/ }));

      expect(screen.getByRole('button', { name: /^Feriados/ })).toHaveAttribute('aria-pressed', 'false');
      expect(screen.getByRole('img', { name: 'con filtros activos' })).toBeInTheDocument();
    });

    it('uses the compact month grid with the day agenda below', async () => {
      const user = userEvent.setup();
      setViewport(false);
      renderWithProviders(<AlumnoCalendario />);
      await screen.findByRole('heading', { name: '16 al 22 de noviembre de 2026' });

      await user.click(screen.getByRole('button', { name: 'Mes' }));

      expect(screen.getByRole('heading', { name: 'noviembre de 2026' })).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: 'Clase: Programación II, 18:00, Programada' })).not.toBeInTheDocument();
      expect(screen.getByRole('button', { name: 'viernes 20 de noviembre, 1 evento' })).toBeInTheDocument();
    });
  });

  describe('filters', () => {
    it('showsPerTypeCountersForTheVisibleMonthWithoutAPlaceholderChip', async () => {
      await renderDesktop();

      expect(screen.getByRole('button', { name: 'Clases 3' })).toHaveAttribute('aria-pressed', 'true');
      expect(screen.getByRole('button', { name: 'Feriados 1' })).toBeInTheDocument();
      expect(screen.getByRole('button', { name: 'Mesas 2' })).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: /Vencimientos/ })).not.toBeInTheDocument();
      expect(screen.queryByText('Después')).not.toBeInTheDocument();
    });

    it('hides a type when its chip is switched off', async () => {
      const user = userEvent.setup();
      await renderDesktop();

      await user.click(screen.getByRole('button', { name: 'Clases 3' }));

      expect(screen.queryByRole('button', { name: 'Clase: Programación II, 18:00, Programada' })).not.toBeInTheDocument();
      expect(screen.getByRole('button', { name: 'Feriado: Día de la Soberanía Nacional, Todo el día' })).toBeInTheDocument();
    });

    it('drops the subject filter when the next month has no events of that subject', async () => {
      const user = userEvent.setup();
      const didactica = classEvent({ id: 'dec-didactica', date: '2026-12-15', title: 'Didáctica', subjectName: 'Didáctica' });
      server.use(
        calendarHandler(({ request }) => {
          const from = new URL(request.url).searchParams.get('from');
          return HttpResponse.json(calendarResponse({ events: from === '2026-10-26' ? defaultCalendarEvents() : [didactica] }));
        }),
      );
      await renderDesktop();
      await user.selectOptions(screen.getByLabelText('Materia'), 'Programación II');
      expect(screen.getByLabelText('Materia')).toHaveValue('Programación II');

      await user.click(screen.getByRole('button', { name: 'Mes siguiente' }));

      expect(await screen.findByRole('button', { name: 'Clase: Didáctica, 18:00, Programada' })).toBeInTheDocument();
      expect(screen.getByLabelText('Materia')).toHaveValue('');
    });

    it('marks the grid as busy and hides the previous month events while the next month loads', async () => {
      const user = userEvent.setup();
      server.use(
        calendarHandler(({ request }) => {
          const from = new URL(request.url).searchParams.get('from');
          return from === '2026-10-26' ? HttpResponse.json(calendarResponse()) : new Promise(() => {});
        }),
      );
      await renderDesktop();

      await user.click(screen.getByRole('button', { name: 'Mes siguiente' }));

      const December = await screen.findByRole('button', { name: /^martes 1 de diciembre/ });
      expect(December.closest('[aria-busy]')).toHaveAttribute('aria-busy', 'true');
      expect(screen.queryByRole('button', { name: /^Clase: Programación II/ })).not.toBeInTheDocument();
    });

    it('filters by subject but keeps holidays visible', async () => {
      const user = userEvent.setup();
      await renderDesktop();

      await user.selectOptions(screen.getByLabelText('Materia'), 'Programación II');

      expect(screen.queryByRole('button', { name: 'Clase: Matemática, 10:00, Clase cancelada' })).not.toBeInTheDocument();
      expect(screen.queryByRole('button', { name: 'Mesa de examen: Mesa de Matemática, 09:00, Inscripto a la mesa' })).not.toBeInTheDocument();
      expect(screen.getAllByRole('button', { name: 'Clase: Programación II, 18:00, Programada' })).toHaveLength(2);
      expect(screen.getByRole('button', { name: 'Feriado: Día de la Soberanía Nacional, Todo el día' })).toBeInTheDocument();
      expect(screen.getByText('Los feriados se muestran siempre, aunque filtres por materia.')).toBeInTheDocument();
    });
  });

  describe('states', () => {
    it('shows a busy skeleton while loading', async () => {
      server.use(calendarHandler(() => new Promise(() => {})));
      setViewport(true);
      renderWithProviders(<AlumnoCalendario />);

      const skeleton = await screen.findByLabelText('Cargando calendario');
      expect(skeleton).toHaveAttribute('aria-busy', 'true');
    });

    it('shows an alert with retry when the request fails and recovers on retry', async () => {
      const user = userEvent.setup();
      let attempts = 0;
      server.use(
        calendarHandler(() => {
          attempts += 1;
          return attempts === 1 ? new HttpResponse(null, { status: 500 }) : HttpResponse.json(calendarResponse());
        }),
      );
      setViewport(true);
      renderWithProviders(<AlumnoCalendario />);

      const alert = await screen.findByRole('alert');
      expect(within(alert).getByText('No pudimos cargar tu calendario')).toBeInTheDocument();
      expect(within(alert).getByText('Revisá tu conexión e intentá de nuevo. Si sigue fallando, avisale a Secretaría.')).toBeInTheDocument();

      await user.click(within(alert).getByRole('button', { name: 'Reintentar' }));

      expect(await screen.findByRole('button', { name: 'sábado 21 de noviembre, hoy, sin eventos' })).toBeInTheDocument();
    });

    it('shows the no-enrollments banner when the student has no active enrollments', async () => {
      respondWith([holidayEvent()], { hasActiveEnrollments: false });
      setViewport(true);
      renderWithProviders(<AlumnoCalendario />);

      const banner = (await screen.findByText('Todavía no estás inscripto a ninguna materia')).closest('[role="status"]');
      expect(within(banner).getByText('Todavía no estás inscripto a ninguna materia')).toBeInTheDocument();
      expect(within(banner).getByRole('link', { name: 'Ver oferta académica' })).toHaveAttribute('href', '/catalogo');
      expect(screen.getByRole('button', { name: 'Feriado: Día de la Soberanía Nacional, Todo el día' })).toBeInTheDocument();
    });

    it('does not show the banner for an enrolled student whose month has only holidays', async () => {
      respondWith([holidayEvent()], { hasActiveEnrollments: true });
      await renderDesktop();

      expect(screen.queryByText('Todavía no estás inscripto a ninguna materia')).not.toBeInTheDocument();
    });

    it('does not show the banner when the response omits hasActiveEnrollments', async () => {
      server.use(
        calendarHandler(() => {
          const legacy = calendarResponse({ events: [holidayEvent()] });
          delete legacy.hasActiveEnrollments;
          return HttpResponse.json(legacy);
        }),
      );
      await renderDesktop();

      expect(screen.queryByText('Todavía no estás inscripto a ninguna materia')).not.toBeInTheDocument();
    });

    it('does not show the banner when the student has classes', async () => {
      await renderDesktop();

      expect(screen.queryByText('Todavía no estás inscripto a ninguna materia')).not.toBeInTheDocument();
    });
  });
});
