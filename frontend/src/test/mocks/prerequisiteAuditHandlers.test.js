import { describe, expect, it } from 'vitest';
import { bulkPrerequisiteResult } from './prerequisiteAuditHandlers';

const API = 'http://localhost:8080';

describe('prerequisite audit default handlers', () => {
  it('planHistoryDefaultsToOnePageWithTheAuthorAndTheDate', async () => {
    const response = await fetch(`${API}/curriculum-plans/10/prerequisite-history`);
    const page = await response.json();
    expect(response.status).toBe(200);
    expect(page.items[0]).toMatchObject({ action: 'CREATED', actorName: 'Laura Gómez', occurredAt: '2026-12-20T10:30:00' });
    expect(page.totalElements).toBe(1);
  });

  it('subjectHistoryDefaultsToOnePage', async () => {
    const response = await fetch(`${API}/program-subjects/100/prerequisite-history`);
    expect((await response.json()).items).toHaveLength(1);
  });

  it('bulkCreationDefaultsToCreatedWithoutSkippedNorRejected', async () => {
    const response = await fetch(`${API}/program-subjects/100/prerequisites/bulk`, { method: 'POST', body: '{}' });
    expect(await response.json()).toEqual(bulkPrerequisiteResult());
  });

  it('requirementsUpdateEchoesTheRequirementOfEachMoment', async () => {
    const response = await fetch(`${API}/program-subjects/prerequisites/900/requirements`, {
      method: 'PUT',
      body: JSON.stringify({ requirementType: 'PASSED_COURSEWORK', examRequirementType: 'APPROVED', promotionRequirementType: 'APPROVED' }),
    });
    expect(await response.json()).toMatchObject({
      id: 900,
      requirementType: 'PASSED_COURSEWORK',
      examRequirementType: 'APPROVED',
      promotionRequirementType: 'APPROVED',
    });
  });

  it('removalPreviewDefaultsToNoAffectedPlans', async () => {
    const response = await fetch(`${API}/program-subjects/prerequisites/900/removal-preview`);
    expect((await response.json()).affectedPlans).toEqual([]);
  });
});
