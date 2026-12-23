export const ACTOR_NAME_MIN_LENGTH = 2;

export const EMPTY_AUDIT_FILTERS = { actions: null, roles: null, entityTypes: null, entityId: '', actor: '', search: '', reason: '', from: '', to: '' };

export const hasAuditFilters = (filters) => JSON.stringify(filters) !== JSON.stringify(EMPTY_AUDIT_FILTERS);
export const isAuditRangeInvalid = (filters) => Boolean(filters.from && filters.to && filters.from > filters.to);

export const generalSearchFor = (text) => {
  const trimmed = text.trim();
  return trimmed.length >= ACTOR_NAME_MIN_LENGTH ? trimmed : '';
};

export const actorSearchInput = (typedText, debouncedText) => (typedText.trim() === '' ? '' : debouncedText);

const isActorPersonId = (text) => /^\d{1,18}$/.test(text) && Number.isSafeInteger(Number(text));

export const actorSearchFor = (text) => {
  const trimmed = text.trim();
  if (isActorPersonId(trimmed)) return { actorPersonId: trimmed, actorName: '' };
  return { actorPersonId: '', actorName: trimmed.length >= ACTOR_NAME_MIN_LENGTH ? trimmed : '' };
};

export const activeAuditPopoverFilters = (filters) =>
  [Boolean(filters.from || filters.to), Boolean(filters.entityTypes?.length)].filter(Boolean).length;

export const auditColumnFilters = (filters) =>
  [
    filters.actor.trim() ? { id: 'actor', value: filters.actor } : null,
    filters.reason.trim() ? { id: 'reason', value: filters.reason } : null,
    filters.roles ? { id: 'actorRole', value: filters.roles } : null,
    filters.actions ? { id: 'action', value: filters.actions } : null,
  ].filter(Boolean);

export const applyAuditColumnFilters = (filters, columnFilters) => {
  const valueOf = (id) => columnFilters.find((filter) => filter.id === id)?.value;
  return { ...filters, actor: valueOf('actor') ?? '', reason: valueOf('reason') ?? '', roles: valueOf('actorRole') ?? null, actions: valueOf('action') ?? null };
};

export const activeAuditFilterCount = (filters) =>
  auditColumnFilters(filters).length + activeAuditPopoverFilters(filters);

export const singleAuditEntityType = (filters) => (filters.entityTypes?.length === 1 ? filters.entityTypes[0] : '');
