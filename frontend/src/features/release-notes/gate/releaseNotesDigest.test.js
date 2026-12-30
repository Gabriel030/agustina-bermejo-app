import { describe, expect, it } from 'vitest';
import { GATE_MAX_ITEMS, GATE_MAX_RELEASES, buildDigest } from '@/features/release-notes/gate/releaseNotesDigest';

const note = (slug) => ({ slug, type: 'new', title: slug, body: 'x' });
const release = (number, slugs) => ({ release: number, date: '2026-12-22', notes: slugs.map(note) });

describe('buildDigest', () => {
  it('givenOneUnseenRelease_whenBuilding_thenItIsSingleWithItsItemsAndNothingHidden', () => {
    const digest = buildDigest([release(55, ['a', 'b'])]);

    expect(digest.single).toBe(true);
    expect(digest.versionCount).toBe(1);
    expect(digest.latestRelease).toBe(55);
    expect(digest.groups).toHaveLength(1);
    expect(digest.groups[0].notes.map((entry) => entry.slug)).toEqual(['a', 'b']);
    expect(digest.hiddenCount).toBe(0);
  });

  it('givenMoreItemsThanTheLimit_whenBuilding_thenShowsFourAndCountsTheRest', () => {
    const digest = buildDigest([release(55, ['a', 'b', 'c']), release(54, ['d', 'e', 'f'])]);

    const shown = digest.groups.flatMap((group) => group.notes);
    expect(shown).toHaveLength(GATE_MAX_ITEMS);
    expect(digest.hiddenCount).toBe(2);
  });

  it('givenAReleaseWhoseItemsAreAllCutOff_whenBuilding_thenItsGroupIsOmitted', () => {
    const digest = buildDigest([release(55, ['a', 'b', 'c', 'd']), release(54, ['e'])]);

    expect(digest.groups.map((group) => group.release)).toEqual([55]);
    expect(digest.hiddenCount).toBe(1);
    expect(digest.versionCount).toBe(2);
  });

  it('givenMoreReleasesThanTheLimit_whenBuilding_thenGroupsAreCappedButTheCountIsReal', () => {
    const unseen = [release(58, ['a']), release(57, ['b']), release(56, ['c']), release(55, ['d'])];
    const digest = buildDigest(unseen);

    expect(digest.groups).toHaveLength(GATE_MAX_RELEASES);
    expect(digest.versionCount).toBe(4);
    expect(digest.hiddenCount).toBe(1);
    expect(digest.single).toBe(false);
    expect(digest.latestRelease).toBe(58);
  });

  it('givenNothingUnseen_whenBuilding_thenThereIsNoDigest', () => {
    expect(buildDigest([])).toBeNull();
  });
});
