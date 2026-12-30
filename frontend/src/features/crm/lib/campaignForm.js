import { formatearFecha } from '@/lib/comisiones';

export const CAMPAIGN_NAME_MAX_LENGTH = 80;
export const CAMPAIGN_SCOPES = { CAREER: 'CAREER', COHORT: 'COHORT' };

export function emptyCampaignDraft() {
  return {
    name: '',
    discountDefinitionId: '',
    scope: CAMPAIGN_SCOPES.COHORT,
    programId: '',
    programCohortId: '',
    validFrom: '',
    validTo: '',
    channels: [],
  };
}

export function campaignRequestOf(draft) {
  return {
    name: draft.name.trim(),
    discountDefinitionId: Number(draft.discountDefinitionId),
    programId: Number(draft.programId),
    programCohortId: draft.scope === CAMPAIGN_SCOPES.COHORT ? Number(draft.programCohortId) : null,
    validFrom: draft.validFrom,
    validTo: draft.validTo,
    channels: draft.channels,
  };
}

function missingFieldErrors(draft) {
  const errors = {};
  if (!draft.name.trim()) errors.name = 'Ingresá un nombre para la campaña.';
  if (!draft.discountDefinitionId) errors.discountDefinitionId = 'Elegí una definición del catálogo de Facturación.';
  if (!draft.programId) errors.programId = 'Elegí la carrera.';
  if (draft.scope === CAMPAIGN_SCOPES.COHORT && !draft.programCohortId) errors.programCohortId = 'Elegí la cohorte.';
  if (!draft.validFrom) errors.validFrom = 'Ingresá la fecha de inicio.';
  if (!draft.validTo) errors.validTo = 'Ingresá la fecha de fin.';
  if (draft.channels.length === 0) errors.channels = 'Elegí al menos un canal de difusión.';
  return errors;
}

function periodErrors(draft) {
  if (!draft.validFrom || !draft.validTo) return {};
  if (draft.validTo < draft.validFrom) return { validTo: 'La fecha de fin no puede ser anterior al inicio.' };
  return {};
}

function definitionScopeErrors(draft, definition) {
  if (!definition) return {};
  const errors = {};
  if (definition.programId != null && String(definition.programId) !== draft.programId) {
    errors.programId = 'Esta definición no aplica a la carrera elegida.';
  }
  if (definition.programCohortId != null) {
    if (draft.scope === CAMPAIGN_SCOPES.CAREER) {
      errors.scope = 'Esta definición solo aplica a una cohorte.';
    } else if (String(definition.programCohortId) !== draft.programCohortId) {
      errors.programCohortId = 'Esta definición solo aplica a otra cohorte.';
    }
  }
  return errors;
}

function definitionWindowErrors(draft, definition) {
  if (!definition || !draft.validFrom || !draft.validTo) return {};
  const errors = {};
  if (definition.enrollmentWindowFrom && draft.validFrom < definition.enrollmentWindowFrom) {
    errors.validFrom = `El inicio no puede ser anterior al de la definición (${formatearFecha(definition.enrollmentWindowFrom)}).`;
  }
  if (definition.enrollmentWindowTo && draft.validTo > definition.enrollmentWindowTo) {
    errors.validTo = `El fin no puede ser posterior al de la definición (${formatearFecha(definition.enrollmentWindowTo)}).`;
  }
  return errors;
}

export function validateCampaignDraft(draft, definition) {
  return {
    ...definitionWindowErrors(draft, definition),
    ...definitionScopeErrors(draft, definition),
    ...periodErrors(draft),
    ...missingFieldErrors(draft),
  };
}
