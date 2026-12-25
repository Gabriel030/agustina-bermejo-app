import { describe, expect, it } from 'vitest';
import { loadHelpTasks } from '@/features/help/lib/helpContentSource';
import { buildReleases, parseReleaseNote } from '@/features/release-notes/lib/releaseNotesParse';
import { formatViolations } from '@/features/release-notes/lib/releaseNoteFormat';

const FIXTURE_FILES = import.meta.glob('./__fixtures__/**/*.md', { query: '?raw', import: 'default', eager: true });
const REAL_RELEASE_FILES = import.meta.glob('../releases/*/*.md', { query: '?raw', import: 'default', eager: true });
const REAL_FRAGMENT_FILES = import.meta.glob('../fragments/*.md', { query: '?raw', import: 'default', eager: true });

async function publishedManualIds() {
  const tasks = await loadHelpTasks();
  return new Set(tasks.filter((task) => task.status === 'publicado').map((task) => task.id));
}

const VALID = `---
type: new
title: Historial de la proyección
roles: [director]
epic: E3
---
Guardá una foto de la proyección y compará después cuánto se cobró.
`;

const violationsOf = async (source) => formatViolations(parseReleaseNote('sample', source), { publishedManualIds: await publishedManualIds() });

describe('releaseNoteFormat', () => {
  it('givenAValidNote_whenChecked_thenThereAreNoViolations', async () => {
    expect(await violationsOf(VALID)).toEqual([]);
  });

  it('givenATypeOutsideNewOrFix_whenChecked_thenItIsRejected', async () => {
    expect((await violationsOf(VALID.replace('type: new', 'type: feature'))).join()).toContain('type');
  });

  it('givenATitleOverSixtyCharacters_whenChecked_thenItIsRejected', async () => {
    expect((await violationsOf(VALID.replace('Historial de la proyección', 'x'.repeat(61)))).join()).toContain('title');
  });

  it('givenABodyOverOneHundredSixtyCharacters_whenChecked_thenItIsRejected', async () => {
    expect((await violationsOf(VALID.replace(/Guardá.*/, 'x'.repeat(161)))).join()).toContain('body');
  });

  it.each(['El PR agrega algo', 'Nuevo endpoint', 'Cambia la API', 'Migración V700', 'Ver #2901', 'Usa `foo`', 'Falla FEED_BACK'])(
    'givenJargon_whenChecked_thenItIsRejected: %s',
    async (text) => {
      expect((await violationsOf(VALID.replace(/Guardá.*/, text))).join()).toContain('jargon');
    },
  );

  it('givenARoleOutsideTheManualValues_whenChecked_thenItIsRejected', async () => {
    expect((await violationsOf(VALID.replace('[director]', '[alumno]'))).join()).toContain('roles');
  });

  it('givenAManualArticleThatDoesNotExist_whenChecked_thenItIsRejected', async () => {
    expect((await violationsOf(VALID.replace('epic: E3', 'epic: E3\nmanual: nowhere/none'))).join()).toContain('manual');
  });

  it('givenAManualArticleInDraft_whenChecked_thenItIsRejected', async () => {
    const tasks = await loadHelpTasks();
    const draft = tasks.find((task) => task.status !== 'publicado');
    expect((await violationsOf(VALID.replace('epic: E3', `epic: E3\nmanual: ${draft.id}`))).join()).toContain('manual');
  });

  it('givenAPublishedManualArticle_whenChecked_thenItIsAccepted', async () => {
    const tasks = await loadHelpTasks();
    const published = tasks.find((task) => task.status === 'publicado');
    expect(await violationsOf(VALID.replace('epic: E3', `epic: E3\nmanual: ${published.id}`))).toEqual([]);
  });

  it('givenTheRealContentAndFixtures_whenChecked_thenEveryNoteIsValid', async () => {
    const manualIds = await publishedManualIds();
    const allFiles = { ...FIXTURE_FILES, ...REAL_RELEASE_FILES, ...REAL_FRAGMENT_FILES };
    const releases = buildReleases(allFiles);
    const fragments = Object.entries(allFiles)
      .filter(([path]) => path.includes('/fragments/'))
      .map(([path, source]) => parseReleaseNote(path.split('/').pop().replace(/\.md$/, ''), source));
    const notes = [...releases.flatMap((release) => release.notes), ...fragments];

    const broken = notes
      .map((note) => ({ slug: note.slug, violations: formatViolations(note, { publishedManualIds: manualIds }) }))
      .filter((entry) => entry.violations.length > 0);

    expect(broken).toEqual([]);
  });
});
