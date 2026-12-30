import { describe, expect, it } from 'vitest';
import { buildReleases } from '@/features/release-notes/lib/releaseNotesParse';
import { unseenReleases, visibleReleasesFor } from '@/features/release-notes/lib/visibleReleases';

const FIXTURE_FILES = import.meta.glob('./__fixtures__/**/*.md', { query: '?raw', import: 'default', eager: true });

const noPermissions = new Set();

describe('buildReleases', () => {
  it('givenReleaseFolders_whenLoaded_thenNewestFirstWithTheirNotes', () => {
    const releases = buildReleases(FIXTURE_FILES);

    expect(releases.map((release) => release.release)).toEqual([55, 54, 53]);
    expect(releases[0].date).toBe('2026-12-22');
    expect(releases[0].notes.map((note) => note.slug)).toEqual(['billing-snapshots', 'fix-attendance']);
  });

  it('givenAFragmentsFolder_whenLoaded_thenFragmentsAreNeverIncluded', () => {
    const releases = buildReleases(FIXTURE_FILES);

    const slugs = releases.flatMap((release) => release.notes.map((note) => note.slug));
    expect(slugs).not.toContain('pending');
  });

  it('givenNoItemsInTheIndex_whenLoaded_thenNotesFollowTheirSlugOrder', () => {
    const releases = buildReleases(FIXTURE_FILES);

    expect(releases[1].notes.map((note) => note.slug)).toEqual(['teacher-calendar']);
  });

  it('givenANote_whenParsed_thenItsFieldsAreAvailable', () => {
    const [latest] = buildReleases(FIXTURE_FILES);

    expect(latest.notes[0]).toMatchObject({
      type: 'new',
      title: 'Historial de la proyección',
      roles: ['administrativo', 'subdirector', 'director'],
      permission: 'billing.save_forecast_snapshot',
      manual: 'data-import/import-initial-data',
      epic: 'E3',
      body: 'Guardá una foto de la proyección y compará después cuánto se cobró.',
    });
  });

  it('givenNoFiles_whenLoaded_thenThereAreNoReleases', () => {
    expect(buildReleases({})).toEqual([]);
  });
});

describe('visibleReleasesFor', () => {
  const releases = buildReleases(FIXTURE_FILES);

  it('givenADocente_whenFiltered_thenBillingNotesAndEmptiedReleasesDisappear', () => {
    const visible = visibleReleasesFor(releases, { role: 'DOCENTE', permissionCodes: noPermissions });

    expect(visible.map((release) => release.release)).toEqual([55, 54]);
    expect(visible[0].notes.map((note) => note.slug)).toEqual(['fix-attendance']);
  });

  it('givenADirectorWithoutThePermission_whenFiltered_thenOnlyTheNoteWithoutPermissionRemains', () => {
    const visible = visibleReleasesFor(releases, { role: 'DIRECTOR', permissionCodes: noPermissions });

    expect(visible[0].notes.map((note) => note.slug)).toEqual(['fix-attendance']);
  });

  it('givenADirectorWithThePermission_whenFiltered_thenBothNotesAppear', () => {
    const permissionCodes = new Set(['billing.save_forecast_snapshot']);

    const visible = visibleReleasesFor(releases, { role: 'DIRECTOR', permissionCodes });

    expect(visible[0].notes.map((note) => note.slug)).toEqual(['billing-snapshots', 'fix-attendance']);
  });

  it('givenARoleWithNoNotes_whenFiltered_thenNothingIsVisible', () => {
    expect(visibleReleasesFor(releases, { role: 'PRECEPTOR', permissionCodes: noPermissions }).map((r) => r.release)).toEqual([55]);
    expect(visibleReleasesFor(releases, { role: 'ALUMNO', permissionCodes: noPermissions })).toEqual([]);
  });

  it('givenPermissionsStillLoading_whenFiltered_thenNotesNeedingAPermissionAreHidden', () => {
    const visible = visibleReleasesFor(releases, { role: 'DIRECTOR', permissionCodes: null });

    expect(visible[0].notes.map((note) => note.slug)).toEqual(['fix-attendance']);
  });
});

describe('unseenReleases', () => {
  const releases = buildReleases(FIXTURE_FILES);
  const director = { role: 'DIRECTOR', permissionCodes: noPermissions };

  it('givenLastSeen53_whenCalculated_thenNewestFirstOfTheNewerOnes', () => {
    const unseen = unseenReleases(visibleReleasesFor(releases, director), 53);

    expect(unseen.map((release) => release.release)).toEqual([55]);
  });

  it('givenLastSeen52_whenCalculated_thenAllNewerVisibleOnesInDescendingOrder', () => {
    const unseen = unseenReleases(visibleReleasesFor(releases, { role: 'DOCENTE', permissionCodes: noPermissions }), 52);

    expect(unseen.map((release) => release.release)).toEqual([55, 54]);
  });

  it('givenNeverSeen_whenCalculated_thenOnlyTheLatestVisible', () => {
    const unseen = unseenReleases(visibleReleasesFor(releases, { role: 'DOCENTE', permissionCodes: noPermissions }), null);

    expect(unseen.map((release) => release.release)).toEqual([55]);
  });

  it('givenAReleaseWithZeroVisibleItems_whenCalculated_thenItDoesNotCountAsUnseen', () => {
    const unseen = unseenReleases(visibleReleasesFor(releases, { role: 'PRECEPTOR', permissionCodes: noPermissions }), 53);

    expect(unseen.map((release) => release.release)).toEqual([55]);
  });

  it('givenEverythingSeen_whenCalculated_thenNothingIsUnseen', () => {
    expect(unseenReleases(visibleReleasesFor(releases, director), 55)).toEqual([]);
  });
});
