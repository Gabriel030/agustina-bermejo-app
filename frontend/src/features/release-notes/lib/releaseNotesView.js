export const RELEASES_PAGE_SIZE = 10;

const MONTHS = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];

export function countNotesByType(releases) {
  const notes = releases.flatMap((entry) => entry.notes);
  return {
    all: notes.length,
    new: notes.filter((note) => note.type === 'new').length,
    fix: notes.filter((note) => note.type === 'fix').length,
  };
}

export function filterReleasesByType(releases, type) {
  if (type === 'all') return releases;
  return releases
    .map((entry) => ({ ...entry, notes: entry.notes.filter((note) => note.type === type) }))
    .filter((entry) => entry.notes.length > 0);
}

export function foldText(text) {
  return text.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();
}

export function filterReleasesByQuery(releases, query) {
  const needle = foldText(query.trim());
  if (!needle) return releases;
  return releases
    .map((entry) => ({ ...entry, notes: entry.notes.filter((note) => foldText(note.title).includes(needle) || foldText(note.body).includes(needle)) }))
    .filter((entry) => entry.notes.length > 0);
}

export function highlightSegments(text, query) {
  const needle = foldText(query.trim());
  if (!needle) return [{ text, match: false }];
  let folded = '';
  const starts = [];
  const ends = [];
  let offset = 0;
  for (const char of text) {
    for (const unit of foldText(char)) {
      folded += unit;
      starts.push(offset);
      ends.push(offset + char.length);
    }
    offset += char.length;
  }
  const segments = [];
  let last = 0;
  for (let at = folded.indexOf(needle); at >= 0; at = folded.indexOf(needle, at + needle.length)) {
    const from = Math.max(last, starts[at]);
    const to = ends[at + needle.length - 1];
    if (from > last) segments.push({ text: text.slice(last, from), match: false });
    segments.push({ text: text.slice(from, to), match: true });
    last = to;
  }
  if (last < text.length) segments.push({ text: text.slice(last), match: false });
  return segments;
}

export function pageOfReleases(releases, requestedPage, pageSize = RELEASES_PAGE_SIZE) {
  const total = releases.length;
  const totalPages = Math.max(1, Math.ceil(total / pageSize));
  const page = Math.min(Math.max(1, requestedPage), totalPages);
  const start = (page - 1) * pageSize;
  return { items: releases.slice(start, start + pageSize), page, totalPages, total };
}

export function manualLinkFor(note, publishedManualIds) {
  if (!note.manual || !publishedManualIds.has(note.manual)) return null;
  const section = note.manual.split('/')[0];
  return `/ayuda?seccion=${encodeURIComponent(section)}&tarea=${encodeURIComponent(note.manual)}`;
}

export function formatReleaseDate(isoDate) {
  if (!isoDate) return '';
  const [year, month, day] = isoDate.split('-').map(Number);
  return `${day} de ${MONTHS[month - 1]} de ${year}`;
}
