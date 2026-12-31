import { describe, expect, it } from 'vitest';
import {
  RELEASES_PAGE_SIZE,
  countNotesByType,
  filterReleasesByQuery,
  filterReleasesByType,
  formatReleaseDate,
  highlightSegments,
  manualLinkFor,
  pageOfReleases,
} from '@/features/release-notes/lib/releaseNotesView';

const note = (slug, type) => ({ slug, type, title: slug, body: 'x', roles: ['director'], manual: null });
const release = (number, notes) => ({ release: number, date: '2026-12-22', notes });

const RELEASES = [
  release(3, [note('a', 'new'), note('b', 'fix')]),
  release(2, [note('c', 'fix')]),
  release(1, [note('d', 'new')]),
];

describe('countNotesByType', () => {
  it('given releases with both types, when counting, then totals add notes not releases', () => {
    expect(countNotesByType(RELEASES)).toEqual({ all: 4, new: 2, fix: 2 });
  });

  it('given no releases, when counting, then everything is zero', () => {
    expect(countNotesByType([])).toEqual({ all: 0, new: 0, fix: 0 });
  });
});

describe('filterReleasesByType', () => {
  it('given the all filter, when filtering, then returns the same releases', () => {
    expect(filterReleasesByType(RELEASES, 'all')).toBe(RELEASES);
  });

  it('given the fix filter, when filtering, then keeps fixes and drops releases that become empty', () => {
    const filtered = filterReleasesByType(RELEASES, 'fix');
    expect(filtered.map((entry) => entry.release)).toEqual([3, 2]);
    expect(filtered[0].notes.map((entry) => entry.slug)).toEqual(['b']);
  });

  it('given a filter with no matches, when filtering, then returns an empty list', () => {
    expect(filterReleasesByType([release(1, [note('d', 'new')])], 'fix')).toEqual([]);
  });
});

describe('pageOfReleases', () => {
  const many = Array.from({ length: 25 }, (_, index) => release(25 - index, [note(`n${index}`, 'new')]));

  it('given 25 releases, when asking page 1, then returns the first 10 and 3 pages', () => {
    const page = pageOfReleases(many, 1);
    expect(page.items).toHaveLength(RELEASES_PAGE_SIZE);
    expect(page.items[0].release).toBe(25);
    expect(page.totalPages).toBe(3);
    expect(page.total).toBe(25);
  });

  it('given 25 releases, when asking page 3, then returns the last 5', () => {
    expect(pageOfReleases(many, 3).items).toHaveLength(5);
  });

  it('given a page beyond the last, when asking, then clamps to the last page', () => {
    expect(pageOfReleases(many, 9).page).toBe(3);
  });

  it('given no releases, when asking page 1, then there is a single empty page', () => {
    expect(pageOfReleases([], 1)).toEqual({ items: [], page: 1, totalPages: 1, total: 0 });
  });
});

describe('manualLinkFor', () => {
  const published = new Set(['data-import/import-initial-data']);

  it('given a published manual article, when linking, then points to the help browser', () => {
    expect(manualLinkFor({ manual: 'data-import/import-initial-data' }, published)).toBe(
      '/ayuda?seccion=data-import&tarea=data-import%2Fimport-initial-data',
    );
  });

  it('given an article that is not published, when linking, then there is no link', () => {
    expect(manualLinkFor({ manual: 'billing/x' }, published)).toBeNull();
  });

  it('given a note without manual, when linking, then there is no link', () => {
    expect(manualLinkFor({ manual: null }, published)).toBeNull();
  });
});

describe('formatReleaseDate', () => {
  it('given an ISO date, when formatting, then writes it in long Spanish without timezone shift', () => {
    expect(formatReleaseDate('2026-12-22')).toBe('22 de diciembre de 2026');
  });

  it('given no date, when formatting, then returns an empty string', () => {
    expect(formatReleaseDate(null)).toBe('');
  });
});

describe('release notes search', () => {
  const releases = [{ release: 2, date: '2026-01-02', notes: [{ slug: 'a', title: 'Inscripción', body: 'Mesa de examen' }, { slug: 'b', title: 'Otro', body: 'Nada' }] }];

  it('givenAQueryWithDifferentCaseAndAccents_whenFiltering_thenMatchesTitleOrBody', () => {
    expect(filterReleasesByQuery(releases, 'INSCRIPCION')[0].notes.map((entry) => entry.slug)).toEqual(['a']);
    expect(filterReleasesByQuery(releases, ' exámen ')[0].notes.map((entry) => entry.slug)).toEqual(['a']);
    expect(filterReleasesByQuery(releases, 'zzz')).toEqual([]);
    expect(filterReleasesByQuery(releases, '   ')).toBe(releases);
  });

  it('givenDecomposedAccents_whenHighlighting_thenKeepsTheOriginalText', () => {
    const text = 'Inscripcio\u0301n e inscripción';

    const segments = highlightSegments(text, 'inscripcion');

    expect(segments.map((segment) => segment.text).join('')).toBe(text);
    expect(segments.filter((segment) => segment.match).map((segment) => segment.text)).toEqual(['Inscripcio\u0301n', 'inscripción']);
  });
});
