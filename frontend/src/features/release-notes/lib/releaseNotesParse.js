import { parseFrontMatter } from '@/features/help/lib/frontMatter';

const RELEASE_FILE = /releases\/(\d+)\/([^/]+)\.md$/;
const INDEX_SLUG = 'index';

export function parseReleaseNote(slug, source) {
  const { data, body } = parseFrontMatter(source);
  return {
    slug,
    type: data.type ?? null,
    title: data.title ?? '',
    roles: Array.isArray(data.roles) ? data.roles : [],
    permission: data.permission ?? null,
    manual: data.manual ?? null,
    epic: data.epic ?? null,
    body: body.trim(),
  };
}

function orderedNotes(notes, items) {
  if (!Array.isArray(items) || items.length === 0) {
    return [...notes].sort((a, b) => a.slug.localeCompare(b.slug));
  }
  const position = (note) => {
    const index = items.indexOf(note.slug);
    return index < 0 ? items.length : index;
  };
  return [...notes].sort((a, b) => position(a) - position(b) || a.slug.localeCompare(b.slug));
}

export function buildReleases(files) {
  const byRelease = new Map();
  Object.entries(files).forEach(([path, source]) => {
    const match = RELEASE_FILE.exec(path);
    if (!match) return;
    const release = Number(match[1]);
    const entry = byRelease.get(release) ?? { release, date: null, items: [], notes: [] };
    if (match[2] === INDEX_SLUG) {
      const { data } = parseFrontMatter(source);
      entry.date = data.date ?? null;
      entry.items = data.items ?? [];
    } else {
      entry.notes.push(parseReleaseNote(match[2], source));
    }
    byRelease.set(release, entry);
  });
  return [...byRelease.values()]
    .map(({ release, date, items, notes }) => ({ release, date, notes: orderedNotes(notes, items) }))
    .sort((a, b) => b.release - a.release);
}
