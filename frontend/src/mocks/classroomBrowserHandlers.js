import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';

const SEED = [
  ['Aula 1', 30, 'ACTIVE', [28, 25]],
  ['Aula 2', 30, 'ACTIVE', [26]],
  ['Aula 3A', 40, 'ACTIVE', [38, 30, 34]],
  ['Aula 4', 25, 'ACTIVE', []],
  ['Aula 5', 25, 'ACTIVE', [22]],
  ['Aula 6', 35, 'ACTIVE', [31]],
  ['Aula 7', 35, 'ACTIVE', []],
  ['Aula Magna', 80, 'ACTIVE', [72, 64]],
  ['Laboratorio de Informática', 24, 'ACTIVE', [24, 20]],
  ['Laboratorio de Redes', 20, 'ACTIVE', [18]],
  ['Taller de Diseño', 25, 'ACTIVE', [22]],
  ['Aula 8', 30, 'ACTIVE', [27]],
  ['Aula 9 (en refacción)', 30, 'INACTIVE', []],
  ['Aula 10', 28, 'INACTIVE', []],
];

function view(classroom) {
  const { sections, ...rest } = classroom;
  return { ...rest, activeSectionCount: sections.length, minimumCapacity: sections.length ? Math.max(...sections) : null };
}

export function buildClassroomBrowserHandlers() {
  const classrooms = SEED.map(([name, capacity, status, sections], index) => ({ id: index + 1, name, capacity, status, sections }));
  const find = (id) => classrooms.find((classroom) => classroom.id === Number(id));
  const taken = (name, ownId) => classrooms.some((classroom) => classroom.id !== ownId && classroom.name.toLowerCase() === name.trim().toLowerCase());
  return [
    http.get(`${API}/terms`, () =>
      HttpResponse.json([
        {
          id: 9,
          description: '2.º cuatrimestre',
          year: 2026,
          type: 'SECOND_SEMESTER',
          status: 'ACTIVE',
          startDate: '2026-08-03T00:00:00',
          endDate: '2026-12-18T23:59:59',
          enrollmentStart: '2026-07-01T00:00:00',
          enrollmentEnd: '2026-07-31T23:59:59',
          enrollmentOpen: false,
        },
      ]),
    ),
    http.get(`${API}/classrooms`, ({ request }) => {
      const includeInactive = new URL(request.url).searchParams.get('includeInactive') === 'true';
      return HttpResponse.json(classrooms.filter((classroom) => includeInactive || classroom.status === 'ACTIVE').map(view));
    }),
    http.post(`${API}/classrooms`, async ({ request }) => {
      const body = await request.json();
      if (taken(body.name)) return HttpResponse.json({ code: 'CLASSROOM_NAME_TAKEN', retryable: false }, { status: 409 });
      const created = { id: classrooms.length + 1, name: body.name.trim(), capacity: body.capacity, status: 'ACTIVE', sections: [] };
      classrooms.push(created);
      return HttpResponse.json(view(created), { status: 201 });
    }),
    http.put(`${API}/classrooms/:id`, async ({ params, request }) => {
      const classroom = find(params.id);
      const body = await request.json();
      if (taken(body.name, classroom.id)) return HttpResponse.json({ code: 'CLASSROOM_NAME_TAKEN', retryable: false }, { status: 409 });
      if (classroom.sections.some((seats) => seats > body.capacity)) {
        return HttpResponse.json({ code: 'CLASSROOM_CAPACITY_BELOW_SECTIONS', retryable: false }, { status: 409 });
      }
      Object.assign(classroom, { name: body.name.trim(), capacity: body.capacity });
      return HttpResponse.json(view(classroom));
    }),
    http.post(`${API}/classrooms/:id/deactivate`, ({ params }) => {
      const classroom = find(params.id);
      if (classroom.sections.length) return HttpResponse.json({ code: 'CLASSROOM_IN_USE', retryable: false }, { status: 409 });
      classroom.status = 'INACTIVE';
      return new HttpResponse(null, { status: 204 });
    }),
    http.post(`${API}/classrooms/:id/reactivate`, ({ params }) => {
      const classroom = find(params.id);
      classroom.status = 'ACTIVE';
      return HttpResponse.json(view(classroom));
    }),
  ];
}
