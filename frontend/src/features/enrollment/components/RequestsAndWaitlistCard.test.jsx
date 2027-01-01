import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import {
  CourseRequestsAndWaitlistCard,
  ProgramRequestsAndWaitlistCard,
} from '@/features/enrollment/components/RequestsAndWaitlistCard';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

const API = 'http://localhost:8080';

const REQUEST = {
  id: 4,
  courseEnrollmentId: 7,
  courseId: 10,
  courseName: 'Fotografía digital',
  studentId: 3,
  studentName: 'Alumna Uno',
  status: 'PENDING',
  reason: null,
  requestedAt: '2026-12-30T10:00:00',
  resolvedAt: null,
  rejectionReason: null,
  enrollmentDate: '2026-03-01T10:00:00',
  waitingCount: 5,
};

function givenPermissions(codes) {
  server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes })));
}

function edition(id) {
  return {
    id, termId: 1, termName: '2027', programId: null, programName: null, courseId: 10, courseName: 'Fotografía digital',
    status: 'APPROVED', createdByName: 'Preceptoría Uno', createdAt: '2027-01-02T10:00:00', submittedByName: null,
    submittedAt: null, decidedByName: null, decidedAt: null, rejectionReason: null, startDate: '2027-03-01',
    endDate: '2027-07-31', registrationStart: '2027-01-01', registrationEnd: '2027-03-01', teachingMode: 'IN_PERSON',
    capacity: 20, sectionCount: 1,
  };
}

function givenCourseQueues(...queues) {
  server.use(
    http.get(`${API}/academic-offering-cycles`, () => HttpResponse.json([edition(31), edition(32)])),
    http.get(`${API}/waitlists`, () =>
      HttpResponse.json({
        items: queues.map(([id, waiting]) => ({
          kind: 'COURSE', id, name: 'Fotografía digital', termName: '2027', occupied: 20, waiting,
        })),
        page: 0,
        size: 100,
        totalElements: queues.length,
      }),
    ),
  );
}

describe('RequestsAndWaitlistCard', () => {
  it('showsTheCourseCountersTableAndFilteredLinks', async () => {
    givenPermissions(['enrollment.read_course_enrollments', 'enrollment.read_waitlists']);
    givenCourseQueues([31, 5], [10, 7]);
    server.use(http.get(`${API}/course-withdrawal-requests`, () => HttpResponse.json([REQUEST])));

    renderWithProviders(<CourseRequestsAndWaitlistCard courseId="10" />, {
      route: '/gestion-academica/cursos/10',
    });

    expect(await screen.findByText('Alumna Uno')).toBeInTheDocument();
    expect(screen.getByText('5')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Ver en Bajas de curso' })).toHaveAttribute(
      'href',
      '/inscripciones/bajas-de-curso?courseId=10',
    );
    expect(screen.getByRole('link', { name: 'Ver lista de espera' })).toHaveAttribute(
      'href',
      '/inscripciones/listas-de-espera/COURSE/31',
    );
  });

  it('addsUpTheQueuesOfEveryEditionAndLinksToTheList', async () => {
    givenPermissions(['enrollment.read_waitlists']);
    givenCourseQueues([31, 3], [32, 2], [10, 7]);

    renderWithProviders(<CourseRequestsAndWaitlistCard courseId="10" />);

    expect(await screen.findByText('5')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Ver lista de espera' })).toHaveAttribute('href', '/inscripciones/listas-de-espera');
  });

  it('showsZeroWithoutLinkWhenNoEditionHasAQueue', async () => {
    givenPermissions(['enrollment.read_waitlists']);
    givenCourseQueues([10, 7]);

    renderWithProviders(<CourseRequestsAndWaitlistCard courseId="10" />);

    expect(await screen.findByText('0')).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Ver lista de espera' })).not.toBeInTheDocument();
  });

  it('hidesTheProgramCardWithoutPermissions', async () => {
    givenPermissions([]);

    renderWithProviders(<ProgramRequestsAndWaitlistCard programId="2" />);

    await Promise.resolve();
    expect(screen.queryByText('Solicitudes y espera')).not.toBeInTheDocument();
  });

  it('showsTheProgramWaitingCountWithoutApplicationData', async () => {
    givenPermissions(['enrollment.read_waitlists']);
    server.use(http.get(`${API}/waitlists/programs/2`, () => HttpResponse.json({ waiting: 4, sectionIds: [8] })));

    renderWithProviders(<ProgramRequestsAndWaitlistCard programId="2" />, {
      route: '/gestion-academica/carreras/2',
    });

    expect(await screen.findByText('4')).toBeInTheDocument();
    expect(screen.queryByText('Solicitudes de ingreso pendientes')).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Ver lista de espera' })).toHaveAttribute(
      'href',
      '/inscripciones/listas-de-espera?programId=2',
    );
  });

  it('offersRetryWhenTheWaitlistFails', async () => {
    givenPermissions(['enrollment.read_waitlists']);
    server.use(http.get(`${API}/waitlists/programs/2`, () => new HttpResponse(null, { status: 500 })));

    renderWithProviders(<ProgramRequestsAndWaitlistCard programId="2" />);

    expect(await screen.findByRole('button', { name: /reintentar/i })).toBeInTheDocument();
  });
});
