export const NOTE_TYPES = ['new', 'fix'];
export const NOTE_ROLES = ['docente', 'preceptor', 'administrativo', 'subdirector', 'director'];
export const TITLE_MAX = 60;
export const BODY_MAX = 160;
export const BODY_LINES_MAX = 2;

const JARGON = [/\bPR\b/, /\bAPI\b/, /endpoint/i, /\bV\d+\b/, /#\d+/, /`/, /[A-Z_]{4,}/];

function jargonViolation(note) {
  const text = `${note.title}\n${note.body}`;
  const hit = JARGON.find((pattern) => pattern.test(text));
  return hit ? `jargon: ${hit.source}` : null;
}

function bodyViolation(body) {
  const lines = body.split('\n').filter((line) => line.trim() !== '');
  if (lines.length === 0) return 'body: obligatorio';
  if (lines.length > BODY_LINES_MAX) return `body: hasta ${BODY_LINES_MAX} líneas`;
  if (body.length > BODY_MAX) return `body: hasta ${BODY_MAX} caracteres`;
  return null;
}

function manualViolation(note, publishedManualIds) {
  if (!note.manual) return null;
  return publishedManualIds.has(note.manual) ? null : `manual: ${note.manual} no existe o no está publicado`;
}

export function formatViolations(note, { publishedManualIds }) {
  const titleOk = note.title.trim() !== '' && note.title.length <= TITLE_MAX;
  const rolesOk = note.roles.length > 0 && note.roles.every((role) => NOTE_ROLES.includes(role));
  return [
    NOTE_TYPES.includes(note.type) ? null : 'type: debe ser new o fix',
    titleOk ? null : `title: obligatorio y de hasta ${TITLE_MAX} caracteres`,
    bodyViolation(note.body),
    jargonViolation(note),
    rolesOk ? null : 'roles: lista no vacía con valores del manual',
    /^E\d+$/.test(note.epic ?? '') ? null : 'epic: obligatorio, con forma E<número>',
    manualViolation(note, publishedManualIds),
  ].filter(Boolean);
}
