import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';

export const prerequisiteHistoryEntry = (overrides = {}) => ({
  id: 1,
  planId: 10,
  programSubjectId: 100,
  programSubjectName: 'Farmacología',
  prerequisiteProgramSubjectId: 101,
  prerequisiteSubjectName: 'Anatomía',
  relationKind: 'PREREQUISITE',
  requirementType: 'APPROVED',
  action: 'CREATED',
  actorPersonId: 7,
  actorName: 'Laura Gómez',
  occurredAt: '2026-12-20T10:30:00',
  ...overrides,
});

export const prerequisiteHistoryPage = (items = [prerequisiteHistoryEntry()]) => ({
  items,
  page: 0,
  size: 50,
  totalElements: items.length,
});

export const bulkPrerequisiteResult = (overrides = {}) => ({
  created: [
    {
      id: 900,
      prerequisiteProgramSubjectId: 101,
      prerequisiteSubjectCode: 'ANAT',
      prerequisiteSubjectName: 'Anatomía',
      requirementType: 'APPROVED',
      minGrade: 6,
      notes: 'Previa obligatoria',
    },
  ],
  skipped: [],
  rejected: [],
  ...overrides,
});

export const prerequisiteRemovalPreview = (overrides = {}) => ({
  prerequisiteId: 900,
  planId: 10,
  programSubjectId: 100,
  programSubjectName: 'Farmacología',
  prerequisiteProgramSubjectId: 101,
  prerequisiteSubjectName: 'Anatomía',
  requirementType: 'APPROVED',
  affectedPlans: [],
  ...overrides,
});

export const planPrerequisiteHistoryHandler = http.get(`${API}/curriculum-plans/:id/prerequisite-history`, () =>
  HttpResponse.json(prerequisiteHistoryPage()),
);

export const programSubjectPrerequisiteHistoryHandler = http.get(`${API}/program-subjects/:id/prerequisite-history`, () =>
  HttpResponse.json(prerequisiteHistoryPage()),
);

export const addPrerequisitesInBulkHandler = http.post(`${API}/program-subjects/:id/prerequisites/bulk`, () =>
  HttpResponse.json(bulkPrerequisiteResult()),
);

export const prerequisiteRemovalPreviewHandler = http.get(`${API}/program-subjects/prerequisites/:id/removal-preview`, () =>
  HttpResponse.json(prerequisiteRemovalPreview()),
);

export const prerequisiteAuditHandlers = [
  planPrerequisiteHistoryHandler,
  programSubjectPrerequisiteHistoryHandler,
  addPrerequisitesInBulkHandler,
  prerequisiteRemovalPreviewHandler,
];
