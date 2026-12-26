import { describe, expect, it } from 'vitest';
import {
  changeMappingKind,
  creditsBlockMessage,
  mappingItemsEqual,
  missingPlanFieldsForLink,
  planUpdateRequest,
  pickWorkingMapping,
  resolutionIdOf,
  toAcademicResolutionRequest,
  toReplaceItemsRequest,
} from '@/features/academic-structure/lib/resolutionPlan';
import { MAPPING_ITEMS, mappingItemFixture } from '@/test/fixtures/academicResolutions';

describe('changeMappingKind', () => {
  it('given a SAME row, when it becomes REPLACED, then approval transfer defaults to true and regularity is not carried', () => {
    const changed = changeMappingKind(mappingItemFixture({ kind: 'SAME' }), 'REPLACED');

    expect(changed.approvalTransfer).toBe(true);
    expect(changed.carryRegularity).toBe(false);
  });

  it('given a REPLACED row, when it becomes REMOVED, then approval transfer and merge rule are cleared', () => {
    const changed = changeMappingKind(mappingItemFixture({ kind: 'REPLACED', approvalTransfer: true, mergeRule: 'ALL' }), 'REMOVED');

    expect(changed.approvalTransfer).toBeNull();
    expect(changed.mergeRule).toBeNull();
  });
});

describe('toReplaceItemsRequest', () => {
  it('given a row without merge rule selected as NONE, when it is sent, then the merge rule goes as null', () => {
    const [request] = toReplaceItemsRequest([mappingItemFixture({ mergeRule: 'NONE' })]).items;

    expect(request.mergeRule).toBeNull();
  });

  it('given a row with a merge rule, when it is sent, then the rule is kept', () => {
    const [request] = toReplaceItemsRequest([mappingItemFixture({ mergeRule: 'ANY' })]).items;

    expect(request.mergeRule).toBe('ANY');
  });
});

describe('mappingItemsEqual', () => {
  it('given the same rows, when compared, then they are equal', () => {
    expect(mappingItemsEqual(MAPPING_ITEMS, MAPPING_ITEMS.map((item) => ({ ...item })))).toBe(true);
  });

  it('given one row with another kind, when compared, then they differ', () => {
    const changed = MAPPING_ITEMS.map((item, index) => (index === 0 ? changeMappingKind(item, 'REMOVED') : item));

    expect(mappingItemsEqual(MAPPING_ITEMS, changed)).toBe(false);
  });
});

describe('pickWorkingMapping', () => {
  it('given a draft and a published version, when picked, then the draft wins', () => {
    const picked = pickWorkingMapping([
      { id: 1, status: 'PUBLISHED', version: 1 },
      { id: 2, status: 'DRAFT', version: 2 },
    ]);

    expect(picked.id).toBe(2);
  });

  it('given only published versions, when picked, then the latest version is returned', () => {
    const picked = pickWorkingMapping([
      { id: 1, status: 'PUBLISHED', version: 1 },
      { id: 3, status: 'PUBLISHED', version: 3 },
    ]);

    expect(picked.id).toBe(3);
  });

  it('given no mappings, when picked, then nothing is returned', () => {
    expect(pickWorkingMapping([])).toBeNull();
  });
});

describe('creditsBlockMessage', () => {
  it('given a precheck that is not blocked, when read, then there is no message', () => {
    expect(creditsBlockMessage({ blocked: false })).toBeNull();
  });

  it('given a blocked precheck, when read, then the message says how many credits are missing', () => {
    expect(creditsBlockMessage({ blocked: true, missingCredits: 12, usesCredits: true, availableCredits: 188, requiredCredits: 200 })).toBe(
      'Faltan 12 créditos: las materias del plan suman 188 y el plan exige 200.',
    );
  });
});

describe('missingPlanFieldsForLink', () => {
  it('given a plan with null graduation deadline and total hours, when read, then both are named in Spanish', () => {
    const missing = missingPlanFieldsForLink({
      name: 'Plan 2025',
      validFrom: '2025-03-01',
      graduationDeadline: null,
      totalCreditsRequired: 200,
      totalHoursRequired: null,
      totalYears: 3,
    });

    expect(missing).toEqual(['Fecha límite de egreso', 'Horas totales']);
  });

  it('given a complete plan, when read, then nothing is missing', () => {
    const complete = { name: 'Plan', validFrom: '2025-03-01', graduationDeadline: '2030-12-31', totalCreditsRequired: 1, totalHoursRequired: 1, totalYears: 1 };

    expect(missingPlanFieldsForLink(complete)).toEqual([]);
  });
});

describe('resolutionIdOf', () => {
  it('given a plan with a placeholder resolution, when read, then there is no linked resolution', () => {
    expect(resolutionIdOf({ resolution: { id: 0, dataPending: true } })).toBeNull();
  });

  it('given a plan linked to a real resolution, when read, then its id is returned', () => {
    expect(resolutionIdOf({ resolution: { id: 7, dataPending: false } })).toBe(7);
  });
});

describe('toAcademicResolutionRequest', () => {
  it('given a form with blank optional references, when converted, then they are omitted and texts are trimmed', () => {
    const request = toAcademicResolutionRequest({
      number: ' 2020/25 ',
      issuer: ' Dirección ',
      issuedOn: '2025-03-01',
      effectiveFrom: '2025-03-01',
      supersedesResolutionId: 'NONE',
      rectifiesResolutionId: 'NONE',
      transitionClause: '  ',
      notes: '',
    });

    expect(request).toEqual({
      number: '2020/25',
      issuer: 'Dirección',
      issuedOn: '2025-03-01',
      effectiveFrom: '2025-03-01',
    });
  });
});

describe('plan link and update without credits', () => {
  const plan = { name: 'Plan 2027', validFrom: '2027-03-01', graduationDeadline: '2031-12-31', totalHoursRequired: 2400, totalYears: 4, totalCreditsRequired: null };

  it('given a plan that does not use credits, when checking the link, then the credits field is not required', () => {
    expect(missingPlanFieldsForLink({ ...plan, usesCredits: false })).toEqual([]);
  });

  it('given a plan that uses credits without the amount, when checking the link, then the credits field is reported missing', () => {
    expect(missingPlanFieldsForLink({ ...plan, usesCredits: true })).toEqual(['Créditos requeridos']);
  });

  it('given a plan that does not use credits, when building the update, then the request omits the credits and says so', () => {
    const request = planUpdateRequest({ ...plan, usesCredits: false }, 7);

    expect(request).not.toHaveProperty('totalCreditsRequired');
    expect(request).toMatchObject({ usesCredits: false, resolutionId: 7 });
  });
});
