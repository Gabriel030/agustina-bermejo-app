import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';

export function teacherAttendanceRecord(overrides) {
  return {
    classSessionId: 1,
    instructorId: 7,
    instructorName: 'Paula Ríos',
    status: 'PRESENT',
    arrivalTime: '',
    justificationReason: '',
    recordedAt: '2026-12-14T19:05:00',
    updatedAt: '2026-12-14T19:05:00',
    ...overrides,
  };
}

export function sectionInstructor(overrides) {
  return {
    id: 30,
    instructorId: 7,
    instructorNombre: 'Paula Ríos',
    role: 'LEAD',
    hoursPerWeek: 4,
    startAt: '2026-03-01T00:00:00',
    endAt: '2026-12-31T23:59:59',
    ...overrides,
  };
}

export function myPermissionsHandler(permissionCodes) {
  return http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes }));
}

export function teacherAttendanceListHandler(recordsBySession = {}) {
  return http.get(`${API}/class-sessions/:id/teacher-attendance`, ({ params }) =>
    HttpResponse.json(recordsBySession[params.id] ?? []),
  );
}

export function sectionInstructorsHandler(instructors = [sectionInstructor()]) {
  return http.get(`${API}/program-sections/:id/instructors`, () => HttpResponse.json(instructors));
}

export function recordTeacherAttendanceHandler(onRequest) {
  return http.put(`${API}/class-sessions/:id/teacher-attendance/:instructorId`, async ({ request, params }) => {
    const body = await request.json();
    onRequest?.({ params, body });
    return HttpResponse.json(
      teacherAttendanceRecord({
        classSessionId: Number(params.id),
        instructorId: Number(params.instructorId),
        status: body.status,
        arrivalTime: body.arrivalTime,
        justificationReason: body.justificationReason,
        updatedAt: '2026-12-16T19:10:00',
      }),
    );
  });
}
