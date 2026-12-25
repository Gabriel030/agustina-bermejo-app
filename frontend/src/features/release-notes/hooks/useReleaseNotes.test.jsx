import { describe, expect, it, vi } from 'vitest';
import { QueryClientProvider } from '@tanstack/react-query';
import { act, renderHook, waitFor } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { createQueryClient } from '@/api/queryClient';
import { buildReleases } from '@/features/release-notes/lib/releaseNotesParse';
import { useReleaseNotes } from '@/features/release-notes/hooks/useReleaseNotes';
import { releaseNotesSeenHandler } from '@/test/mocks/releaseNotesHandlers';

const FIXTURE_FILES = import.meta.glob('../lib/__fixtures__/**/*.md', { query: '?raw', import: 'default', eager: true });
const RELEASES = buildReleases(FIXTURE_FILES);
const API = 'http://localhost:8080';

let currentRole = 'DIRECTOR';
vi.mock('@/hooks/useActiveRole', () => ({ useActiveRole: () => ({ activeRole: currentRole }) }));

function renderNotes() {
  const client = createQueryClient();
  const wrapper = ({ children }) => <QueryClientProvider client={client}>{children}</QueryClientProvider>;
  return renderHook(() => useReleaseNotes({ releases: RELEASES }), { wrapper });
}

function grantPermissions(...codes) {
  server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes })));
}

describe('useReleaseNotes', () => {
  it('givenADirectorWithThePermissionAndLastSeen54_whenLoaded_thenTheUnseenOnesAreTheNewerVisible', async () => {
    currentRole = 'DIRECTOR';
    grantPermissions('billing.save_forecast_snapshot');
    server.use(releaseNotesSeenHandler(54));
    const { result } = renderNotes();

    await waitFor(() => expect(result.current.isLoaded).toBe(true));
    expect(result.current.unseen.map((release) => release.release)).toEqual([55]);
    expect(result.current.unseen[0].notes.map((note) => note.slug)).toEqual(['billing-snapshots', 'fix-attendance']);
    expect(result.current.hasUnseen).toBe(true);
  });

  it('givenADocenteNeverSeen_whenLoaded_thenOnlyTheLatestVisibleReleaseIsUnseen', async () => {
    currentRole = 'DOCENTE';
    grantPermissions();
    const { result } = renderNotes();

    await waitFor(() => expect(result.current.isLoaded).toBe(true));
    expect(result.current.visible.map((release) => release.release)).toEqual([55, 54]);
    expect(result.current.unseen.map((release) => release.release)).toEqual([55]);
  });

  it('givenAnAlumno_whenLoaded_thenThereAreNoNotesAndNoUnseen', async () => {
    currentRole = 'ALUMNO';
    grantPermissions();
    const { result } = renderNotes();

    await waitFor(() => expect(result.current.isLoaded).toBe(true));
    expect(result.current.visible).toEqual([]);
    expect(result.current.hasUnseen).toBe(false);
  });

  it('givenAllSeen_whenLoaded_thenThereIsNothingUnseen', async () => {
    currentRole = 'DIRECTOR';
    grantPermissions();
    server.use(releaseNotesSeenHandler(55));
    const { result } = renderNotes();

    await waitFor(() => expect(result.current.isLoaded).toBe(true));
    expect(result.current.hasUnseen).toBe(false);
    expect(result.current.latestVisibleRelease).toBe(55);
  });

  it('givenTheSeenReadFails_whenLoaded_thenItIsNotLoadedAndNothingIsUnseen', async () => {
    currentRole = 'DIRECTOR';
    grantPermissions();
    server.use(http.get(`${API}/me/release-notes/seen`, () => new HttpResponse(null, { status: 500 })));
    const { result } = renderNotes();

    await waitFor(() => expect(result.current.isError).toBe(true));
    expect(result.current.isLoaded).toBe(false);
    expect(result.current.hasUnseen).toBe(false);
  });

  it('givenTheSeenReadFailedOnce_whenRetrying_thenItLoadsAndTheErrorClears', async () => {
    currentRole = 'DIRECTOR';
    grantPermissions();
    server.use(http.get(`${API}/me/release-notes/seen`, () => new HttpResponse(null, { status: 500 })));
    const { result } = renderNotes();
    await waitFor(() => expect(result.current.isError).toBe(true));

    server.use(releaseNotesSeenHandler(54));
    act(() => result.current.retry());

    await waitFor(() => expect(result.current.isLoaded).toBe(true));
    expect(result.current.isError).toBe(false);
  });
});
