import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';

const CATEGORY_LABELS = {
  EGRESO_EN_TRAMITE: 'Egreso en trámite',
  DATOS_FALTANTES: 'Datos faltantes',
  PROTEGIDO_FALTA_FINAL: 'Protegido: solo le falta algún final',
  CON_FINAL_PENDIENTE_DE_MESA: 'Con final pendiente de mesa',
  CON_CURSADA_EN_CURSO: 'Con cursada en curso',
  CON_APROBADAS_ELIMINADAS: 'Con aprobadas que el plan nuevo elimina',
  CON_REGULAR_SIN_FINAL: 'Con regular sin final',
  CON_REEMPLAZOS: 'Con materias reemplazadas',
  CON_MATERIAS_NUEVAS: 'Con materias nuevas',
  FUERA_DE_PLAZO: 'Fuera de plazo',
  REINGRESO: 'Reingreso',
  SIN_CAMBIOS: 'Sin cambios',
};

function category(code) {
  return { code, label: CATEGORY_LABELS[code] };
}

function candidate(id, studentName, cohortCode, entryYear, verdict, recommendation, reason, codes) {
  return {
    id, programEnrollmentId: 5000 + id, studentName, cohortId: 70 + id, cohortCode, entryYear,
    principalCategory: category(codes[0]), categories: codes.map(category), verdict, recommendation,
    recommendationReason: reason, decision: 'PENDING',
  };
}

function seedCandidates() {
  return [
    candidate(1, 'Pérez, Lucía', '2022-1C', 2022, 'CANDIDATE', 'APPLY', 'Está fuera de plazo y no tiene egreso en trámite', ['CON_MATERIAS_NUEVAS', 'FUERA_DE_PLAZO']),
    candidate(2, 'Gómez, Tomás', '2022-1C', 2022, 'CANDIDATE', 'APPLY', 'Está fuera de plazo y no tiene egreso en trámite', ['CON_REGULAR_SIN_FINAL', 'CON_REEMPLAZOS', 'FUERA_DE_PLAZO']),
    candidate(3, 'Sosa, Martina', '2024-1C', 2024, 'CANDIDATE', 'EXCLUDE', 'Está dentro del plazo: termina con su resolución', ['CON_MATERIAS_NUEVAS']),
    candidate(4, 'Ruiz, Joaquín', '2022-1C', 2022, 'PROTECTED', 'EXCLUDE', 'Tiene todas las cursadas y solo le faltan finales: termina con su resolución', ['PROTEGIDO_FALTA_FINAL', 'FUERA_DE_PLAZO']),
    candidate(5, 'Díaz, Valentina', '2022-1C', 2022, 'BLOCKED', 'POSTPONE', 'Tiene un egreso en trámite: esperar a que se cierre', ['EGRESO_EN_TRAMITE']),
    candidate(6, 'Ledesma, Bruno', null, null, 'BLOCKED', 'POSTPONE', 'Faltan datos para evaluarlo: completarlos antes de decidir', ['DATOS_FALTANTES']),
  ];
}

function countBy(candidates, pick) {
  const totals = new Map();
  candidates.forEach((item) => pick(item).forEach((code) => totals.set(code, (totals.get(code) ?? 0) + 1)));
  return [...totals.entries()].map(([code, total]) => ({ category: category(code), total }));
}

function batchResponse(batch, candidates) {
  const byRecommendation = new Map();
  candidates.forEach((item) => byRecommendation.set(item.recommendation, (byRecommendation.get(item.recommendation) ?? 0) + 1));
  return {
    ...batch,
    candidateCount: candidates.length,
    countsByCategory: countBy(candidates, (item) => item.categories.map((entry) => entry.code)),
    countsByPrincipalCategory: countBy(candidates, (item) => [item.principalCategory.code]),
    countsByRecommendation: [...byRecommendation.entries()].map(([recommendation, total]) => ({ recommendation, total })),
    countsByDecision: [{ decision: 'PENDING', count: candidates.length }],
    submittedById: null,
    submittedAt: null,
    approvedById: null,
    approvedAt: null,
    returnedAt: null,
    returnedNotes: null,
  };
}

function detailOf(item) {
  return {
    candidate: item,
    factsHash: 'a'.repeat(64),
    standing: 'ACTIVE',
    hasOtherEnrollment: false,
    graduationRequestOpen: item.principalCategory.code === 'EGRESO_EN_TRAMITE',
    cohortStart: '2022-03-01',
    expectedGraduationOn: '2025-02-28',
    effectiveFrom: '2025-03-01',
    kept: [{ subjectId: 200, subjectName: 'Programación I', state: 'KEPT_APPROVED', stateLabel: 'Conservada', availability: null }],
    newlyRequired: [{ subjectId: 305, subjectName: 'Seguridad Informática', state: 'NEWLY_REQUIRED', stateLabel: 'Nueva obligatoria', availability: 'ENABLED' }],
    stillRequired: [{ subjectId: 202, subjectName: 'Programación II', state: 'REQUIRED', stateLabel: 'Pendiente', availability: 'ENABLED' }],
    noLongerRequired: [{ subjectId: 204, subjectName: 'Redes', state: 'NO_LONGER_REQUIRED', stateLabel: 'Ya no se exige', availability: null }],
    subjectFacts: [
      { subjectId: 200, subjectName: 'Programación I', status: 'APPROVED', openExamBoard: false },
      { subjectId: 202, subjectName: 'Programación II', status: 'NOT_STARTED', openExamBoard: false },
    ],
  };
}

function notFound() {
  return HttpResponse.json({ code: 'PLAN_TRANSITION_BATCH_NOT_FOUND', requestId: 'req-mock-0001', retryable: false, violations: [] }, { status: 404 });
}

export function buildPlanTransitionBatchBrowserHandlers() {
  const batches = new Map();
  const candidatesByBatch = new Map();
  let nextId = 1;
  return [
    http.post(`${API}/plan-transition-batches`, async ({ request }) => {
      const body = await request.json();
      const batch = {
        id: nextId, fromPlanId: body.fromPlanId, toPlanId: body.toPlanId, mappingId: 40 + nextId, status: 'DRAFT',
        createdAt: new Date().toISOString().slice(0, 19), previewedAt: null, notes: body.notes ?? null,
      };
      batches.set(nextId, batch);
      candidatesByBatch.set(nextId, []);
      nextId += 1;
      return HttpResponse.json(batchResponse(batch, []), { status: 201 });
    }),
    http.post(`${API}/plan-transition-batches/:id/preview`, ({ params }) => {
      const batch = batches.get(Number(params.id));
      if (!batch) return notFound();
      batch.status = 'PREVIEWED';
      batch.previewedAt = new Date().toISOString().slice(0, 19);
      candidatesByBatch.set(batch.id, seedCandidates());
      return HttpResponse.json(batchResponse(batch, candidatesByBatch.get(batch.id)));
    }),
    http.get(`${API}/plan-transition-batches/:id`, ({ params }) => {
      const batch = batches.get(Number(params.id));
      return batch ? HttpResponse.json(batchResponse(batch, candidatesByBatch.get(batch.id))) : notFound();
    }),
    http.get(`${API}/plan-transition-batches/:id/candidates`, ({ params, request }) => {
      if (!batches.has(Number(params.id))) return notFound();
      const url = new URL(request.url);
      const categoryFilter = url.searchParams.get('category');
      const verdictFilter = url.searchParams.get('verdict');
      const entryYearFilter = url.searchParams.get('entryYear');
      const cohortFilter = url.searchParams.get('cohortId');
      const filtered = candidatesByBatch.get(Number(params.id)).filter((item) => (
        (!categoryFilter || item.categories.some((entry) => entry.code === categoryFilter))
        && (!verdictFilter || item.verdict === verdictFilter)
        && (!entryYearFilter || item.entryYear === Number(entryYearFilter))
        && (!cohortFilter || item.cohortId === Number(cohortFilter))
      ));
      const page = Number(url.searchParams.get('page') ?? 0);
      const size = Number(url.searchParams.get('size') ?? 25);
      return HttpResponse.json({ items: filtered.slice(page * size, page * size + size), page, size, totalElements: filtered.length });
    }),
    http.get(`${API}/plan-transition-batches/:id/candidates/:candidateId`, ({ params }) => {
      const item = (candidatesByBatch.get(Number(params.id)) ?? []).find((entry) => entry.id === Number(params.candidateId));
      if (!item) {
        return HttpResponse.json({ code: 'PLAN_TRANSITION_CANDIDATE_NOT_FOUND', requestId: 'req-mock-0001', retryable: false, violations: [] }, { status: 404 });
      }
      return HttpResponse.json(detailOf(item));
    }),
  ];
}
