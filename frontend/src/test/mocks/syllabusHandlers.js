import { http, HttpResponse } from 'msw';
import { syllabusVersionFixture, syllabusViewFixture } from '@/test/fixtures/syllabus';

const API = 'http://localhost:8080';

const OWNER_PATHS = ['subjects/:id/syllabus', 'course-subjects/:id/syllabus'];

function defaultDraft() {
  return syllabusVersionFixture({ id: 102, number: 2, status: 'DRAFT', publishedAt: null });
}

export const syllabusHandlers = OWNER_PATHS.flatMap((path) => [
  http.get(`${API}/${path}`, () => HttpResponse.json(syllabusViewFixture())),
  http.get(`${API}/${path}/versions/:number`, ({ params }) =>
    HttpResponse.json(syllabusVersionFixture({ number: Number(params.number) })),
  ),
  http.put(`${API}/${path}/draft`, () => HttpResponse.json(defaultDraft())),
  http.post(`${API}/${path}/draft-from-current`, () => HttpResponse.json(defaultDraft())),
  http.post(`${API}/${path}/publish`, () => HttpResponse.json(syllabusVersionFixture({ number: 2 }))),
  http.put(`${API}/${path}/association`, () =>
    HttpResponse.json(
      syllabusViewFixture({
        relation: 'ASSOCIATED',
        origin: { id: 7, kind: 'SUBJECT', name: 'Anatomía general' },
        current: syllabusVersionFixture(),
        versions: [syllabusVersionFixture()].map((version) => ({ number: version.number, publishedAt: version.publishedAt, status: version.status })),
        syllabusId: 33,
      }),
    ),
  ),
  http.delete(`${API}/${path}/draft`, () => new HttpResponse(null, { status: 204 })),
  http.delete(`${API}/${path}/association`, () => HttpResponse.json(syllabusViewFixture({ relation: 'OWN', syllabusId: 34 }))),
]);
