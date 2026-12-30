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
