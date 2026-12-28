export const RESOLUTION_PERMISSIONS = {
  view: 'academicstructure.resolution_view',
  manage: 'academicstructure.resolution_manage',
  map: 'academicstructure.resolution_map',
  apply: 'academicstructure.resolution_apply',
};

export const RESOLUTION_STEPS = [
  { key: 'resolution', label: 'Resolución' },
  { key: 'plan', label: 'Armar el plan' },
  { key: 'resolution-approval', label: 'Aprobación de la resolución' },
  { key: 'affected-students', label: 'Alumnos afectados' },
  { key: 'review', label: 'Revisión y envío' },
  { key: 'transfer-approval', label: 'Aprobación del pase' },
];

export const AVAILABLE_STEP_KEYS = ['resolution', 'plan'];

export const MAPPING_KIND_OPTIONS = [
  { value: 'SAME', label: 'Misma materia' },
  { value: 'EQUIVALENT', label: 'Equivalente' },
  { value: 'REPLACED', label: 'Reemplazada' },
  { value: 'REMOVED', label: 'Se quita' },
  { value: 'ADDED', label: 'Nueva' },
];

export const MERGE_RULE_OPTIONS = [
  { value: 'NONE', label: 'Sin fusión' },
  { value: 'ALL', label: 'Todas aprobadas' },
  { value: 'ANY', label: 'Alcanza con una' },
];

export const MAPPING_STATUS_LABELS = {
  DRAFT: 'Borrador',
  SUBMITTED: 'Enviado al Director',
  PUBLISHED: 'Publicado',
  SUPERSEDED: 'Reemplazado',
};

export const RESOLUTION_STATUS_LABELS = {
  DRAFT: 'Borrador',
  CURRENT: 'Vigente',
  SUPERSEDED: 'Reemplazada',
};

export function kindAllowsApprovalTransfer(kind) {
  return kind === 'SAME' || kind === 'EQUIVALENT' || kind === 'REPLACED';
}

export function kindKeepsRegularity(kind) {
  return kind === 'SAME' || kind === 'EQUIVALENT';
}

export function defaultApprovalTransfer(kind) {
  return kind === 'REPLACED' ? true : null;
}

export function changeMappingKind(item, kind) {
  return {
    ...item,
    kind,
    approvalTransfer: defaultApprovalTransfer(kind),
    carryRegularity: kindKeepsRegularity(kind),
    mergeRule: kindAllowsApprovalTransfer(kind) ? item.mergeRule : null,
  };
}

export function toMappingItemRequest(item) {
  return {
    kind: item.kind,
    fromSubjectId: item.fromSubjectId ?? null,
    toSubjectId: item.toSubjectId ?? null,
    approvalTransfer: item.approvalTransfer ?? null,
    carryRegularity: item.carryRegularity ?? null,
    mergeRule: item.mergeRule && item.mergeRule !== 'NONE' ? item.mergeRule : null,
    notes: item.notes ?? null,
    proposed: item.proposed ?? false,
  };
}

export function toReplaceItemsRequest(items) {
  return { items: items.map(toMappingItemRequest) };
}

export function mappingItemsEqual(first, second) {
  return JSON.stringify(first.map(toMappingItemRequest)) === JSON.stringify(second.map(toMappingItemRequest));
}

export function pickWorkingMapping(summaries) {
  const drafts = summaries.filter((summary) => summary.status === 'DRAFT' || summary.status === 'SUBMITTED');
  if (drafts.length > 0) return drafts[0];
  const published = summaries.filter((summary) => summary.status === 'PUBLISHED');
  return published.sort((first, second) => second.version - first.version)[0] ?? null;
}

export function resolutionIdOf(plan) {
  return plan?.resolution && !plan.resolution.dataPending ? plan.resolution.id : null;
}

export function resolutionFormDefaults(resolution) {
  return {
    number: resolution?.number ?? '',
    issuer: resolution?.issuer ?? '',
    issuedOn: resolution?.issuedOn ?? '',
    effectiveFrom: resolution?.effectiveFrom ?? '',
    supersedesResolutionId: resolution?.supersedesResolutionId ? String(resolution.supersedesResolutionId) : 'NONE',
    rectifiesResolutionId: resolution?.rectifiesResolutionId ? String(resolution.rectifiesResolutionId) : 'NONE',
    transitionClause: resolution?.transitionClause ?? '',
    notes: resolution?.notes ?? '',
  };
}

function optionalId(value) {
  return value && value !== 'NONE' ? Number(value) : null;
}

export function toAcademicResolutionRequest(values) {
  const request = {
    number: values.number.trim(),
    issuer: values.issuer.trim(),
    issuedOn: values.issuedOn,
    effectiveFrom: values.effectiveFrom,
  };
  const supersedesResolutionId = optionalId(values.supersedesResolutionId);
  const rectifiesResolutionId = optionalId(values.rectifiesResolutionId);
  const transitionClause = values.transitionClause.trim();
  const notes = values.notes.trim();
  if (supersedesResolutionId) request.supersedesResolutionId = supersedesResolutionId;
  if (rectifiesResolutionId) request.rectifiesResolutionId = rectifiesResolutionId;
  if (transitionClause) request.transitionClause = transitionClause;
  if (notes) request.notes = notes;
  return request;
}

export function planUpdateRequest(plan, resolutionId) {
  return {
    name: plan.name,
    validFrom: plan.validFrom,
    graduationDeadline: plan.graduationDeadline,
    ...(plan.usesCredits !== false && { totalCreditsRequired: plan.totalCreditsRequired }),
    totalHoursRequired: plan.totalHoursRequired,
    totalYears: plan.totalYears,
    usesCredits: plan.usesCredits !== false,
    resolutionId,
  };
}

const PLAN_FIELDS_REQUIRED_FOR_LINK = [
  { field: 'name', label: 'Nombre del plan' },
  { field: 'validFrom', label: 'Vigencia desde' },
  { field: 'graduationDeadline', label: 'Fecha límite de egreso' },
  { field: 'totalCreditsRequired', label: 'Créditos requeridos' },
  { field: 'totalHoursRequired', label: 'Horas totales' },
  { field: 'totalYears', label: 'Duración en años' },
];

function isRequiredForLink(plan, field) {
  return field !== 'totalCreditsRequired' || plan.usesCredits !== false;
}

export function missingPlanFieldsForLink(plan) {
  return PLAN_FIELDS_REQUIRED_FOR_LINK.filter(({ field }) => isRequiredForLink(plan, field) && (plan[field] === null || plan[field] === undefined || plan[field] === '')).map(({ label }) => label);
}

export function creditsBlockMessage(precheck) {
  if (!precheck?.blocked) return null;
  return `Faltan ${precheck.missingCredits} créditos: las materias del plan suman ${precheck.availableCredits} y el plan exige ${precheck.requiredCredits}.`;
}
