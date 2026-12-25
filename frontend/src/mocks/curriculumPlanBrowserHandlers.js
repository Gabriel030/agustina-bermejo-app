import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';

function subject(id, name, year, planId) {
  return {
    id, programId: 1, planId, subjectId: id, subjectCode: `S${String(id).padStart(3, '0')}`, subjectName: name,
    category: 'MANDATORY', curricularTerm: 'FIRST', curricularYear: year, credits: 6, status: 'ACTIVE', electiveGroupId: null,
  };
}

function seedPlans() {
  const base = [['Programación I', 1], ['Análisis Matemático', 1], ['Programación II', 2], ['Base de Datos I', 2], ['Redes', 3]];
  return {
    plans: [
      { id: 11, programId: 1, versionNumber: 1, name: 'Plan 2018', status: 'EXPIRED', validFrom: '2018-03-01', validUntil: '2023-02-28', graduationDeadline: '2026-12-31', totalYears: 3, totalCreditsRequired: 0, usesCredits: true, totalHoursRequired: null, locked: true, enrolledStudentCount: 9, subjectCount: 4, resolution: { id: 1, number: 'SIN-DATOS', issuer: 'SIN DATOS', dataPending: true } },
      { id: 12, programId: 1, versionNumber: 2, name: 'Plan 2023', status: 'ACTIVE', validFrom: '2023-03-01', validUntil: null, graduationDeadline: null, totalYears: 3, totalCreditsRequired: 0, usesCredits: true, totalHoursRequired: null, locked: true, enrolledStudentCount: 124, subjectCount: 5, resolution: { id: 1, number: 'SIN-DATOS', issuer: 'SIN DATOS', dataPending: true } },
      { id: 13, programId: 1, versionNumber: 3, name: 'Plan 2027', status: 'DRAFT', validFrom: '2027-03-01', validUntil: null, graduationDeadline: null, totalYears: 3, totalCreditsRequired: 0, usesCredits: true, totalHoursRequired: null, locked: false, enrolledStudentCount: 0, subjectCount: 6, resolution: { id: 1, number: 'SIN-DATOS', issuer: 'SIN DATOS', dataPending: true } },
      { id: 14, programId: 1, versionNumber: 4, name: 'Plan 2028 (en blanco)', status: 'DRAFT', validFrom: '2028-03-01', validUntil: null, graduationDeadline: null, totalYears: 3, totalCreditsRequired: 0, usesCredits: true, totalHoursRequired: null, locked: false, enrolledStudentCount: 0, subjectCount: 0, resolution: { id: 1, number: 'SIN-DATOS', issuer: 'SIN DATOS', dataPending: true } },
    ],
    subjects: {
      11: base.slice(0, 4).map(([name, year], index) => subject(100 + index, name, year, 11)),
      12: base.map(([name, year], index) => subject(200 + index, name, year, 12)),
      13: [...base, ['Seguridad Informática', 3]].map(([name, year], index) => subject(300 + index, name, year, 13)),
      14: [],
    },
  };
}

function conflict(code, status = 409) {
  return HttpResponse.json({ code, requestId: 'req-mock-0001', retryable: false, violations: [] }, { status });
}

export function buildCurriculumPlanBrowserHandlers() {
  const state = seedPlans();
  const find = (id) => state.plans.find((plan) => plan.id === Number(id));
  return [
    http.get(`${API}/programs/:id/curriculum-plans`, () => HttpResponse.json(state.plans)),
    http.get(`${API}/programs/:id/subjects`, () => {
      const current = state.plans.find((plan) => plan.status === 'ACTIVE' && plan.validFrom <= new Date().toISOString().slice(0, 10));
      return HttpResponse.json(current ? state.subjects[current.id] : []);
    }),
    http.get(`${API}/curriculum-plans/:id/subjects`, ({ params }) => HttpResponse.json(state.subjects[params.id] ?? [])),
    http.post(`${API}/programs/:id/curriculum-plans`, async ({ request }) => {
      const body = await request.json();
      const plan = {
        id: Math.max(...state.plans.map((candidate) => candidate.id)) + 1, programId: 1,
        versionNumber: Math.max(...state.plans.map((candidate) => candidate.versionNumber)) + 1,
        name: body.name, status: 'DRAFT', validFrom: body.validFrom, validUntil: null, graduationDeadline: null,
        totalYears: 3, totalCreditsRequired: 0, usesCredits: true, totalHoursRequired: null, locked: false, enrolledStudentCount: 0,
        subjectCount: (state.subjects[body.copyFromPlanId] ?? []).length,
        resolution: { id: 1, number: 'SIN-DATOS', issuer: 'SIN DATOS', dataPending: true },
      };
      state.plans.push(plan);
      state.subjects[plan.id] = (state.subjects[body.copyFromPlanId] ?? []).map((item) => ({ ...item, id: item.id + 1000, planId: plan.id }));
      return HttpResponse.json(plan, { status: 201 });
    }),
    http.post(`${API}/curriculum-plans/:id/activate`, async ({ params, request }) => {
      const plan = find(params.id);
      const body = await request.json().catch(() => ({}));
      if ((state.subjects[plan.id] ?? []).length === 0) return conflict('CURRICULUM_PLAN_WITHOUT_SUBJECTS');
      if (plan.status !== 'DRAFT') return conflict('INVALID_CURRICULUM_PLAN_TRANSITION');
      const previous = state.plans.find((candidate) => candidate.status === 'ACTIVE');
      if (previous) {
        previous.status = 'EXPIRED';
        previous.validUntil = body.previousExpiresOn ?? null;
        previous.graduationDeadline = body.previousGraduationDeadline ?? null;
      }
      plan.status = 'ACTIVE';
      return HttpResponse.json(plan);
    }),
    http.post(`${API}/curriculum-plans/:id/expire`, async ({ params, request }) => {
      const plan = find(params.id);
      const body = await request.json();
      if (plan.status !== 'ACTIVE') return conflict('INVALID_CURRICULUM_PLAN_TRANSITION');
      plan.status = 'EXPIRED';
      plan.validUntil = body.expiresOn;
      plan.graduationDeadline = body.graduationDeadline ?? null;
      return HttpResponse.json(plan);
    }),
    http.post(`${API}/curriculum-plans/:id/subjects`, async ({ params }) => HttpResponse.json(subject(900 + Math.floor(Math.random() * 99), 'Materia nueva', 1, Number(params.id)), { status: 201 })),
  ];
}
