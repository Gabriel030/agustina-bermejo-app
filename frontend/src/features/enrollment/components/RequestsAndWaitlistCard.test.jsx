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

function givenCourseQueue(waiting) {
  server.use(
    http.get(`${API}/waitlists/COURSE/10`, () =>
      HttpResponse.json({
        kind: 'COURSE',
        id: 10,
        name: 'Fotografía digital',
        termName: '2026',
        capacity: 20,
        occupied: 20,
        free: 0,
        waiting,
        nextExpiry: null,
        entries: [],
      }),
    ),
  );
}

describe('RequestsAndWaitlistCard', () => {
  it('showsTheCourseCountersTableAndFilteredLinks', async () => {
    givenPermissions(['enrollment.read_course_enrollments', 'enrollment.read_waitlists']);
    givenCourseQueue(5);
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
      '/inscripciones/listas-de-espera/COURSE/10',
    );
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
