export const TITLE_MAX_LENGTH = 120;
export const BODY_MAX_LENGTH = 400;
export const LINK_MAX_LENGTH = 500;
export const PUBLISHED_LIMIT = 5;

const LINK_PATTERN = /^(https:\/\/\S+|\/(?!\/)\S*)$/;

export const STATUS_FILTERS = [
  { value: 'ALL', label: 'Todas' },
  { value: 'PUBLISHED', label: 'Publicadas' },
  { value: 'SCHEDULED', label: 'Programadas' },
  { value: 'DRAFT', label: 'Borradores' },
  { value: 'EXPIRED', label: 'Vencidas' },
];

export const AUDIENCE_OPTIONS = [
  { value: 'ALUMNO', label: 'Alumnos' },
  { value: 'DOCENTE', label: 'Docentes' },
  { value: 'PRECEPTOR', label: 'Preceptores' },
];

const STATUS_PILLS = {
  PUBLISHED: { label: 'Publicada', tone: 'success' },
  SCHEDULED: { label: 'Programada', tone: 'info' },
  EXPIRED: { label: 'Vencida', tone: 'warning' },
  DRAFT: { label: 'Borrador', tone: 'neutral' },
};

export function todayIso(now = new Date()) {
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${now.getFullYear()}-${month}-${day}`;
}

export function statusKeyOf(item, today = todayIso()) {
  if (item.status !== 'PUBLISHED') return 'DRAFT';
  if (item.visibleFrom && item.visibleFrom > today) return 'SCHEDULED';
  if (item.visibleUntil && item.visibleUntil < today) return 'EXPIRED';
  return 'PUBLISHED';
}

export function statusPillOf(item, today = todayIso()) {
  return STATUS_PILLS[statusKeyOf(item, today)];
}

export function audienceLabelOf(item, customRoles = []) {
  const audience = item.audience ?? [];
  if (audience.length === 0) return 'Sin elegir';
  const labels = AUDIENCE_OPTIONS.filter((option) => audience.includes(option.value)).map((option) => option.label);
  const hasOtherRoles = audience.length > labels.length;
  if (labels.length === AUDIENCE_OPTIONS.length && !hasOtherRoles) return 'Todos los roles';
  const known = new Set(AUDIENCE_OPTIONS.map((option) => option.value));
  const extra = audience.filter((code) => !known.has(code)).map((code) => customRoles.find((role) => role.code === code)?.label ?? 'Otros roles');
  return [...new Set([...labels, ...extra])].join(', ');
}

export function validityLabelOf(item) {
  if (!item.visibleFrom && !item.visibleUntil) return 'Sin fechas';
  const from = item.visibleFrom ? formatIsoDate(item.visibleFrom) : 'ya';
  const until = item.visibleUntil ? formatIsoDate(item.visibleUntil) : 'sin fin';
  return `${from} → ${until}`;
}

export function formatIsoDate(value) {
  const [year, month, day] = value.split('-');
  return `${day}/${month}/${year}`;
}

export function orderedByDisplay(items) {
  return [...items].sort((a, b) => a.displayOrder - b.displayOrder || a.id - b.id);
}

export function movedIds(items, id, delta) {
  const ids = orderedByDisplay(items).map((item) => item.id);
  const from = ids.indexOf(id);
  const to = from + delta;
  if (from < 0 || to < 0 || to >= ids.length) return null;
  ids.splice(to, 0, ...ids.splice(from, 1));
  return ids;
}

export function countsOf(items) {
  const counts = { ALL: items.length, PUBLISHED: 0, SCHEDULED: 0, DRAFT: 0, EXPIRED: 0, OCCUPIED: 0 };
  items.forEach((item) => {
    counts[statusKeyOf(item)] += 1;
    if (item.status === 'PUBLISHED') counts.OCCUPIED += 1;
  });
  return counts;
}

export function filterByStatus(items, status) {
  return status === 'ALL' ? items : items.filter((item) => statusKeyOf(item) === status);
}

function normalize(value) {
  return String(value ?? '').normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();
}

export function matchesSearch(item, search) {
  const needle = normalize(search.trim());
  return needle === '' || normalize(`${item.title} ${item.body} ${item.linkUrl ?? ''}`).includes(needle);
}

export function emptyDraft() {
  return { title: '', body: '', linkUrl: '', visibleFrom: '', visibleUntil: '', audience: ['ALUMNO'] };
}

export function draftOf(item) {
  return {
    title: item.title,
    body: item.body,
    linkUrl: item.linkUrl ?? '',
    visibleFrom: item.visibleFrom ?? '',
    visibleUntil: item.visibleUntil ?? '',
    audience: [...(item.audience ?? [])],
  };
}

export function validateDraft(draft, { publishing = false } = {}) {
  const errors = {};
  if (draft.title.trim() === '') errors.title = 'Escribí un título.';
  else if (draft.title.length > TITLE_MAX_LENGTH) errors.title = `El título admite hasta ${TITLE_MAX_LENGTH} caracteres.`;
  if (draft.body.trim() === '') errors.body = 'Escribí el texto.';
  else if (draft.body.length > BODY_MAX_LENGTH) errors.body = `El texto admite hasta ${BODY_MAX_LENGTH} caracteres.`;
  const link = draft.linkUrl.trim();
  if (link !== '' && (link.length > LINK_MAX_LENGTH || !LINK_PATTERN.test(link))) {
    errors.linkUrl = 'Usá una dirección que empiece con https:// o una ruta interna como /alumno/calendario.';
  }
  if (draft.visibleFrom && draft.visibleUntil && draft.visibleUntil < draft.visibleFrom) {
    errors.visibleUntil = 'La fecha «hasta» no puede ser anterior a «desde».';
  }
  if (publishing && draft.audience.length === 0) errors.audience = 'Elegí al menos un rol para publicar.';
  return errors;
}

export function isDraftChanged(draft, item) {
  const original = item ? draftOf(item) : emptyDraft();
  return (
    draft.title !== original.title ||
    draft.body !== original.body ||
    draft.linkUrl.trim() !== original.linkUrl ||
    draft.visibleFrom !== original.visibleFrom ||
    draft.visibleUntil !== original.visibleUntil ||
    [...draft.audience].sort().join() !== [...original.audience].sort().join()
  );
}

export function saveBodyOf(draft) {
  const link = draft.linkUrl.trim();
  return {
    title: draft.title.trim(),
    body: draft.body.trim(),
    linkUrl: link === '' ? null : link,
    visibleFrom: draft.visibleFrom || null,
    visibleUntil: draft.visibleUntil || null,
    audience: draft.audience,
  };
}

export function previewItemOf(draft) {
  const link = draft.linkUrl.trim();
  return {
    id: 'preview',
    title: draft.title.trim() || 'Título de la novedad',
    body: draft.body.trim() || 'Acá se lee el texto que ve el alumnado.',
    linkUrl: link !== '' && LINK_PATTERN.test(link) ? link : null,
  };
}

export function slideItemOf(item) {
  return { id: item.id, title: item.title, body: item.body, linkUrl: item.linkUrl ?? null };
}

export function deleteImpactOf(item) {
  return item.status === 'PUBLISHED'
    ? `«${item.title}» está publicada: el alumnado deja de verla en su Inicio. No se puede deshacer; si solo querés que deje de verse, usá Retirar.`
    : `«${item.title}» se elimina para siempre. No se puede deshacer.`;
}

export function savedErrorOf(error, describe) {
  const violations = Array.isArray(error?.violations) ? error.violations.map((violation) => violation.message).filter(Boolean) : [];
  return { message: describe(error).message, details: violations };
}

export function formatEditedAt(value) {
  if (!value) return '—';
  return new Date(value).toLocaleDateString('es-AR', { day: '2-digit', month: '2-digit', year: 'numeric' });
}

export function linkLabelOf(linkUrl) {
  if (!linkUrl) return null;
  return linkUrl.replace(/^https:\/\//, '');
}
