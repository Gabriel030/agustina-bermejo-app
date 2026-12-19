export const TITLE_MAX_LENGTH = 120;
export const BODY_MAX_LENGTH = 400;
export const LINK_MAX_LENGTH = 500;
export const PUBLISHED_LIMIT = 5;

const LINK_PATTERN = /^(https:\/\/\S+|\/(?!\/)\S*)$/;

export const STATUS_FILTERS = [
  { value: 'ALL', label: 'Todas' },
  { value: 'PUBLISHED', label: 'Publicadas' },
  { value: 'DRAFT', label: 'Borradores' },
];

const STATUS_PILLS = {
  PUBLISHED: { label: 'Publicada', tone: 'success' },
  DRAFT: { label: 'Borrador', tone: 'neutral' },
};

export function statusPillOf(item) {
  return STATUS_PILLS[item.status] ?? STATUS_PILLS.DRAFT;
}

export function countsOf(items) {
  const published = items.filter((item) => item.status === 'PUBLISHED').length;
  return { ALL: items.length, PUBLISHED: published, DRAFT: items.length - published };
}

export function filterByStatus(items, status) {
  return status === 'ALL' ? items : items.filter((item) => item.status === status);
}

function normalize(value) {
  return String(value ?? '').normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();
}

export function matchesSearch(item, search) {
  const needle = normalize(search.trim());
  return needle === '' || normalize(`${item.title} ${item.body} ${item.linkUrl ?? ''}`).includes(needle);
}

export function emptyDraft() {
  return { title: '', body: '', linkUrl: '' };
}

export function draftOf(item) {
  return { title: item.title, body: item.body, linkUrl: item.linkUrl ?? '' };
}

export function validateDraft(draft) {
  const errors = {};
  if (draft.title.trim() === '') errors.title = 'Escribí un título.';
  else if (draft.title.length > TITLE_MAX_LENGTH) errors.title = `El título admite hasta ${TITLE_MAX_LENGTH} caracteres.`;
  if (draft.body.trim() === '') errors.body = 'Escribí el texto.';
  else if (draft.body.length > BODY_MAX_LENGTH) errors.body = `El texto admite hasta ${BODY_MAX_LENGTH} caracteres.`;
  const link = draft.linkUrl.trim();
  if (link !== '' && (link.length > LINK_MAX_LENGTH || !LINK_PATTERN.test(link))) {
    errors.linkUrl = 'Usá una dirección que empiece con https:// o una ruta interna como /alumno/calendario.';
  }
  return errors;
}

export function isDraftChanged(draft, item) {
  const original = item ? draftOf(item) : emptyDraft();
  return draft.title !== original.title || draft.body !== original.body || draft.linkUrl.trim() !== original.linkUrl;
}

export function saveBodyOf(draft) {
  const link = draft.linkUrl.trim();
  return { title: draft.title.trim(), body: draft.body.trim(), linkUrl: link === '' ? null : link };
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
