import { describe, expect, it } from 'vitest';
import { campaignRequestOf, emptyCampaignDraft, validateCampaignDraft } from '@/features/crm/lib/campaignForm';

const completeDraft = {
  name: '  Promo Diseño Gráfico Agosto 2027 ',
  discountDefinitionId: '11',
  scope: 'COHORT',
  programId: '3',
  programCohortId: '21',
  validFrom: '2027-04-01',
  validTo: '2027-06-30',
  channels: ['PROSPECT_CARD'],
};

const definition = {
  id: 11,
  programId: 3,
  programCohortId: null,
  enrollmentWindowFrom: '2027-01-01',
  enrollmentWindowTo: '2027-12-31',
};

describe('campaign draft validation', () => {
  it('accepts a complete draft inside the definition window', () => {
    expect(validateCampaignDraft(completeDraft, definition)).toEqual({});
  });

  it('asks for every required field of an empty draft', () => {
    const errors = validateCampaignDraft(emptyCampaignDraft(), null);

    expect(Object.keys(errors).sort()).toEqual(
      ['channels', 'discountDefinitionId', 'name', 'programCohortId', 'programId', 'validFrom', 'validTo'],
    );
  });

  it('rejects an end date before the start date', () => {
    const errors = validateCampaignDraft({ ...completeDraft, validFrom: '2027-06-30', validTo: '2027-04-01' }, definition);

    expect(errors.validTo).toBe('La fecha de fin no puede ser anterior al inicio.');
  });

  it('rejects a start date before the enrollment window of the definition', () => {
    const errors = validateCampaignDraft({ ...completeDraft, validFrom: '2026-12-15' }, definition);

    expect(errors.validFrom).toBe('El inicio no puede ser anterior al de la definición (1 de ene de 2027).');
  });

  it('rejects an end date after the enrollment window of the definition', () => {
    const errors = validateCampaignDraft({ ...completeDraft, validTo: '2028-01-10' }, definition);

    expect(errors.validTo).toBe('El fin no puede ser posterior al de la definición (31 de dic de 2027).');
  });

  it('does not ask for a cohort when the campaign covers the whole career', () => {
    const errors = validateCampaignDraft({ ...completeDraft, scope: 'CAREER', programCohortId: '' }, { ...definition, programCohortId: null });

    expect(errors).toEqual({});
  });

  it('rejects a whole-career campaign on a definition bound to one cohort', () => {
    const errors = validateCampaignDraft({ ...completeDraft, scope: 'CAREER', programCohortId: '' }, { ...definition, programCohortId: 21 });

    expect(errors.scope).toBe('Esta definición solo aplica a una cohorte.');
  });

  it('rejects a cohort that the definition does not cover', () => {
    const errors = validateCampaignDraft(completeDraft, { ...definition, programCohortId: 99 });

    expect(errors.programCohortId).toBe('Esta definición solo aplica a otra cohorte.');
  });

  it('rejects a career that the definition does not cover', () => {
    const errors = validateCampaignDraft(completeDraft, { ...definition, programId: 8 });

    expect(errors.programId).toBe('Esta definición no aplica a la carrera elegida.');
  });
});

describe('campaign request', () => {
  it('sends ids as numbers and the trimmed name', () => {
    expect(campaignRequestOf(completeDraft)).toEqual({
      name: 'Promo Diseño Gráfico Agosto 2027',
      discountDefinitionId: 11,
      programId: 3,
      programCohortId: 21,
      validFrom: '2027-04-01',
      validTo: '2027-06-30',
      channels: ['PROSPECT_CARD'],
    });
  });

  it('sends no cohort when the campaign covers the whole career', () => {
    expect(campaignRequestOf({ ...completeDraft, scope: 'CAREER', programCohortId: '' }).programCohortId).toBeNull();
  });
});
