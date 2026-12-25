import { buildReleases } from '@/features/release-notes/lib/releaseNotesParse';

const RELEASE_FILES = import.meta.glob('../releases/*/*.md', { query: '?raw', import: 'default', eager: true });

export const RELEASES = buildReleases(RELEASE_FILES);

export const CURRENT_RELEASE = RELEASES[0]?.release ?? null;
